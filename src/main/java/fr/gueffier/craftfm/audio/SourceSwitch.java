package fr.gueffier.craftfm.audio;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.function.Function;

/**
 * A change of source in progress: tries each source once, in the order of the player tabs,
 * and remembers those that turned out to be unavailable.
 */
@OnlyIn(Dist.CLIENT)
class SourceSwitch {

    private final Deque<AudioSourceType> remaining = new ArrayDeque<>();
    private final List<AudioSourceType> unavailable = new ArrayList<>();
    private boolean active = false;

    /** Starts from the source after the current one, or from the first one when nothing is playing. */
    void begin(@Nullable AudioSourceType current) {
        remaining.clear();
        unavailable.clear();
        active = true;
        AudioSourceType[] sources = AudioSourceType.values();
        int first = current == null ? 0 : current.ordinal() + 1;
        for (int i = 0; i < sources.length; i++) {
            remaining.add(sources[(first + i) % sources.length]);
        }
    }

    /**
     * The first track of the next available source, or null when there is none left.
     *
     * @param firstTrack gives the first track of a source, or null if the source is unavailable
     */
    @Nullable
    TrackInfo next(Function<AudioSourceType, TrackInfo> firstTrack) {
        while (!remaining.isEmpty()) {
            AudioSourceType source = remaining.poll();
            TrackInfo track = firstTrack.apply(source);
            if (track != null) return track;
            unavailable.add(source);
        }
        active = false;
        return null;
    }

    /** Reports that every track of a source returned by {@link #next} failed. */
    void markUnavailable(AudioSourceType source) {
        unavailable.add(source);
    }

    /** The change succeeded, or the user did something else. */
    void end() {
        active = false;
    }

    boolean isActive() {
        return active;
    }

    List<AudioSourceType> getUnavailable() {
        return List.copyOf(unavailable);
    }
}
