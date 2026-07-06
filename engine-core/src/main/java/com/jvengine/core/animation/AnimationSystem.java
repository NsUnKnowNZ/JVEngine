package com.jvengine.core.animation;

import com.jvengine.core.ecs.ComponentStore;
import com.jvengine.core.ecs.GameSystem;
import com.jvengine.core.ecs.Scene;
import com.jvengine.core.ecs.TransformComponent;

public final class AnimationSystem implements GameSystem {

    @Override
    public void update(Scene scene, float deltaTime) {
        ComponentStore<AnimationComponent> animations =
                scene.componentStore(AnimationComponent.class);
        ComponentStore<TransformComponent> transforms =
                scene.componentStore(TransformComponent.class);

        for (int entity : animations.entities()) {
            AnimationComponent anim = animations.get(entity);
            if (!anim.playing() || anim.clip() == null) continue;

            AnimationClip clip = anim.clip();
            float duration = clip.duration();
            if (duration <= 0) continue;

            float dt = deltaTime * anim.speed();
            float t = anim.time() + (anim.isForward() ? dt : -dt);

            if (anim.pingPong()) {
                if (t >= duration) {
                    t = duration - (t - duration);
                    anim.setForward(false);
                } else if (t <= 0) {
                    t = -t;
                    anim.setForward(true);
                    if (!anim.loop()) { anim.pause(); t = 0; }
                }
            } else if (anim.loop()) {
                while (t >= duration) t -= duration;
                while (t < 0) t += duration;
            } else if (t >= duration) {
                t = duration;
                anim.pause();
            }

            anim.setTime(t);

            TransformComponent transform = transforms.get(entity);
            if (transform == null) continue;

            for (AnimationClip.Track track : clip.tracks()) {
                float value = clip.evaluate(track, t);
                applyProperty(transform, track.property(), value);
            }
            transform.markDirty();
        }
    }

    private void applyProperty(TransformComponent transform, AnimationClip.Property prop, float value) {
        switch (prop) {
            case POSITION_X -> transform.position().x = value;
            case POSITION_Y -> transform.position().y = value;
            case POSITION_Z -> transform.position().z = value;
            case SCALE_X -> transform.scale().x = value;
            case SCALE_Y -> transform.scale().y = value;
            case SCALE_Z -> transform.scale().z = value;
            case ROTATION_X -> transform.rotation().x = value;
            case ROTATION_Y -> transform.rotation().y = value;
            case ROTATION_Z -> transform.rotation().z = value;
            case ROTATION_W -> transform.rotation().w = value;
        }
    }
}
