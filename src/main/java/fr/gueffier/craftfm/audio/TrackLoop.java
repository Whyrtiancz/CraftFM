package fr.gueffier.craftfm.audio;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import javax.annotation.Nullable;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Endless playback order of a list of tracks: after the last one comes the first one.
 * The track list can change at any time without losing the position.
 */
@OnlyIn(Dist.CLIENT)
public class TrackLoop {

    private List<TrackInfo> tracks = List.of();
    /** Index of the current track or, once it was removed (or before any was played), of the one to play next. */
    private int position = 0;
    @Nullable
    private String currentUri;
    private int failuresInARow = 0;
    /** 1 forwards, -1 backwards: unplayable tracks are skipped the way the user was going. */
    private int direction = 1;

    /** Replaces the track list, keeping the place of the current track even if it was removed. */
    public synchronized void setTracks(List<TrackInfo> newTracks) {
        List<TrackInfo> old = tracks;
        // Tracks are told apart by their URI: with a duplicate, the loop would never get past it.
        Set<String> uris = new HashSet<>();
        tracks = newTracks.stream().filter(t -> uris.add(t.uri())).toList();

        int index = indexOf(currentUri);
        if (index >= 0) {
            position = index;
            return;
        }
        if (currentUri == null && position == 0) return;

        // The current track is gone: resume at the first following track that is still there.
        currentUri = null;
        for (int i = position; i < old.size(); i++) {
            int following = indexOf(old.get(i).uri());
            if (following >= 0) {
                position = following;
                return;
            }
        }
        position = 0;
    }

    /** Makes a track chosen by the user the current one. */
    public synchronized void select(TrackInfo track) {
        failuresInARow = 0;
        direction = 1;
        int index = indexOf(track.uri());
        if (index >= 0) setCurrent(index);
    }

    /** Goes back to the first track. Null when there are no tracks. */
    @Nullable
    public synchronized TrackInfo first() {
        failuresInARow = 0;
        direction = 1;
        return tracks.isEmpty() ? null : setCurrent(0);
    }

    /** Moves to the following track, back to the first one after the last. Null when there are no tracks. */
    @Nullable
    public synchronized TrackInfo next() {
        failuresInARow = 0;
        direction = 1;
        return advance();
    }

    /** Moves to the preceding track, or to the last one from the first. Null when there are no tracks. */
    @Nullable
    public synchronized TrackInfo previous() {
        failuresInARow = 0;
        direction = -1;
        return advance();
    }

    /** Skips the current, unplayable track. Null once every track has failed in a row. */
    @Nullable
    public synchronized TrackInfo nextAfterFailure() {
        failuresInARow++;
        return failuresInARow >= tracks.size() ? null : advance();
    }

    @Nullable
    private TrackInfo advance() {
        if (tracks.isEmpty()) return null;
        // Without a current track, position is already the next one
        int index = currentUri == null && direction > 0 ? position : position + direction;
        return setCurrent(Math.floorMod(index, tracks.size()));
    }

    private TrackInfo setCurrent(int index) {
        TrackInfo track = tracks.get(index);
        position = index;
        currentUri = track.uri();
        return track;
    }

    private int indexOf(@Nullable String uri) {
        for (int i = 0; i < tracks.size(); i++) {
            if (tracks.get(i).uri().equals(uri)) return i;
        }
        return -1;
    }

    public synchronized List<TrackInfo> getTracks() { return tracks; }
}
