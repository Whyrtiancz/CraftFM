package fr.gueffier.craftfm.source.radio;

import fr.gueffier.craftfm.source.radio.RadioStationRegistry.Problem;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RadioStationRegistryTest {

    @TempDir
    Path dir;
    private Path file;
    private RadioStationRegistry registry;
    private int bundled;

    @BeforeEach
    void setUp() {
        file = dir.resolve("craftfm/radio_stations.json");
        registry = reload();
        bundled = registry.getStations().size();
    }

    private RadioStationRegistry reload() {
        RadioStationRegistry loaded = new RadioStationRegistry(file);
        loaded.load();
        return loaded;
    }

    private static RadioStation station(String name, String url) {
        return new RadioStation(name, url, "", "");
    }

    private List<RadioStation> userStations(RadioStationRegistry from) {
        return from.getStations().stream().filter(from::isUserStation).toList();
    }

    @Test
    void keepsAddedStationsAfterARestart() {
        assertTrue(registry.addStation(station("A", "http://a.fr/live.mp3")));
        assertTrue(registry.addStation(station("B", "https://b.fr/live.aac?x=1&y=2")));
        RadioStationRegistry restarted = reload();
        assertEquals(registry.getStations(), restarted.getStations());
        assertEquals(bundled + 2, restarted.getStations().size());
        assertEquals(2, userStations(restarted).size());
    }

    @Test
    void keepsSpecialCharacters() {
        RadioStation odd = station("L'\"été\" {80's} \\ [♪], <b>", "http://a.fr/x");
        registry.addStation(odd);
        registry.addStation(station("B", "http://b.fr/x"));
        assertEquals(odd, userStations(reload()).get(0));
        assertEquals(2, userStations(reload()).size());
    }

    @Test
    void addedStationsAreInTheLoop() {
        registry.addStation(station("A", "http://a.fr/x"));
        registry.getLoop().select(RadioStationRegistry.toTrack(registry.getStations().get(bundled - 1)));
        assertEquals("A", registry.getLoop().next().title());
        assertEquals(registry.getStations().get(0).name(), registry.getLoop().next().title());
    }

    @Test
    void removesOnlyUserStations() {
        RadioStation a = station("A", "http://a.fr/x");
        registry.addStation(a);
        registry.addStation(station("B", "http://b.fr/x"));
        assertTrue(registry.removeStation(a));
        assertFalse(registry.removeStation(registry.getStations().get(0)));
        assertEquals(bundled + 1, registry.getStations().size());
        assertEquals("B", userStations(reload()).get(0).name());
    }

    @Test
    void reportsWhatIsWrong() {
        assertEquals(Problem.MISSING_NAME, registry.check(station(" ", "http://a.fr/x")));
        for (String url : List.of("", "nrj", "www.nrj.fr/live.mp3", "ftp://a.fr/x", "http://", "http://a.fr/a b", "C:\\music\\a.mp3")) {
            assertEquals(Problem.INVALID_URL, registry.check(station("A", url)), url);
        }
        assertNull(registry.check(station("A", "https://a.fr:8000/live.mp3?id=1")));
    }

    @Test
    void reportsDuplicates() {
        registry.addStation(station("A", "http://a.fr/x"));
        assertEquals(Problem.DUPLICATE, registry.check(station("Other", "HTTP://A.fr/x")));
        assertEquals(Problem.DUPLICATE, registry.check(station("Other", registry.getStations().get(0).streamUrl())));
        assertNull(registry.check(station("A", "http://a.fr/y")));
    }

    @Test
    void keepsACopyOfAnUnreadableFile() throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, "[{\"name\": oops");
        registry = reload();
        assertEquals(bundled, registry.getStations().size());
        assertTrue(registry.addStation(station("A", "http://a.fr/x")));
        assertEquals("[{\"name\": oops", Files.readString(dir.resolve("craftfm/radio_stations.json.bak")));
        assertEquals(1, userStations(reload()).size());
    }

    @Test
    void ignoresIncompleteEntries() throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, "[{\"name\":\"no url\"}, null, {\"streamUrl\":\"http://a.fr/x\"}]");
        assertEquals(List.of(station("", "http://a.fr/x")), userStations(reload()));
    }

    @Test
    void doesNotKeepAStationThatCouldNotBeSaved() throws IOException {
        // A file where the folder should be
        Files.writeString(dir.resolve("craftfm"), "");
        assertFalse(registry.addStation(station("A", "http://a.fr/x")));
        assertEquals(bundled, registry.getStations().size());
    }
}
