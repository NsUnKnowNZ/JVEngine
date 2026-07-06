package com.jvengine.launcher;

import com.jvengine.core.Camera;
import com.jvengine.core.EngineConfig;
import com.jvengine.core.Logger;
import com.jvengine.core.Window;
import com.jvengine.core.build.GameExporter;
import com.jvengine.core.plugin.PluginManager;
import com.jvengine.core.profiler.CrashReporter;
import com.jvengine.core.profiler.Profiler;
import com.jvengine.core.animation.AnimationClip;
import com.jvengine.core.animation.AnimationComponent;
import com.jvengine.core.animation.AnimationSystem;
import com.jvengine.core.audio.AudioClip;
import com.jvengine.core.audio.AudioManager;
import com.jvengine.core.audio.AudioSystem;
import com.jvengine.core.ecs.CameraComponent;
import com.jvengine.core.ecs.Scene;
import com.jvengine.core.ecs.SpriteAnimationSystem;
import com.jvengine.core.ecs.TransformComponent;
import com.jvengine.core.ecs.TransformSystem;
import com.jvengine.core.particles.ParticleEmitterComponent;
import com.jvengine.core.particles.ParticleSystem;
import com.jvengine.core.physics2d.BoxCollider2DComponent;
import com.jvengine.core.physics2d.Physics2DSystem;
import com.jvengine.core.physics2d.RigidBody2DComponent;
import com.jvengine.core.project.Project;
import com.jvengine.core.scripting.ScriptCompiler;
import com.jvengine.core.scripting.ScriptComponent;
import com.jvengine.core.scripting.ScriptSystem;
import com.jvengine.core.serialization.*;
import com.jvengine.core.ui.UIButtonComponent;
import com.jvengine.core.ui.UIImageComponent;
import com.jvengine.core.ui.UISystem;
import com.jvengine.core.ui.UITextComponent;
import com.jvengine.renderer.vulkan.MeshRendererComponent;
import com.jvengine.renderer.vulkan.MeshRendererComponentAdapter;
import com.jvengine.renderer.vulkan.SpriteComponent;
import com.jvengine.renderer.vulkan.SpriteComponentAdapter;
import com.jvengine.renderer.vulkan.VulkanRenderer;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.lwjgl.glfw.GLFW.*;

public final class Main {

    private static final Logger LOG = Logger.create(Main.class);

    private static final float MOVE_SPEED = 3.0f;
    private static final float LOOK_SPEED = 80.0f;
    private static final Path PROJECT_DIR = Path.of("demo-project");

