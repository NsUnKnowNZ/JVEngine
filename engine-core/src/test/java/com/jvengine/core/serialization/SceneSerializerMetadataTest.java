package com.jvengine.core.serialization;

import com.jvengine.core.ecs.Scene;
import com.jvengine.core.ecs.SceneMetadata;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class SceneSerializerMetadataTest {

    @TempDir
    Path tempDir;

    @Test
    void save_withMetadata_includesMetadataInJson() throws Exception {
        SceneSerializer serializer = new SceneSerializer();
        serializer.registerAdapter(new TransformComponentAdapter());

        Scene scene = new Scene();
        scene.createEntity("TestEntity");

        SceneMetadata metadata = new SceneMetadata("test-id-123", "My Level");
        Path file = tempDir.resolve("test.scene.json");
        serializer.save(scene, file, metadata);

        String json = Files.readString(file);
        assertTrue(json.contains("\"metadata\""));
        assertTrue(json.contains("test-id-123"));
        assertTrue(json.contains("My Level"));
        assertTrue(json.contains("\"entities\""));
    }

    @Test
    void save_withoutMetadata_noMetadataBlock() throws Exception {
        SceneSerializer serializer = new SceneSerializer();
        Scene scene = new Scene();
        Path file = tempDir.resolve("test.scene.json");
        serializer.save(scene, file);

        String json = Files.readString(file);
        assertFalse(json.contains("\"metadata\""));
    }

    @Test
    void loadWithMetadata_parsesMetadata() throws Exception {
        Path file = tempDir.resolve("test.scene.json");
        Files.writeString(file, """
                {
                    "metadata": {
                        "id": "scene-abc",
                        "displayName": "Level 1"
                    },
                    "entities": []
                }
                """);

        SceneSerializer serializer = new SceneSerializer();
        SceneSerializer.LoadResult result = serializer.loadWithMetadata(file);

        assertNotNull(result.scene());
        assertNotNull(result.metadata());
        assertEquals("scene-abc", result.metadata().id());
        assertEquals("Level 1", result.metadata().displayName());
    }

    @Test
    void loadWithMetadata_legacyFile_generatesMetadata() throws Exception {
        Path file = tempDir.resolve("old_level.scene.json");
        Files.writeString(file, """
                { "entities": [] }
                """);

        SceneSerializer serializer = new SceneSerializer();
        SceneSerializer.LoadResult result = serializer.loadWithMetadata(file);

        assertNotNull(result.metadata());
        assertEquals("old_level", result.metadata().displayName());
        assertNotNull(result.metadata().id());
        assertFalse(result.metadata().id().isEmpty());
    }

    @Test
    void readMetadata_static_readsFromFile() throws Exception {
        Path file = tempDir.resolve("level.scene.json");
        Files.writeString(file, """
                {
                    "metadata": {
                        "id": "static-id",
                        "displayName": "Static Test"
                    },
                    "entities": []
                }
                """);

        SceneMetadata meta = SceneSerializer.readMetadata(file);
        assertNotNull(meta);
        assertEquals("static-id", meta.id());
        assertEquals("Static Test", meta.displayName());
    }

    @Test
    void readMetadata_missingFile_returnsNull() {
        Path file = tempDir.resolve("nonexistent.scene.json");
        assertNull(SceneSerializer.readMetadata(file));
    }

    @Test
    void load_preservesEntities() throws Exception {
        Path file = tempDir.resolve("test.scene.json");
        Files.writeString(file, """
                {
                    "metadata": { "id": "id1", "displayName": "Test" },
                    "entities": [
                        { "name": "Entity1", "parentIndex": -1, "components": {} },
                        { "name": "Entity2", "parentIndex": -1, "components": {} }
                    ]
                }
                """);

        SceneSerializer serializer = new SceneSerializer();
        Scene scene = serializer.load(file);
        assertEquals(2, scene.entityCount());
    }

    @Test
    void roundTrip_preservesMetadata() throws Exception {
        SceneSerializer serializer = new SceneSerializer();
        serializer.registerAdapter(new TransformComponentAdapter());

        Scene original = new Scene();
        original.createEntity("Hero");
        SceneMetadata metadata = new SceneMetadata("round-trip-id", "Round Trip Scene");

        Path file = tempDir.resolve("roundtrip.scene.json");
        serializer.save(original, file, metadata);

        SceneSerializer.LoadResult result = serializer.loadWithMetadata(file);
        assertEquals("round-trip-id", result.metadata().id());
        assertEquals("Round Trip Scene", result.metadata().displayName());
        assertEquals(1, result.scene().entityCount());
    }
}
