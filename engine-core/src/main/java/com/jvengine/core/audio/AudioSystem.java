package com.jvengine.core.audio;

import com.jvengine.core.ecs.*;

import static org.lwjgl.openal.AL10.*;

public final class AudioSystem implements GameSystem {

    private final AudioManager manager;

    public AudioSystem(AudioManager manager) {
        this.manager = manager;
    }

    @Override
    public void update(Scene scene, float deltaTime) {
        if (!manager.isAvailable()) return;

        ComponentStore<TransformComponent> transforms = scene.componentStore(TransformComponent.class);
        ComponentStore<AudioSourceComponent> sources = scene.componentStore(AudioSourceComponent.class);
        ComponentStore<AudioListenerComponent> listeners = scene.componentStore(AudioListenerComponent.class);

        for (int entity : listeners.entities()) {
            AudioListenerComponent listener = listeners.get(entity);
            if (!listener.active()) continue;
            TransformComponent tc = transforms.get(entity);
            if (tc != null) {
                manager.setListenerPosition(
                        tc.position().x, tc.position().y, tc.position().z);
            }
            break;
        }

        for (int entity : sources.entities()) {
            AudioSourceComponent src = sources.get(entity);
            if (src.sourceId() == 0) {
                initSource(src, entity, transforms);
            }

            TransformComponent tc = transforms.get(entity);
            if (tc != null && src.sourceId() != 0 && src.spatial()) {
                alSource3f(src.sourceId(), AL_POSITION,
                        tc.position().x, tc.position().y, tc.position().z);
            }
        }

        manager.cleanupFinished();
    }

    private void initSource(AudioSourceComponent src, int entity,
                            ComponentStore<TransformComponent> transforms) {
        AudioClip clip = manager.getClip(src.clipName());
        if (clip == null) return;

        int sourceId = manager.createSource();
        if (sourceId == 0) return;

        src.setSourceId(sourceId);
        alSourcei(sourceId, AL_BUFFER, clip.buffer());
        alSourcef(sourceId, AL_GAIN, src.volume());
        alSourcef(sourceId, AL_PITCH, src.pitch());
        alSourcei(sourceId, AL_LOOPING, src.loop() ? AL_TRUE : AL_FALSE);
        alSourcef(sourceId, AL_MAX_DISTANCE, src.maxDistance());
        alSourcef(sourceId, AL_REFERENCE_DISTANCE, src.referenceDistance());

        if (!src.spatial()) {
            alSourcei(sourceId, AL_SOURCE_RELATIVE, AL_TRUE);
            alSource3f(sourceId, AL_POSITION, 0, 0, 0);
        } else {
            TransformComponent tc = transforms.get(entity);
            if (tc != null) {
                alSource3f(sourceId, AL_POSITION,
                        tc.position().x, tc.position().y, tc.position().z);
            }
        }

        if (src.playOnStart()) {
            alSourcePlay(sourceId);
        }
    }
}
