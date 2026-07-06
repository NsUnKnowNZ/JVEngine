package com.jvengine.core.serialization;

import com.google.gson.JsonObject;
import com.jvengine.core.particles.ParticleEmitterComponent;

public final class ParticleEmitterComponentAdapter implements ComponentAdapter<ParticleEmitterComponent> {

    @Override
    public String componentType() { return "ParticleEmitter"; }

    @Override
    public Class<ParticleEmitterComponent> componentClass() { return ParticleEmitterComponent.class; }

    @Override
    public JsonObject toJson(ParticleEmitterComponent c) {
        JsonObject obj = new JsonObject();
        obj.addProperty("emissionRate", c.emissionRate());
        obj.addProperty("maxParticles", c.maxParticles());
        obj.addProperty("lifetimeMin", c.lifetimeMin());
        obj.addProperty("lifetimeMax", c.lifetimeMax());
        obj.addProperty("speedMin", c.speedMin());
        obj.addProperty("speedMax", c.speedMax());
        obj.addProperty("startR", c.startR());
        obj.addProperty("startG", c.startG());
        obj.addProperty("startB", c.startB());
        obj.addProperty("startA", c.startA());
        obj.addProperty("endR", c.endR());
        obj.addProperty("endG", c.endG());
        obj.addProperty("endB", c.endB());
        obj.addProperty("endA", c.endA());
        obj.addProperty("startSize", c.startSize());
        obj.addProperty("endSize", c.endSize());
        obj.addProperty("gravityModifier", c.gravityModifier());
        obj.addProperty("shape", c.shape().name());
        obj.addProperty("shapeRadius", c.shapeRadius());
        obj.addProperty("angleMin", c.angleMin());
        obj.addProperty("angleMax", c.angleMax());
        obj.addProperty("playing", c.playing());
        return obj;
    }

    @Override
    public ParticleEmitterComponent fromJson(JsonObject json) {
        ParticleEmitterComponent c = new ParticleEmitterComponent();
        if (json.has("emissionRate")) c.setEmissionRate(json.get("emissionRate").getAsFloat());
        if (json.has("maxParticles")) c.setMaxParticles(json.get("maxParticles").getAsInt());
        if (json.has("lifetimeMin"))
            c.setLifetime(json.get("lifetimeMin").getAsFloat(), json.get("lifetimeMax").getAsFloat());
        if (json.has("speedMin"))
            c.setSpeed(json.get("speedMin").getAsFloat(), json.get("speedMax").getAsFloat());
        if (json.has("startR"))
            c.setStartColor(json.get("startR").getAsFloat(), json.get("startG").getAsFloat(),
                    json.get("startB").getAsFloat(), json.get("startA").getAsFloat());
        if (json.has("endR"))
            c.setEndColor(json.get("endR").getAsFloat(), json.get("endG").getAsFloat(),
                    json.get("endB").getAsFloat(), json.get("endA").getAsFloat());
        if (json.has("startSize"))
            c.setSize(json.get("startSize").getAsFloat(), json.get("endSize").getAsFloat());
        if (json.has("gravityModifier")) c.setGravityModifier(json.get("gravityModifier").getAsFloat());
        if (json.has("shape")) c.setShape(ParticleEmitterComponent.Shape.valueOf(json.get("shape").getAsString()));
        if (json.has("shapeRadius")) c.setShapeRadius(json.get("shapeRadius").getAsFloat());
        if (json.has("angleMin"))
            c.setAngleRange(json.get("angleMin").getAsFloat(), json.get("angleMax").getAsFloat());
        if (json.has("playing") && !json.get("playing").getAsBoolean()) c.stop();
        return c;
    }
}
