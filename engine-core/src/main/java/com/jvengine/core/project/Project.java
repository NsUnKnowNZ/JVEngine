package com.jvengine.core.project;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.jvengine.core.Logger;
import com.jvengine.core.assets.AssetDatabase;
import com.jvengine.core.build.BuildSettings;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.concurrent.Callable;

public final class Project {

    private static final Logger LOG = Logger.create(Project.class);
    public static final String PROJECT_FILE = "project.jvproj";
    private static final String LEGACY_PROJECT_FILE = "project.jvengine.json";
    private static final String ENGINE_VERSION = "0.1.0";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static final String LOCK_FILE = "project.lock";

    private String name;
    private String engineVersion;
    private String defaultScene;
    private String startupSceneId;
    private ProjectSettings settings;
    private BuildSettings buildSettings;
    private final Path projectDir;
    private final AssetDatabase assetDatabase;

    private FileChannel lockChannel;
    private FileLock lock;
    private ProjectDeletionGuard deletionGuard;

    private Project(Path projectDir) {
        this.projectDir = projectDir;
        this.assetDatabase = new AssetDatabase(internalDir().resolve("asset-db.json"));
    }

    public static Project create(Path directory, String name) {
        try {
            Files.createDirectories(directory);
            Files.createDirectories(directory.resolve("assets"));
            Files.createDirectories(directory.resolve("assets/textures"));
            Files.createDirectories(directory.resolve("assets/meshes"));
            Files.createDirectories(directory.resolve("assets/shaders"));
            Files.createDirectories(directory.resolve("scenes"));
            Files.createDirectories(directory.resolve("scripts"));
            Files.createDirectories(directory.resolve(".jvengine"));
        } catch (IOException e) {
            throw new RuntimeException("Failed to create project directories", e);
        }

        Project project = new Project(directory);
        project.name = name;
        project.engineVersion = ENGINE_VERSION;
        project.defaultScene = "scenes/main.scene.json";
        project.startupSceneId = "";
        project.settings = new ProjectSettings();
        project.buildSettings = new BuildSettings();

        project.save();
        project.assetDatabase.save();
        project.acquireLock();

        LOG.info("Project created: {} at {}", name, directory);
        return project;
    }

    public static Path findProjectFile(Path directory) {
        Path primary = directory.resolve(PROJECT_FILE);
        if (Files.exists(primary)) return primary;
        Path legacy = directory.resolve(LEGACY_PROJECT_FILE);
        if (Files.exists(legacy)) return legacy;
        return null;
    }

    public static Project open(Path directory) {
        Path projectFile = findProjectFile(directory);
        if (projectFile == null) {
            throw new RuntimeException("No " + PROJECT_FILE + " found in: " + directory);
        }

        boolean isLegacy = projectFile.getFileName().toString().equals(LEGACY_PROJECT_FILE);

        Project project = new Project(directory);
        try {
            String json = Files.readString(projectFile);
            JsonObject root = GSON.fromJson(json, JsonObject.class);

            project.name = root.has("name") && !root.get("name").isJsonNull()
                    ? root.get("name").getAsString()
                    : directory.getFileName().toString();
            project.engineVersion = root.has("engineVersion")
                    ? root.get("engineVersion").getAsString() : ENGINE_VERSION;
            project.defaultScene = root.has("defaultScene")
                    ? root.get("defaultScene").getAsString() : "scenes/main.scene.json";
            project.startupSceneId = root.has("startupSceneId")
                    ? root.get("startupSceneId").getAsString() : "";
            project.settings = root.has("settings")
                    ? GSON.fromJson(root.get("settings"), ProjectSettings.class)
                    : new ProjectSettings();
            project.buildSettings = root.has("buildSettings")
                    ? GSON.fromJson(root.get("buildSettings"), BuildSettings.class)
                    : new BuildSettings();
        } catch (IOException e) {
            throw new RuntimeException("Failed to read project file: " + projectFile, e);
        }

        if (Files.exists(project.assetDatabase.dbFile())) {
            project.assetDatabase.load();
        }

        if (isLegacy) {
            project.save();
            try {
                Files.deleteIfExists(projectFile);
                LOG.info("Migrated {} to {}", LEGACY_PROJECT_FILE, PROJECT_FILE);
            } catch (IOException e) {
                LOG.warn("Could not remove legacy project file: {}", e.getMessage());
            }
        }

        project.acquireLock();

        LOG.info("Project opened: {} at {}", project.name, directory);
        return project;
    }

