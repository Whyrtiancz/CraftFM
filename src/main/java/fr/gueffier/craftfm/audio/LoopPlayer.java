package fr.gueffier.craftfm.audio;

import fr.gueffier.craftfm.source.local.LocalMusicLibrary;
import fr.gueffier.craftfm.source.radio.RadioStationRegistry;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import javax.annotation.Nullable;

/**
 * Plays the local tracks in a loop, and the radio stations one after the other when they are off air.
 * All methods must be called on the client thread.
 */
@OnlyIn(Dist.CLIENT)
public final class LoopPlayer {

    /** What previous and next apply to when nothing is playing. */
    private static AudioSourceType lastSource = AudioSourceType.LOCAL_FILE;

    private LoopPlayer() {}

    /** Plays a track, then the following ones. */
    public static void play(TrackInfo track) {
        TrackLoop loop = loopOf(track.sourceType());
        if (loop != null) loop.select(track);
        start(track);
    }

    public static void next() {
        TrackLoop loop = loopOf(currentSource());
        if (loop != null) start(loop.next());
    }

    public static void previous() {
        TrackLoop loop = loopOf(currentSource());
        if (loop != null) start(loop.previous());
    }

    /** Called by the engine when a track ended by itself or could not be played. */
    static void onTrackEnded(TrackInfo ended, boolean failed) {
        TrackLoop loop = loopOf(ended.sourceType());
        if (loop == null) return;

        TrackInfo track;
        if (failed) {
            track = loop.nextAfterFailure();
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
