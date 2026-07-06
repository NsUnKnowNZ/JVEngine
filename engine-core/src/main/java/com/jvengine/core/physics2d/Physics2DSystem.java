package com.jvengine.core.physics2d;

import com.jvengine.core.ecs.*;

import java.util.*;

public final class Physics2DSystem implements GameSystem {

    private float gravity = -20f;
    private final Set<Long> activePairs = new HashSet<>();
    private final List<CollisionEvent> frameEvents = new ArrayList<>();

    public Physics2DSystem() {}

    public Physics2DSystem(float gravity) {
        this.gravity = gravity;
    }

    public float gravity() { return gravity; }
    public void setGravity(float gravity) { this.gravity = gravity; }
    public List<CollisionEvent> frameEvents() { return Collections.unmodifiableList(frameEvents); }

    @Override
    public void update(Scene scene, float deltaTime) {
        ComponentStore<RigidBody2DComponent> bodies = scene.componentStore(RigidBody2DComponent.class);
        ComponentStore<TransformComponent> transforms = scene.componentStore(TransformComponent.class);
        ComponentStore<BoxCollider2DComponent> colliders = scene.componentStore(BoxCollider2DComponent.class);

        for (int entity : bodies.entities()) {
            RigidBody2DComponent rb = bodies.get(entity);
            TransformComponent tc = transforms.get(entity);
            if (tc == null || rb.isKinematic()) continue;

            rb.velocity().y += gravity * rb.gravityScale() * deltaTime;

            tc.position().x += rb.velocity().x * deltaTime;
            tc.position().y += rb.velocity().y * deltaTime;
            tc.markDirty();
        }

        resolveCollisions(bodies, transforms, colliders);
    }

    private void resolveCollisions(ComponentStore<RigidBody2DComponent> bodies,
                                   ComponentStore<TransformComponent> transforms,
                                   ComponentStore<BoxCollider2DComponent> colliders) {
        List<Integer> colliderEntities = new ArrayList<>(colliders.entities());
        int count = colliderEntities.size();

        for (int entity : bodies.entities()) {
            RigidBody2DComponent rb = bodies.get(entity);
            if (rb.isKinematic()) continue;
            rb.setGrounded(false);
        }

        frameEvents.clear();
        Set<Long> currentPairs = new HashSet<>();

        for (int i = 0; i < count; i++) {
            int a = colliderEntities.get(i);
            TransformComponent ta = transforms.get(a);
            BoxCollider2DComponent ca = colliders.get(a);
            if (ta == null) continue;

            for (int j = i + 1; j < count; j++) {
                int b = colliderEntities.get(j);
                TransformComponent tb = transforms.get(b);
                BoxCollider2DComponent cb = colliders.get(b);
                if (tb == null) continue;

                float ax = ta.position().x + ca.offsetX();
                float ay = ta.position().y + ca.offsetY();
                float bx = tb.position().x + cb.offsetX();
                float by = tb.position().y + cb.offsetY();

                float overlapX = (ca.halfWidth() + cb.halfWidth()) - Math.abs(ax - bx);
                float overlapY = (ca.halfHeight() + cb.halfHeight()) - Math.abs(ay - by);

                boolean overlapping = overlapX > 0 && overlapY > 0;
                long pairKey = pairKey(a, b);

                if (overlapping) {
                    currentPairs.add(pairKey);
                    if (!activePairs.contains(pairKey)) {
                        frameEvents.add(new CollisionEvent(a, b, CollisionEvent.Type.ENTER));
                    }
                }

                if (ca.isTrigger() || cb.isTrigger()) continue;
                if (!overlapping) continue;

                RigidBody2DComponent rbA = bodies.get(a);
                RigidBody2DComponent rbB = bodies.get(b);

                boolean aStatic = rbA == null || rbA.isKinematic();
                boolean bStatic = rbB == null || rbB.isKinematic();
                if (aStatic && bStatic) continue;

                if (overlapY < overlapX) {
                    float sign = (ay < by) ? -1f : 1f;
                    if (!aStatic && bStatic) {
                        ta.position().y += sign * overlapY;
                        ta.markDirty();
                        if (sign > 0 && rbA != null) {
                            if (rbA.velocity().y < 0) rbA.velocity().y = 0;
                            rbA.setGrounded(true);
                        }
                    } else if (aStatic) {
                        tb.position().y -= sign * overlapY;
                        tb.markDirty();
                        if (sign < 0 && rbB != null) {
                            if (rbB.velocity().y < 0) rbB.velocity().y = 0;
                            rbB.setGrounded(true);
                        }
                    } else {
                        float half = overlapY * 0.5f;
                        ta.position().y += sign * half;
                        tb.position().y -= sign * half;
                        ta.markDirty();
                        tb.markDirty();
                    }
                } else {
                    float sign = (ax < bx) ? -1f : 1f;
                    if (!aStatic && bStatic) {
                        ta.position().x += sign * overlapX;
                        ta.markDirty();
                        if (rbA != null) rbA.velocity().x = 0;
                    } else if (aStatic) {
                        tb.position().x -= sign * overlapX;
                        tb.markDirty();
                        if (rbB != null) rbB.velocity().x = 0;
                    } else {
                        float half = overlapX * 0.5f;
                        ta.position().x += sign * half;
                        tb.position().x -= sign * half;
                        ta.markDirty();
                        tb.markDirty();
                    }
                }
            }
        }

        for (long key : activePairs) {
            if (!currentPairs.contains(key)) {
                int a = (int) (key >>> 32);
                int b = (int) key;
                frameEvents.add(new CollisionEvent(a, b, CollisionEvent.Type.EXIT));
            }
        }

        activePairs.clear();
        activePairs.addAll(currentPairs);
    }

    private static long pairKey(int a, int b) {
        int lo = Math.min(a, b);
        int hi = Math.max(a, b);
        return ((long) lo << 32) | (hi & 0xFFFFFFFFL);
    }
}
