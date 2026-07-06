package com.jvengine.core.scripting;

import com.jvengine.core.Logger;
import com.jvengine.core.Window;
import com.jvengine.core.audio.AudioManager;
import com.jvengine.core.ecs.*;
import com.jvengine.core.physics2d.BoxCollider2DComponent;
import com.jvengine.core.physics2d.CollisionEvent;
import com.jvengine.core.physics2d.Physics2DSystem;

import java.util.List;

public final class ScriptSystem implements GameSystem {

    private static final Logger LOG = Logger.create(ScriptSystem.class);

    private final Window window;
    private ClassLoader scriptClassLoader;
    private Physics2DSystem physics;
    private AudioManager audioManager;

    public ScriptSystem(Window window) {
        this.window = window;
    }

    public void setScriptClassLoader(ClassLoader classLoader) {
        this.scriptClassLoader = classLoader;
    }

    public void setPhysics(Physics2DSystem physics) {
        this.physics = physics;
    }

    public void setAudioManager(AudioManager audioManager) {
        this.audioManager = audioManager;
    }

    @Override
    public void update(Scene scene, float deltaTime) {
        ComponentStore<ScriptComponent> scripts = scene.componentStore(ScriptComponent.class);

        for (int entity : scripts.entities()) {
            ScriptComponent sc = scripts.get(entity);
            if (sc.error() != null) continue;

            if (sc.instance() == null) {
                instantiate(sc, entity, scene);
            }

            GameScript instance = sc.instance();
            if (instance == null) continue;

            try {
                if (!instance.isStarted()) {
                    instance.onStart();
                    instance.markStarted();
                }
                instance.onUpdate(deltaTime);
            } catch (Exception e) {
                LOG.error("Script error in '{}' on entity {}: {}",
                        sc.scriptClassName(), entity, e.getMessage());
                sc.setError(e.getMessage());
            }
        }

        if (physics != null) {
            dispatchCollisionEvents(scene, scripts);
        }
    }

    private void dispatchCollisionEvents(Scene scene, ComponentStore<ScriptComponent> scripts) {
        ComponentStore<BoxCollider2DComponent> colliders =
                scene.componentStore(BoxCollider2DComponent.class);
        List<CollisionEvent> events = physics.frameEvents();

        for (CollisionEvent event : events) {
            boolean aTrigger = false, bTrigger = false;
            BoxCollider2DComponent ca = colliders.get(event.entityA());
            BoxCollider2DComponent cb = colliders.get(event.entityB());
            if (ca != null) aTrigger = ca.isTrigger();
            if (cb != null) bTrigger = cb.isTrigger();
            boolean isTrigger = aTrigger || bTrigger;

            dispatchToEntity(scripts, event.entityA(), event.entityB(), event.type(), isTrigger);
            dispatchToEntity(scripts, event.entityB(), event.entityA(), event.type(), isTrigger);
        }
    }

    private void dispatchToEntity(ComponentStore<ScriptComponent> scripts,
                                  int entity, int other,
                                  CollisionEvent.Type type, boolean isTrigger) {
        ScriptComponent sc = scripts.get(entity);
        if (sc == null || sc.instance() == null || sc.error() != null) return;

        try {
            if (isTrigger) {
                if (type == CollisionEvent.Type.ENTER) sc.instance().onTriggerEnter(other);
                else sc.instance().onTriggerExit(other);
            } else {
                if (type == CollisionEvent.Type.ENTER) sc.instance().onCollisionEnter(other);
                else sc.instance().onCollisionExit(other);
            }
        } catch (Exception e) {
            LOG.error("Collision callback error in '{}' on entity {}: {}",
                    sc.scriptClassName(), entity, e.getMessage());
            sc.setError(e.getMessage());
        }
    }

    private void instantiate(ScriptComponent sc, int entity, Scene scene) {
        if (scriptClassLoader == null) return;

        try {
            Class<?> clazz = scriptClassLoader.loadClass(sc.scriptClassName());
            if (!GameScript.class.isAssignableFrom(clazz)) {
                sc.setError(sc.scriptClassName() + " does not extend GameScript");
                LOG.error("Script '{}' does not extend GameScript", sc.scriptClassName());
                return;
            }
            GameScript instance = (GameScript) clazz.getDeclaredConstructor().newInstance();
            instance.bind(entity, scene, window);
            if (audioManager != null) instance.setAudioManager(audioManager);
            sc.setInstance(instance);
        } catch (ClassNotFoundException e) {
            sc.setError("Class not found: " + sc.scriptClassName());
            LOG.error("Script class not found: {}", sc.scriptClassName());
        } catch (Exception e) {
            sc.setError("Failed to create: " + e.getMessage());
            LOG.error("Failed to instantiate script '{}': {}", sc.scriptClassName(), e.getMessage());
        }
    }
}
