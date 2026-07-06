package com.jvengine.core.physics2d;

import com.jvengine.core.ecs.Scene;
import com.jvengine.core.ecs.TransformComponent;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Physics2DSystemTest {

    @Test
    void gravity_appliesDownwardVelocity() {
        Scene scene = new Scene();
        Physics2DSystem physics = new Physics2DSystem(-10f);

        int e = scene.createEntity();
        TransformComponent tc = new TransformComponent();
        tc.setPosition(0, 10, 0);
        scene.addComponent(e, tc);
        RigidBody2DComponent rb = new RigidBody2DComponent();
        scene.addComponent(e, rb);

        physics.update(scene, 1f);

        assertTrue(rb.velocity().y < 0, "Velocity should be negative after gravity");
        assertTrue(tc.position().y < 10, "Position should decrease");
    }

    @Test
    void kinematic_notAffectedByGravity() {
        Scene scene = new Scene();
        Physics2DSystem physics = new Physics2DSystem(-10f);

        int e = scene.createEntity();
        TransformComponent tc = new TransformComponent();
        tc.setPosition(0, 5, 0);
        scene.addComponent(e, tc);
        RigidBody2DComponent rb = new RigidBody2DComponent();
        rb.setKinematic(true);
        scene.addComponent(e, rb);

        physics.update(scene, 1f);

        assertEquals(5f, tc.position().y, 0.001f);
        assertEquals(0f, rb.velocity().y, 0.001f);
    }

    @Test
    void collision_dynamicVsKinematic_resolves() {
        Scene scene = new Scene();
        Physics2DSystem physics = new Physics2DSystem(0);

        int dynamic = scene.createEntity();
        TransformComponent dtc = new TransformComponent();
        dtc.setPosition(0, 0.5f, 0);
        scene.addComponent(dynamic, dtc);
        RigidBody2DComponent drb = new RigidBody2DComponent();
        scene.addComponent(dynamic, drb);
        BoxCollider2DComponent dbc = new BoxCollider2DComponent();
        dbc.setSize(0.5f, 0.5f);
        scene.addComponent(dynamic, dbc);

        int kinematic = scene.createEntity();
        TransformComponent ktc = new TransformComponent();
        ktc.setPosition(0, 0, 0);
        scene.addComponent(kinematic, ktc);
        RigidBody2DComponent krb = new RigidBody2DComponent();
        krb.setKinematic(true);
        scene.addComponent(kinematic, krb);
        BoxCollider2DComponent kbc = new BoxCollider2DComponent();
        kbc.setSize(5f, 0.5f);
        scene.addComponent(kinematic, kbc);

        physics.update(scene, 0.016f);

        assertTrue(dtc.position().y >= 0.5f,
                "Dynamic entity should be pushed out of kinematic");
    }

    @Test
    void collisionEvents_enterAndExit() {
        Scene scene = new Scene();
        Physics2DSystem physics = new Physics2DSystem(0);

        int a = scene.createEntity();
        TransformComponent ta = new TransformComponent();
        ta.setPosition(0, 0, 0);
        scene.addComponent(a, ta);
        BoxCollider2DComponent ca = new BoxCollider2DComponent();
        ca.setSize(1f, 1f);
        ca.setTrigger(true);
        scene.addComponent(a, ca);

        int b = scene.createEntity();
        TransformComponent tb = new TransformComponent();
        tb.setPosition(0.5f, 0, 0);
        scene.addComponent(b, tb);
        BoxCollider2DComponent cb = new BoxCollider2DComponent();
        cb.setSize(1f, 1f);
        cb.setTrigger(true);
        scene.addComponent(b, cb);

        physics.update(scene, 0.016f);
        assertFalse(physics.frameEvents().isEmpty(), "Should have ENTER event");
        assertEquals(CollisionEvent.Type.ENTER, physics.frameEvents().getFirst().type());

        tb.setPosition(100, 0, 0);
        physics.update(scene, 0.016f);
        boolean hasExit = physics.frameEvents().stream()
                .anyMatch(e -> e.type() == CollisionEvent.Type.EXIT);
        assertTrue(hasExit, "Should have EXIT event when separated");
    }
}
