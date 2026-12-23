package fr.gueffier.craftfm.source.local;

import fr.gueffier.craftfm.CraftFM;
import fr.gueffier.craftfm.CraftFMConfig;
import fr.gueffier.craftfm.audio.AudioSourceType;
import fr.gueffier.craftfm.audio.TrackInfo;
import fr.gueffier.craftfm.audio.TrackLoop;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.fml.loading.FMLPaths;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

/**
 * Keeps the list of audio files of the music folder: .CraftFM in the game directory, unless
 * another folder is set in the config. Subfolders are included.
 */
@OnlyIn(Dist.CLIENT)
public class LocalMusicLibrary {

    public static final String DEFAULT_FOLDER = ".CraftFM";

    private static final LocalMusicLibrary INSTANCE = new LocalMusicLibrary();

    private static final List<String> SUPPORTED_EXTENSIONS = List.of(
            ".mp3", ".mp4", ".wav", ".ogg", ".flac", ".m4a", ".aac"
    );

    /**
     * The folder is re-read periodically rather than watched: a WatchService does not cover
     * subfolders, and on Windows watching them prevents the player from renaming or deleting them.
     */
    private static final long REFRESH_INTERVAL_MS = 3000;

    private final TrackLoop playlist = new TrackLoop();
    private volatile Path root;
    private Thread refreshThread;

    private LocalMusicLibrary() {}

    public static LocalMusicLibrary getInstance() {
        return INSTANCE;
    }

    /** Finds (and creates if needed) the music folder and lists its tracks. Call again after a config change. */
    public synchronized void initialise() {
        root = resolveFolder();
        refresh();
        if (refreshThread == null) {
            refreshThread = new Thread(this::refreshLoop, "craftfm-library-refresh");
            refreshThread.setDaemon(true);
            refreshThread.start();
        }
    }

    private static Path resolveFolder() {
        String configured = CraftFMConfig.LOCAL_MUSIC_FOLDER.get().trim();
        if (!configured.isEmpty()) {
            try {
                Path folder = Path.of(configured);
                if (Files.isDirectory(folder)) return folder.toAbsolutePath();
            } catch (InvalidPathException ignored) {
                // Reported below, like a missing folder
            }
            CraftFM.LOGGER.warn("[CraftFM] Music folder not found: {}, using {} instead", configured, DEFAULT_FOLDER);
        }

        Path folder = FMLPaths.GAMEDIR.get().resolve(DEFAULT_FOLDER).toAbsolutePath();
        try {
            Files.createDirectories(folder);
        } catch (IOException e) {
            CraftFM.LOGGER.error("[CraftFM] Could not create {}", folder, e);
        }
        return folder;
    }

    private void refreshLoop() {
        while (true) {
            try {
                Thread.sleep(REFRESH_INTERVAL_MS);
            } catch (InterruptedException e) {
                return;
            }
            refresh();
        }
    }

    private synchronized void refresh() {
        List<TrackInfo> found;
        try {
            found = scan(root);
        } catch (IOException | UncheckedIOException e) {
            // Typically a file removed during the scan: keep the current list until the next one
            CraftFM.LOGGER.debug("[CraftFM] Could not read {}", root, e);
            return;
        }
        if (found.equals(playlist.getTracks())) return;
        playlist.setTracks(found);
        CraftFM.LOGGER.info("[CraftFM] Found {} tracks in {}", found.size(), root);
    }

    /** Lists the audio files of a folder in playback order. */
    static List<TrackInfo> scan(Path root) throws IOException {
        if (!Files.isDirectory(root)) return List.of();
        try (var stream = Files.walk(root)) {
            return stream.filter(p -> isSupportedAudio(p.getFileName().toString()))
                    .filter(Files::isRegularFile)
                    .map(root::relativize)
                    .sorted(TrackOrder.BY_NAME)
                    .map(p -> buildTrackInfo(root.resolve(p)))
                    .toList();
        }
    }

    private static TrackInfo buildTrackInfo(Path path) {
        String fileName = path.getFileName().toString();
        // Strip extension for display title
        int dot = fileName.lastIndexOf('.');
        String title = dot > 0 ? fileName.substring(0, dot) : fileName;
        return new TrackInfo(title, "", "", -1L, AudioSourceType.LOCAL_FILE, path.toAbsolutePath().toString());
    }

    private static boolean isSupportedAudio(String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        return SUPPORTED_EXTENSIONS.stream().anyMatch(lower::endsWith);
    }

    public Path getFolder() {
        return root;
    }

    public TrackLoop getPlaylist() {
        return playlist;
    }

    /** The tracks in playback order. The same list instance is returned until the folder changes. */
    public List<TrackInfo> getTracks() {
        return playlist.getTracks();
    }

    public List<TrackInfo> search(String query) {
        String q = query.toLowerCase(Locale.ROOT);
        return getTracks().stream()
                .filter(t -> t.title().toLowerCase(Locale.ROOT).contains(q)
                        || t.artist().toLowerCase(Locale.ROOT).contains(q))
                .toList();
    }
}
