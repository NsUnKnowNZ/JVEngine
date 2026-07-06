package com.jvengine.core.ecs;

import org.junit.jupiter.api.Test;
import java.util.ArrayList;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class SceneTest {

    @Test
    void createEntity_assignsUniqueIds() {
        Scene scene = new Scene();
        int e1 = scene.createEntity();
        int e2 = scene.createEntity();
        assertNotEquals(e1, e2);
        assertTrue(scene.entityExists(e1));
        assertTrue(scene.entityExists(e2));
        assertEquals(2, scene.entityCount());
    }

    @Test
    void createEntityWithName_addsNameComponent() {
        Scene scene = new Scene();
        int e = scene.createEntity("TestEntity");
        NameComponent nc = scene.getComponent(e, NameComponent.class);
        assertNotNull(nc);
        assertEquals("TestEntity", nc.name());
    }

    @Test
    void destroyEntity_removesEntityAndComponents() {
        Scene scene = new Scene();
        int e = scene.createEntity("ToDelete");
        scene.addComponent(e, new TransformComponent());
        scene.destroyEntity(e);
        assertFalse(scene.entityExists(e));
        assertEquals(0, scene.entityCount());
    }

    @Test
    void destroyEntity_removesChildren() {
        Scene scene = new Scene();
        int parent = scene.createEntity("Parent");
        int child = scene.createEntity("Child");
        scene.setParent(child, parent);
        scene.destroyEntity(parent);
        assertFalse(scene.entityExists(parent));
        assertFalse(scene.entityExists(child));
    }

    @Test
    void addComponent_retrievable() {
        Scene scene = new Scene();
        int e = scene.createEntity();
        TransformComponent tc = new TransformComponent();
        tc.setPosition(1, 2, 3);
        scene.addComponent(e, tc);
        TransformComponent got = scene.getComponent(e, TransformComponent.class);
        assertSame(tc, got);
        assertEquals(1f, got.position().x);
    }

    @Test
    void addComponent_nonExistentEntityThrows() {
        Scene scene = new Scene();
        assertThrows(IllegalArgumentException.class,
                () -> scene.addComponent(999, new TransformComponent()));
    }

    @Test
    void hasComponent_returnsTrueForExisting() {
        Scene scene = new Scene();
        int e = scene.createEntity();
        scene.addComponent(e, new TransformComponent());
        assertTrue(scene.hasComponent(e, TransformComponent.class));
        assertFalse(scene.hasComponent(e, NameComponent.class));
    }

    @Test
    void removeComponent_removes() {
        Scene scene = new Scene();
        int e = scene.createEntity();
        scene.addComponent(e, new TransformComponent());
        scene.removeComponent(e, TransformComponent.class);
        assertFalse(scene.hasComponent(e, TransformComponent.class));
    }

    @Test
    void entitiesWith_multiComponentQuery() {
        Scene scene = new Scene();
        int e1 = scene.createEntity();
        int e2 = scene.createEntity();
        scene.addComponent(e1, new TransformComponent());
        scene.addComponent(e1, new NameComponent("A"));
        scene.addComponent(e2, new TransformComponent());

        var both = scene.entitiesWith(TransformComponent.class, NameComponent.class);
        assertEquals(1, both.size());
        assertTrue(both.contains(e1));
    }

    @Test
    void entitiesWith_noTypes_returnsAll() {
        Scene scene = new Scene();
        scene.createEntity();
        scene.createEntity();
        assertEquals(2, scene.entitiesWith().size());
    }

    @Test
    void parentChild_hierarchy() {
        Scene scene = new Scene();
        int parent = scene.createEntity();
        int child = scene.createEntity();
        scene.setParent(child, parent);
        assertEquals(parent, scene.getParent(child));
        assertTrue(scene.getChildren(parent).contains(child));
    }

    @Test
    void setParent_zero_detaches() {
        Scene scene = new Scene();
        int parent = scene.createEntity();
        int child = scene.createEntity();
        scene.setParent(child, parent);
        scene.setParent(child, 0);
        assertEquals(0, scene.getParent(child));
        assertFalse(scene.getChildren(parent).contains(child));
    }

    @Test
    void findEntity_byName() {
        Scene scene = new Scene();
        int e = scene.createEntity("Target");
        scene.createEntity("Other");
        assertEquals(e, scene.findEntity("Target"));
        assertEquals(0, scene.findEntity("Nonexistent"));
    }

    @Test
    void addSystem_runsOnUpdate() {
        Scene scene = new Scene();
        boolean[] ran = {false};
        scene.addSystem((s, dt) -> ran[0] = true);
        scene.update(0.016f);
        assertTrue(ran[0]);
    }

    @Test
    void destroyListener_calledBeforeRemoval() {
        Scene scene = new Scene();
        int e = scene.createEntity("Listener");
        scene.addComponent(e, new TransformComponent());

        int[] notifiedEntity = {0};
        boolean[] hadComponent = {false};
        scene.addDestroyListener(entity -> {
            notifiedEntity[0] = entity;
            hadComponent[0] = scene.hasComponent(entity, TransformComponent.class);
        });

        scene.destroyEntity(e);

        assertEquals(e, notifiedEntity[0], "Listener should be notified with correct entity");
        assertTrue(hadComponent[0], "Components should still exist during listener call");
        assertFalse(scene.entityExists(e), "Entity should be gone after destroy");
    }

    @Test
    void destroyListener_calledForChildren() {
        Scene scene = new Scene();
        int parent = scene.createEntity("Parent");
        int child = scene.createEntity("Child");
        scene.setParent(child, parent);

        List<Integer> destroyed = new ArrayList<>();
        scene.addDestroyListener(destroyed::add);

        scene.destroyEntity(parent);

        assertEquals(2, destroyed.size(), "Both parent and child should trigger listener");
        assertTrue(destroyed.contains(child));
        assertTrue(destroyed.contains(parent));
    }
}
