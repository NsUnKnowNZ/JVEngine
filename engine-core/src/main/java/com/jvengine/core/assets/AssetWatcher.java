package com.jvengine.core.assets;

import com.jvengine.core.Disposable;
import com.jvengine.core.Logger;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static java.nio.file.StandardWatchEventKinds.*;

public final class AssetWatcher implements Disposable {

    private static final Logger LOG = Logger.create(AssetWatcher.class);

    private final WatchService watchService;
    private final Map<WatchKey, Path> watchKeys = new HashMap<>();
    private final List<AssetChangeListener> listeners = new ArrayList<>();
    private final Path rootDir;

    public AssetWatcher(Path directory) {
        this.rootDir = directory;
        try {
            this.watchService = directory.getFileSystem().newWatchService();
            registerRecursive(directory);
            LOG.info("Asset watcher started on: {}", directory);
        } catch (IOException e) {
            throw new RuntimeException("Failed to create asset watcher", e);
        }
    }

    private void registerRecursive(Path dir) throws IOException {
        Files.walkFileTree(dir, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path d, BasicFileAttributes attrs) {
                if (d.getFileName() != null && d.getFileName().toString().startsWith(".")) {
                    return FileVisitResult.SKIP_SUBTREE;
                }
                try {
                    WatchKey key = d.register(watchService, ENTRY_CREATE, ENTRY_MODIFY, ENTRY_DELETE);
                    watchKeys.put(key, d);
                } catch (IOException e) {
                    LOG.warn("Failed to watch directory: {}", d);
                }
                return FileVisitResult.CONTINUE;
            }
        });
    }

    public void poll() {
        WatchKey key;
        while ((key = watchService.poll()) != null) {
            Path dir = watchKeys.get(key);
            if (dir == null) {
                key.cancel();
                continue;
            }

            for (WatchEvent<?> event : key.pollEvents()) {
                if (event.kind() == OVERFLOW) continue;

                @SuppressWarnings("unchecked")
                WatchEvent<Path> pathEvent = (WatchEvent<Path>) event;
                Path changed = dir.resolve(pathEvent.context());
                Path relative = rootDir.relativize(changed);

                if (event.kind() == ENTRY_CREATE && Files.isDirectory(changed)) {
                    try {
                        registerRecursive(changed);
                    } catch (IOException e) {
                        LOG.warn("Failed to watch new directory: {}", changed);
                    }
                }

                for (AssetChangeListener listener : listeners) {
                    listener.onAssetChanged(relative, event.kind());
                }
            }

            if (!key.reset()) {
                watchKeys.remove(key);
            }
        }
    }

    public void addListener(AssetChangeListener listener) {
        listeners.add(listener);
    }

    @Override
    public void dispose() {
        try {
            watchService.close();
        } catch (IOException e) {
            LOG.warn("Failed to close watch service: {}", e.getMessage());
        }
    }

    @FunctionalInterface
    public interface AssetChangeListener {
        void onAssetChanged(Path relativePath, WatchEvent.Kind<?> kind);
    }
}
