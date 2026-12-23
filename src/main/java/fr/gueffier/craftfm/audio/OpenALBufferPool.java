package fr.gueffier.craftfm.audio;

import com.sedmelluq.discord.lavaplayer.player.AudioPlayer;
import com.sedmelluq.discord.lavaplayer.track.playback.AudioFrame;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.ALC10;
import org.lwjgl.system.MemoryUtil;
import org.slf4j.Logger;
import com.mojang.logging.LogUtils;

import java.nio.ByteBuffer;
import java.util.ArrayDeque;

/**
 * Manages a pool of OpenAL buffers for streaming audio from LavaPlayer.
 * <p>
 * ALL methods must be called on the render thread (OpenAL context owner).
 * LavaPlayer provides 48 kHz stereo 16-bit PCM frames at 20 ms intervals.
 */
@OnlyIn(Dist.CLIENT)
public class OpenALBufferPool {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int POOL_SIZE = 20; // 400 ms: a client tick lasts 50 ms, more when the game lags
    private static final int SAMPLE_RATE = 48000;

    private final int[] buffers = new int[POOL_SIZE];
    /** Buffers not currently queued on the source. */
    private final ArrayDeque<Integer> freeBuffers = new ArrayDeque<>();
    private int alSource = AL10.AL_NONE;
    private boolean paused;
    private float volume = 1.0f;
    private AudioPlayer audioPlayer;

    public void init(AudioPlayer player) {
        this.audioPlayer = player;
        createSource();
    }

    private void createSource() {
        alSource = AL10.AL_NONE;
        freeBuffers.clear();
        if (ALC10.alcGetCurrentContext() == MemoryUtil.NULL) return; // no audio device

        alSource = AL10.alGenSources();
        AL10.alGenBuffers(buffers);
        for (int bufferId : buffers) freeBuffers.add(bufferId);
        AL10.alSourcef(alSource, AL10.AL_GAIN, volume);
    }

    /**
     * Must be called when Minecraft restarted its sound engine (audio device change, F3+T...).
     * The previous source and buffers disappeared with the old OpenAL context. They must not be
     * deleted: in the new context, the same names may belong to Minecraft.
     */
    public void onContextRecreated() {
        createSource();
    }

    public void setVolume(float volume) {
        this.volume = Math.max(0.0f, Math.min(1.0f, volume));
        if (alSource != AL10.AL_NONE) {
            AL10.alSourcef(alSource, AL10.AL_GAIN, this.volume);
        }
    }

    /**
     * Called each render tick. Recycles processed buffers and queues new PCM frames.
     */
    public void tick() {
        if (alSource == AL10.AL_NONE || audioPlayer == null || paused) return;

        recycleProcessedBuffers();
        while (!freeBuffers.isEmpty() && fillBuffer(freeBuffers.peek())) {
            freeBuffers.poll();
        }

        // Start the source, or restart it after an underrun
        if (AL10.alGetSourcei(alSource, AL10.AL_SOURCE_STATE) != AL10.AL_PLAYING
                && AL10.alGetSourcei(alSource, AL10.AL_BUFFERS_QUEUED) > 0) {
            AL10.alSourcePlay(alSource);
        }
    }

    private void recycleProcessedBuffers() {
        int processed = AL10.alGetSourcei(alSource, AL10.AL_BUFFERS_PROCESSED);
        while (processed-- > 0) {
            freeBuffers.add(AL10.alSourceUnqueueBuffers(alSource));
        }
    }

    /** Queues the next PCM frame. Returns false when LavaPlayer has none ready. */
    private boolean fillBuffer(int bufferId) {
        AudioFrame frame = audioPlayer.provide();
        if (frame == null || frame.isTerminator()) return false;

        byte[] pcm = frame.getData();
        ByteBuffer data = MemoryUtil.memAlloc(pcm.length);
        try {
            data.put(pcm).flip();
            AL10.alBufferData(bufferId, AL10.AL_FORMAT_STEREO16, data, SAMPLE_RATE);
            AL10.alSourceQueueBuffers(alSource, bufferId);
        } finally {
            MemoryUtil.memFree(data);
        }
        return true;
    }

    public void play() {
        paused = false;
        if (alSource != AL10.AL_NONE) AL10.alSourcePlay(alSource);
    }

    public void pause() {
        paused = true;
        if (alSource != AL10.AL_NONE) AL10.alSourcePause(alSource);
    }

    public void stop() {
        paused = false;
        if (alSource != AL10.AL_NONE) {
            AL10.alSourceStop(alSource); // marks every queued buffer as processed
            recycleProcessedBuffers();
        }
    }

    public boolean isPlaying() {
        if (alSource == AL10.AL_NONE) return false;
        return AL10.alGetSourcei(alSource, AL10.AL_SOURCE_STATE) == AL10.AL_PLAYING;
    }

    public void destroy() {
        stop();
        if (alSource != AL10.AL_NONE) {
            AL10.alDeleteSources(alSource);
            AL10.alDeleteBuffers(buffers);
            alSource = AL10.AL_NONE;
        }
    }
}
