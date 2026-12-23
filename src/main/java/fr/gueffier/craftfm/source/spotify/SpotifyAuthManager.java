package fr.gueffier.craftfm.source.spotify;

import com.sun.net.httpserver.HttpServer;
import fr.gueffier.craftfm.CraftFM;
import fr.gueffier.craftfm.CraftFMConfig;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.minecraft.Util;
import okhttp3.*;

import java.io.IOException;
import java.io.OutputStream;
import java.net.BindException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.Locale;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * OAuth 2.0 PKCE flow for Spotify.
 * Opens the system browser, spins up a local HTTP server on the redirect port,
 * exchanges the auth code for tokens and stores them in memory.
 */
@OnlyIn(Dist.CLIENT)
public class SpotifyAuthManager {

    private static final String SPOTIFY_AUTH_URL = "https://accounts.spotify.com/authorize";
    private static final String SPOTIFY_TOKEN_URL = "https://accounts.spotify.com/api/token";
    private static final String SCOPE = "user-read-playback-state user-modify-playback-state user-library-read playlist-read-private streaming";

    /** Outcome of a login attempt. */
    public enum AuthResult {
        SUCCESS, CANCELLED, MISSING_CLIENT_ID, PORT_IN_USE, TIMEOUT, DENIED, FAILED;

        public String translationKey() {
            return "craftfm.spotify.error." + name().toLowerCase(Locale.ROOT);
        }
    }

    private static SpotifyAuthManager INSTANCE;

    private final OkHttpClient http;
    private String accessToken;
    private String refreshToken;
    private long tokenExpiresAt;

    // Login attempt in progress, guarded by this
    private HttpServer callbackServer;
    private CompletableFuture<String> pendingCode;

    private SpotifyAuthManager() {
        this.http = new OkHttpClient();
    }

    public static SpotifyAuthManager getInstance() {
        if (INSTANCE == null) INSTANCE = new SpotifyAuthManager();
        return INSTANCE;
    }

    public boolean isAuthenticated() {
        return accessToken != null;
    }

    public String getAccessToken() {
        if (System.currentTimeMillis() > tokenExpiresAt - 60_000L) {
            refreshAccessToken();
        }
        return accessToken;
    }

    /** Begin PKCE flow. Opens browser and waits for redirect callback. A new attempt replaces a pending one. */
    public CompletableFuture<AuthResult> startAuthFlow() {
        String clientId = CraftFMConfig.SPOTIFY_CLIENT_ID.get().trim();
        if (clientId.isEmpty()) {
            return CompletableFuture.completedFuture(AuthResult.MISSING_CLIENT_ID);
        }
        return CompletableFuture.supplyAsync(() -> {
            CompletableFuture<String> codeFuture = new CompletableFuture<>();
            try {
                int port = CraftFMConfig.SPOTIFY_REDIRECT_PORT.get();
                // Spotify rejects "localhost": the loopback IP has to be explicit.
                String redirectUri = "http://127.0.0.1:" + port + "/callback";

                // Generate PKCE pair
                byte[] verifierBytes = new byte[32];
                new SecureRandom().nextBytes(verifierBytes);
                String codeVerifier = Base64.getUrlEncoder().withoutPadding()
                        .encodeToString(verifierBytes);

                byte[] challengeBytes = MessageDigest.getInstance("SHA-256")
                        .digest(codeVerifier.getBytes(StandardCharsets.US_ASCII));
                String codeChallenge = Base64.getUrlEncoder().withoutPadding()
                        .encodeToString(challengeBytes);

                openCallbackServer(port, codeFuture);

                // Build auth URL and open browser
                String authUrl = SPOTIFY_AUTH_URL
                        + "?client_id=" + URLEncoder.encode(clientId, StandardCharsets.UTF_8)
                        + "&response_type=code"
                        + "&redirect_uri=" + URLEncoder.encode(redirectUri, StandardCharsets.UTF_8)
                        + "&scope=" + SCOPE.replace(" ", "%20")
                        + "&code_challenge_method=S256"
                        + "&code_challenge=" + codeChallenge;

                // Not java.awt.Desktop: Minecraft runs AWT headless, where Desktop is unsupported.
                Util.getPlatform().openUri(URI.create(authUrl));

                // Wait for code (90s timeout)
                String code = codeFuture.get(90, TimeUnit.SECONDS);
                if (code.isEmpty()) return AuthResult.DENIED;

                // Exchange code for tokens
                return exchangeCode(code, codeVerifier, redirectUri, clientId)
                        ? AuthResult.SUCCESS : AuthResult.FAILED;

            } catch (CancellationException e) {
                return AuthResult.CANCELLED;
            } catch (TimeoutException e) {
                CraftFM.LOGGER.warn("[CraftFM] Spotify login timed out");
                return AuthResult.TIMEOUT;
            } catch (BindException e) {
                CraftFM.LOGGER.error("[CraftFM] Spotify redirect port is already in use", e);
                return AuthResult.PORT_IN_USE;
            } catch (Exception e) {
                CraftFM.LOGGER.error("[CraftFM] Spotify auth error", e);
                return AuthResult.FAILED;
            } finally {
                closeCallbackServer(codeFuture);
            }
        });
    }

