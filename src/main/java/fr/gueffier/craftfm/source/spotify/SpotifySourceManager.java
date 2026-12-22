package fr.gueffier.craftfm.source.spotify;

import com.sedmelluq.discord.lavaplayer.player.AudioPlayerManager;
import com.sedmelluq.discord.lavaplayer.source.AudioSourceManager;
import com.sedmelluq.discord.lavaplayer.track.*;
import fr.gueffier.craftfm.CraftFM;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import java.io.DataInput;
import java.io.DataOutput;
import java.io.IOException;

/**
 * LavaPlayer source manager stub for Spotify URIs (spotify:track:xxx).
 * <p>
 * Full decrypted streaming via librespot-java is complex and prone to breakage
 * when Spotify changes their protocol. This stub routes recognised spotify URIs
 * and logs a clear error rather than crashing the game. When librespot-java is
 * stable enough to integrate, replace {@link #createTrack} with the actual
 * PlayableContentFeeder call.
 */
@OnlyIn(Dist.CLIENT)
public class SpotifySourceManager implements AudioSourceManager {

    public static final String SPOTIFY_TRACK_PREFIX = "spotify:track:";

    @Override
    public String getSourceName() {
        return "spotify";
    }

    @Override
    public AudioItem loadItem(AudioPlayerManager manager, AudioReference reference) {
        if (!reference.identifier.startsWith(SPOTIFY_TRACK_PREFIX)) {
            return null; // not our URI, let other managers handle it
        }
        CraftFM.LOGGER.warn("[CraftFM] Spotify direct streaming via librespot-java is not yet fully implemented. URI: {}", reference.identifier);
        return AudioReference.NO_TRACK;
    }

    @Override
    public boolean isTrackEncodable(AudioTrack track) {
        return false;
    }

    @Override
    public void encodeTrack(AudioTrack track, DataOutput output) throws IOException {
        throw new UnsupportedOperationException("Spotify track encoding not supported");
    }

    @Override
    public AudioTrack decodeTrack(AudioTrackInfo trackInfo, DataInput input) throws IOException {
        throw new UnsupportedOperationException("Spotify track decoding not supported");
    }

    @Override
    public void shutdown() {
        // No persistent resources to release
    }
}
