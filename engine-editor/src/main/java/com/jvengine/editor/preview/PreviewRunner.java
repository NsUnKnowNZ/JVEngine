package com.jvengine.editor.preview;

import com.jvengine.core.Camera;
import com.jvengine.core.EngineConfig;
import com.jvengine.core.Window;
import com.jvengine.core.animation.AnimationSystem;
import com.jvengine.core.audio.AudioClip;
import com.jvengine.core.audio.AudioManager;
import com.jvengine.core.audio.AudioSystem;
import com.jvengine.core.ecs.Scene;
import com.jvengine.core.ecs.SpriteAnimationSystem;
import com.jvengine.core.ecs.TransformComponent;
import com.jvengine.core.ecs.TransformSystem;
import com.jvengine.core.particles.ParticleSystem;
import com.jvengine.core.physics2d.Physics2DSystem;
import com.jvengine.core.plugin.PluginManager;
import com.jvengine.core.profiler.Profiler;
import com.jvengine.core.scripting.ScriptCompiler;
import com.jvengine.core.scripting.ScriptSystem;
import com.jvengine.core.serialization.*;
import com.jvengine.core.ui.UISystem;
import com.jvengine.renderer.vulkan.MeshRendererComponentAdapter;
import com.jvengine.renderer.vulkan.SpriteComponentAdapter;
import com.jvengine.renderer.vulkan.VulkanRenderer;

import java.io.IOException;
import java.net.URLClassLoader;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;

import static org.lwjgl.glfw.GLFW.*;

public final class PreviewRunner implements Runnable {

    private static final float MOVE_SPEED = 3.0f;
    private static final float LOOK_SPEED = 80.0f;

    private volatile boolean running;
    private Thread thread;
    private final Path sceneFile;
    private final Path scriptsDir;
    private final Path classesDir;
    private final Runnable onStopped;
    private final Consumer<List<String>> onScriptErrors;

    public PreviewRunner(Path sceneFile, Path scriptsDir, Path classesDir,
                         Runnable onStopped, Consumer<List<String>> onScriptErrors) {
        this.sceneFile = sceneFile;
        this.scriptsDir = scriptsDir;
        this.classesDir = classesDir;
        this.onStopped = onStopped;
        this.onScriptErrors = onScriptErrors;
    }

    public void start() {
        running = true;
        thread = new Thread(this, "JVEngine-Preview");
        thread.setDaemon(true);
        thread.start();
    }

    public void stop() {
        running = false;
    }

