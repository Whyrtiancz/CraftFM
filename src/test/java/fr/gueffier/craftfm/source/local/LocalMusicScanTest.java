package fr.gueffier.craftfm.source.local;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LocalMusicScanTest {

    @TempDir
    Path folder;

    private List<String> scan(String... files) throws IOException {
        for (String file : files) {
            Path path = folder.resolve(file);
            Files.createDirectories(path.getParent());
            Files.createFile(path);
        }
        return LocalMusicLibrary.scan(folder).stream().map(t -> t.title()).toList();
    }

    @Test
    void ordersNumbersByValue() throws IOException {
        assertEquals(List.of("1 - A", "2 - B", "10 - C"), scan("10 - C.mp3", "2 - B.mp3", "1 - A.mp3"));
    }

    @Test
    void ignoresCase() throws IOException {
        assertEquals(List.of("a", "B", "c"), scan("c.mp3", "B.wav", "a.ogg"));
    }

    @Test
    void keepsOnlyAudioFiles() throws IOException {
        assertEquals(List.of("clip", "song"), scan("song.MP3", "clip.mp4", "cover.png", "notes.txt"));
    }

    @Test
    void listsSubfoldersAfterFiles() throws IOException {
        assertEquals(List.of("z", "1", "2"), scan("album/2.mp3", "z.mp3", "album/1.mp3"));
    }

    @Test
    void missingFolderIsEmpty() throws IOException {
        assertEquals(List.of(), LocalMusicLibrary.scan(folder.resolve("missing")));
    }
}
