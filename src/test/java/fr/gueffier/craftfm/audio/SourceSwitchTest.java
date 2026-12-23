package fr.gueffier.craftfm.audio;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.function.Function;

import static fr.gueffier.craftfm.audio.AudioSourceType.LOCAL_FILE;
import static fr.gueffier.craftfm.audio.AudioSourceType.RADIO_STREAM;
import static fr.gueffier.craftfm.audio.AudioSourceType.SPOTIFY;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SourceSwitchTest {

    private final SourceSwitch change = new SourceSwitch();

    private static Function<AudioSourceType, TrackInfo> available(AudioSourceType... sources) {
        Set<AudioSourceType> set = Set.of(sources);
        return s -> set.contains(s) ? new TrackInfo(s.name(), "", "", -1L, s, s.name()) : null;
    }

    private AudioSourceType switchFrom(AudioSourceType current, AudioSourceType... available) {
        change.begin(current);
        TrackInfo track = change.next(available(available));
        return track == null ? null : track.sourceType();
    }

    @Test
    void followsTheOrderOfTheTabs() {
        assertEquals(SPOTIFY, switchFrom(LOCAL_FILE, LOCAL_FILE, SPOTIFY, RADIO_STREAM));
        assertEquals(RADIO_STREAM, switchFrom(SPOTIFY, LOCAL_FILE, SPOTIFY, RADIO_STREAM));
        assertEquals(LOCAL_FILE, switchFrom(RADIO_STREAM, LOCAL_FILE, SPOTIFY, RADIO_STREAM));
        assertEquals(List.of(), change.getUnavailable());
    }

    @Test
    void startsWithTheFirstSourceWhenNothingIsPlaying() {
        assertEquals(LOCAL_FILE, switchFrom(null, LOCAL_FILE, RADIO_STREAM));
        assertEquals(RADIO_STREAM, switchFrom(null, RADIO_STREAM));
    }

    @Test
    void skipsAndReportsUnavailableSources() {
        assertEquals(RADIO_STREAM, switchFrom(LOCAL_FILE, LOCAL_FILE, RADIO_STREAM));
        assertEquals(List.of(SPOTIFY), change.getUnavailable());
    }

    @Test
    void comesBackToTheCurrentSourceWhenItIsTheOnlyOne() {
        assertEquals(LOCAL_FILE, switchFrom(LOCAL_FILE, LOCAL_FILE));
        assertEquals(List.of(SPOTIFY, RADIO_STREAM), change.getUnavailable());
    }

    @Test
    void givesUpWhenNoSourceIsAvailable() {
        assertNull(switchFrom(RADIO_STREAM));
        assertFalse(change.isActive());
        assertEquals(List.of(LOCAL_FILE, SPOTIFY, RADIO_STREAM), change.getUnavailable());
    }

    @Test
    void triesEachSourceOnlyOnceWhenTheirTracksFail() {
        assertEquals(RADIO_STREAM, switchFrom(LOCAL_FILE, LOCAL_FILE, RADIO_STREAM));
        change.markUnavailable(RADIO_STREAM);
        assertTrue(change.isActive());
        assertEquals(LOCAL_FILE, change.next(available(LOCAL_FILE, RADIO_STREAM)).sourceType());
        change.markUnavailable(LOCAL_FILE);
        assertNull(change.next(available(LOCAL_FILE, RADIO_STREAM)));
    }
}
