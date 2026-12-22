package fr.gueffier.craftfm.source.local;

import fr.gueffier.craftfm.CraftFM;
import fr.gueffier.craftfm.CraftFMConfig;
import fr.gueffier.craftfm.audio.AudioSourceType;
import fr.gueffier.craftfm.audio.TrackInfo;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.io.IOException;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Scans a local folder for audio files and maintains a live track list.
 * Watching for filesystem changes happens in a background daemon thread.
 */
@OnlyIn(Dist.CLIENT)
public class LocalMusicLibrary {

    private static LocalMusicLibrary INSTANCE;

    private static final List<String> SUPPORTED_EXTENSIONS = List.of(
            ".mp3", ".wav", ".ogg", ".flac", ".m4a", ".aac"
    );

    private final CopyOnWriteArrayList<TrackInfo> tracks = new CopyOnWriteArrayList<>();
    private Thread watchThread;
    private WatchService watchService;

    private LocalMusicLibrary() {}

    public static LocalMusicLibrary getInstance() {
        if (INSTANCE == null) INSTANCE = new LocalMusicLibrary();
        return INSTANCE;
    }

    public void initialise() {
        String folder = CraftFMConfig.LOCAL_MUSIC_FOLDER.get();
        if (folder == null || folder.isBlank()) return;

        Path root = Path.of(folder);
        if (!Files.isDirectory(root)) {
            CraftFM.LOGGER.warn("[CraftFM] Music folder not found: {}", folder);
            return;
        }

        scan(root);
        startWatching(root);
    }

    private void scan(Path root) {
        List<TrackInfo> found = new ArrayList<>();
        try (var stream = Files.walk(root)) {
            stream.filter(Files::isRegularFile)
                    .filter(p -> isSupportedAudio(p.getFileName().toString()))
                    .forEach(p -> found.add(buildTrackInfo(p)));
        } catch (IOException e) {
            CraftFM.LOGGER.error("[CraftFM] Error scanning music folder", e);
        }
        tracks.clear();
        tracks.addAll(found);
        CraftFM.LOGGER.info("[CraftFM] Found {} tracks in {}", found.size(), root);
    }

    private TrackInfo buildTrackInfo(Path path) {
        String fileName = path.getFileName().toString();
        // Strip extension for display title
        int dot = fileName.lastIndexOf('.');
        String title = dot > 0 ? fileName.substring(0, dot) : fileName;
        return new TrackInfo(title, "", "", -1L, AudioSourceType.LOCAL_FILE, path.toAbsolutePath().toString());
    }

    private void startWatching(Path root) {
        try {
            watchService = FileSystems.getDefault().newWatchService();
            root.register(watchService, StandardWatchEventKinds.ENTRY_CREATE,
                    StandardWatchEventKinds.ENTRY_DELETE, StandardWatchEventKinds.ENTRY_MODIFY);

            watchThread = new Thread(() -> {
                while (!Thread.currentThread().isInterrupted()) {
                    try {
                        WatchKey key = watchService.take();
                        boolean changed = key.pollEvents().stream()
                                .anyMatch(e -> {
                                    Object ctx = e.context();
                                    return ctx instanceof Path p && isSupportedAudio(p.toString());
                                });
                        if (changed) scan(root);
                        key.reset();
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }
            }, "craftfm-library-watcher");
            watchThread.setDaemon(true);
            watchThread.start();
        } catch (IOException e) {
            CraftFM.LOGGER.error("[CraftFM] Could not start folder watcher", e);
        }
    }

    private static boolean isSupportedAudio(String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        return SUPPORTED_EXTENSIONS.stream().anyMatch(lower::endsWith);
    }

    public List<TrackInfo> getTracks() {
        return List.copyOf(tracks);
    }

    public List<TrackInfo> search(String query) {
        String q = query.toLowerCase(Locale.ROOT);
        return tracks.stream()
                .filter(t -> t.title().toLowerCase(Locale.ROOT).contains(q)
                        || t.artist().toLowerCase(Locale.ROOT).contains(q))
                .toList();
    }

    public void shutdown() {
        if (watchThread != null) watchThread.interrupt();
        if (watchService != null) {
            try { watchService.close(); } catch (IOException ignored) {}
        }
        INSTANCE = null;
    }
}
