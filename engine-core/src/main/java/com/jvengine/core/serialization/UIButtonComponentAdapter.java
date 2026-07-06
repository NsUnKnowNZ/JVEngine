package com.jvengine.core.serialization;

import com.google.gson.JsonObject;
import com.jvengine.core.ui.UIButtonComponent;

public final class UIButtonComponentAdapter implements ComponentAdapter<UIButtonComponent> {

    @Override
    public String componentType() { return "UIButton"; }

    @Override
    public Class<UIButtonComponent> componentClass() { return UIButtonComponent.class; }

    @Override
    public JsonObject toJson(UIButtonComponent c) {
        JsonObject obj = new JsonObject();
        obj.addProperty("label", c.label());
        obj.addProperty("x", c.x());
        obj.addProperty("y", c.y());
        obj.addProperty("width", c.width());
        obj.addProperty("height", c.height());
        obj.addProperty("fontSize", c.fontSize());
        obj.addProperty("layer", c.layer());
        return obj;
    }

    @Override
    public UIButtonComponent fromJson(JsonObject json) {
        UIButtonComponent c = new UIButtonComponent();
        if (json.has("label")) c.setLabel(json.get("label").getAsString());
        if (json.has("x"))
            c.setRect(json.get("x").getAsFloat(), json.get("y").getAsFloat(),
                    json.get("width").getAsFloat(), json.get("height").getAsFloat());
        if (json.has("fontSize")) c.setFontSize(json.get("fontSize").getAsFloat());
        if (json.has("layer")) c.setLayer(json.get("layer").getAsInt());
        return c;
    }
}