    public void save() {
        JsonObject root = new JsonObject();
        root.addProperty("name", name);
        root.addProperty("engineVersion", engineVersion);
        root.addProperty("defaultScene", defaultScene);
        if (startupSceneId != null && !startupSceneId.isEmpty()) {
            root.addProperty("startupSceneId", startupSceneId);
        }
        root.add("settings", GSON.toJsonTree(settings));
        root.add("buildSettings", GSON.toJsonTree(buildSettings));

        Path projectFile = projectDir.resolve(PROJECT_FILE);
        try {
            Files.writeString(projectFile, GSON.toJson(root));
        } catch (IOException e) {
            throw new RuntimeException("Failed to save project file", e);
        }

        assetDatabase.save();
    }

    public String name() { return name; }
    public String defaultScene() { return defaultScene; }
    public ProjectSettings settings() { return settings; }
    public Path projectDir() { return projectDir; }
    public Path assetsDir() { return projectDir.resolve("assets"); }
    public Path scenesDir() { return projectDir.resolve("scenes"); }
    public Path internalDir() { return projectDir.resolve(".jvengine"); }
    public AssetDatabase assetDatabase() { return assetDatabase; }
    public Path scriptsDir() { return projectDir.resolve("scripts"); }
    public Path classesDir() { return internalDir().resolve("classes"); }
    public Path pluginsDir() { return projectDir.resolve("plugins"); }

    public BuildSettings buildSettings() { return buildSettings; }

    public void acquireLock() {
        Path lockFile = internalDir().resolve(LOCK_FILE);
        try {
            Files.createDirectories(lockFile.getParent());
            ProjectDeletionGuard.cleanSentinels(projectDir);
            lockChannel = FileChannel.open(lockFile,
                    StandardOpenOption.CREATE, StandardOpenOption.READ, StandardOpenOption.WRITE);
            lock = lockChannel.tryLock();
            if (lock == null) {
                closeLockResources();
                throw new RuntimeException("Project is already open in another editor instance: " + projectDir);
            }
            byte[] msg = ("locked by JVEngine Editor (pid " + ProcessHandle.current().pid() + ")\n").getBytes();
            lockChannel.write(ByteBuffer.wrap(msg));
            deletionGuard = new ProjectDeletionGuard(projectDir);
            deletionGuard.start();
            LOG.info("Project lock acquired: {}", lockFile);
        } catch (RuntimeException e) {
            closeLockResources();
            throw e;
        } catch (Exception e) {
            closeLockResources();
            LOG.warn("Could not acquire project lock: {}", e.getMessage());
        }
    }

    public void releaseLock() {
        if (deletionGuard != null) {
            deletionGuard.close();
            deletionGuard = null;
        }
        try {
            if (lock != null && lock.isValid()) {
                lock.release();
            }
        } catch (IOException e) {
            LOG.warn("Failed to release lock: {}", e.getMessage());
        }
        closeLockResources();
        Path lockFile = internalDir().resolve(LOCK_FILE);
        try {
            Files.deleteIfExists(lockFile);
        } catch (IOException ignored) {}
        LOG.info("Project lock released");
    }

    public ProjectDeletionGuard deletionGuard() {
        return deletionGuard;
    }

    public boolean deleteProjectFile(Path path) throws IOException {
        if (deletionGuard != null) deletionGuard.suspendGuard(path);
        try {
            return Files.deleteIfExists(path);
        } finally {
            if (deletionGuard != null) deletionGuard.resumeGuard(path);
        }
    }

