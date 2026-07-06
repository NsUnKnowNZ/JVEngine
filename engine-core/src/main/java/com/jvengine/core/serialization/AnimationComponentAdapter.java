package com.jvengine.core.serialization;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.jvengine.core.animation.AnimationClip;
import com.jvengine.core.animation.AnimationComponent;

public final class AnimationComponentAdapter implements ComponentAdapter<AnimationComponent> {

    @Override
    public String componentType() { return "Animation"; }

    @Override
    public Class<AnimationComponent> componentClass() { return AnimationComponent.class; }

    @Override
    public JsonObject toJson(AnimationComponent c) {
        JsonObject obj = new JsonObject();
        obj.addProperty("speed", c.speed());
        obj.addProperty("loop", c.loop());
        obj.addProperty("pingPong", c.pingPong());
        obj.addProperty("playing", c.playing());

        if (c.clip() != null) {
            JsonObject clipObj = new JsonObject();
            clipObj.addProperty("name", c.clip().name());
            clipObj.addProperty("duration", c.clip().duration());

            JsonArray tracks = new JsonArray();
            for (AnimationClip.Track track : c.clip().tracks()) {
                JsonObject trackObj = new JsonObject();
                trackObj.addProperty("property", track.property().name());
                trackObj.addProperty("interpolation", track.interpolation().name());

                JsonArray keyframes = new JsonArray();
                for (AnimationClip.Keyframe kf : track.keyframes()) {
                    JsonObject kfObj = new JsonObject();
                    kfObj.addProperty("time", kf.time());
                    kfObj.addProperty("value", kf.value());
                    keyframes.add(kfObj);
                }
                trackObj.add("keyframes", keyframes);
                tracks.add(trackObj);
            }
            clipObj.add("tracks", tracks);
            obj.add("clip", clipObj);
        }

        return obj;
    }

    @Override
    public AnimationComponent fromJson(JsonObject json) {
        AnimationComponent comp = new AnimationComponent();
        if (json.has("speed")) comp.setSpeed(json.get("speed").getAsFloat());
        if (json.has("loop")) comp.setLoop(json.get("loop").getAsBoolean());
        if (json.has("pingPong")) comp.setPingPong(json.get("pingPong").getAsBoolean());
        if (json.has("playing") && !json.get("playing").getAsBoolean()) comp.pause();

        if (json.has("clip")) {
            JsonObject clipObj = json.getAsJsonObject("clip");
            String name = clipObj.has("name") ? clipObj.get("name").getAsString() : "clip";
            AnimationClip clip = new AnimationClip(name);

            if (clipObj.has("tracks")) {
                for (var trackElem : clipObj.getAsJsonArray("tracks")) {
                    JsonObject trackObj = trackElem.getAsJsonObject();
                    AnimationClip.Property prop = AnimationClip.Property.valueOf(
                            trackObj.get("property").getAsString());
                    AnimationClip.Track track = clip.addTrack(prop);

                    if (trackObj.has("interpolation")) {
                        track.setInterpolation(AnimationClip.Interpolation.valueOf(
                                trackObj.get("interpolation").getAsString()));
                    }

                    for (var kfElem : trackObj.getAsJsonArray("keyframes")) {
                        JsonObject kfObj = kfElem.getAsJsonObject();
                        track.key(kfObj.get("time").getAsFloat(), kfObj.get("value").getAsFloat());
                    }
                }
            }

            if (clipObj.has("duration")) {
                clip.setDuration(clipObj.get("duration").getAsFloat());
            } else {
                clip.computeDuration();
            }

            comp.setClip(clip);
        }

        return comp;
    }
}
