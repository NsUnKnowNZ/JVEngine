package com.jvengine.core.ecs;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ComponentStoreTest {

    @Test
    void addAndGet() {
        ComponentStore<TransformComponent> store = new ComponentStore<>();
        TransformComponent tc = new TransformComponent();
        store.add(1, tc);
        assertSame(tc, store.get(1));
        assertTrue(store.has(1));
        assertEquals(1, store.size());
    }

    @Test
    void get_missingEntity_returnsNull() {
        ComponentStore<TransformComponent> store = new ComponentStore<>();
        assertNull(store.get(999));
        assertFalse(store.has(999));
    }

    @Test
    void remove_deletesComponent() {
        ComponentStore<TransformComponent> store = new ComponentStore<>();
        store.add(1, new TransformComponent());
        store.remove(1);
        assertFalse(store.has(1));
        assertEquals(0, store.size());
    }

    @Test
    void entities_returnsCorrectSet() {
        ComponentStore<TransformComponent> store = new ComponentStore<>();
        store.add(1, new TransformComponent());
        store.add(2, new TransformComponent());
        assertEquals(2, store.entities().size());
        assertTrue(store.entities().contains(1));
        assertTrue(store.entities().contains(2));
    }

    @Test
    void add_overwritesPrevious() {
        ComponentStore<TransformComponent> store = new ComponentStore<>();
        TransformComponent tc1 = new TransformComponent();
        TransformComponent tc2 = new TransformComponent();
        tc2.setPosition(5, 0, 0);
        store.add(1, tc1);
        store.add(1, tc2);
        assertSame(tc2, store.get(1));
        assertEquals(1, store.size());
    }
}
