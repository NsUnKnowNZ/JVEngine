package com.jvengine.core.assets;

import com.google.gson.*;
import com.jvengine.core.Logger;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.*;
import java.util.stream.Collectors;

public final class AssetDatabase {

    private static final Logger LOG = Logger.create(AssetDatabase.class);
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final Path dbFile;
    private final Map<UUID, AssetEntry> byUuid = new LinkedHashMap<>();
    private final Map<String, AssetEntry> byPath = new HashMap<>();

    public AssetDatabase(Path dbFile) {
        this.dbFile = dbFile;
    }

    public AssetEntry importAsset(Path sourceFile, Path projectAssetsDir, String relativeTarget) {
        Path targetPath = projectAssetsDir.resolve(relativeTarget);
        try {
            Files.createDirectories(targetPath.getParent());
            Files.copy(sourceFile, targetPath, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new RuntimeException("Failed to import asset: " + sourceFile, e);
        }

        AssetType type = AssetType.fromExtension(relativeTarget);
        AssetEntry entry = AssetEntry.create("assets/" + relativeTarget, type);
        register(entry);

        LOG.info("Imported asset: {} -> {}", sourceFile, entry);
        return entry;
    }

    public AssetEntry register(String relativePath, AssetType type) {
        AssetEntry existing = byPath.get(relativePath);
        if (existing != null) return existing;

        AssetEntry entry = AssetEntry.create(relativePath, type);
        register(entry);
        return entry;
    }

    private void register(AssetEntry entry) {
        byUuid.put(entry.uuid(), entry);
        byPath.put(entry.path(), entry);
    }

    public AssetEntry getByUuid(UUID uuid) {
        return byUuid.get(uuid);
    }

    public AssetEntry getByPath(String relativePath) {
        return byPath.get(relativePath);
    }

    public List<AssetEntry> getByType(AssetType type) {
        return byUuid.values().stream()
                .filter(e -> e.type() == type)
                .collect(Collectors.toList());
    }

    public Collection<AssetEntry> allAssets() {
        return Collections.unmodifiableCollection(byUuid.values());
    }

    public int scanForNewAssets(Path projectDir) {
        Path assetsDir = projectDir.resolve("assets");
        if (!Files.isDirectory(assetsDir)) return 0;

        int count = 0;
        try {
            Files.walkFileTree(assetsDir, new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                    String relative = projectDir.relativize(file).toString().replace('\\', '/');
                    if (!byPath.containsKey(relative)) {
                        AssetType type = AssetType.fromExtension(file.getFileName().toString());
                        if (type != AssetType.UNKNOWN) {
                            register(relative, type);
                            LOG.info("Discovered asset: {}", relative);
                        }
                    }
                    return FileVisitResult.CONTINUE;
                }
            });
        } catch (IOException e) {
            LOG.warn("Failed to scan assets directory: {}", e.getMessage());
        }

        int newCount = byUuid.size() - count;
        return newCount;
    }

    public void save() {
        JsonObject root = new JsonObject();
        JsonArray assets = new JsonArray();

        for (AssetEntry entry : byUuid.values()) {
            JsonObject obj = new JsonObject();
            obj.addProperty("uuid", entry.uuid().toString());
            obj.addProperty("path", entry.path());
            obj.addProperty("type", entry.type().name());
            obj.addProperty("lastModified", entry.lastModified());
            assets.add(obj);
        }

        root.add("assets", assets);

        try {
            Files.createDirectories(dbFile.getParent());
            Files.writeString(dbFile, GSON.toJson(root));
        } catch (IOException e) {
            throw new RuntimeException("Failed to save asset database", e);
        }
    }

    public void load() {
        if (!Files.exists(dbFile)) return;

        try {
            String json = Files.readString(dbFile);
            JsonObject root = GSON.fromJson(json, JsonObject.class);
            JsonArray assets = root.getAsJsonArray("assets");
            if (assets == null) return;

            for (JsonElement elem : assets) {
                JsonObject obj = elem.getAsJsonObject();
                UUID uuid = UUID.fromString(obj.get("uuid").getAsString());
                String path = obj.get("path").getAsString();
                AssetType type = AssetType.valueOf(obj.get("type").getAsString());
                long lastModified = obj.get("lastModified").getAsLong();

                AssetEntry entry = new AssetEntry(uuid, path, type, lastModified);
                register(entry);
            }

            LOG.info("Loaded {} assets from database", byUuid.size());
        } catch (IOException e) {
            LOG.warn("Failed to load asset database: {}", e.getMessage());
        }
    }

    public Path dbFile() { return dbFile; }
}
