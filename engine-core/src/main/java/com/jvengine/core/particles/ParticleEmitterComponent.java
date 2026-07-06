package com.jvengine.core.particles;

import com.jvengine.core.ecs.Component;

public final class ParticleEmitterComponent implements Component {

    private float emissionRate = 10f;
    private int maxParticles = 100;
    private float lifetimeMin = 1f, lifetimeMax = 2f;
    private float speedMin = 1f, speedMax = 3f;
    private float startR = 1f, startG = 1f, startB = 0f, startA = 1f;
    private float endR = 1f, endG = 0f, endB = 0f, endA = 0f;
    private float startSize = 0.2f, endSize = 0.05f;
    private float gravityModifier = 0f;
    private Shape shape = Shape.POINT;
    private float shapeRadius = 0.5f;
    private float angleMin = 0f, angleMax = 360f;
    private boolean playing = true;
    private boolean worldSpace = true;

    public enum Shape { POINT, CIRCLE, BOX }

    public float emissionRate() { return emissionRate; }
    public ParticleEmitterComponent setEmissionRate(float rate) { this.emissionRate = rate; return this; }

    public int maxParticles() { return maxParticles; }
    public ParticleEmitterComponent setMaxParticles(int max) { this.maxParticles = max; return this; }

    public float lifetimeMin() { return lifetimeMin; }
    public float lifetimeMax() { return lifetimeMax; }
    public ParticleEmitterComponent setLifetime(float min, float max) {
        this.lifetimeMin = min; this.lifetimeMax = max; return this;
    }

    public float speedMin() { return speedMin; }
    public float speedMax() { return speedMax; }
    public ParticleEmitterComponent setSpeed(float min, float max) {
        this.speedMin = min; this.speedMax = max; return this;
    }

    public float startR() { return startR; }
    public float startG() { return startG; }
    public float startB() { return startB; }
    public float startA() { return startA; }
    public ParticleEmitterComponent setStartColor(float r, float g, float b, float a) {
        startR = r; startG = g; startB = b; startA = a; return this;
    }

    public float endR() { return endR; }
    public float endG() { return endG; }
    public float endB() { return endB; }
    public float endA() { return endA; }
    public ParticleEmitterComponent setEndColor(float r, float g, float b, float a) {
        endR = r; endG = g; endB = b; endA = a; return this;
    }

    public float startSize() { return startSize; }
    public float endSize() { return endSize; }
    public ParticleEmitterComponent setSize(float start, float end) {
        this.startSize = start; this.endSize = end; return this;
    }

    public float gravityModifier() { return gravityModifier; }
    public ParticleEmitterComponent setGravityModifier(float grav) { this.gravityModifier = grav; return this; }

    public Shape shape() { return shape; }
    public ParticleEmitterComponent setShape(Shape shape) { this.shape = shape; return this; }

    public float shapeRadius() { return shapeRadius; }
    public ParticleEmitterComponent setShapeRadius(float r) { this.shapeRadius = r; return this; }

    public float angleMin() { return angleMin; }
    public float angleMax() { return angleMax; }
    public ParticleEmitterComponent setAngleRange(float min, float max) {
        this.angleMin = min; this.angleMax = max; return this;
    }

    public boolean playing() { return playing; }
    public void play() { playing = true; }
    public void stop() { playing = false; }

    public boolean worldSpace() { return worldSpace; }
    public ParticleEmitterComponent setWorldSpace(boolean ws) { this.worldSpace = ws; return this; }
}
