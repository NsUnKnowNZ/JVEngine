package com.jvengine.core.audio;

import com.jvengine.core.ecs.Component;

import static org.lwjgl.openal.AL10.*;

public final class AudioSourceComponent implements Component {

    private String clipName;
    private int sourceId;
    private float volume = 1f;
    private float pitch = 1f;
    private boolean loop;
    private boolean spatial = true;
    private float maxDistance = 50f;
    private float referenceDistance = 1f;
    private boolean playOnStart;

    public AudioSourceComponent(String clipName) {
        this.clipName = clipName;
    }

    public String clipName() { return clipName; }
    public void setClipName(String name) { this.clipName = name; }

    public int sourceId() { return sourceId; }
    public void setSourceId(int id) { this.sourceId = id; }

    public float volume() { return volume; }
    public AudioSourceComponent setVolume(float volume) { this.volume = volume; return this; }

    public float pitch() { return pitch; }
    public AudioSourceComponent setPitch(float pitch) { this.pitch = pitch; return this; }

    public boolean loop() { return loop; }
    public AudioSourceComponent setLoop(boolean loop) { this.loop = loop; return this; }

    public boolean spatial() { return spatial; }
    public AudioSourceComponent setSpatial(boolean spatial) { this.spatial = spatial; return this; }

    public float maxDistance() { return maxDistance; }
    public AudioSourceComponent setMaxDistance(float d) { this.maxDistance = d; return this; }

    public float referenceDistance() { return referenceDistance; }
    public AudioSourceComponent setReferenceDistance(float d) { this.referenceDistance = d; return this; }

    public boolean playOnStart() { return playOnStart; }
    public AudioSourceComponent setPlayOnStart(boolean play) { this.playOnStart = play; return this; }

    public void play() {
        if (sourceId != 0) alSourcePlay(sourceId);
    }

    public void stop() {
        if (sourceId != 0) alSourceStop(sourceId);
    }

    public void pause() {
        if (sourceId != 0) alSourcePause(sourceId);
    }

    public boolean isPlaying() {
        return sourceId != 0 && alGetSourcei(sourceId, AL_SOURCE_STATE) == AL_PLAYING;
    }
}
