package com.jvengine.core.ecs;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TransformSystemTest {

    @Test
    void rootEntity_worldEqualsLocal() {
        Scene scene = new Scene();
        int e = scene.createEntity();
        TransformComponent tc = new TransformComponent();
        tc.setPosition(1, 2, 3);
        scene.addComponent(e, tc);

        TransformSystem system = new TransformSystem();
        system.update(scene, 0);

        assertEquals(1, tc.worldMatrix().m30(), 0.001f);
        assertEquals(2, tc.worldMatrix().m31(), 0.001f);
        assertEquals(3, tc.worldMatrix().m32(), 0.001f);
    }

    @Test
    void childEntity_worldCombinesParent() {
        Scene scene = new Scene();
        int parent = scene.createEntity();
        int child = scene.createEntity();
        scene.setParent(child, parent);

        TransformComponent parentTc = new TransformComponent();
        parentTc.setPosition(10, 0, 0);
        scene.addComponent(parent, parentTc);

        TransformComponent childTc = new TransformComponent();
        childTc.setPosition(5, 0, 0);
        scene.addComponent(child, childTc);

        TransformSystem system = new TransformSystem();
        system.update(scene, 0);

        assertEquals(15, childTc.worldMatrix().m30(), 0.001f);
    }
}
