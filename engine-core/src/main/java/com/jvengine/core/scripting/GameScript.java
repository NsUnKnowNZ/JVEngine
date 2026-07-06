package com.jvengine.core.scripting;

import com.jvengine.core.Logger;
import com.jvengine.core.Window;
import com.jvengine.core.animation.AnimationComponent;
import com.jvengine.core.audio.AudioManager;
import com.jvengine.core.audio.AudioSourceComponent;
import com.jvengine.core.ecs.Component;
import com.jvengine.core.ecs.NameComponent;
import com.jvengine.core.ecs.Scene;
import com.jvengine.core.ecs.SceneManager;
import com.jvengine.core.ecs.TransformComponent;
import com.jvengine.core.particles.ParticleEmitterComponent;
import com.jvengine.core.physics2d.BoxCollider2DComponent;
import com.jvengine.core.physics2d.Raycast2D;
import com.jvengine.core.physics2d.RigidBody2DComponent;
import com.jvengine.core.ui.UIButtonComponent;
import com.jvengine.core.ui.UITextComponent;

public abstract class GameScript {

    private int entity;
    private Scene scene;
    private Window window;
    private AudioManager audioManager;
    private SceneManager sceneManager;
    private Logger log;
    private boolean started;

    final void bind(int entity, Scene scene, Window window) {
        this.entity = entity;
        this.scene = scene;
        this.window = window;
        this.log = Logger.create(getClass());
    }

    final void setAudioManager(AudioManager audioManager) {
        this.audioManager = audioManager;
    }

    final void setSceneManager(SceneManager sceneManager) {
        this.sceneManager = sceneManager;
    }

    public void onStart() {}

    public void onUpdate(float deltaTime) {}

    public void onDestroy() {}

    public void onCollisionEnter(int otherEntity) {}

    public void onCollisionExit(int otherEntity) {}

    public void onTriggerEnter(int otherEntity) {}

    public void onTriggerExit(int otherEntity) {}

    protected final int entity() {
        return entity;
    }

    protected final Scene scene() {
        return scene;
    }

    protected final TransformComponent transform() {
        return scene.getComponent(entity, TransformComponent.class);
    }

    protected final <T extends Component> T getComponent(Class<T> type) {
        return scene.getComponent(entity, type);
    }

    protected final boolean isKeyPressed(int key) {
        return window != null && window.isKeyPressed(key);
    }

    protected final boolean isMouseButtonPressed(int button) {
        return window != null && window.isMouseButtonPressed(button);
    }

    protected final double mouseX() {
        return window != null ? window.getMouseX() : 0;
    }

    protected final double mouseY() {
        return window != null ? window.getMouseY() : 0;
    }

    protected final String entityName() {
        NameComponent nc = scene.getComponent(entity, NameComponent.class);
        return nc != null ? nc.name() : "Entity#" + entity;
    }

    protected final RigidBody2DComponent rigidBody2D() {
        return scene.getComponent(entity, RigidBody2DComponent.class);
    }

    protected final BoxCollider2DComponent boxCollider2D() {
        return scene.getComponent(entity, BoxCollider2DComponent.class);
    }

    protected final AudioSourceComponent audioSource() {
        return scene.getComponent(entity, AudioSourceComponent.class);
    }

    protected final AnimationComponent animation() {
        return scene.getComponent(entity, AnimationComponent.class);
    }

    protected final ParticleEmitterComponent particleEmitter() {
        return scene.getComponent(entity, ParticleEmitterComponent.class);
    }

    protected final UIButtonComponent findButton(String entityName) {
        int e = scene.findEntity(entityName);
        return e != 0 ? scene.getComponent(e, UIButtonComponent.class) : null;
    }

    protected final UITextComponent findUIText(String entityName) {
        int e = scene.findEntity(entityName);
        return e != 0 ? scene.getComponent(e, UITextComponent.class) : null;
    }

    protected final void playSound(String clipName) {
        if (audioManager != null) audioManager.playOneShot(clipName);
    }

    protected final void playSound(String clipName, float volume, float pitch) {
        if (audioManager != null) audioManager.playOneShot(clipName, volume, pitch);
    }

    protected final Raycast2D.Hit raycast(float originX, float originY,
                                           float dirX, float dirY, float maxDistance) {
        return Raycast2D.cast(scene, originX, originY, dirX, dirY, maxDistance);
    }

    protected final void loadScene(String sceneId) {
        if (sceneManager != null) {
            sceneManager.requestLoadScene(sceneId);
        } else {
            log.warn("loadScene called but no SceneManager is set");
        }
    }

    protected final void reloadCurrentScene() {
        if (sceneManager != null) {
            sceneManager.requestReloadCurrentScene();
        } else {
            log.warn("reloadCurrentScene called but no SceneManager is set");
        }
    }

    protected final void loadSceneByName(String displayName) {
        if (sceneManager != null) {
            String id = sceneManager.findSceneIdByName(displayName);
            if (id != null) {
                sceneManager.requestLoadScene(id);
            } else {
                log.warn("Scene not found: {}", displayName);
            }
        }
    }

    protected final void log(String message) {
        log.info("[{}] {}", entityName(), message);
    }

    boolean isStarted() { return started; }
    void markStarted() { started = true; }
}
