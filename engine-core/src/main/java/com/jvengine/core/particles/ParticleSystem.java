package com.jvengine.core.particles;

import com.jvengine.core.ecs.ComponentStore;
import com.jvengine.core.ecs.GameSystem;
import com.jvengine.core.ecs.Scene;
import com.jvengine.core.ecs.TransformComponent;

import java.util.*;

public final class ParticleSystem implements GameSystem {

    private static final float GRAVITY = -9.81f;

    private final Map<Integer, EmitterState> emitters = new HashMap<>();
    private final List<DrawData> drawList = new ArrayList<>();

    public record DrawData(float x, float y, float z, float size, float r, float g, float b, float a) {}

    @Override
    public void update(Scene scene, float deltaTime) {
        ComponentStore<ParticleEmitterComponent> emitterStore =
                scene.componentStore(ParticleEmitterComponent.class);
        ComponentStore<TransformComponent> transforms =
                scene.componentStore(TransformComponent.class);

        emitters.keySet().removeIf(id -> !emitterStore.has(id));

        for (int entity : emitterStore.entities()) {
            ParticleEmitterComponent emitter = emitterStore.get(entity);
            TransformComponent transform = transforms.get(entity);
            if (transform == null) continue;

            EmitterState state = emitters.computeIfAbsent(entity, k -> new EmitterState());
            float ex = transform.position().x;
            float ey = transform.position().y;
            float ez = transform.position().z;

            if (emitter.playing()) {
                state.accumulator += deltaTime;
                float interval = 1f / emitter.emissionRate();
                while (state.accumulator >= interval && state.particles.size() < emitter.maxParticles()) {
                    state.accumulator -= interval;
                    spawn(state, emitter, ex, ey, ez);
                }
            }

            Iterator<Particle> it = state.particles.iterator();
            while (it.hasNext()) {
                Particle p = it.next();
                p.age += deltaTime;
                if (p.age >= p.lifetime) { it.remove(); continue; }
                p.vy += GRAVITY * emitter.gravityModifier() * deltaTime;
                p.x += p.vx * deltaTime;
                p.y += p.vy * deltaTime;
                p.z += p.vz * deltaTime;
            }
        }

        buildDrawList();
    }

    private void spawn(EmitterState state, ParticleEmitterComponent e, float ex, float ey, float ez) {
        Particle p = new Particle();
        float angle = (float) Math.toRadians(
                e.angleMin() + state.random.nextFloat() * (e.angleMax() - e.angleMin()));
        float speed = e.speedMin() + state.random.nextFloat() * (e.speedMax() - e.speedMin());

        switch (e.shape()) {
            case POINT -> { p.x = ex; p.y = ey; p.z = ez; }
            case CIRCLE -> {
                float r = state.random.nextFloat() * e.shapeRadius();
                float a = state.random.nextFloat() * (float)(2 * Math.PI);
                p.x = ex + r * (float) Math.cos(a);
                p.y = ey + r * (float) Math.sin(a);
                p.z = ez;
            }
            case BOX -> {
                p.x = ex + (state.random.nextFloat() - 0.5f) * 2f * e.shapeRadius();
                p.y = ey + (state.random.nextFloat() - 0.5f) * 2f * e.shapeRadius();
                p.z = ez;
            }
        }

        p.vx = (float) Math.cos(angle) * speed;
        p.vy = (float) Math.sin(angle) * speed;
        p.vz = 0;
        p.lifetime = e.lifetimeMin() + state.random.nextFloat() * (e.lifetimeMax() - e.lifetimeMin());
        p.startR = e.startR(); p.startG = e.startG(); p.startB = e.startB(); p.startA = e.startA();
        p.endR = e.endR(); p.endG = e.endG(); p.endB = e.endB(); p.endA = e.endA();
        p.startSize = e.startSize(); p.endSize = e.endSize();
        state.particles.add(p);
    }

    private void buildDrawList() {
        drawList.clear();
        for (EmitterState state : emitters.values()) {
            for (Particle p : state.particles) {
                float t = p.age / p.lifetime;
                float r = p.startR + (p.endR - p.startR) * t;
                float g = p.startG + (p.endG - p.startG) * t;
                float b = p.startB + (p.endB - p.startB) * t;
                float a = p.startA + (p.endA - p.startA) * t;
                float size = p.startSize + (p.endSize - p.startSize) * t;
                drawList.add(new DrawData(p.x, p.y, p.z, size, r, g, b, a));
            }
        }
    }

    public List<DrawData> drawData() {
        return Collections.unmodifiableList(drawList);
    }

    public int totalParticleCount() {
        return drawList.size();
    }

    private static final class Particle {
        float x, y, z;
        float vx, vy, vz;
        float age, lifetime;
        float startSize, endSize;
        float startR, startG, startB, startA;
        float endR, endG, endB, endA;
    }

    private static final class EmitterState {
        final List<Particle> particles = new ArrayList<>();
        final Random random = new Random();
        float accumulator;
    }
}