    @Override
    public void run() {
        Window window = null;
        VulkanRenderer renderer = null;
        AudioManager audioManager = null;
        PluginManager pluginManager = null;
        ClassLoader scriptClassLoader = null;
        try {
            ScriptCompiler.CompileResult compileResult =
                    ScriptCompiler.compile(scriptsDir, classesDir);
            scriptClassLoader = compileResult.classLoader();

            if (!compileResult.success()) {
                if (onScriptErrors != null) {
                    javafx.application.Platform.runLater(() ->
                            onScriptErrors.accept(compileResult.errors()));
                }
                return;
            }

            EngineConfig config = new EngineConfig("JVEngine Preview", 1280, 720, true);
            window = new Window(config.title(), config.width(), config.height());
            window.init();

            renderer = new VulkanRenderer(window, config);
            try {
                renderer.init();
            } catch (Exception e) {
                System.err.println("Preview failed: Vulkan is not available (" + e.getMessage() + ")");
                if (onScriptErrors != null) {
                    javafx.application.Platform.runLater(() ->
                            onScriptErrors.accept(List.of("Vulkan initialization failed: " + e.getMessage())));
                }
                return;
            }
            renderer.registerBuiltins();

            audioManager = new AudioManager();
            audioManager.init();
            audioManager.registerClip("jump", AudioClip.generateTone("jump", 440f, 0.15f, 44100));
            audioManager.registerClip("land", AudioClip.generateTone("land", 220f, 0.1f, 44100));
            audioManager.registerClip("ping", AudioClip.generateTone("ping", 880f, 0.2f, 44100));

            SceneSerializer serializer = new SceneSerializer();
            serializer.registerAdapter(new TransformComponentAdapter());
            MeshRendererComponentAdapter meshAdapter = new MeshRendererComponentAdapter(renderer);
            meshAdapter.setProjectDir(scriptsDir.getParent());
            serializer.registerAdapter(meshAdapter);
            serializer.registerAdapter(new ScriptComponentAdapter());
            SpriteComponentAdapter spriteAdapter = new SpriteComponentAdapter(renderer);
            spriteAdapter.setProjectDir(scriptsDir.getParent());
            serializer.registerAdapter(spriteAdapter);
            serializer.registerAdapter(new RigidBody2DComponentAdapter());
            serializer.registerAdapter(new BoxCollider2DComponentAdapter());
            serializer.registerAdapter(new SpriteAnimationComponentAdapter());
            serializer.registerAdapter(new AudioSourceComponentAdapter());
            serializer.registerAdapter(new AudioListenerComponentAdapter());
            serializer.registerAdapter(new AnimationComponentAdapter());
            serializer.registerAdapter(new ParticleEmitterComponentAdapter());
            serializer.registerAdapter(new UIImageComponentAdapter());
            serializer.registerAdapter(new UITextComponentAdapter());
            serializer.registerAdapter(new UIButtonComponentAdapter());
            serializer.registerAdapter(new CameraComponentAdapter());
            serializer.registerAdapter(new SceneTransitionComponentAdapter());

            Scene scene = serializer.load(sceneFile);
            scene.addSystem(new TransformSystem());

            Physics2DSystem physics = new Physics2DSystem();
            ParticleSystem particleSystem = new ParticleSystem();
            renderer.setParticleSystem(particleSystem);

            scene.addSystem(physics);
            scene.addSystem(new SpriteAnimationSystem());
            scene.addSystem(new AnimationSystem());
            scene.addSystem(particleSystem);
            scene.addSystem(new AudioSystem(audioManager));
            scene.addSystem(new UISystem(window));

            ScriptSystem scriptSystem = new ScriptSystem(window);
            scriptSystem.setScriptClassLoader(compileResult.classLoader());
            scriptSystem.setPhysics(physics);
            scriptSystem.setAudioManager(audioManager);
            scene.addSystem(scriptSystem);

            Path pluginsDir = scriptsDir.getParent().resolve("plugins");
            pluginManager = new PluginManager(pluginsDir);
            pluginManager.discoverAndLoad();
            pluginManager.allAdapters().forEach(serializer::registerAdapter);
            pluginManager.allSystems().forEach(scene::addSystem);
            pluginManager.enableAll();

            Camera camera = new Camera();
            applyCameraFromScene(camera, scene);
            double lastTime = window.getTime();

            if (compileResult.compiledCount() > 0 && onScriptErrors != null) {
                javafx.application.Platform.runLater(() ->
                        onScriptErrors.accept(List.of("Compiled " + compileResult.compiledCount() + " script(s)")));
            }

            Profiler profiler = Profiler.get();

            while (running && !window.shouldClose()) {
                profiler.beginFrame();
                window.pollEvents();

                double now = window.getTime();
                float dt = Math.min((float) (now - lastTime), 0.05f);
                lastTime = now;

                if (camera.mode() == Camera.Mode.ORTHOGRAPHIC) {
                    update2DCamera(window, camera, dt);
                } else {
                    updateCamera(window, camera, dt);
                }
                profiler.begin("Update");
                scene.update(dt);
                profiler.end("Update");
                renderer.renderFrame(scene, camera);
                profiler.endFrame();
            }
        } catch (Exception e) {
            System.err.println("Preview error: " + e.getMessage());
            e.printStackTrace();
        } finally {
            if (pluginManager != null) pluginManager.disableAll();
            if (scriptClassLoader instanceof URLClassLoader ucl) {
                try { ucl.close(); } catch (IOException ignored) {}
            }
            if (audioManager != null) audioManager.dispose();
            if (renderer != null) renderer.dispose();
            if (window != null) window.dispose();
            running = false;
            if (onStopped != null) {
                javafx.application.Platform.runLater(onStopped);
            }
        }
    }

    private void applyCameraFromScene(Camera camera, Scene scene) {
        var cameraStore = scene.componentStore(
                com.jvengine.core.ecs.CameraComponent.class);
        if (cameraStore.size() == 0) return;

        int entity = cameraStore.entities().iterator().next();
        com.jvengine.core.ecs.CameraComponent cc = cameraStore.get(entity);
        cc.applyTo(camera);

        TransformComponent tc = scene.getComponent(entity, TransformComponent.class);
        if (tc != null) {
            camera.position().set(tc.position());
        }
    }

    private void updateCamera(Window window, Camera camera, float dt) {
        float moveAmount = MOVE_SPEED * dt;
        float lookAmount = LOOK_SPEED * dt;

        if (window.isKeyPressed(GLFW_KEY_W)) camera.moveForward(moveAmount);
        if (window.isKeyPressed(GLFW_KEY_S)) camera.moveForward(-moveAmount);
        if (window.isKeyPressed(GLFW_KEY_A)) camera.moveRight(-moveAmount);
        if (window.isKeyPressed(GLFW_KEY_D)) camera.moveRight(moveAmount);
        if (window.isKeyPressed(GLFW_KEY_Q)) camera.moveUp(-moveAmount);
        if (window.isKeyPressed(GLFW_KEY_E)) camera.moveUp(moveAmount);

        if (window.isKeyPressed(GLFW_KEY_LEFT))  camera.rotate(-lookAmount, 0);
        if (window.isKeyPressed(GLFW_KEY_RIGHT)) camera.rotate(lookAmount, 0);
        if (window.isKeyPressed(GLFW_KEY_UP))    camera.rotate(0, lookAmount);
        if (window.isKeyPressed(GLFW_KEY_DOWN))  camera.rotate(0, -lookAmount);
    }

    private void update2DCamera(Window window, Camera camera, float dt) {
        float panSpeed = 5f * dt;
        if (window.isKeyPressed(GLFW_KEY_LEFT))  camera.position().x -= panSpeed;
        if (window.isKeyPressed(GLFW_KEY_RIGHT)) camera.position().x += panSpeed;
        if (window.isKeyPressed(GLFW_KEY_UP))    camera.position().y += panSpeed;
        if (window.isKeyPressed(GLFW_KEY_DOWN))  camera.position().y -= panSpeed;
    }
}
