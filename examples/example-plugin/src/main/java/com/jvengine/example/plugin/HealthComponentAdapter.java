package com.jvengine.example.plugin;

import com.google.gson.JsonObject;
import com.jvengine.core.serialization.ComponentAdapter;

public final class HealthComponentAdapter implements ComponentAdapter<HealthComponent> {

    @Override
    public String componentType() { return "Health"; }

    @Override
    public Class<HealthComponent> componentClass() { return HealthComponent.class; }

    @Override
    public JsonObject toJson(HealthComponent c) {
        JsonObject json = new JsonObject();
        json.addProperty("health", c.health());
        json.addProperty("maxHealth", c.maxHealth());
        json.addProperty("regenRate", c.regenRate());
        return json;
    }

    @Override
    public HealthComponent fromJson(JsonObject json) {
        float health = json.has("health") ? json.get("health").getAsFloat() : 100f;
        float maxHealth = json.has("maxHealth") ? json.get("maxHealth").getAsFloat() : 100f;
        float regenRate = json.has("regenRate") ? json.get("regenRate").getAsFloat() : 0f;
        return new HealthComponent(health, maxHealth, regenRate);
    }
}
