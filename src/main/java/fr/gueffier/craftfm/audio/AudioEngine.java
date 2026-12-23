package fr.gueffier.craftfm.audio;

import com.sedmelluq.discord.lavaplayer.format.StandardAudioDataFormats;
import com.sedmelluq.discord.lavaplayer.player.AudioLoadResultHandler;
import com.sedmelluq.discord.lavaplayer.player.AudioPlayer;
import com.sedmelluq.discord.lavaplayer.player.AudioPlayerManager;
import com.sedmelluq.discord.lavaplayer.player.DefaultAudioPlayerManager;
import com.sedmelluq.discord.lavaplayer.player.event.AudioEventAdapter;
import com.sedmelluq.discord.lavaplayer.source.AudioSourceManagers;
import com.sedmelluq.discord.lavaplayer.tools.FriendlyException;
import com.sedmelluq.discord.lavaplayer.track.AudioTrack;
import com.sedmelluq.discord.lavaplayer.track.AudioTrackEndReason;
import fr.gueffier.craftfm.CraftFM;
import fr.gueffier.craftfm.CraftFMConfig;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import javax.annotation.Nullable;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;

/**
 * Client-side singleton that owns the LavaPlayer pipeline and OpenAL output.
 * <p>
 * Created lazily on first playback, once Minecraft has set up its OpenAL context.
 * OpenAL calls must come via {@link OpenALBufferPool#tick()} on the render thread.
 */
@OnlyIn(Dist.CLIENT)
public class AudioEngine {

    private static AudioEngine INSTANCE;

    private final AudioPlayerManager playerManager;
    private final AudioPlayer audioPlayer;
    private final OpenALBufferPool bufferPool;

    private final AtomicReference<PlaybackState> state = new AtomicReference<>(PlaybackState.STOPPED);
    private final AtomicReference<TrackInfo> currentTrack = new AtomicReference<>(null);
    private final AtomicReference<TrackInfo> failedTrack = new AtomicReference<>(null);
    private float currentVolume = (float) (double) CraftFMConfig.DEFAULT_VOLUME.get();

    @Nullable
    private Consumer<TrackInfo> onTrackStart;
    @Nullable
    private Runnable onTrackEnd;

    private AudioEngine() {
        playerManager = new DefaultAudioPlayerManager();
        // LavaPlayer outputs Opus by default; OpenAL needs raw little-endian 16-bit PCM.
        playerManager.getConfiguration().setOutputFormat(StandardAudioDataFormats.DISCORD_PCM_S16_LE);
        AudioSourceManagers.registerLocalSource(playerManager);
        AudioSourceManagers.registerRemoteSources(playerManager);

        audioPlayer = playerManager.createPlayer();
        audioPlayer.setVolume((int) (CraftFMConfig.DEFAULT_VOLUME.get() * 100));

        audioPlayer.addListener(new AudioEventAdapter() {
            @Override
            public void onTrackEnd(AudioPlayer player, AudioTrack track, AudioTrackEndReason reason) {
                if (reason.mayStartNext) {
                    state.set(PlaybackState.STOPPED);
                    if (onTrackEnd != null) onTrackEnd.run();
                }
            }
        });

        bufferPool = new OpenALBufferPool();
        bufferPool.init(audioPlayer);
    }

    /** Creates the engine on first call, which must therefore happen on the render thread. */
    public static AudioEngine getInstance() {
        if (INSTANCE == null) {
            INSTANCE = new AudioEngine();
        }
        return INSTANCE;
    }

    public static boolean isInitialised() {
        return INSTANCE != null;
    }

    /** Load and play a URL or file path string. */
    public void play(String identifier, TrackInfo trackInfo) {
        state.set(PlaybackState.BUFFERING);
        currentTrack.set(trackInfo);
        failedTrack.set(null);

        playerManager.loadItem(identifier, new AudioLoadResultHandler() {
            @Override
            public void trackLoaded(AudioTrack track) {
                audioPlayer.playTrack(track);
                state.set(PlaybackState.PLAYING);
                if (onTrackStart != null) onTrackStart.accept(trackInfo);
            }

            @Override
            public void playlistLoaded(com.sedmelluq.discord.lavaplayer.track.AudioPlaylist playlist) {
                if (!playlist.getTracks().isEmpty()) {
                    audioPlayer.playTrack(playlist.getTracks().get(0));
                    state.set(PlaybackState.PLAYING);
                    if (onTrackStart != null) onTrackStart.accept(trackInfo);
                } else {
                    state.set(PlaybackState.STOPPED);
                }
            }

            @Override
            public void noMatches() {
                CraftFM.LOGGER.warn("[CraftFM] No audio source matched: {}", identifier);
                fail(trackInfo);
            }

            @Override
            public void loadFailed(FriendlyException exception) {
                CraftFM.LOGGER.error("[CraftFM] Failed to load track: {}", exception.getMessage());
                fail(trackInfo);
            }
        });
    }

    /** Marks a track as unplayable, unless the user already picked another one. */
    private void fail(TrackInfo trackInfo) {
        if (!currentTrack.compareAndSet(trackInfo, null)) return;
        audioPlayer.stopTrack();
        state.set(PlaybackState.STOPPED);
        failedTrack.set(trackInfo);
    }

    /** The last requested track if it could not be loaded, null otherwise. */
    @Nullable
    public TrackInfo getFailedTrack() {
        return failedTrack.get();
    }

    public void pause() {
        audioPlayer.setPaused(true);
        state.set(PlaybackState.PAUSED);
        bufferPool.pause();
    }

    public void resume() {
        audioPlayer.setPaused(false);
        state.set(PlaybackState.PLAYING);
        bufferPool.play();
    }

    public void stop() {
        audioPlayer.stopTrack();
        state.set(PlaybackState.STOPPED);
        currentTrack.set(null);
        bufferPool.stop();
    }

    public void setVolume(float volume) {
        currentVolume = Math.max(0.0f, Math.min(1.0f, volume));
        int v = (int) (currentVolume * 100);
        audioPlayer.setVolume(v);
        bufferPool.setVolume(currentVolume);
    }

    public float getVolume() {
        return currentVolume;
    }

    public void seek(long ms) {
        AudioTrack track = audioPlayer.getPlayingTrack();
        if (track != null && track.isSeekable()) {
            track.setPosition(ms);
        }
    }

    /** Called each render tick to push PCM data to OpenAL. Must be on render thread. */
    public void tick() {
        bufferPool.tick();
    }

    public PlaybackState getState() {
        return state.get();
    }

    @Nullable
    public TrackInfo getCurrentTrack() {
        return currentTrack.get();
    }

    public long getPositionMs() {
        AudioTrack track = audioPlayer.getPlayingTrack();
        return track != null ? track.getPosition() : 0L;
    }

    public void setOnTrackStart(Consumer<TrackInfo> callback) {
        this.onTrackStart = callback;
    }

    public void setOnTrackEnd(Runnable callback) {
        this.onTrackEnd = callback;
    }

    public void shutdown() {
        stop();
        bufferPool.destroy();
        playerManager.shutdown();
        INSTANCE = null;
    }
}
