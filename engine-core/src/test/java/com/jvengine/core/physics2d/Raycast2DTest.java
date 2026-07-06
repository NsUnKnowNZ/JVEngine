package com.jvengine.core.physics2d;

import com.jvengine.core.ecs.Scene;
import com.jvengine.core.ecs.TransformComponent;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Raycast2DTest {

    @Test
    void cast_hitsCollider() {
        Scene scene = new Scene();
        int e = scene.createEntity();
        TransformComponent tc = new TransformComponent();
        tc.setPosition(5, 0, 0);
        scene.addComponent(e, tc);
        BoxCollider2DComponent bc = new BoxCollider2DComponent();
        bc.setSize(1, 1);
        scene.addComponent(e, bc);

        Raycast2D.Hit hit = Raycast2D.cast(scene, 0, 0, 1, 0, 100);
        assertNotNull(hit, "Should hit the collider");
        assertEquals(e, hit.entity());
        assertTrue(hit.distance() > 0);
    }

    @Test
    void cast_missesWhenOutOfRange() {
        Scene scene = new Scene();
        int e = scene.createEntity();
        TransformComponent tc = new TransformComponent();
        tc.setPosition(5, 0, 0);
        scene.addComponent(e, tc);
        BoxCollider2DComponent bc = new BoxCollider2DComponent();
        bc.setSize(1, 1);
        scene.addComponent(e, bc);

        Raycast2D.Hit hit = Raycast2D.cast(scene, 0, 0, 1, 0, 2);
        assertNull(hit, "Should miss — target at distance 5, max 2");
    }

    @Test
    void cast_missesWrongDirection() {
        Scene scene = new Scene();
        int e = scene.createEntity();
        TransformComponent tc = new TransformComponent();
        tc.setPosition(5, 0, 0);
        scene.addComponent(e, tc);
        BoxCollider2DComponent bc = new BoxCollider2DComponent();
        bc.setSize(1, 1);
        scene.addComponent(e, bc);

        Raycast2D.Hit hit = Raycast2D.cast(scene, 0, 0, -1, 0, 100);
        assertNull(hit, "Should miss — ray going in opposite direction");
    }
}
