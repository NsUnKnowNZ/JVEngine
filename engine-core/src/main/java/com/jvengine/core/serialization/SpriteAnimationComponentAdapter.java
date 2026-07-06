package com.jvengine.core.serialization;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.jvengine.core.ecs.SpriteAnimationComponent;

public final class SpriteAnimationComponentAdapter implements ComponentAdapter<SpriteAnimationComponent> {

    @Override
    public String componentType() { return "SpriteAnimation"; }

    @Override
    public Class<SpriteAnimationComponent> componentClass() { return SpriteAnimationComponent.class; }

    @Override
    public JsonObject toJson(SpriteAnimationComponent c) {
        JsonObject obj = new JsonObject();
        obj.addProperty("frameDuration", c.frameDuration());
        obj.addProperty("loop", c.loop());

        JsonArray framesArr = new JsonArray();
        for (SpriteAnimationComponent.Frame f : c.frames()) {
            JsonObject fObj = new JsonObject();
            fObj.addProperty("uvX", f.uvX());
            fObj.addProperty("uvY", f.uvY());
            fObj.addProperty("uvW", f.uvW());
            fObj.addProperty("uvH", f.uvH());
            framesArr.add(fObj);
        }
        obj.add("frames", framesArr);
        return obj;
    }

    @Override
    public SpriteAnimationComponent fromJson(JsonObject json) {
        SpriteAnimationComponent c = new SpriteAnimationComponent();
        if (json.has("frameDuration")) c.setFrameDuration(json.get("frameDuration").getAsFloat());
        if (json.has("loop")) c.setLoop(json.get("loop").getAsBoolean());

        if (json.has("frames")) {
            for (var elem : json.getAsJsonArray("frames")) {
                JsonObject f = elem.getAsJsonObject();
                c.addFrame(
                        f.get("uvX").getAsFloat(),
                        f.get("uvY").getAsFloat(),
                        f.get("uvW").getAsFloat(),
                        f.get("uvH").getAsFloat()
                );
            }
        }
        return c;
    }
}
