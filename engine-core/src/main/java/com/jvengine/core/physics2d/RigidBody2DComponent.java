package com.jvengine.core.physics2d;

import com.jvengine.core.ecs.Component;
import org.joml.Vector2f;

public final class RigidBody2DComponent implements Component {

    private final Vector2f velocity = new Vector2f();
    private float gravityScale = 1f;
    private boolean kinematic;
    private boolean grounded;

    public Vector2f velocity() { return velocity; }

    public float gravityScale() { return gravityScale; }
    public RigidBody2DComponent setGravityScale(float scale) {
        this.gravityScale = scale;
        return this;
    }

    public boolean isKinematic() { return kinematic; }
    public RigidBody2DComponent setKinematic(boolean kinematic) {
        this.kinematic = kinematic;
        return this;
    }

    public boolean isGrounded() { return grounded; }
    public void setGrounded(boolean grounded) { this.grounded = grounded; }
}
