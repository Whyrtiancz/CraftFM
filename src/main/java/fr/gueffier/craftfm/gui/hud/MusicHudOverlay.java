package fr.gueffier.craftfm.gui.hud;

import fr.gueffier.craftfm.CraftFM;
import fr.gueffier.craftfm.CraftFMConfig;
import fr.gueffier.craftfm.audio.AudioEngine;
import fr.gueffier.craftfm.audio.PlaybackState;
import fr.gueffier.craftfm.audio.TrackInfo;
import fr.gueffier.craftfm.audio.VolumeControl;
import fr.gueffier.craftfm.registry.ModItems;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.neoforged.neoforge.client.gui.GuiLayer;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import top.theillusivec4.curios.api.CuriosApi;

/**
 * Heads-up display overlay showing the current track while the Walkman is equipped.
 * Registered via {@link net.neoforged.neoforge.client.event.RegisterGuiLayersEvent}.
 */
@OnlyIn(Dist.CLIENT)
public class MusicHudOverlay implements GuiLayer {

    private static final int PADDING = 6;
    private static final int BAR_H = 3;
    private static final int WIDGET_W = 160;
    private static final int WIDGET_H = 32;

    @Override
    public void render(GuiGraphicsExtractor graphics, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (!CraftFMConfig.HUD_ENABLED.get()) return;
        if (!CraftFMConfig.SHOW_IN_THIRD_PERSON.get() && !mc.options.getCameraType().isFirstPerson()) return;

        // Only show when Walkman is equipped
        boolean equipped = CuriosApi.getCuriosInventory(mc.player)
                .flatMap(inv -> inv.findFirstCurio(ModItems.WALKMAN.get()))
                .isPresent();
        if (!equipped) return;

        if (!AudioEngine.isInitialised()) return;
        AudioEngine engine = AudioEngine.getInstance();
        PlaybackState state = engine.getState();
        if (state == PlaybackState.STOPPED) return;

        TrackInfo track = engine.getCurrentTrack();
        String label = track != null ? track.toShortString()
                : (state == PlaybackState.BUFFERING ? Component.translatable("craftfm.hud.buffering").getString() : "");

        int screenW = mc.getWindow().getGuiScaledWidth();
        int screenH = mc.getWindow().getGuiScaledHeight();

        String position = CraftFMConfig.HUD_POSITION.get();
        int x = switch (position) {
            case "TOP_RIGHT", "BOTTOM_RIGHT" -> screenW - WIDGET_W - PADDING;
            default -> PADDING;
        };
        int y = switch (position) {
            case "TOP_LEFT", "TOP_RIGHT" -> PADDING;
            default -> screenH - WIDGET_H - PADDING;
        };

        // Background
        graphics.fill(x, y, x + WIDGET_W, y + WIDGET_H, 0xAA000000);

        // Label
        graphics.text(mc.font, "♪ " + label, x + 4, y + 4, 0xFFFFFF, false);

        // Volume
        graphics.text(mc.font, Component.translatable("craftfm.hud.volume", VolumeControl.getPercent()),
                x + 4, y + 16, 0xAAAAAA, false);

        // Progress bar
        long pos = engine.getPositionMs();
        long dur = track != null ? track.durationMs() : 0;
        if (dur > 0) {
            int barY = y + WIDGET_H - BAR_H - 2;
            int barW = WIDGET_W - 8;
            int filled = (int) (barW * pos / dur);
            graphics.fill(x + 4, barY, x + 4 + barW, barY + BAR_H, 0xFF555555);
            graphics.fill(x + 4, barY, x + 4 + filled, barY + BAR_H, 0xFF4CAF50);
        }

        // Time label
        if (dur > 0) {
            String time = formatTime(pos) + " / " + formatTime(dur);
            graphics.text(mc.font, time, x + WIDGET_W - 4 - mc.font.width(time), y + 16, 0xAAAAAA, false);
        }
    }

    private static String formatTime(long ms) {
        long secs = ms / 1000;
        return String.format("%d:%02d", secs / 60, secs % 60);
    }
}
