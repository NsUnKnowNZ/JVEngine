package com.jvengine.core.assets;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class AssetDatabaseTest {

    @TempDir
    Path tempDir;

    @Test
    void scanForNewAssets_returnsNewCount() throws IOException {
        Path assetsDir = tempDir.resolve("assets");
        Files.createDirectories(assetsDir);
        Files.writeString(assetsDir.resolve("tex1.png"), "fake");
        Files.writeString(assetsDir.resolve("tex2.png"), "fake");

        AssetDatabase db = new AssetDatabase(tempDir.resolve(".jvengine/asset-db.json"));

        int found = db.scanForNewAssets(tempDir);
        assertEquals(2, found, "Should find 2 new assets on first scan");

        int foundAgain = db.scanForNewAssets(tempDir);
        assertEquals(0, foundAgain, "Should find 0 new assets on second scan");
    }

    @Test
    void scanForNewAssets_detectsIncrementalAdditions() throws IOException {
        Path assetsDir = tempDir.resolve("assets");
        Files.createDirectories(assetsDir);
        Files.writeString(assetsDir.resolve("model.glb"), "fake");

        AssetDatabase db = new AssetDatabase(tempDir.resolve(".jvengine/asset-db.json"));
        assertEquals(1, db.scanForNewAssets(tempDir));

        Files.writeString(assetsDir.resolve("another.png"), "fake");
        assertEquals(1, db.scanForNewAssets(tempDir), "Should find only the 1 new file");
    }

    @Test
    void scanForNewAssets_ignoresUnknownExtensions() throws IOException {
        Path assetsDir = tempDir.resolve("assets");
        Files.createDirectories(assetsDir);
        Files.writeString(assetsDir.resolve("readme.txt"), "fake");
        Files.writeString(assetsDir.resolve("notes.md"), "fake");

        AssetDatabase db = new AssetDatabase(tempDir.resolve(".jvengine/asset-db.json"));
        assertEquals(0, db.scanForNewAssets(tempDir), "Should skip unknown file types");
    }

    @Test
    void scanForNewAssets_noAssetsDir_returnsZero() {
        AssetDatabase db = new AssetDatabase(tempDir.resolve(".jvengine/asset-db.json"));
        assertEquals(0, db.scanForNewAssets(tempDir));
    }

    @Test
    void saveAndLoad_roundTrips() throws IOException {
        Path dbFile = tempDir.resolve(".jvengine/asset-db.json");
        AssetDatabase db = new AssetDatabase(dbFile);
        db.register("assets/tex.png", AssetType.TEXTURE);
        db.register("assets/model.glb", AssetType.MESH);
        db.save();

        AssetDatabase db2 = new AssetDatabase(dbFile);
        db2.load();
        assertEquals(2, db2.allAssets().size());
        assertNotNull(db2.getByPath("assets/tex.png"));
        assertNotNull(db2.getByPath("assets/model.glb"));
        assertEquals(AssetType.TEXTURE, db2.getByPath("assets/tex.png").type());
    }
}
