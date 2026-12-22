package fr.gueffier.craftfm.source.local;

import fr.gueffier.craftfm.audio.TrackInfo;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@OnlyIn(Dist.CLIENT)
public class LocalPlaylist {

    public enum RepeatMode { OFF, ONE, ALL }

    private final List<TrackInfo> tracks = new ArrayList<>();
    private final ArrayDeque<TrackInfo> queue = new ArrayDeque<>();
    private int currentIndex = -1;
    private RepeatMode repeatMode = RepeatMode.OFF;
    private boolean shuffle = false;

    public void setTracks(List<TrackInfo> newTracks) {
        tracks.clear();
        tracks.addAll(newTracks);
        if (shuffle) {
            List<TrackInfo> shuffled = new ArrayList<>(tracks);
            Collections.shuffle(shuffled);
            queue.clear();
            queue.addAll(shuffled);
        } else {
            queue.clear();
            queue.addAll(tracks);
        }
        currentIndex = -1;
    }

    @Nullable
    public TrackInfo next() {
        if (repeatMode == RepeatMode.ONE && currentIndex >= 0 && currentIndex < tracks.size()) {
            return tracks.get(currentIndex);
        }
        if (!queue.isEmpty()) {
            TrackInfo track = queue.poll();
            currentIndex = tracks.indexOf(track);
            return track;
        }
        if (repeatMode == RepeatMode.ALL) {
            setTracks(tracks);
            return next();
        }
        return null;
    }

    @Nullable
    public TrackInfo previous() {
        if (currentIndex > 0) {
            currentIndex--;
            return tracks.get(currentIndex);
        }
        return null;
    }

    @Nullable
    public TrackInfo current() {
        if (currentIndex >= 0 && currentIndex < tracks.size()) {
            return tracks.get(currentIndex);
        }
        return null;
    }

    public void enqueue(TrackInfo track) {
        queue.addFirst(track);
    }

    public RepeatMode getRepeatMode() { return repeatMode; }
    public void setRepeatMode(RepeatMode mode) { this.repeatMode = mode; }

    public boolean isShuffle() { return shuffle; }
    public void setShuffle(boolean shuffle) {
        this.shuffle = shuffle;
        if (shuffle) {
            List<TrackInfo> remaining = new ArrayList<>(queue);
            Collections.shuffle(remaining);
            queue.clear();
            queue.addAll(remaining);
        }
    }

    public List<TrackInfo> getTracks() { return List.copyOf(tracks); }
    public boolean isEmpty() { return tracks.isEmpty(); }
}
