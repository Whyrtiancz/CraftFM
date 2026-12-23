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
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

import javax.annotation.Nullable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Client-side singleton that owns the LavaPlayer pipeline and OpenAL output.
 * <p>
 * Created lazily on first playback, once Minecraft has set up its OpenAL context.
 * OpenAL calls must come via {@link OpenALBufferPool#tick()} on the render thread.
 */
@OnlyIn(Dist.CLIENT)
public class AudioEngine {

    /** A radio that stops before this is considered off air, rather than briefly disconnected. */
    private static final long MIN_RADIO_PLAY_MS = 5000;

    private static final int TEST_TIMEOUT_SECONDS = 15;

    private static AudioEngine INSTANCE;

    private final AudioPlayerManager playerManager;
    private final AudioPlayer audioPlayer;
    private final OpenALBufferPool bufferPool;

    private final AtomicReference<PlaybackState> state = new AtomicReference<>(PlaybackState.STOPPED);
    private final AtomicReference<TrackInfo> currentTrack = new AtomicReference<>(null);
    private final AtomicReference<TrackInfo> failedTrack = new AtomicReference<>(null);

    @Nullable
    private Consumer<TrackInfo> onTrackStart;
    @Nullable
    private BiConsumer<TrackInfo, Boolean> onTrackEnd;

    private AudioEngine() {
        playerManager = new DefaultAudioPlayerManager();
        // LavaPlayer outputs Opus by default; OpenAL needs raw little-endian 16-bit PCM.
        playerManager.getConfiguration().setOutputFormat(StandardAudioDataFormats.DISCORD_PCM_S16_LE);
        // By default a track is dropped after one minute without being read, e.g. while paused.
        playerManager.setPlayerCleanupThreshold(Long.MAX_VALUE);
        AudioSourceManagers.registerLocalSource(playerManager);
        AudioSourceManagers.registerRemoteSources(playerManager);

        audioPlayer = playerManager.createPlayer();

        audioPlayer.addListener(new AudioEventAdapter() {
            @Override
            public void onTrackEnd(AudioPlayer player, AudioTrack track, AudioTrackEndReason reason) {
                if (reason.mayStartNext) ended(track, reason == AudioTrackEndReason.LOAD_FAILED);
            }

            /** The station is connected but has been sending nothing for a while (10 s by default). */
            @Override
            public void onTrackStuck(AudioPlayer player, AudioTrack track, long thresholdMs) {
                TrackInfo info = (TrackInfo) track.getUserData();
                if (info.sourceType() != AudioSourceType.RADIO_STREAM) return;
                CraftFM.LOGGER.warn("[CraftFM] No signal from {}", info.title());
                player.stopTrack();
                ended(track, false);
            }
        });

        bufferPool = new OpenALBufferPool();
        bufferPool.init(audioPlayer);
        applyVolume();
    }

    private void ended(AudioTrack track, boolean loadFailed) {
        TrackInfo info = (TrackInfo) track.getUserData();
        if (currentTrack.get() != info) return;
        // LavaPlayer may load a broken track, which then ends without having really played.
        long played = track.getPosition();
        boolean broken = info.sourceType() == AudioSourceType.RADIO_STREAM ? played < MIN_RADIO_PLAY_MS : played == 0;
        if (loadFailed || broken) {
            fail(info);
        } else {
            state.set(PlaybackState.STOPPED);
            notifyTrackEnd(info, false);
        }
    }

    /** Creates the engine on first call, which must therefore happen on the render thread. */
    public static AudioEngine getInstance() {
        if (INSTANCE == null) {
            INSTANCE = new AudioEngine();
            INSTANCE.setOnTrackEnd(LoopPlayer::onTrackEnded);
        }
        return INSTANCE;
    }

    public static boolean isInitialised() {
        return INSTANCE != null;
    }

    /** Load and play a URL or file path string, cutting off what is playing or paused. */
    public void play(String identifier, TrackInfo trackInfo) {
        audioPlayer.stopTrack();
        audioPlayer.setPaused(false);
        bufferPool.stop();
        load(identifier, trackInfo);
    }

    /** Same as {@link #play}, but lets the end of the previous track, still buffered, be heard. */
    public void playNext(String identifier, TrackInfo trackInfo) {
        load(identifier, trackInfo);
    }

    private void load(String identifier, TrackInfo trackInfo) {
        state.set(PlaybackState.BUFFERING);
        currentTrack.set(trackInfo);
        failedTrack.set(null);

        playerManager.loadItem(identifier, new AudioLoadResultHandler() {
            @Override
            public void trackLoaded(AudioTrack track) {
                start(track, trackInfo);
            }

            @Override
            public void playlistLoaded(com.sedmelluq.discord.lavaplayer.track.AudioPlaylist playlist) {
                if (!playlist.getTracks().isEmpty()) {
                    start(playlist.getTracks().get(0), trackInfo);
                } else {
                    fail(trackInfo);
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

    /**
     * Checks that an address gives something playable, without disturbing what is being played.
     * The callback runs on the client thread.
     */
    public void testStream(String url, Consumer<Boolean> callback) {
        CompletableFuture<Boolean> result = new CompletableFuture<>();
        Future<Void> loading = playerManager.loadItem(url, new AudioLoadResultHandler() {
            @Override
            public void trackLoaded(AudioTrack track) {
                result.complete(true);
            }

            @Override
            public void playlistLoaded(com.sedmelluq.discord.lavaplayer.track.AudioPlaylist playlist) {
                result.complete(!playlist.getTracks().isEmpty());
            }

            @Override
            public void noMatches() {
                result.complete(false);
            }

            @Override
            public void loadFailed(FriendlyException exception) {
                CraftFM.LOGGER.warn("[CraftFM] Address not playable: {}", exception.getMessage());
                result.complete(false);
            }
        });
        result.orTimeout(TEST_TIMEOUT_SECONDS, TimeUnit.SECONDS).whenComplete((playable, timeout) -> {
            if (timeout != null) loading.cancel(true);
            Minecraft.getInstance().execute(() -> callback.accept(timeout == null && playable));
        });
    }

    private void start(AudioTrack track, TrackInfo trackInfo) {
        // Stopped or replaced while it was loading
        if (currentTrack.get() != trackInfo) return;
        track.setUserData(trackInfo);
        state.set(PlaybackState.PLAYING);
        audioPlayer.playTrack(track);
        if (onTrackStart != null) onTrackStart.accept(trackInfo);
    }

    private void notifyTrackEnd(TrackInfo trackInfo, boolean failed) {
        Minecraft.getInstance().execute(() -> {
            // The user may have started something else in the meantime
            TrackInfo current = currentTrack.get();
            if (onTrackEnd != null && state.get() == PlaybackState.STOPPED && (current == null || current == trackInfo)) {
                onTrackEnd.accept(trackInfo, failed);
            }
        });
    }

    /** Marks a track as unplayable, unless the user already picked another one. */
    private void fail(TrackInfo trackInfo) {
        if (!currentTrack.compareAndSet(trackInfo, null)) return;
        audioPlayer.stopTrack();
        state.set(PlaybackState.STOPPED);
        failedTrack.set(trackInfo);
        notifyTrackEnd(trackInfo, true);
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

    /** Only OpenAL applies the volume: LavaPlayer stays at 100 %, or it would be applied twice. */
    void applyVolume() {
        bufferPool.setVolume(VolumeControl.get());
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

    /** Moves the output to the new OpenAL context after Minecraft restarted its sound engine. */
    public void onSoundEngineRestarted() {
        bufferPool.onContextRecreated();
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

    /**
     * Called on the client thread when a track ended by itself, or could not be played (true).
     * Not called when the user stopped or replaced it.
     */
    public void setOnTrackEnd(BiConsumer<TrackInfo, Boolean> callback) {
        this.onTrackEnd = callback;
    }

    public void shutdown() {
        stop();
        bufferPool.destroy();
        playerManager.shutdown();
        INSTANCE = null;
    }
}
