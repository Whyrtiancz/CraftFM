package fr.gueffier.craftfm.audio;

import fr.gueffier.craftfm.CraftFMConfig;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/**
 * The playback volume, kept in the config so that it is found again at the next launch.
 * Must be used on the client thread.
 */
@OnlyIn(Dist.CLIENT)
public final class VolumeControl {

    private static final int STEP_PERCENT = 5;
    /** The config is written once the volume has settled, not at each step while a key is held. */
    private static final long SAVE_DELAY_MS = 1000;

    private static boolean unsaved = false;
    private static long lastChange;

    private VolumeControl() {}

    /** Current volume, from 0 to 1. */
    public static float get() {
        return (float) (double) CraftFMConfig.DEFAULT_VOLUME.get();
    }

    public static int getPercent() {
        return toPercent(CraftFMConfig.DEFAULT_VOLUME.get());
    }

    public static void increase() {
        change(STEP_PERCENT);
    }

    public static void decrease() {
        change(-STEP_PERCENT);
    }

    private static void change(int deltaPercent) {
        CraftFMConfig.DEFAULT_VOLUME.set(step(CraftFMConfig.DEFAULT_VOLUME.get(), deltaPercent));
        if (AudioEngine.isInitialised()) AudioEngine.getInstance().applyVolume();
        unsaved = true;
        lastChange = System.currentTimeMillis();
    }

    /** Called each client tick. */
    public static void tick() {
        if (unsaved && System.currentTimeMillis() - lastChange >= SAVE_DELAY_MS) {
            unsaved = false;
            CraftFMConfig.save();
        }
    }

    /** Works in whole percents, so that repeated steps do not drift (0.7999999...). */
    static double step(double volume, int deltaPercent) {
        return Math.clamp(toPercent(volume) + deltaPercent, 0, 100) / 100.0;
    }

    private static int toPercent(double volume) {
        return (int) Math.round(volume * 100);
    }
}
