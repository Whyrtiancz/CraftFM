package fr.gueffier.craftfm.source.spotify;

import fr.gueffier.craftfm.CraftFM;
import fr.gueffier.craftfm.audio.AudioSourceType;
import fr.gueffier.craftfm.audio.TrackInfo;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Fetches library data from the Spotify Web API (playlists, tracks, search).
 */
@OnlyIn(Dist.CLIENT)
public class SpotifyLibrary {

    private static final String API_BASE = "https://api.spotify.com/v1";

    private static SpotifyLibrary INSTANCE;
    private final OkHttpClient http = new OkHttpClient();

    private SpotifyLibrary() {}

    public static SpotifyLibrary getInstance() {
        if (INSTANCE == null) INSTANCE = new SpotifyLibrary();
        return INSTANCE;
    }

    public List<TrackInfo> getUserPlaylists() {
        String json = get("/me/playlists?limit=50");
        if (json == null) return List.of();
        return parsePlaylistItems(json);
    }

    public List<TrackInfo> getPlaylistTracks(String playlistId) {
        String json = get("/playlists/" + playlistId + "/tracks?limit=50");
        if (json == null) return List.of();
        return parseTrackItems(json);
    }

    public List<TrackInfo> search(String query) {
        String encoded = query.replace(" ", "%20");
        String json = get("/search?q=" + encoded + "&type=track&limit=20");
        if (json == null) return List.of();
        return parseTrackItems(json);
    }

    private String get(String path) {
        String token = SpotifyAuthManager.getInstance().getAccessToken();
        if (token == null) return null;
        Request req = new Request.Builder()
                .url(API_BASE + path)
                .addHeader("Authorization", "Bearer " + token)
                .build();
        try (Response resp = http.newCall(req).execute()) {
            if (!resp.isSuccessful() || resp.body() == null) return null;
            return resp.body().string();
        } catch (IOException e) {
            CraftFM.LOGGER.error("[CraftFM] Spotify API error: {}", e.getMessage());
            return null;
        }
    }

    // Minimal JSON parsing for track items (avoids pulling in a JSON library)
    private List<TrackInfo> parseTrackItems(String json) {
        List<TrackInfo> result = new ArrayList<>();
        int idx = 0;
        while ((idx = json.indexOf("\"uri\":\"spotify:track:", idx)) >= 0) {
            int uriStart = idx + 7;
            int uriEnd = json.indexOf("\"", uriStart);
            String uri = json.substring(uriStart, uriEnd);

            String name = extractField(json, "name", idx - 200 < 0 ? 0 : idx - 200);
            String artist = extractField(json, "name", uriEnd); // first artist name after uri

            long durationMs = extractLong(json, "duration_ms", idx);

            result.add(new TrackInfo(name, artist, "", durationMs, AudioSourceType.SPOTIFY, uri));
            idx = uriEnd + 1;
        }
        return result;
    }

    private List<TrackInfo> parsePlaylistItems(String json) {
        List<TrackInfo> result = new ArrayList<>();
        int idx = 0;
        while ((idx = json.indexOf("\"uri\":\"spotify:playlist:", idx)) >= 0) {
            int uriStart = idx + 7;
            int uriEnd = json.indexOf("\"", uriStart);
            String uri = json.substring(uriStart, uriEnd);
            String name = extractField(json, "name", idx - 300 < 0 ? 0 : idx - 300);
            result.add(new TrackInfo(name, "", "", -1L, AudioSourceType.SPOTIFY, uri));
            idx = uriEnd + 1;
        }
        return result;
    }

    private static String extractField(String json, String key, int fromIndex) {
        String search = "\"" + key + "\":\"";
        int start = json.indexOf(search, fromIndex);
        if (start < 0) return "";
        start += search.length();
        int end = json.indexOf("\"", start);
        return end > start ? json.substring(start, end) : "";
    }

    private static long extractLong(String json, String key, int fromIndex) {
        String search = "\"" + key + "\":";
        int start = json.indexOf(search, fromIndex);
        if (start < 0) return -1L;
        start += search.length();
        int end = start;
        while (end < json.length() && Character.isDigit(json.charAt(end))) end++;
        try { return Long.parseLong(json.substring(start, end)); } catch (NumberFormatException e) { return -1L; }
    }
}
