package com.jvengine.core.serialization;

import com.google.gson.JsonObject;
import com.jvengine.core.ui.UIImageComponent;

public final class UIImageComponentAdapter implements ComponentAdapter<UIImageComponent> {

    @Override
    public String componentType() { return "UIImage"; }

    @Override
    public Class<UIImageComponent> componentClass() { return UIImageComponent.class; }

    @Override
    public JsonObject toJson(UIImageComponent c) {
        JsonObject obj = new JsonObject();
        obj.addProperty("x", c.x());
        obj.addProperty("y", c.y());
        obj.addProperty("width", c.width());
        obj.addProperty("height", c.height());
        obj.addProperty("r", c.r());
        obj.addProperty("g", c.g());
        obj.addProperty("b", c.b());
        obj.addProperty("a", c.a());
        obj.addProperty("layer", c.layer());
        return obj;
    }

    @Override
    public UIImageComponent fromJson(JsonObject json) {
        UIImageComponent c = new UIImageComponent();
        if (json.has("x"))
            c.setRect(json.get("x").getAsFloat(), json.get("y").getAsFloat(),
                    json.get("width").getAsFloat(), json.get("height").getAsFloat());
        if (json.has("r"))
            c.setColor(json.get("r").getAsFloat(), json.get("g").getAsFloat(),
                    json.get("b").getAsFloat(), json.get("a").getAsFloat());
        if (json.has("layer")) c.setLayer(json.get("layer").getAsInt());
        return c;
    }
}
