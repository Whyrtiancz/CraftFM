package fr.gueffier.craftfm.source.radio;

import fr.gueffier.craftfm.CraftFM;
import fr.gueffier.craftfm.audio.AudioSourceType;
import fr.gueffier.craftfm.audio.TrackInfo;
import fr.gueffier.craftfm.audio.TrackLoop;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Loads radio stations from the bundled resource file and from a user-editable
 * file in .minecraft/craftfm/radio_stations.json.
 */
@OnlyIn(Dist.CLIENT)
public class RadioStationRegistry {

    private static RadioStationRegistry INSTANCE;

    private static final String BUNDLED_RESOURCE = "/data/craftfm/radio/default_stations.json";
    private static final String USER_FILE = "craftfm/radio_stations.json";

    private final CopyOnWriteArrayList<RadioStation> stations = new CopyOnWriteArrayList<>();

    /** Order in which stations are tried when one is off air. */
    private final TrackLoop loop = new TrackLoop();

    private RadioStationRegistry() {}

    public static RadioStationRegistry getInstance() {
        if (INSTANCE == null) INSTANCE = new RadioStationRegistry();
        return INSTANCE;
    }

    public void load() {
        List<RadioStation> all = new ArrayList<>();
        all.addAll(loadBundled());
        all.addAll(loadUserFile());
        stations.clear();
        stations.addAll(all);
        updateLoop();
        CraftFM.LOGGER.info("[CraftFM] Loaded {} radio stations", stations.size());
    }

    private List<RadioStation> loadBundled() {
        try (InputStream is = RadioStationRegistry.class.getResourceAsStream(BUNDLED_RESOURCE)) {
            if (is == null) return List.of();
            String json = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            return parseStations(json);
        } catch (IOException e) {
            CraftFM.LOGGER.error("[CraftFM] Failed to load bundled radio stations", e);
            return List.of();
        }
    }

    private List<RadioStation> loadUserFile() {
        Path userPath = Minecraft.getInstance().gameDirectory.toPath().resolve(USER_FILE);
        if (!Files.exists(userPath)) return List.of();
        try {
            String json = Files.readString(userPath, StandardCharsets.UTF_8);
            return parseStations(json);
        } catch (IOException e) {
            CraftFM.LOGGER.error("[CraftFM] Failed to load user radio stations", e);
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

    /** Save a new station to the user file. */
    public void addStation(RadioStation station) {
        stations.add(station);
        updateLoop();
        saveUserFile();
    }

    private void saveUserFile() {
        Path userPath = Minecraft.getInstance().gameDirectory.toPath().resolve(USER_FILE);
        try {
            Files.createDirectories(userPath.getParent());
            StringBuilder sb = new StringBuilder("[\n");
            List<RadioStation> userStations = stations.subList(loadBundled().size(), stations.size());
            for (int i = 0; i < userStations.size(); i++) {
                RadioStation s = userStations.get(i);
                sb.append("  {")
                  .append("\"name\":\"").append(escape(s.name())).append("\",")
                  .append("\"streamUrl\":\"").append(escape(s.streamUrl())).append("\",")
                  .append("\"genre\":\"").append(escape(s.genre())).append("\",")
                  .append("\"iconUrl\":\"").append(escape(s.iconUrl())).append("\"")
                  .append("}");
                if (i < userStations.size() - 1) sb.append(",");
                sb.append("\n");
            }
            sb.append("]");
            Files.writeString(userPath, sb.toString(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            CraftFM.LOGGER.error("[CraftFM] Failed to save user radio stations", e);
        }
    }

    /** Minimal JSON array parser for the station format. */
    private static List<RadioStation> parseStations(String json) {
        List<RadioStation> result = new ArrayList<>();
        int i = 0;
        while ((i = json.indexOf('{', i)) >= 0) {
            int end = json.indexOf('}', i);
            if (end < 0) break;
            String obj = json.substring(i, end + 1);
            String name = extractField(obj, "name");
            String url = extractField(obj, "streamUrl");
            String genre = extractField(obj, "genre");
            String icon = extractField(obj, "iconUrl");
            if (!url.isBlank()) {
                result.add(new RadioStation(name, url, genre, icon));
            }
            i = end + 1;
        }
        return result;
    }

    private static String extractField(String json, String key) {
        Matcher m = Pattern.compile("\"" + key + "\"\\s*:\\s*\"([^\"]*)\"").matcher(json);
        return m.find() ? m.group(1) : "";
    }

    private static String escape(String s) {
        return s == null ? "" : s.replace("\\", "\\\\").replace("\"", "\\\"");
    }

    public List<RadioStation> getStations() { return List.copyOf(stations); }

    public List<RadioStation> getByGenre(String genre) {
        return stations.stream().filter(s -> s.genre().equalsIgnoreCase(genre)).toList();
    }
}
