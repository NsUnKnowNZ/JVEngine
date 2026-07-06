package com.jvengine.core.audio;

import com.jvengine.core.Disposable;
import com.jvengine.core.Logger;
import org.lwjgl.system.MemoryUtil;

import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.ShortBuffer;

import static org.lwjgl.openal.AL10.*;

public final class AudioClip implements Disposable {

    private static final Logger LOG = Logger.create(AudioClip.class);

    private int buffer;
    private final String name;

    private AudioClip(int buffer, String name) {
        this.buffer = buffer;
        this.name = name;
    }

    public static AudioClip loadWav(String resourcePath) {
        try (InputStream is = AudioClip.class.getResourceAsStream(resourcePath)) {
            if (is == null) throw new RuntimeException("Audio resource not found: " + resourcePath);
            byte[] data = is.readAllBytes();
            ByteBuffer buf = MemoryUtil.memAlloc(data.length);
            buf.put(data).flip();

            WavData wav = parseWav(buf);
            MemoryUtil.memFree(buf);

            int buffer = alGenBuffers();
            alBufferData(buffer, wav.format, wav.data, wav.sampleRate);
            MemoryUtil.memFree(wav.data);

            LOG.info("Loaded audio clip: {} ({}Hz, {} samples)", resourcePath, wav.sampleRate, wav.data.capacity() / 2);
            return new AudioClip(buffer, resourcePath);
        } catch (IOException e) {
            throw new RuntimeException("Failed to load audio: " + resourcePath, e);
        }
    }

    public static AudioClip generateTone(String name, float frequency, float duration, int sampleRate) {
        int samples = (int) (sampleRate * duration);
        ShortBuffer data = MemoryUtil.memAllocShort(samples);

        for (int i = 0; i < samples; i++) {
            double t = (double) i / sampleRate;
            double envelope = Math.max(0, 1.0 - t / duration);
            double sample = Math.sin(2 * Math.PI * frequency * t) * envelope * 0.8;
            data.put((short) (sample * Short.MAX_VALUE));
        }
        data.flip();

        int buffer = alGenBuffers();
        alBufferData(buffer, AL_FORMAT_MONO16, data, sampleRate);
        MemoryUtil.memFree(data);

        return new AudioClip(buffer, name);
    }

    public int buffer() { return buffer; }
    public String name() { return name; }

    @Override
    public void dispose() {
        if (buffer != 0) {
            alDeleteBuffers(buffer);
            buffer = 0;
        }
    }

    private record WavData(ShortBuffer data, int format, int sampleRate) {}

    private static WavData parseWav(ByteBuffer fileData) {
        if (fileData.remaining() < 44) throw new RuntimeException("WAV file too small");

        int riff = fileData.getInt();
        fileData.getInt(); // file size
        int wave = fileData.getInt();

        if (riff != 0x46464952 || wave != 0x45564157) {
            throw new RuntimeException("Not a valid WAV file");
        }

        int channels = 0, sampleRate = 0, bitsPerSample = 0;
        ShortBuffer audioData = null;

        while (fileData.hasRemaining()) {
            int chunkId = fileData.getInt();
            int chunkSize = fileData.getInt();

            if (chunkId == 0x20746D66) { // "fmt "
                int audioFormat = fileData.getShort() & 0xFFFF;
                channels = fileData.getShort() & 0xFFFF;
                sampleRate = fileData.getInt();
                fileData.getInt(); // byte rate
                fileData.getShort(); // block align
                bitsPerSample = fileData.getShort() & 0xFFFF;
                int remaining = chunkSize - 16;
                if (remaining > 0) fileData.position(fileData.position() + remaining);
            } else if (chunkId == 0x61746164) { // "data"
                int samples = chunkSize / (bitsPerSample / 8);
                audioData = MemoryUtil.memAllocShort(samples);
                if (bitsPerSample == 16) {
                    for (int i = 0; i < samples; i++) {
                        audioData.put(fileData.getShort());
                    }
                } else if (bitsPerSample == 8) {
                    for (int i = 0; i < samples; i++) {
                        byte b = fileData.get();
                        audioData.put((short) ((b - 128) << 8));
                    }
                }
                audioData.flip();
                break;
            } else {
                fileData.position(fileData.position() + chunkSize);
            }
        }

        if (audioData == null) throw new RuntimeException("No audio data found in WAV");

        int format = (channels == 1) ? AL_FORMAT_MONO16 : AL_FORMAT_STEREO16;
        return new WavData(audioData, format, sampleRate);
    }
}
