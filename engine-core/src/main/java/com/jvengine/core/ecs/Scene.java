package com.jvengine.core.ecs;

import com.jvengine.core.profiler.Profiler;

import java.util.*;

public final class Scene {

    @FunctionalInterface
    public interface DestroyListener {
        void onEntityDestroyed(int entity);
    }

    private int nextEntityId = 1;
    private final Set<Integer> entities = new LinkedHashSet<>();
    private final Map<Class<? extends Component>, ComponentStore<?>> stores = new HashMap<>();
    private final Map<Integer, Integer> parentMap = new HashMap<>();
    private final Map<Integer, List<Integer>> childrenMap = new HashMap<>();
    private final List<GameSystem> systems = new ArrayList<>();
    private final List<DestroyListener> destroyListeners = new ArrayList<>();

    public int createEntity() {
        int id = nextEntityId++;
        entities.add(id);
        return id;
    }

    public int createEntity(String name) {
        int id = createEntity();
        addComponent(id, new NameComponent(name));
        return id;
    }

    public void addDestroyListener(DestroyListener listener) {
        destroyListeners.add(listener);
    }

    public void destroyEntity(int entity) {
        for (int child : new ArrayList<>(getChildren(entity))) {
            destroyEntity(child);
        }

        for (DestroyListener listener : destroyListeners) {
            try {
                listener.onEntityDestroyed(entity);
            } catch (Exception ignored) {}
        }

        setParent(entity, 0);

        for (ComponentStore<?> store : stores.values()) {
            store.remove(entity);
        }

        entities.remove(entity);
    }

    public boolean entityExists(int entity) {
        return entities.contains(entity);
    }

    @SuppressWarnings("unchecked")
    public <T extends Component> void addComponent(int entity, T component) {
        if (!entities.contains(entity)) {
            throw new IllegalArgumentException("Entity does not exist: " + entity);
        }
        Class<T> type = (Class<T>) component.getClass();
        getOrCreateStore(type).add(entity, component);
    }

    public <T extends Component> T getComponent(int entity, Class<T> type) {
        ComponentStore<T> store = getStoreOrNull(type);
        return store != null ? store.get(entity) : null;
    }

    public <T extends Component> boolean hasComponent(int entity, Class<T> type) {
        ComponentStore<T> store = getStoreOrNull(type);
        return store != null && store.has(entity);
    }

    public <T extends Component> void removeComponent(int entity, Class<T> type) {
        ComponentStore<T> store = getStoreOrNull(type);
        if (store != null) {
            store.remove(entity);
        }
    }

    public <T extends Component> ComponentStore<T> componentStore(Class<T> type) {
        return getOrCreateStore(type);
    }

    @SafeVarargs
    public final Set<Integer> entitiesWith(Class<? extends Component>... types) {
        if (types.length == 0) return Collections.unmodifiableSet(entities);

        ComponentStore<?> smallest = null;
        for (Class<? extends Component> type : types) {
            ComponentStore<?> store = stores.get(type);
            if (store == null || store.size() == 0) return Set.of();
            if (smallest == null || store.size() < smallest.size()) {
                smallest = store;
            }
        }

        Set<Integer> result = new LinkedHashSet<>(smallest.entities());
        for (Class<? extends Component> type : types) {
            ComponentStore<?> store = stores.get(type);
            if (store != smallest) {
                result.retainAll(store.entities());
            }
        }
        return result;
    }

    public void setParent(int child, int parent) {
        Integer oldParent = parentMap.get(child);
        if (oldParent != null) {
            List<Integer> siblings = childrenMap.get(oldParent);
            if (siblings != null) siblings.remove(Integer.valueOf(child));
        }

        if (parent == 0) {
            parentMap.remove(child);
        } else {
            parentMap.put(child, parent);
            childrenMap.computeIfAbsent(parent, k -> new ArrayList<>()).add(child);
        }
    }

    public int getParent(int entity) {
        return parentMap.getOrDefault(entity, 0);
    }

    public List<Integer> getChildren(int entity) {
        return childrenMap.getOrDefault(entity, List.of());
    }

    public void addSystem(GameSystem system) {
        systems.add(system);
    }

    public void update(float deltaTime) {
        Profiler profiler = Profiler.get();
        for (GameSystem system : systems) {
            String name = system.getClass().getSimpleName();
            profiler.begin(name);
            system.update(this, deltaTime);
            profiler.end(name);
        }
    }

    public Set<Integer> entities() {
        return Collections.unmodifiableSet(entities);
    }

    public int findEntity(String name) {
        ComponentStore<NameComponent> names = getStoreOrNull(NameComponent.class);
        if (names == null) return 0;
        for (int entity : names.entities()) {
            NameComponent nc = names.get(entity);
            if (nc != null && name.equals(nc.name())) return entity;
        }
        return 0;
    }

    public int entityCount() {
        return entities.size();
    }

    @SuppressWarnings("unchecked")
    private <T extends Component> ComponentStore<T> getOrCreateStore(Class<T> type) {
        return (ComponentStore<T>) stores.computeIfAbsent(type, k -> new ComponentStore<>());
    }

    @SuppressWarnings("unchecked")
    private <T extends Component> ComponentStore<T> getStoreOrNull(Class<T> type) {
        return (ComponentStore<T>) stores.get(type);
    }
}
