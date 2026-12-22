package fr.gueffier.craftfm.audio;

import com.sedmelluq.discord.lavaplayer.player.AudioPlayer;
import com.sedmelluq.discord.lavaplayer.track.playback.AudioFrame;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.lwjgl.openal.AL10;
import org.lwjgl.system.MemoryUtil;
import org.slf4j.Logger;
import com.mojang.logging.LogUtils;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;

/**
 * Manages a pool of OpenAL buffers for streaming audio from LavaPlayer.
 * <p>
 * ALL methods must be called on the render thread (OpenAL context owner).
 * LavaPlayer provides 48 kHz stereo 16-bit PCM frames at 20 ms intervals.
 */
@OnlyIn(Dist.CLIENT)
public class OpenALBufferPool {

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final int POOL_SIZE = 8;
    private static final int SAMPLE_RATE = 48000;

    private final int[] buffers = new int[POOL_SIZE];
    private int alSource = AL10.AL_NONE;
    private AudioPlayer audioPlayer;

    public void init(AudioPlayer player) {
        this.audioPlayer = player;
        alSource = AL10.alGenSources();
        AL10.alGenBuffers(buffers);
        AL10.alSourcef(alSource, AL10.AL_GAIN, 1.0f);
    }

    public void setVolume(float volume) {
        if (alSource != AL10.AL_NONE) {
            AL10.alSourcef(alSource, AL10.AL_GAIN, Math.max(0.0f, Math.min(1.0f, volume)));
        }
    }

    /**
     * Called each render tick. Recycles processed buffers and queues new PCM frames.
     */
    public void tick() {
        if (alSource == AL10.AL_NONE || audioPlayer == null) return;

        // Recycle processed buffers
        int processed = AL10.alGetSourcei(alSource, AL10.AL_BUFFERS_PROCESSED);
        while (processed-- > 0) {
            IntBuffer buf = MemoryUtil.memAllocInt(1);
            try {
                AL10.alSourceUnqueueBuffers(alSource, buf);
                int bufferId = buf.get(0);
                refillBuffer(bufferId);
            } finally {
                MemoryUtil.memFree(buf);
            }
        }

        // Initial queue fill: queue all free buffers if source is idle
        int queued = AL10.alGetSourcei(alSource, AL10.AL_BUFFERS_QUEUED);
        if (queued == 0) {
            for (int bufferId : buffers) {
                refillBuffer(bufferId);
            }
        }

        // Restart source if underrun occurred
        int state = AL10.alGetSourcei(alSource, AL10.AL_SOURCE_STATE);
        if (state != AL10.AL_PLAYING) {
            int q = AL10.alGetSourcei(alSource, AL10.AL_BUFFERS_QUEUED);
            if (q > 0) {
                AL10.alSourcePlay(alSource);
            }
        }
    }

    private void refillBuffer(int bufferId) {
        if (audioPlayer == null) return;
        AudioFrame frame = audioPlayer.provide();
        if (frame == null || frame.isTerminator()) return;

        byte[] pcm = frame.getData();
        ByteBuffer data = MemoryUtil.memAlloc(pcm.length);
        try {
            data.put(pcm).flip();
            AL10.alBufferData(bufferId, AL10.AL_FORMAT_STEREO16, data, SAMPLE_RATE);
            AL10.alSourceQueueBuffers(alSource, bufferId);
        } finally {
            MemoryUtil.memFree(data);
        }
    }

    public void play() {
        if (alSource != AL10.AL_NONE) AL10.alSourcePlay(alSource);
    }

    public void pause() {
        if (alSource != AL10.AL_NONE) AL10.alSourcePause(alSource);
    }

    public void stop() {
        if (alSource != AL10.AL_NONE) {
            AL10.alSourceStop(alSource);
            // Drain queued buffers
            int queued = AL10.alGetSourcei(alSource, AL10.AL_BUFFERS_QUEUED);
            if (queued > 0) {
                IntBuffer buf = MemoryUtil.memAllocInt(queued);
                try {
                    AL10.alSourceUnqueueBuffers(alSource, buf);
                } finally {
                    MemoryUtil.memFree(buf);
                }
            }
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
            alSource = AL10.AL_NONE;
        }
        AL10.alDeleteBuffers(buffers);
    }
}