    /** Starts the redirect server; completes the future with the code, or "" if the user refused. */
    private synchronized void openCallbackServer(int port, CompletableFuture<String> codeFuture) throws IOException {
        closeCallbackServer(pendingCode);

        HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), port), 0);
        server.createContext("/callback", exchange -> {
            String code = parseQueryParam(exchange.getRequestURI().getQuery(), "code");
            String message = code != null
                    ? "CraftFM: authorized! You can close this tab and go back to the game."
                    : "CraftFM: Spotify login was refused.";
            byte[] response = ("<html><body><h2>" + message + "</h2></body></html>").getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, response.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(response);
            }
            codeFuture.complete(code != null ? code : "");
        });
        server.start();
        callbackServer = server;
        pendingCode = codeFuture;
    }

    /** Frees the redirect port, unless a newer attempt already took it over. */
    private synchronized void closeCallbackServer(CompletableFuture<String> owner) {
        if (owner == null || owner != pendingCode) return;
        callbackServer.stop(0);
        callbackServer = null;
        pendingCode = null;
        owner.cancel(false); // no-op when the code was already received
    }

    private boolean exchangeCode(String code, String verifier, String redirectUri, String clientId) {
        RequestBody body = new FormBody.Builder()
                .add("grant_type", "authorization_code")
                .add("code", code)
                .add("redirect_uri", redirectUri)
                .add("client_id", clientId)
                .add("code_verifier", verifier)
                .build();

        Request req = new Request.Builder().url(SPOTIFY_TOKEN_URL).post(body).build();
        try (Response resp = http.newCall(req).execute()) {
            if (!resp.isSuccessful() || resp.body() == null) return false;
            parseTokenResponse(resp.body().string());
            return true;
        } catch (IOException e) {
            CraftFM.LOGGER.error("[CraftFM] Token exchange failed", e);
            return false;
        }
    }

    private void refreshAccessToken() {
        if (refreshToken == null) return;
        RequestBody body = new FormBody.Builder()
                .add("grant_type", "refresh_token")
                .add("refresh_token", refreshToken)
                .add("client_id", CraftFMConfig.SPOTIFY_CLIENT_ID.get())
                .build();

        Request req = new Request.Builder().url(SPOTIFY_TOKEN_URL).post(body).build();
        try (Response resp = http.newCall(req).execute()) {
            if (resp.isSuccessful() && resp.body() != null) {
                parseTokenResponse(resp.body().string());
            }
        } catch (IOException e) {
            CraftFM.LOGGER.error("[CraftFM] Token refresh failed", e);
        }
    }

    private void parseTokenResponse(String json) {
        // Simple JSON field extraction without external parser
        accessToken = extractJsonString(json, "access_token");
        String rt = extractJsonString(json, "refresh_token");
        if (rt != null) refreshToken = rt;
        int expiresIn = extractJsonInt(json, "expires_in", 3600);
        tokenExpiresAt = System.currentTimeMillis() + expiresIn * 1000L;
    }

    private static String parseQueryParam(String query, String key) {
        if (query == null) return null;
        for (String part : query.split("&")) {
            String[] kv = part.split("=", 2);
            if (kv.length == 2 && kv[0].equals(key)) return kv[1];
        }
        return null;
    }

    private static String extractJsonString(String json, String key) {
        String search = "\"" + key + "\":\"";
        int start = json.indexOf(search);
        if (start < 0) return null;
        start += search.length();
        int end = json.indexOf("\"", start);
        return end > start ? json.substring(start, end) : null;
    }

    private static int extractJsonInt(String json, String key, int def) {
        String search = "\"" + key + "\":";
        int start = json.indexOf(search);
        if (start < 0) return def;
        start += search.length();
        int end = start;
        while (end < json.length() && Character.isDigit(json.charAt(end))) end++;
        try { return Integer.parseInt(json.substring(start, end)); } catch (NumberFormatException e) { return def; }
    }

    public void logout() {
        accessToken = null;
        refreshToken = null;
        tokenExpiresAt = 0;
    }
}
