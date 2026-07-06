package com.jvengine.core.ecs;

import com.jvengine.core.Logger;
import com.jvengine.core.physics2d.CollisionEvent;
import com.jvengine.core.physics2d.Physics2DSystem;

import java.util.List;

public final class SceneTransitionSystem implements GameSystem {

    private static final Logger LOG = Logger.create(SceneTransitionSystem.class);

    private final SceneManager sceneManager;
    private Physics2DSystem physics;

    public SceneTransitionSystem(SceneManager sceneManager) {
        this.sceneManager = sceneManager;
    }

    public void setPhysics(Physics2DSystem physics) {
        this.physics = physics;
    }

    @Override
    public void update(Scene scene, float deltaTime) {
        if (physics == null || sceneManager == null) return;

        List<CollisionEvent> events = physics.frameEvents();
        if (events.isEmpty()) return;

        ComponentStore<SceneTransitionComponent> transitions =
                scene.componentStore(SceneTransitionComponent.class);

        for (CollisionEvent event : events) {
            checkTransition(transitions, event.entityA(), event);
            checkTransition(transitions, event.entityB(), event);
        }
    }

    private void checkTransition(ComponentStore<SceneTransitionComponent> transitions,
                                 int entity, CollisionEvent event) {
        SceneTransitionComponent tc = transitions.get(entity);
        if (tc == null || tc.targetSceneId().isEmpty()) return;

        boolean shouldTransition = switch (tc.triggerMode()) {
            case "ON_TRIGGER_ENTER" -> event.type() == CollisionEvent.Type.ENTER;
            case "ON_TRIGGER_EXIT" -> event.type() == CollisionEvent.Type.EXIT;
            case "ON_COLLISION_ENTER" -> event.type() == CollisionEvent.Type.ENTER;
            case "ON_COLLISION_EXIT" -> event.type() == CollisionEvent.Type.EXIT;
            default -> false;
        };

        if (shouldTransition) {
            LOG.info("Scene transition triggered -> {}", tc.targetSceneId());
            sceneManager.requestLoadScene(tc.targetSceneId());
        }
    }
}
