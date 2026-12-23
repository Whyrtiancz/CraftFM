package fr.gueffier.craftfm.audio;

import fr.gueffier.craftfm.CraftFM;
import fr.gueffier.craftfm.CraftFMConfig;
import fr.gueffier.craftfm.source.local.LocalMusicLibrary;
import fr.gueffier.craftfm.source.radio.RadioStationRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Plays the local tracks in a loop, and the radio stations one after the other when they are off air.
 * All methods must be called on the client thread.
 */
@OnlyIn(Dist.CLIENT)
public final class LoopPlayer {

    /** What previous and next apply to when nothing is playing. */
    private static AudioSourceType lastSource = AudioSourceType.LOCAL_FILE;

    private static final SourceSwitch SWITCH = new SourceSwitch();

    private LoopPlayer() {}

    /** Plays a track, then the following ones. */
    public static void play(TrackInfo track) {
        TrackLoop loop = loopOf(track.sourceType());
        if (loop != null) loop.select(track);
        SWITCH.end();
        start(track);
    }

    /** Plays the first track of the next available source, in the order of the player tabs. */
    public static void switchSource() {
        Player player = Minecraft.getInstance().player;
        if (player == null) return;
        if (!AudioTickHandler.isWalkmanEquipped(player)) {
            showMessage(Component.translatable("craftfm.source.no_walkman"));
            return;
        }
        beginSwitch();
    }

    static void beginSwitch() {
        TrackInfo current = AudioEngine.isInitialised() ? AudioEngine.getInstance().getCurrentTrack() : null;
        SWITCH.begin(current == null ? null : current.sourceType());
        continueSwitch();
    }

    private static void continueSwitch() {
        TrackInfo track = SWITCH.next(LoopPlayer::firstTrack);
        List<AudioSourceType> unavailable = SWITCH.getUnavailable();
        if (track == null) {
            CraftFM.LOGGER.warn("[CraftFM] No source available");
            if (AudioEngine.isInitialised()) AudioEngine.getInstance().stop();
            showMessage(Component.translatable("craftfm.source.none"));
            return;
        }

        CraftFM.LOGGER.info("[CraftFM] Switching to {}, unavailable: {}", track.sourceType(), unavailable);
        Component name = Component.translatable(track.sourceType().translationKey());
        showMessage(unavailable.isEmpty()
                ? Component.translatable("craftfm.source.switched", name)
                : Component.translatable("craftfm.source.unavailable",
                        ComponentUtils.formatList(unavailable, s -> Component.translatable(s.translationKey())), name));
        start(track);
    }

    /** Null when the source cannot be played. Spotify has no playback yet, hence no loop. */
    @Nullable
    private static TrackInfo firstTrack(AudioSourceType source) {
        if (source == AudioSourceType.RADIO_STREAM && !CraftFMConfig.RADIO_ENABLED.get()) return null;
        TrackLoop loop = loopOf(source);
        return loop == null ? null : loop.first();
    }

    /** Shows a message above the hotbar. */
    private static void showMessage(Component message) {
        Player player = Minecraft.getInstance().player;
        if (player != null) player.displayClientMessage(message, true);
    }

    public static void next() {
        SWITCH.end();
        TrackLoop loop = loopOf(currentSource());
        if (loop != null) start(loop.next());
    }

    public static void previous() {
        SWITCH.end();
        TrackLoop loop = loopOf(currentSource());
        if (loop != null) start(loop.previous());
    }

    /** Called by the engine when a track ended by itself or could not be played. */
    static void onTrackEnded(TrackInfo ended, boolean failed) {
        TrackLoop loop = loopOf(ended.sourceType());
        if (loop == null) return;

        if (!failed) SWITCH.end();
        TrackInfo track;
        if (failed) {
            track = loop.nextAfterFailure();
            if (track == null && SWITCH.isActive()) {
                SWITCH.markUnavailable(ended.sourceType());
                continueSwitch();
                return;
            }
        } else if (ended.sourceType() == AudioSourceType.RADIO_STREAM) {
            // A radio that was working never ends: the connection was lost. Try to get it back
            // first; if the station is really off air this fails, and the next one is played.
            loop.select(ended);
            track = ended;
        } else {
            track = loop.next();
        }
        if (track != null) AudioEngine.getInstance().playNext(track.uri(), track);
    }

    @Nullable
    private static TrackLoop loopOf(AudioSourceType source) {
        return switch (source) {
            case LOCAL_FILE -> LocalMusicLibrary.getInstance().getPlaylist();
            case RADIO_STREAM -> RadioStationRegistry.getInstance().getLoop();
            case SPOTIFY -> null;
        };
    }

    private static AudioSourceType currentSource() {
        TrackInfo current = AudioEngine.isInitialised() ? AudioEngine.getInstance().getCurrentTrack() : null;
        return current != null ? current.sourceType() : lastSource;
    }

    private static void start(@Nullable TrackInfo track) {
        if (track == null) return;
        lastSource = track.sourceType();
        AudioEngine.getInstance().play(track.uri(), track);
    }
}
