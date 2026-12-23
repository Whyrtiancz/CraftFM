package fr.gueffier.craftfm.audio;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class TrackLoopTest {

    private final TrackLoop playlist = new TrackLoop();

    private static TrackInfo track(String name) {
        return new TrackInfo(name, "", "", -1L, AudioSourceType.LOCAL_FILE, name);
    }

    private static List<TrackInfo> tracks(String... names) {
        return Stream.of(names).map(TrackLoopTest::track).toList();
    }

    @Test
    void loopsBackToTheFirstTrack() {
        playlist.setTracks(tracks("A", "B", "C"));
        playlist.select(track("A"));
        assertEquals("B", playlist.next().title());
        assertEquals("C", playlist.next().title());
        assertEquals("A", playlist.next().title());
    }

    @Test
    void startsFromTheSelectedTrack() {
        playlist.setTracks(tracks("A", "B", "C"));
        playlist.select(track("B"));
        assertEquals("C", playlist.next().title());
        assertEquals("A", playlist.next().title());
    }

    @Test
    void startsAtTheFirstTrackWhenNothingWasPlayed() {
        playlist.setTracks(tracks("A", "B"));
        assertEquals("A", playlist.next().title());
    }

    @Test
    void firstRestartsFromTheBeginning() {
        assertNull(playlist.first());
        playlist.setTracks(tracks("A", "B", "C"));
        playlist.select(track("C"));
        assertEquals("A", playlist.first().title());
        assertEquals("B", playlist.next().title());
    }

    @Test
    void repeatsASingleTrack() {
        playlist.setTracks(tracks("A"));
        playlist.select(track("A"));
        assertEquals("A", playlist.next().title());
    }

    @Test
    void previousLoopsToTheLastTrack() {
        playlist.setTracks(tracks("A", "B", "C"));
        playlist.select(track("B"));
        assertEquals("A", playlist.previous().title());
        assertEquals("C", playlist.previous().title());
    }

    @Test
    void emptyPlaylistHasNoTrack() {
        assertNull(playlist.next());
        assertNull(playlist.previous());
        assertNull(playlist.nextAfterFailure());
    }

    @Test
    void addedTrackIsPlayedInItsPlace() {
        playlist.setTracks(tracks("A", "C"));
        playlist.select(track("A"));
        playlist.setTracks(tracks("0", "A", "B", "C"));
        assertEquals("B", playlist.next().title());
    }

    @Test
    void removingTheCurrentTrackKeepsThePlace() {
        playlist.setTracks(tracks("A", "B", "C"));
        playlist.select(track("B"));
        playlist.setTracks(tracks("A", "C"));
        assertEquals("C", playlist.next().title());

        playlist.setTracks(tracks("A"));
        assertEquals("A", playlist.next().title());
    }

    @Test
    void previousAfterRemovingTheCurrentTrack() {
        playlist.setTracks(tracks("A", "B", "C"));
        playlist.select(track("B"));
        playlist.setTracks(tracks("A", "C"));
        assertEquals("A", playlist.previous().title());
    }

    @Test
    void skipsUnplayableTracksAndStopsWhenAllFail() {
        playlist.setTracks(tracks("A", "B", "C"));
        playlist.select(track("A"));
        assertEquals("B", playlist.nextAfterFailure().title());
        assertEquals("C", playlist.nextAfterFailure().title());
        assertNull(playlist.nextAfterFailure());
    }

    @Test
    void skipsUnplayableTracksInTheDirectionOfTheUser() {
        playlist.setTracks(tracks("A", "B", "C"));
        playlist.select(track("C"));
        assertEquals("B", playlist.previous().title());
        assertEquals("A", playlist.nextAfterFailure().title());
        assertEquals("B", playlist.next().title());
        assertEquals("C", playlist.nextAfterFailure().title());
    }

    @Test
    void aDuplicateDoesNotBlockTheLoop() {
        playlist.setTracks(tracks("A", "B", "A", "C"));
        playlist.select(track("B"));
        assertEquals("C", playlist.next().title());
        assertEquals("A", playlist.next().title());
    }

    @Test
    void aPlayedTrackResetsTheFailures() {
        playlist.setTracks(tracks("A", "B"));
        playlist.select(track("A"));
        for (int i = 0; i < 5; i++) {
            assertEquals("B", playlist.next().title());
            assertEquals("A", playlist.nextAfterFailure().title());
        }
    }
}
