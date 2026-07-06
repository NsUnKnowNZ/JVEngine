package com.jvengine.core.ecs;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SceneManagerTest {

    @TempDir
    Path tempDir;

    private SceneManager manager;

    @BeforeEach
    void setUp() {
        manager = new SceneManager();
    }

    @Test
    void registerScene_addsToRegistry() {
        Path path = tempDir.resolve("test.scene.json");
        manager.registerScene("scene-1", path);

        assertEquals(path, manager.getScenePath("scene-1"));
        assertEquals(1, manager.sceneRegistry().size());
    }

    @Test
    void getScenePath_returnsNullForUnknown() {
        assertNull(manager.getScenePath("nonexistent"));
    }

    @Test
    void requestLoadScene_setsPending() {
        assertFalse(manager.hasPendingLoad());
        manager.requestLoadScene("scene-1");
        assertTrue(manager.hasPendingLoad());
    }

    @Test
    void processPendingLoad_noLoader_returnsNull() {
        manager.requestLoadScene("scene-1");
        assertNull(manager.processPendingLoad());
        assertFalse(manager.hasPendingLoad());
    }

    @Test
    void processPendingLoad_missingScene_returnsNull() {
        manager.setLoader(path -> new Scene());
        manager.requestLoadScene("nonexistent");
        assertNull(manager.processPendingLoad());
    }

    @Test
    void processPendingLoad_missingFile_returnsNull() {
        Path path = tempDir.resolve("missing.scene.json");
        manager.registerScene("scene-1", path);
        manager.setLoader(p -> new Scene());
        manager.requestLoadScene("scene-1");
        assertNull(manager.processPendingLoad());
    }

    @Test
    void processPendingLoad_success() throws IOException {
        Path sceneFile = tempDir.resolve("test.scene.json");
        String json = """
                {
                    "metadata": {
                        "id": "scene-1",
                        "displayName": "Test Scene"
                    },
                    "entities": []
                }
                """;
        Files.writeString(sceneFile, json);

        Scene expectedScene = new Scene();
        manager.registerScene("scene-1", sceneFile);
        manager.setLoader(p -> expectedScene);
        manager.requestLoadScene("scene-1");

        Scene result = manager.processPendingLoad();
        assertSame(expectedScene, result);
        assertSame(expectedScene, manager.activeScene());
        assertNotNull(manager.activeMetadata());
        assertEquals("Test Scene", manager.activeMetadata().displayName());
        assertFalse(manager.hasPendingLoad());
    }

    @Test
    void requestReloadCurrentScene_reloadsActiveScene() throws IOException {
        Path sceneFile = tempDir.resolve("test.scene.json");
        Files.writeString(sceneFile, """
                {
                    "metadata": { "id": "scene-1", "displayName": "Test" },
                    "entities": []
                }
                """);

        Scene scene = new Scene();
        manager.registerScene("scene-1", sceneFile);
        manager.setLoader(p -> scene);
        manager.setActiveScene(scene, new SceneMetadata("scene-1", "Test"));

        manager.requestReloadCurrentScene();
        assertTrue(manager.hasPendingLoad());

        Scene reloaded = manager.processPendingLoad();
        assertNotNull(reloaded);
    }

    @Test
    void scanScenesDir_findsSceneFiles() throws IOException {
        Path scenesDir = tempDir.resolve("scenes");
        Files.createDirectories(scenesDir);

        Files.writeString(scenesDir.resolve("level1.scene.json"), """
                {
                    "metadata": { "id": "id-1", "displayName": "Level 1" },
                    "entities": []
                }
                """);
        Files.writeString(scenesDir.resolve("level2.scene.json"), """
                {
                    "metadata": { "id": "id-2", "displayName": "Level 2" },
                    "entities": []
                }
                """);

        manager.scanScenesDir(scenesDir);

        assertEquals(2, manager.sceneRegistry().size());
        assertNotNull(manager.getScenePath("id-1"));
        assertNotNull(manager.getScenePath("id-2"));
    }

    @Test
    void scanScenesDir_handlesLegacyScenesWithoutMetadata() throws IOException {
        Path scenesDir = tempDir.resolve("scenes");
        Files.createDirectories(scenesDir);

        Files.writeString(scenesDir.resolve("old.scene.json"), """
                { "entities": [] }
                """);

        manager.scanScenesDir(scenesDir);

        assertEquals(1, manager.sceneRegistry().size());
    }

    @Test
    void listScenes_returnsMetadata() throws IOException {
        Path scenesDir = tempDir.resolve("scenes");
        Files.createDirectories(scenesDir);

        Files.writeString(scenesDir.resolve("a.scene.json"), """
                {
                    "metadata": { "id": "id-a", "displayName": "Scene A" },
                    "entities": []
                }
                """);

        manager.scanScenesDir(scenesDir);
        List<SceneMetadata> list = manager.listScenes();

        assertEquals(1, list.size());
        assertEquals("Scene A", list.getFirst().displayName());
    }

    @Test
    void sceneChangeListener_notified() throws IOException {
        Path sceneFile = tempDir.resolve("test.scene.json");
        Files.writeString(sceneFile, """
                {
                    "metadata": { "id": "s1", "displayName": "S1" },
                    "entities": []
                }
                """);

        Scene scene = new Scene();
        manager.registerScene("s1", sceneFile);
        manager.setLoader(p -> scene);

        boolean[] notified = {false};
        manager.addListener((newScene, meta) -> notified[0] = true);

        manager.requestLoadScene("s1");
        manager.processPendingLoad();

        assertTrue(notified[0]);
    }

    @Test
    void findSceneIdByName_findsCorrectScene() throws IOException {
        Path sceneFile = tempDir.resolve("level.scene.json");
        Files.writeString(sceneFile, """
                {
                    "metadata": { "id": "unique-id", "displayName": "Boss Level" },
                    "entities": []
                }
                """);

        manager.registerScene("unique-id", sceneFile);

        assertEquals("unique-id", manager.findSceneIdByName("Boss Level"));
        assertNull(manager.findSceneIdByName("Nonexistent"));
    }
}
