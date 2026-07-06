package com.jvengine.examples.basicwindow;

import com.jvengine.core.Camera;
import com.jvengine.core.EngineConfig;
import com.jvengine.core.Logger;
import com.jvengine.core.Window;
import com.jvengine.core.ecs.Scene;
import com.jvengine.core.ecs.TransformComponent;
import com.jvengine.core.ecs.TransformSystem;
import com.jvengine.core.project.Project;
import com.jvengine.core.serialization.CameraComponentAdapter;
import com.jvengine.core.serialization.SceneSerializer;
import com.jvengine.core.serialization.TransformComponentAdapter;
import com.jvengine.renderer.vulkan.MeshRendererComponent;
import com.jvengine.renderer.vulkan.MeshRendererComponentAdapter;
import com.jvengine.renderer.vulkan.VulkanRenderer;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.lwjgl.glfw.GLFW.*;

public final class BasicWindowApp {

    private static final Logger LOG = Logger.create(BasicWindowApp.class);

    private static final float MOVE_SPEED = 3.0f;
    private static final float LOOK_SPEED = 80.0f;
    private static final Path PROJECT_DIR = Path.of("example-project");

    public static void main(String[] args) {
        EngineConfig config = new EngineConfig("Basic Window Example", 800, 600, true);
        LOG.info("Starting Basic Window Example");

        Window window = new Window(config.title(), config.width(), config.height());
        window.init();

        VulkanRenderer renderer = new VulkanRenderer(window, config);
        renderer.init();
        renderer.registerBuiltins();

        SceneSerializer serializer = new SceneSerializer();
        serializer.registerAdapter(new TransformComponentAdapter());
        serializer.registerAdapter(new MeshRendererComponentAdapter(renderer));
        serializer.registerAdapter(new CameraComponentAdapter());

        Project project;
        Scene scene;

        Path projectFile = Project.findProjectFile(PROJECT_DIR);
        if (projectFile != null) {
            project = Project.open(PROJECT_DIR);
            Path sceneFile = PROJECT_DIR.resolve(project.defaultScene());
            if (Files.exists(sceneFile)) {
                scene = serializer.load(sceneFile);
                scene.addSystem(new TransformSystem());
                LOG.info("Loaded project '{}' with {} entities", project.name(), scene.entityCount());
            } else {
                scene = createScene(renderer);
                serializer.save(scene, sceneFile);
                project.save();
            }
        } else {
            project = Project.create(PROJECT_DIR, "Basic Example");
            scene = createScene(renderer);
            serializer.save(scene, PROJECT_DIR.resolve(project.defaultScene()));
            project.save();
            LOG.info("Created project '{}'", project.name());
        }

        Camera camera = new Camera();
        int cube = scene.findEntity("Cube");

        double lastTime = window.getTime();

        while (!window.shouldClose()) {
            window.pollEvents();

            double now = window.getTime();
            float dt = (float) (now - lastTime);
            lastTime = now;

            updateCamera(window, camera, dt);

            if (cube != 0) {
                TransformComponent tc = scene.getComponent(cube, TransformComponent.class);
                if (tc != null) {
                    tc.rotation().identity()
                            .rotateY((float) now)
                            .rotateX((float) now * 0.5f);
                    tc.markDirty();
                }
            }

            scene.update(dt);
            renderer.renderFrame(scene, camera);
        }

        renderer.dispose();
        window.dispose();
        LOG.info("Basic Window Example finished");
    }

    private static Scene createScene(VulkanRenderer renderer) {
        Scene scene = new Scene();
        scene.addSystem(new TransformSystem());

        int triangle = scene.createEntity("Triangle");
        scene.addComponent(triangle, new TransformComponent().setPosition(-1.5f, 0.0f, 0.0f));
        scene.addComponent(triangle, new MeshRendererComponent(
                renderer.getMesh("builtin:triangle"), renderer.getMaterial("builtin:white")));

        int cube = scene.createEntity("Cube");
        scene.addComponent(cube, new TransformComponent().setPosition(1.5f, 0.0f, 0.0f));
        scene.addComponent(cube, new MeshRendererComponent(
                renderer.getMesh("builtin:cube"), renderer.getMaterial("builtin:checker")));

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
}
