package fr.gueffier.craftfm.source.local;

import fr.gueffier.craftfm.audio.AudioEngine;
import fr.gueffier.craftfm.audio.AudioSourceType;
import fr.gueffier.craftfm.audio.TrackInfo;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import javax.annotation.Nullable;

/** Plays the local tracks in a loop. All methods must be called on the client thread. */
@OnlyIn(Dist.CLIENT)
public final class LocalPlayer {

    private static final LocalPlaylist PLAYLIST = LocalMusicLibrary.getInstance().getPlaylist();

    private LocalPlayer() {}

    /** Plays a track, then the following ones. */
    public static void play(TrackInfo track) {
        PLAYLIST.select(track);
        start(track);
    }

    public static void next() {
        if (canSkip()) start(PLAYLIST.next());
    }

    public static void previous() {
        if (canSkip()) start(PLAYLIST.previous());
    }

    /** Called by the engine when a track ended by itself or could not be played. */
    public static void onTrackEnded(TrackInfo ended, boolean failed) {
        if (ended.sourceType() != AudioSourceType.LOCAL_FILE) return;
        TrackInfo track = failed ? PLAYLIST.nextAfterFailure() : PLAYLIST.next();
        if (track != null) AudioEngine.getInstance().playNext(track.uri(), track);
    }

    /** A radio has no previous or next track. */
    private static boolean canSkip() {
        if (!AudioEngine.isInitialised()) return true;
        TrackInfo current = AudioEngine.getInstance().getCurrentTrack();
        return current == null || current.sourceType() == AudioSourceType.LOCAL_FILE;
    }

    private static void start(@Nullable TrackInfo track) {
        if (track != null) AudioEngine.getInstance().play(track.uri(), track);
    }
}
