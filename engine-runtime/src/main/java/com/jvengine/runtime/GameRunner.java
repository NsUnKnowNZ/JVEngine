package com.jvengine.runtime;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.jvengine.core.Camera;
import com.jvengine.core.EngineConfig;
import com.jvengine.core.Logger;
import com.jvengine.core.Window;
import com.jvengine.core.animation.AnimationSystem;
import com.jvengine.core.audio.AudioClip;
import com.jvengine.core.audio.AudioManager;
import com.jvengine.core.audio.AudioSystem;
import com.jvengine.core.ecs.Scene;
import com.jvengine.core.ecs.SceneManager;
import com.jvengine.core.ecs.SceneMetadata;
import com.jvengine.core.ecs.SceneTransitionSystem;
import com.jvengine.core.ecs.SpriteAnimationSystem;
import com.jvengine.core.ecs.TransformSystem;
import com.jvengine.core.particles.ParticleSystem;
import com.jvengine.core.physics2d.Physics2DSystem;
import com.jvengine.core.plugin.PluginManager;
import com.jvengine.core.profiler.CrashReporter;
import com.jvengine.core.profiler.Profiler;
import com.jvengine.core.scripting.ScriptSystem;
import com.jvengine.core.serialization.*;
import com.jvengine.core.ui.UISystem;
import com.jvengine.renderer.vulkan.MeshRendererComponentAdapter;
import com.jvengine.renderer.vulkan.SpriteComponentAdapter;
import com.jvengine.renderer.vulkan.VulkanRenderer;

import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.lwjgl.glfw.GLFW.*;

public final class GameRunner {

    private static final Logger LOG = Logger.create(GameRunner.class);

    public static void main(String[] args) {
        CrashReporter.install();

        Path manifestPath = Path.of("game.json");
        if (!Files.exists(manifestPath)) {
            System.err.println("game.json not found in current directory.");
            System.exit(1);
        }

        JsonObject manifest;
        try {
            manifest = new Gson().fromJson(Files.readString(manifestPath), JsonObject.class);
        } catch (IOException e) {
            System.err.println("Failed to read game.json: " + e.getMessage());
            System.exit(1);
            return;
        }

        String title = getString(manifest, "title", "JVEngine Game");
        int width = getInt(manifest, "windowWidth", 1280);
        int height = getInt(manifest, "windowHeight", 720);
        String mainScene = getString(manifest, "mainScene", "scenes/main.scene.json");
        String mode = getString(manifest, "mode", "3D");
        boolean is2D = "2D".equalsIgnoreCase(mode);

        LOG.info("{} v{}", title, getString(manifest, "version", "1.0.0"));

        String icon = getString(manifest, "icon", "");

        EngineConfig config = new EngineConfig(title, width, height, false);
        Window window = new Window(config.title(), config.width(), config.height());
        window.init();

        if (!icon.isEmpty() && Files.exists(Path.of(icon))) {
            window.setIcon(icon);
        }

        VulkanRenderer renderer = new VulkanRenderer(window, config);
        renderer.init();
        renderer.registerBuiltins();

        AudioManager audioManager = new AudioManager();
        audioManager.init();
        registerDefaultAudio(audioManager);

        SceneSerializer serializer = new SceneSerializer();
        serializer.registerAdapter(new TransformComponentAdapter());
        serializer.registerAdapter(new MeshRendererComponentAdapter(renderer));
        serializer.registerAdapter(new ScriptComponentAdapter());
        serializer.registerAdapter(new SpriteComponentAdapter(renderer));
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
        serializer.registerAdapter(new SceneTransitionComponentAdapter());

        Path sceneFile = Path.of(mainScene);
        if (!Files.exists(sceneFile)) {
            LOG.error("Scene file not found: {}", sceneFile);
            renderer.dispose();
            window.dispose();
            System.exit(1);
        }

        ClassLoader scriptLoader = createScriptLoader();

        SceneManager sceneManager = new SceneManager();
        sceneManager.scanScenesDir(Path.of("scenes"));
        sceneManager.setLoader(serializer::load);

        Path pluginsDir = Path.of("plugins");
        PluginManager pluginManager = new PluginManager(pluginsDir);
        pluginManager.discoverAndLoad();
        pluginManager.allAdapters().forEach(serializer::registerAdapter);
        pluginManager.enableAll();

        Scene scene = configureScene(serializer.load(sceneFile), window, audioManager,
                scriptLoader, sceneManager, renderer, pluginManager, is2D);
        SceneSerializer.LoadResult initialMeta = serializer.loadWithMetadata(sceneFile);
        sceneManager.setActiveScene(scene, initialMeta.metadata());
        LOG.info("Loaded scene with {} entities", scene.entityCount());

        Camera camera = new Camera();
        if (is2D) {
            camera.setMode(Camera.Mode.ORTHOGRAPHIC);
            camera.setOrthoSize(7f);
            camera.position().set(0, 3, 10);
        }

        double lastTime = window.getTime();

        Profiler profiler = Profiler.get();

        while (!window.shouldClose()) {
            if (sceneManager.hasPendingLoad()) {
                Scene newScene = sceneManager.processPendingLoad();
                if (newScene != null) {
                    scene = configureScene(newScene, window, audioManager,
                            scriptLoader, sceneManager, renderer, pluginManager, is2D);
                    lastTime = window.getTime();
                }
            }

            profiler.beginFrame();
            window.pollEvents();

            double now = window.getTime();
            float dt = Math.min((float) (now - lastTime), 0.05f);
            lastTime = now;

            if (is2D) {
                update2DCamera(window, camera, dt);
            } else {
                update3DCamera(window, camera, dt);
            }
            profiler.begin("Update");
            scene.update(dt);
            profiler.end("Update");
            renderer.renderFrame(scene, camera);
            profiler.endFrame();
        }

        pluginManager.disableAll();
        audioManager.dispose();
        renderer.dispose();
        window.dispose();
        LOG.info("Game stopped");
    }

