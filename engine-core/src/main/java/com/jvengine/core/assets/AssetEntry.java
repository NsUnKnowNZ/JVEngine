package com.jvengine.core.assets;

import java.util.UUID;

public final class AssetEntry {

    private final UUID uuid;
    private final String path;
    private final AssetType type;
    private long lastModified;

    public AssetEntry(UUID uuid, String path, AssetType type, long lastModified) {
        this.uuid = uuid;
        this.path = path;
        this.type = type;
        this.lastModified = lastModified;
    }

    public static AssetEntry create(String relativePath, AssetType type) {
        return new AssetEntry(UUID.randomUUID(), relativePath, type, System.currentTimeMillis());
    }

    public UUID uuid() { return uuid; }
    public String path() { return path; }
    public AssetType type() { return type; }
    public long lastModified() { return lastModified; }

    public void setLastModified(long lastModified) {
        this.lastModified = lastModified;
    }

    @Override
    public String toString() {
        return type + " [" + uuid + "] " + path;
    }
}
