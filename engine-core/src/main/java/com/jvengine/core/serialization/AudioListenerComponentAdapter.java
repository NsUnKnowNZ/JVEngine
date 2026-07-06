package com.jvengine.core.serialization;

import com.google.gson.JsonObject;
import com.jvengine.core.audio.AudioListenerComponent;

public final class AudioListenerComponentAdapter implements ComponentAdapter<AudioListenerComponent> {

    @Override
    public String componentType() { return "AudioListener"; }

    @Override
    public Class<AudioListenerComponent> componentClass() { return AudioListenerComponent.class; }

    @Override
    public JsonObject toJson(AudioListenerComponent c) {
        JsonObject obj = new JsonObject();
        obj.addProperty("active", c.active());
        return obj;
    }

    @Override
    public AudioListenerComponent fromJson(JsonObject json) {
        AudioListenerComponent c = new AudioListenerComponent();
        if (json.has("active")) c.setActive(json.get("active").getAsBoolean());
        return c;
    }
}
