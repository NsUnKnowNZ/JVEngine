package com.jvengine.core.audio;

import com.jvengine.core.Disposable;
import com.jvengine.core.Logger;
import org.lwjgl.openal.*;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.*;

import static org.lwjgl.openal.AL10.*;
import static org.lwjgl.openal.ALC10.*;

public final class AudioManager implements Disposable {

    private static final Logger LOG = Logger.create(AudioManager.class);

    private long device;
    private long context;
    private final Map<String, AudioClip> clips = new LinkedHashMap<>();
    private final List<Integer> sources = new ArrayList<>();
    private float masterVolume = 1f;

    public void init() {
        String defaultDevice = alcGetString(0, ALC_DEFAULT_DEVICE_SPECIFIER);
        device = alcOpenDevice(defaultDevice);
        if (device == MemoryUtil.NULL) {
            LOG.warn("Failed to open audio device — audio will be disabled");
            return;
        }

        context = alcCreateContext(device, (IntBuffer) null);
        if (context == MemoryUtil.NULL) {
            LOG.warn("Failed to create audio context");
            alcCloseDevice(device);
            device = 0;
            return;
        }

        alcMakeContextCurrent(context);
        AL.createCapabilities(ALC.createCapabilities(device));

        alListenerf(AL_GAIN, masterVolume);
        alListener3f(AL_POSITION, 0, 0, 0);
        alListener3f(AL_VELOCITY, 0, 0, 0);

        LOG.info("Audio initialized: {}", defaultDevice);
    }

    public boolean isAvailable() { return device != 0; }

    public void registerClip(String name, AudioClip clip) {
        clips.put(name, clip);
    }

    public AudioClip getClip(String name) {
        return clips.get(name);
    }

    public int createSource() {
        if (!isAvailable()) return 0;
        int source = alGenSources();
        sources.add(source);
        return source;
    }

    public void playOneShot(String clipName, float volume, float pitch) {
        if (!isAvailable()) return;
        AudioClip clip = clips.get(clipName);
        if (clip == null) return;

        int source = reclaimOrCreateSource();
        if (source == 0) return;
        alSourcei(source, AL_BUFFER, clip.buffer());
        alSourcef(source, AL_GAIN, volume * masterVolume);
        alSourcef(source, AL_PITCH, pitch);
        alSourcei(source, AL_LOOPING, AL_FALSE);
        alSourcePlay(source);
    }

    private int reclaimOrCreateSource() {
        for (int s : sources) {
            if (alGetSourcei(s, AL_SOURCE_STATE) == AL_STOPPED) {
                alSourcei(s, AL_BUFFER, 0);
                return s;
            }
        }
        return createSource();
    }

    public void playOneShot(String clipName) {
        playOneShot(clipName, 1f, 1f);
    }

    public void setListenerPosition(float x, float y, float z) {
        if (!isAvailable()) return;
        alListener3f(AL_POSITION, x, y, z);
    }

    public void setMasterVolume(float volume) {
        this.masterVolume = volume;
        if (isAvailable()) {
            alListenerf(AL_GAIN, volume);
        }
    }

    public float masterVolume() { return masterVolume; }

    public void cleanupFinished() {
        if (!isAvailable()) return;
        sources.removeIf(source -> {
            int state = alGetSourcei(source, AL_SOURCE_STATE);
            if (state == AL_STOPPED) {
                alDeleteSources(source);
                return true;
            }
            return false;
        });
    }

    @Override
    public void dispose() {
        for (AudioClip clip : clips.values()) {
            clip.dispose();
        }
        clips.clear();

        for (int source : sources) {
            alSourceStop(source);
            alDeleteSources(source);
        }
        sources.clear();

        if (context != 0) {
            alcMakeContextCurrent(0);
            alcDestroyContext(context);
        }
        if (device != 0) {
            alcCloseDevice(device);
        }

        LOG.info("Audio manager disposed");
    }
}
