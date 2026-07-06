package com.jvengine.core.serialization;

import com.google.gson.JsonObject;
import com.jvengine.core.audio.AudioSourceComponent;

public final class AudioSourceComponentAdapter implements ComponentAdapter<AudioSourceComponent> {

    @Override
    public String componentType() { return "AudioSource"; }

    @Override
    public Class<AudioSourceComponent> componentClass() { return AudioSourceComponent.class; }

    @Override
    public JsonObject toJson(AudioSourceComponent c) {
        JsonObject obj = new JsonObject();
        obj.addProperty("clip", c.clipName());
        obj.addProperty("volume", c.volume());
        obj.addProperty("pitch", c.pitch());
        obj.addProperty("loop", c.loop());
        obj.addProperty("spatial", c.spatial());
        obj.addProperty("playOnStart", c.playOnStart());
        obj.addProperty("maxDistance", c.maxDistance());
        obj.addProperty("referenceDistance", c.referenceDistance());
        return obj;
    }

    @Override
    public AudioSourceComponent fromJson(JsonObject json) {
        String clip = json.has("clip") ? json.get("clip").getAsString() : "";
        AudioSourceComponent c = new AudioSourceComponent(clip);
        if (json.has("volume")) c.setVolume(json.get("volume").getAsFloat());
        if (json.has("pitch")) c.setPitch(json.get("pitch").getAsFloat());
        if (json.has("loop")) c.setLoop(json.get("loop").getAsBoolean());
        if (json.has("spatial")) c.setSpatial(json.get("spatial").getAsBoolean());
        if (json.has("playOnStart")) c.setPlayOnStart(json.get("playOnStart").getAsBoolean());
        if (json.has("maxDistance")) c.setMaxDistance(json.get("maxDistance").getAsFloat());
        if (json.has("referenceDistance")) c.setReferenceDistance(json.get("referenceDistance").getAsFloat());
        return c;
    }
}