    public static void main(String[] args) {
        CrashReporter.install(PROJECT_DIR.resolve("crash-reports"));

        boolean mode2D = false;
        String exportDir = null;

        for (int i = 0; i < args.length; i++) {
            if ("2d".equalsIgnoreCase(args[i])) {
                mode2D = true;
            } else if ("--export".equals(args[i]) && i + 1 < args.length) {
                exportDir = args[++i];
            }
        }

        if (exportDir != null) {
            runExport(Path.of(exportDir));
            return;
        }

        EngineConfig config = EngineConfig.DEFAULT;

        Window window = new Window(config.title(), config.width(), config.height());
        window.init();

        VulkanRenderer renderer = new VulkanRenderer(window, config);
        try {
            renderer.init();
        } catch (Exception e) {
            window.dispose();
            System.err.println("=== Vulkan Initialization Failed ===");
            System.err.println("Vulkan is not available on this system.");
            System.err.println("Reason: " + e.getMessage());
            System.err.println();
            System.err.println("Please check:");
            System.err.println("  - Your GPU drivers are up to date");
            System.err.println("  - Your GPU supports Vulkan");
            System.err.println("  - Vulkan runtime is installed");
            LOG.error("Vulkan init failed: {}", e.getMessage(), e);
            return;
        }
        renderer.registerBuiltins();

        AudioManager audioManager = new AudioManager();
        audioManager.init();

        audioManager.registerClip("jump", AudioClip.generateTone("jump", 440f, 0.15f, 44100));
        audioManager.registerClip("land", AudioClip.generateTone("land", 220f, 0.1f, 44100));
        audioManager.registerClip("ping", AudioClip.generateTone("ping", 880f, 0.2f, 44100));

        SceneSerializer serializer = new SceneSerializer();
        serializer.registerAdapter(new TransformComponentAdapter());
        MeshRendererComponentAdapter meshAdapter = new MeshRendererComponentAdapter(renderer);
        meshAdapter.setProjectDir(PROJECT_DIR);
        serializer.registerAdapter(meshAdapter);
        serializer.registerAdapter(new ScriptComponentAdapter());
        SpriteComponentAdapter spriteAdapter = new SpriteComponentAdapter(renderer);
        spriteAdapter.setProjectDir(PROJECT_DIR);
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

        Project project;
        Scene scene;

        Path projectFile = Project.findProjectFile(PROJECT_DIR);
        if (projectFile != null) {
            project = Project.open(PROJECT_DIR);
            mode2D = "2D".equalsIgnoreCase(project.buildSettings().mode()) || mode2D;
            Path sceneFile = PROJECT_DIR.resolve(project.defaultScene());
            if (Files.exists(sceneFile)) {
                scene = serializer.load(sceneFile);
                scene.addSystem(new TransformSystem());
                LOG.info("Loaded existing project '{}' with {} entities",
                        project.name(), scene.entityCount());
            } else {
                scene = mode2D ? create2DScene(renderer) : create3DScene(renderer);
                serializer.save(scene, sceneFile);
                project.save();
                LOG.info("Project '{}' found but scene missing — created default scene", project.name());
            }
        } else {
            project = Project.create(PROJECT_DIR, "Demo Project");
            if (mode2D) {
                project.writeExampleScript2D();
                project.buildSettings().setMode("2D");
            } else {
                project.writeExampleScript();
            }
            scene = mode2D ? create2DScene(renderer) : create3DScene(renderer);
            Path sceneFile = PROJECT_DIR.resolve(project.defaultScene());
            serializer.save(scene, sceneFile);
            project.save();
            LOG.info("Created new project '{}' with scene saved to {}",
                    project.name(), project.defaultScene());
        }

        LOG.info("JVEngine starting ({} mode)...", mode2D ? "2D" : "3D");

        ScriptCompiler.CompileResult compileResult =
                ScriptCompiler.compile(project.scriptsDir(), project.classesDir());
        if (compileResult.success()) {
            if (compileResult.compiledCount() > 0) {
                LOG.info("Compiled {} script(s)", compileResult.compiledCount());
            }
        } else {
            for (String error : compileResult.errors()) {
                LOG.error("Script error: {}", error);
            }
        }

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

        PluginManager pluginManager = new PluginManager(project.pluginsDir());
        pluginManager.discoverAndLoad();
        pluginManager.allAdapters().forEach(serializer::registerAdapter);
        pluginManager.allSystems().forEach(scene::addSystem);
        pluginManager.enableAll();

        Camera camera = new Camera();
        applyCameraFromScene(camera, scene);

        double lastTime = window.getTime();
        LOG.info("Scene ready with {} entities", scene.entityCount());

        Profiler profiler = Profiler.get();

        while (!window.shouldClose()) {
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

        pluginManager.disableAll();
        audioManager.dispose();
        renderer.dispose();
        window.dispose();
        LOG.info("JVEngine shut down");
    }

    private static Scene create3DScene(VulkanRenderer renderer) {
        Scene scene = new Scene();
        scene.addSystem(new TransformSystem());

        int cam = scene.createEntity("Camera");
        scene.addComponent(cam, new TransformComponent().setPosition(0f, 1f, 4f));
        scene.addComponent(cam, new CameraComponent());

        int triangle = scene.createEntity("Triangle");
        scene.addComponent(triangle, new TransformComponent().setPosition(-1.5f, 0.0f, 0.0f));
        scene.addComponent(triangle, new MeshRendererComponent(
                renderer.getMesh("builtin:triangle"), renderer.getMaterial("builtin:white")));

        int cube = scene.createEntity("Cube");
        scene.addComponent(cube, new TransformComponent().setPosition(1.5f, 0.0f, 0.0f));
        scene.addComponent(cube, new MeshRendererComponent(
                renderer.getMesh("builtin:cube"), renderer.getMaterial("builtin:checker")));
        scene.addComponent(cube, new ScriptComponent("PlayerController"));

        AnimationClip bobClip = new AnimationClip("bob");
        bobClip.addTrack(AnimationClip.Property.POSITION_Y)
                .setInterpolation(AnimationClip.Interpolation.SMOOTH)
                .key(0f, 0f).key(1f, 1.5f).key(2f, 0f);
        bobClip.computeDuration();
        scene.addComponent(triangle, new AnimationComponent(bobClip).setLoop(true).setPingPong(false));

        return scene;
    }

    private static Scene create2DScene(VulkanRenderer renderer) {
        Scene scene = new Scene();
        scene.addSystem(new TransformSystem());

        int cam = scene.createEntity("Camera");
        scene.addComponent(cam, new TransformComponent().setPosition(0f, 3f, 10f));
        scene.addComponent(cam, new CameraComponent()
                .setMode(Camera.Mode.ORTHOGRAPHIC).setOrthoSize(7f));

        int player = scene.createEntity("Player");
        scene.addComponent(player, new TransformComponent().setPosition(0, 4, 0));
        scene.addComponent(player, new SpriteComponent(renderer.getMaterial("builtin:checker")));
        scene.addComponent(player, new RigidBody2DComponent());
        scene.addComponent(player, new BoxCollider2DComponent().setSize(0.5f, 0.5f));
        scene.addComponent(player, new ScriptComponent("PlatformerController"));

        int ground = scene.createEntity("Ground");
        scene.addComponent(ground, new TransformComponent().setPosition(0, -1, 0).setScale(12f, 1f, 1f));
        scene.addComponent(ground, new SpriteComponent(renderer.getMaterial("builtin:white"))
                .setColor(0.3f, 0.8f, 0.3f, 1f).setLayer(-1));
        scene.addComponent(ground, new RigidBody2DComponent().setKinematic(true));
        scene.addComponent(ground, new BoxCollider2DComponent().setSize(6f, 0.5f));

        int platform1 = scene.createEntity("Platform1");
        scene.addComponent(platform1, new TransformComponent().setPosition(-3, 1.5f, 0).setScale(3f, 0.5f, 1f));
        scene.addComponent(platform1, new SpriteComponent(renderer.getMaterial("builtin:white"))
                .setColor(0.5f, 0.5f, 0.9f, 1f).setLayer(-1));
        scene.addComponent(platform1, new RigidBody2DComponent().setKinematic(true));
        scene.addComponent(platform1, new BoxCollider2DComponent().setSize(1.5f, 0.25f));

        int animPlatform = scene.createEntity("AnimPlatform");
        scene.addComponent(animPlatform, new TransformComponent().setPosition(3, 2f, 0).setScale(3f, 0.5f, 1f));
        scene.addComponent(animPlatform, new SpriteComponent(renderer.getMaterial("builtin:white"))
                .setColor(0.9f, 0.5f, 0.5f, 1f).setLayer(-1));
        scene.addComponent(animPlatform, new RigidBody2DComponent().setKinematic(true));
        scene.addComponent(animPlatform, new BoxCollider2DComponent().setSize(1.5f, 0.25f));

        AnimationClip bobClip = new AnimationClip("platform-bob");
        bobClip.addTrack(AnimationClip.Property.POSITION_Y)
                .setInterpolation(AnimationClip.Interpolation.SMOOTH)
                .key(0f, 2f).key(1.5f, 4.5f).key(3f, 2f);
        bobClip.computeDuration();
        scene.addComponent(animPlatform, new AnimationComponent(bobClip).setLoop(true));

        int particles = scene.createEntity("Torch");
        scene.addComponent(particles, new TransformComponent().setPosition(-5f, 0f, 0));
        scene.addComponent(particles, new ParticleEmitterComponent()
                .setEmissionRate(15f).setMaxParticles(60)
                .setLifetime(0.5f, 1.2f).setSpeed(1f, 2.5f)
                .setStartColor(1f, 0.9f, 0.2f, 1f).setEndColor(1f, 0.2f, 0f, 0f)
                .setSize(0.15f, 0.03f).setGravityModifier(-0.3f)
                .setAngleRange(60f, 120f));

        int topPlatform = scene.createEntity("TopPlatform");
        scene.addComponent(topPlatform, new TransformComponent().setPosition(0, 5.5f, 0).setScale(2f, 0.5f, 1f));
        scene.addComponent(topPlatform, new SpriteComponent(renderer.getMaterial("builtin:white"))
                .setColor(0.9f, 0.9f, 0.3f, 1f).setLayer(-1));
        scene.addComponent(topPlatform, new RigidBody2DComponent().setKinematic(true));
        scene.addComponent(topPlatform, new BoxCollider2DComponent().setSize(1f, 0.25f));

        int hudBg = scene.createEntity("HUD-Background");
        scene.addComponent(hudBg, new TransformComponent());
        scene.addComponent(hudBg, new UIImageComponent(8, 8, 260, 36)
                .setColor(0.1f, 0.1f, 0.15f, 0.7f));

        int hudText = scene.createEntity("HUD-Title");
        scene.addComponent(hudText, new TransformComponent());
        scene.addComponent(hudText, new UITextComponent("JVEngine - M9 Demo", 14, 12)
                .setFontSize(22f).setColor(0.9f, 0.9f, 0.3f, 1f));

        int resetBtn = scene.createEntity("ResetButton");
        scene.addComponent(resetBtn, new TransformComponent());
        scene.addComponent(resetBtn, new UIButtonComponent("Reset", 8, 52, 100, 32));

        return scene;
    }

    private static void updateCamera(Window window, Camera camera, float dt) {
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

    private static void update2DCamera(Window window, Camera camera, float dt) {
        float panSpeed = 5f * dt;
        if (window.isKeyPressed(GLFW_KEY_LEFT))  camera.position().x -= panSpeed;
        if (window.isKeyPressed(GLFW_KEY_RIGHT)) camera.position().x += panSpeed;
        if (window.isKeyPressed(GLFW_KEY_UP))    camera.position().y += panSpeed;
        if (window.isKeyPressed(GLFW_KEY_DOWN))  camera.position().y -= panSpeed;
    }

    private static void applyCameraFromScene(Camera camera, Scene scene) {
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

    private static void runExport(Path outputDir) {
        Path projectFile = Project.findProjectFile(PROJECT_DIR);
        if (projectFile == null) {
            LOG.error("No project found at {}. Run without --export first to create one.", PROJECT_DIR);
            return;
        }

        Project project = Project.open(PROJECT_DIR);
        LOG.info("Exporting project '{}' to {}", project.name(), outputDir);

        GameExporter.ExportResult result = GameExporter.export(
                project, project.buildSettings(), outputDir,
                msg -> LOG.info("[Export] {}", msg)
        );

        for (String msg : result.messages()) {
            LOG.info("[Export] {}", msg);
        }

        if (result.success()) {
            LOG.info("Export successful: {}", result.outputDir());
        } else {
            LOG.error("Export failed");
        }
    }
}
