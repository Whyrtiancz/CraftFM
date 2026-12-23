package fr.gueffier.craftfm.source.radio;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import fr.gueffier.craftfm.CraftFM;
import fr.gueffier.craftfm.audio.AudioSourceType;
import fr.gueffier.craftfm.audio.TrackInfo;
import fr.gueffier.craftfm.audio.TrackLoop;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import javax.annotation.Nullable;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Loads radio stations from the bundled resource file and from a user-editable
 * file in .minecraft/craftfm/radio_stations.json.
 */
@OnlyIn(Dist.CLIENT)
public class RadioStationRegistry {

    private static RadioStationRegistry INSTANCE;

    private static final String BUNDLED_RESOURCE = "/data/craftfm/radio/default_stations.json";
    private static final String USER_FILE = "craftfm/radio_stations.json";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private final CopyOnWriteArrayList<RadioStation> stations = new CopyOnWriteArrayList<>();
    /** The stations added by the user, which come after the bundled ones. */
    private final CopyOnWriteArrayList<RadioStation> userStations = new CopyOnWriteArrayList<>();

    /** Order in which stations are tried when one is off air. */
    private final TrackLoop loop = new TrackLoop();

    private final Path userFile;
    /** The user file exists but could not be read: a copy is kept before writing a new one. */
    private boolean userFileUnreadable = false;

    /** What prevents a station from being added. */
    public enum Problem {
        MISSING_NAME("craftfm.radio.missing_name"),
        INVALID_URL("craftfm.radio.invalid_url"),
        DUPLICATE("craftfm.radio.duplicate");

        private final String translationKey;

        Problem(String translationKey) {
            this.translationKey = translationKey;
        }

        public String translationKey() {
            return translationKey;
        }
    }

    RadioStationRegistry(Path userFile) {
        this.userFile = userFile;
    }

    public static RadioStationRegistry getInstance() {
        if (INSTANCE == null) {
            INSTANCE = new RadioStationRegistry(Minecraft.getInstance().gameDirectory.toPath().resolve(USER_FILE));
        }
        return INSTANCE;
    }

    public void load() {
        List<RadioStation> user = loadUserFile();
        List<RadioStation> all = new ArrayList<>(loadBundled());
        all.addAll(user);
        userStations.clear();
        userStations.addAll(user);
        stations.clear();
        stations.addAll(all);
        updateLoop();
        CraftFM.LOGGER.info("[CraftFM] Loaded {} radio stations", stations.size());
    }

    private List<RadioStation> loadBundled() {
        try (InputStream is = RadioStationRegistry.class.getResourceAsStream(BUNDLED_RESOURCE)) {
            if (is == null) return List.of();
            return parseStations(new String(is.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException | JsonParseException e) {
            CraftFM.LOGGER.error("[CraftFM] Failed to load bundled radio stations", e);
            return List.of();
        }
    }

    private List<RadioStation> loadUserFile() {
        userFileUnreadable = false;
        if (!Files.exists(userFile)) return List.of();
        try {
            return parseStations(Files.readString(userFile, StandardCharsets.UTF_8));
        } catch (IOException | JsonParseException e) {
            CraftFM.LOGGER.error("[CraftFM] Failed to load user radio stations", e);
            userFileUnreadable = true;
            return List.of();
        }
    }

    private void updateLoop() {
        loop.setTracks(stations.stream().map(RadioStationRegistry::toTrack).toList());
    }

    public static TrackInfo toTrack(RadioStation station) {
        return new TrackInfo(station.name(), "Radio", "", -1L, AudioSourceType.RADIO_STREAM, station.streamUrl());
    }

    public TrackLoop getLoop() {
        return loop;
    }

    /** Null when the station can be added. */
    @Nullable
    public Problem check(RadioStation station) {
        if (station.name().isBlank()) return Problem.MISSING_NAME;
        URI uri = parseUrl(station.streamUrl());
        if (uri == null) return Problem.INVALID_URL;
        // URI ignores the case of the scheme and host, but not that of the path
        boolean known = stations.stream().anyMatch(s -> uri.equals(parseUrl(s.streamUrl())));
        return known ? Problem.DUPLICATE : null;
    }

    /** Null unless it is a complete http(s) address. */
    @Nullable
    private static URI parseUrl(String url) {
        try {
            URI uri = new URI(url);
            boolean http = "http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme());
            return http && uri.getHost() != null ? uri : null;
        } catch (URISyntaxException e) {
            return null;
        }
    }

    /** Adds a station to the user file. Returns false, without adding it, if it could not be saved. */
    public boolean addStation(RadioStation station) {
        List<RadioStation> updated = new ArrayList<>(userStations);
        updated.add(station);
        if (!saveUserFile(updated)) return false;
        userStations.add(station);
        stations.add(station);
        updateLoop();
        return true;
    }

    /** Removes a station added by the user. Returns false if it is a bundled one, or on failure. */
    public boolean removeStation(RadioStation station) {
        List<RadioStation> updated = new ArrayList<>(userStations);
        if (!updated.remove(station) || !saveUserFile(updated)) return false;
        userStations.remove(station);
        stations.remove(stations.lastIndexOf(station));
        updateLoop();
        return true;
    }

    public boolean isUserStation(RadioStation station) {
        return userStations.contains(station);
    }

    private boolean saveUserFile(List<RadioStation> toSave) {
        try {
            Files.createDirectories(userFile.getParent());
            if (userFileUnreadable) {
                Files.move(userFile, userFile.resolveSibling(userFile.getFileName() + ".bak"),
                        StandardCopyOption.REPLACE_EXISTING);
                userFileUnreadable = false;
            }
            // Written aside first, so that a crash cannot leave a truncated file
            Path temp = userFile.resolveSibling(userFile.getFileName() + ".tmp");
            Files.writeString(temp, GSON.toJson(toSave), StandardCharsets.UTF_8);
            Files.move(temp, userFile, StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException e) {
            CraftFM.LOGGER.error("[CraftFM] Failed to save user radio stations", e);
            return false;
        }
    }

    private static List<RadioStation> parseStations(String json) {
        RadioStation[] parsed = GSON.fromJson(json, RadioStation[].class);
        if (parsed == null) return List.of();
        return Arrays.stream(parsed)
                .filter(s -> s != null && s.streamUrl() != null && !s.streamUrl().isBlank())
                .map(s -> new RadioStation(orEmpty(s.name()), s.streamUrl(), orEmpty(s.genre()), orEmpty(s.iconUrl())))
                .toList();
    }

    private static String orEmpty(@Nullable String s) {
        return s == null ? "" : s;
    }

    public List<RadioStation> getStations() { return List.copyOf(stations); }

    public List<RadioStation> getByGenre(String genre) {
        return stations.stream().filter(s -> s.genre().equalsIgnoreCase(genre)).toList();
    }
}
