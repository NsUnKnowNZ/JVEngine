package com.jvengine.core.serialization;

import com.google.gson.JsonObject;
import com.jvengine.core.ecs.Component;

public interface ComponentAdapter<T extends Component> {

    String componentType();

    Class<T> componentClass();

    JsonObject toJson(T component);

    T fromJson(JsonObject json);
}
