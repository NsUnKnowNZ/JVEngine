package com.jvengine.core.ecs;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

public final class ComponentStore<T extends Component> {

    private final Map<Integer, T> components = new HashMap<>();

    public void add(int entity, T component) {
        components.put(entity, component);
    }

    public T get(int entity) {
        return components.get(entity);
    }

    public boolean has(int entity) {
        return components.containsKey(entity);
    }

    public void remove(int entity) {
        components.remove(entity);
    }

    public Set<Integer> entities() {
        return Collections.unmodifiableSet(components.keySet());
    }

    public int size() {
        return components.size();
    }
}