    public void renameProjectFile(Path source, Path target) throws IOException {
        if (deletionGuard != null) deletionGuard.suspendGuard(source);
        try {
            Files.move(source, target, StandardCopyOption.ATOMIC_MOVE);
        } finally {
            if (deletionGuard != null) {
                deletionGuard.resumeGuard(source);
                deletionGuard.resumeGuard(target);
            }
        }
    }

    public <T> T runEditorFileOperation(Path path, Callable<T> action) throws Exception {
        if (deletionGuard != null) return deletionGuard.runUnguarded(path, action);
        return action.call();
    }

    private void closeLockResources() {
        try { if (lockChannel != null) lockChannel.close(); } catch (IOException ignored) {}
        lock = null;
        lockChannel = null;
    }

    public boolean isLocked() {
        return lock != null && lock.isValid();
    }

    public void setDefaultScene(String path) { this.defaultScene = path; }

    public String startupSceneId() { return startupSceneId != null ? startupSceneId : ""; }
    public void setStartupSceneId(String id) { this.startupSceneId = id; }

    public void writeExampleScript() {
        Path script = scriptsDir().resolve("PlayerController.java");
        if (Files.exists(script)) return;

        String source = """
                import com.jvengine.core.scripting.GameScript;
                import com.jvengine.core.Input;

                public class PlayerController extends GameScript {

                    private float speed = 5.0f;

                    @Override
                    public void onStart() {
                        log("PlayerController ready! Use IJKL to move, UO for up/down.");
                    }

                    @Override
                    public void onUpdate(float deltaTime) {
                        float move = speed * deltaTime;

                        if (isKeyPressed(Input.KEY_I)) transform().position().add(0, 0, -move);
                        if (isKeyPressed(Input.KEY_K)) transform().position().add(0, 0, move);
                        if (isKeyPressed(Input.KEY_J)) transform().position().add(-move, 0, 0);
                        if (isKeyPressed(Input.KEY_L)) transform().position().add(move, 0, 0);
                        if (isKeyPressed(Input.KEY_U)) transform().position().add(0, move, 0);
                        if (isKeyPressed(Input.KEY_O)) transform().position().add(0, -move, 0);

                        transform().markDirty();
                    }
                }
                """;
        writeScript("PlayerController.java", source);
    }

    public void writeExampleScript2D() {
        String source = """
                import com.jvengine.core.scripting.GameScript;
                import com.jvengine.core.Input;
                import com.jvengine.core.physics2d.RigidBody2DComponent;

                public class PlatformerController extends GameScript {

                    private float moveSpeed = 6.0f;
                    private float jumpForce = 12.0f;

                    @Override
                    public void onStart() {
                        log("PlatformerController ready! A/D to move, Space to jump. Arrow keys pan the camera.");
                    }

                    @Override
                    public void onUpdate(float deltaTime) {
                        RigidBody2DComponent rb = rigidBody2D();
                        if (rb == null) return;

                        float vx = 0;
                        if (isKeyPressed(Input.KEY_A)) vx = -moveSpeed;
                        if (isKeyPressed(Input.KEY_D)) vx = moveSpeed;
                        rb.velocity().x = vx;

                        if (rb.isGrounded() && isKeyPressed(Input.KEY_SPACE)) {
                            rb.velocity().y = jumpForce;
                            playSound("jump");
                        }
                    }

                    @Override
                    public void onCollisionEnter(int otherEntity) {
                        playSound("land", 0.5f, 1f);
                    }

                    @Override
                    public void onTriggerEnter(int otherEntity) {
                        log("Entered trigger zone!");
                        playSound("ping");
                    }
                }
                """;
        writeScript("PlatformerController.java", source);
    }

    private void writeScript(String filename, String source) {
        Path script = scriptsDir().resolve(filename);
        if (Files.exists(script)) return;
        try {
            Files.writeString(script, source);
            LOG.info("Created example script: {}", script);
        } catch (IOException e) {
            LOG.warn("Failed to write example script: {}", e.getMessage());
        }
    }
}