    private static Scene configureScene(Scene scene, Window window, AudioManager audioManager,
                                         ClassLoader scriptLoader, SceneManager sceneManager,
                                         VulkanRenderer renderer, PluginManager pluginManager,
                                         boolean is2D) {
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

        SceneTransitionSystem transitionSystem = new SceneTransitionSystem(sceneManager);
        transitionSystem.setPhysics(physics);
        scene.addSystem(transitionSystem);

        ScriptSystem scriptSystem = new ScriptSystem(window);
        scriptSystem.setScriptClassLoader(scriptLoader);
        scriptSystem.setPhysics(physics);
        scriptSystem.setAudioManager(audioManager);
        scriptSystem.setSceneManager(sceneManager);
        scene.addSystem(scriptSystem);

        pluginManager.allSystems().forEach(scene::addSystem);

        return scene;
    }

    private static ClassLoader createScriptLoader() {
        Path scriptsDir = Path.of("scripts");
        if (Files.isDirectory(scriptsDir)) {
            try {
                URLClassLoader loader = new URLClassLoader(
                        new URL[]{scriptsDir.toUri().toURL()},
                        GameRunner.class.getClassLoader()
                );
                LOG.info("Script classes loaded from {}", scriptsDir);
                return loader;
            } catch (Exception e) {
                LOG.warn("Failed to create script class loader: {}", e.getMessage());
            }
        }
        return GameRunner.class.getClassLoader();
    }

    private static void registerDefaultAudio(AudioManager audioManager) {
        audioManager.registerClip("jump", AudioClip.generateTone("jump", 440f, 0.15f, 44100));
        audioManager.registerClip("land", AudioClip.generateTone("land", 220f, 0.1f, 44100));
        audioManager.registerClip("ping", AudioClip.generateTone("ping", 880f, 0.2f, 44100));
    }

    private static void update3DCamera(Window window, Camera camera, float dt) {
        float move = 3.0f * dt;
        float look = 80.0f * dt;

        if (window.isKeyPressed(GLFW_KEY_W)) camera.moveForward(move);
        if (window.isKeyPressed(GLFW_KEY_S)) camera.moveForward(-move);
        if (window.isKeyPressed(GLFW_KEY_A)) camera.moveRight(-move);
        if (window.isKeyPressed(GLFW_KEY_D)) camera.moveRight(move);
        if (window.isKeyPressed(GLFW_KEY_Q)) camera.moveUp(-move);
        if (window.isKeyPressed(GLFW_KEY_E)) camera.moveUp(move);

        if (window.isKeyPressed(GLFW_KEY_LEFT))  camera.rotate(-look, 0);
        if (window.isKeyPressed(GLFW_KEY_RIGHT)) camera.rotate(look, 0);
        if (window.isKeyPressed(GLFW_KEY_UP))    camera.rotate(0, look);
        if (window.isKeyPressed(GLFW_KEY_DOWN))  camera.rotate(0, -look);
    }

    private static void update2DCamera(Window window, Camera camera, float dt) {
        float pan = 5f * dt;
        if (window.isKeyPressed(GLFW_KEY_LEFT))  camera.position().x -= pan;
        if (window.isKeyPressed(GLFW_KEY_RIGHT)) camera.position().x += pan;
        if (window.isKeyPressed(GLFW_KEY_UP))    camera.position().y += pan;
        if (window.isKeyPressed(GLFW_KEY_DOWN))  camera.position().y -= pan;
    }

    private static String getString(JsonObject obj, String key, String fallback) {
        return obj.has(key) ? obj.get(key).getAsString() : fallback;
    }

    private static int getInt(JsonObject obj, String key, int fallback) {
        return obj.has(key) ? obj.get(key).getAsInt() : fallback;
    }
}
