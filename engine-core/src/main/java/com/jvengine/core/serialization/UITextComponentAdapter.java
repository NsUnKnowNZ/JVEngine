package com.jvengine.core.serialization;

import com.google.gson.JsonObject;
import com.jvengine.core.ui.UITextComponent;

public final class UITextComponentAdapter implements ComponentAdapter<UITextComponent> {

    @Override
    public String componentType() { return "UIText"; }

    @Override
    public Class<UITextComponent> componentClass() { return UITextComponent.class; }

    @Override
    public JsonObject toJson(UITextComponent c) {
        JsonObject obj = new JsonObject();
        obj.addProperty("text", c.text());
        obj.addProperty("x", c.x());
        obj.addProperty("y", c.y());
        obj.addProperty("fontSize", c.fontSize());
        obj.addProperty("r", c.r());
        obj.addProperty("g", c.g());
        obj.addProperty("b", c.b());
        obj.addProperty("a", c.a());
        obj.addProperty("layer", c.layer());
        return obj;
    }

    @Override
    public UITextComponent fromJson(JsonObject json) {
        UITextComponent c = new UITextComponent();
        if (json.has("text")) c.setText(json.get("text").getAsString());
        if (json.has("x")) c.setPosition(json.get("x").getAsFloat(), json.get("y").getAsFloat());
        if (json.has("fontSize")) c.setFontSize(json.get("fontSize").getAsFloat());
        if (json.has("r"))
            c.setColor(json.get("r").getAsFloat(), json.get("g").getAsFloat(),
                    json.get("b").getAsFloat(), json.get("a").getAsFloat());
        if (json.has("layer")) c.setLayer(json.get("layer").getAsInt());
        return c;
    }
}
