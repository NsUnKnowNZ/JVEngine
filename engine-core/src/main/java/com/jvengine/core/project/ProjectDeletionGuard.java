package com.jvengine.core.project;

import com.jvengine.core.Logger;

import java.io.*;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

public final class ProjectDeletionGuard implements Closeable {

    private static final Logger LOG = Logger.create(ProjectDeletionGuard.class);
    private static final boolean IS_WINDOWS =
            System.getProperty("os.name", "").toLowerCase().contains("windows");
    static final String SENTINEL_NAME = ".engine-folder.lock";

    private final Path projectDir;
    private final AtomicBoolean active = new AtomicBoolean(false);

    private volatile WindowsNativeDeletionGuard nativeGuard;
    private DeletionGuardPolicy policy;
    private Thread watchThread;
    private WatchService watchService;
    private final Map<WatchKey, Path> watchKeyDirs = new ConcurrentHashMap<>();
    private volatile boolean handleLimitWarned;

    private Consumer<String> externalDeletionListener;

    public ProjectDeletionGuard(Path projectDir) {
        this.projectDir = projectDir;
    }

    public void setExternalDeletionListener(Consumer<String> listener) {
        this.externalDeletionListener = listener;
    }

    public void start() {
        if (!IS_WINDOWS) {
            LOG.info("Deletion guard is Windows-only; skipping on this platform");
            return;
        }
        if (active.getAndSet(true)) return;

        try {
            policy = new DeletionGuardPolicy(projectDir);

            if (WindowsNativeDeletionGuard.isAvailable()) {
                nativeGuard = new WindowsNativeDeletionGuard();
                initialScan();
                LOG.info("Project deletion guard active for: {} ({} handles)",
                        projectDir, nativeGuard.handleCount());
            } else {
                LOG.warn("JNA not available; deletion prevention disabled (detection-only mode)");
            }

            startWatcher();
        } catch (UnsatisfiedLinkError | NoClassDefFoundError e) {
            LOG.warn("JNA failed to load; deletion prevention disabled: {}", e.getMessage());
            nativeGuard = null;
            try {
                startWatcher();
            } catch (IOException ioe) {
                LOG.warn("WatchService also failed: {}", ioe.getMessage());
                active.set(false);
            }
        } catch (Exception e) {
            LOG.warn("Failed to start deletion guard: {}", e.getMessage());
            active.set(false);
            if (nativeGuard != null) { nativeGuard.close(); nativeGuard = null; }
        }
    }

    private void initialScan() throws IOException {
        if (!Files.isDirectory(projectDir) || nativeGuard == null) return;
        Files.walkFileTree(projectDir, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                if (!policy.shouldGuardDirectory(dir)) {
                    return FileVisitResult.SKIP_SUBTREE;
                }
                nativeGuard.guardDirectory(dir);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                if (policy.shouldGuardFile(file)) {
                    if (nativeGuard.handleCount() < policy.maxHandles()) {
                        nativeGuard.guardFile(file);
                    } else if (!handleLimitWarned) {
                        LOG.warn("Handle limit reached ({}). Some files will not be protected.",
                                policy.maxHandles());
                        handleLimitWarned = true;
                    }
                }
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFileFailed(Path file, IOException exc) {
                LOG.warn("Could not visit {}: {}", file, exc.getMessage());
                return FileVisitResult.CONTINUE;
            }
        });
    }

    private void startWatcher() throws IOException {
        watchService = FileSystems.getDefault().newWatchService();
        registerDirTree(projectDir);

        watchThread = new Thread(this::watchLoop, "DeletionGuard-Watcher");
        watchThread.setDaemon(true);
        watchThread.start();
    }

    private void registerDirTree(Path root) throws IOException {
        if (!Files.isDirectory(root)) return;
        try (var stream = Files.walk(root)) {
            stream.filter(Files::isDirectory).forEach(dir -> {
                try {
                    WatchKey key = dir.register(watchService,
                            StandardWatchEventKinds.ENTRY_CREATE,
                            StandardWatchEventKinds.ENTRY_DELETE);
                    watchKeyDirs.put(key, dir);
                } catch (IOException e) {
                    LOG.warn("Could not watch directory: {}", dir);
                }
            });
        }
    }

    private void watchLoop() {
        while (active.get()) {
            WatchKey key;
            try {
                key = watchService.poll(2, TimeUnit.SECONDS);
            } catch (InterruptedException | ClosedWatchServiceException e) {
                break;
            }
            if (key == null) continue;

            Path dir = watchKeyDirs.get(key);
            if (dir == null) { key.cancel(); continue; }

            boolean overflowed = false;
            for (WatchEvent<?> event : key.pollEvents()) {
                WatchEvent.Kind<?> kind = event.kind();
                if (kind == StandardWatchEventKinds.OVERFLOW) {
                    overflowed = true;
                    continue;
                }

                @SuppressWarnings("unchecked")
                Path child = dir.resolve(((WatchEvent<Path>) event).context());

                if (kind == StandardWatchEventKinds.ENTRY_CREATE) {
                    handleCreated(child);
                } else if (kind == StandardWatchEventKinds.ENTRY_DELETE) {
                    handleDeleted(child);
                }
            }

            if (overflowed) {
                rescanProject();
            }

            boolean valid = key.reset();
            if (!valid) {
                watchKeyDirs.remove(key);
            }
        }
    }

    private void rescanProject() {
        if (!active.get()) return;
        LOG.warn("WatchService overflow detected — rescanning project tree");
        try {
            if (nativeGuard != null) {
                initialScan();
            }
            registerDirTree(projectDir);
            LOG.info("Rescan complete: {} handles active",
                    nativeGuard != null ? nativeGuard.handleCount() : 0);
        } catch (IOException e) {
            LOG.warn("Rescan failed: {}", e.getMessage());
        }
    }

    private void handleCreated(Path path) {
        WindowsNativeDeletionGuard guard = nativeGuard;
        if (!active.get() || guard == null) return;
        try {
            if (!Files.exists(path)) return;
            if (Files.isDirectory(path)) {
                guardNewTree(path, guard);
            } else if (policy.shouldGuardFile(path)) {
                if (guard.handleCount() < policy.maxHandles()) {
                    guard.guardFile(path);
                } else if (!handleLimitWarned) {
                    LOG.warn("Handle limit reached ({}). New file not protected: {}",
                            policy.maxHandles(), path);
                    handleLimitWarned = true;
                }
            }
        } catch (Exception e) {
            LOG.warn("Error guarding new path {}: {}", path, e.getMessage());
        }
    }

    private void guardNewTree(Path root) {
        guardNewTree(root, nativeGuard);
    }

    private void guardNewTree(Path root, WindowsNativeDeletionGuard guard) {
        if (!policy.shouldGuardDirectory(root)) return;
        try {
            if (guard != null) {
                guard.guardDirectory(root);
            }
            WatchKey key = root.register(watchService,
                    StandardWatchEventKinds.ENTRY_CREATE,
                    StandardWatchEventKinds.ENTRY_DELETE);
            watchKeyDirs.put(key, root);

            try (var stream = Files.walk(root)) {
                stream.forEach(child -> {
                    try {
                        if (Files.isDirectory(child) && !child.equals(root)) {
                            if (policy.shouldGuardDirectory(child)) {
                                if (guard != null) {
                                    guard.guardDirectory(child);
                                }
                                WatchKey k = child.register(watchService,
                                        StandardWatchEventKinds.ENTRY_CREATE,
                                        StandardWatchEventKinds.ENTRY_DELETE);
                                watchKeyDirs.put(k, child);
                            }
                        } else if (Files.isRegularFile(child) && policy.shouldGuardFile(child)
                                && guard != null
                                && guard.handleCount() < policy.maxHandles()) {
                            guard.guardFile(child);
                        }
                    } catch (IOException e) {
                        LOG.warn("Could not guard new path: {}", child);
                    }
                });
            }
        } catch (IOException e) {
            LOG.warn("Could not watch new directory: {}", root);
        }
    }

    private void handleDeleted(Path path) {
        WindowsNativeDeletionGuard guard = nativeGuard;
        if (guard != null && guard.isGuarded(path)) {
            String rel = projectDir.relativize(path).toString();
            LOG.warn("Externally deleted guarded path: {}", rel);
            if (externalDeletionListener != null) {
                externalDeletionListener.accept(rel);
            }
        }
    }

    void suspendGuard(Path path) {
        if (nativeGuard == null) return;
        if (Files.isDirectory(path)) {
            nativeGuard.releaseAll(path);
        } else {
            nativeGuard.releaseGuard(path);
        }
    }

    void resumeGuard(Path path) {
        if (nativeGuard == null || !Files.exists(path)) return;
        try {
            if (Files.isDirectory(path)) {
                guardNewTree(path);
            } else if (policy.shouldGuardFile(path)) {
                nativeGuard.guardFile(path);
            }
        } catch (Exception e) {
            LOG.warn("Failed to resume guard on {}: {}", path, e.getMessage());
        }
    }

    <T> T runUnguarded(Path path, Callable<T> action) throws Exception {
        suspendGuard(path);
        try {
            return action.call();
        } finally {
            resumeGuard(path);
        }
    }

    public Set<Path> guardedPaths() {
        return nativeGuard != null ? nativeGuard.guardedPaths() : Set.of();
    }

    public boolean isActive() {
        return active.get();
    }

    @Override
    public void close() {
        if (!active.getAndSet(false)) return;

        if (watchService != null) {
            try { watchService.close(); } catch (IOException ignored) {}
        }
        if (watchThread != null) {
            watchThread.interrupt();
            try { watchThread.join(2000); } catch (InterruptedException ignored) {}
        }

        WindowsNativeDeletionGuard guard = nativeGuard;
        nativeGuard = null;
        if (guard != null) {
            guard.close();
        }

        cleanSentinels(projectDir);
        watchKeyDirs.clear();

        LOG.info("Deletion guard stopped for: {}", projectDir);
    }

    /** Removes legacy sentinel files and guard scripts from previous engine versions. */
    public static void cleanSentinels(Path projectDir) {
        if (!Files.isDirectory(projectDir)) return;
        try (var stream = Files.walk(projectDir)) {
            stream.filter(p -> p.getFileName().toString().equals(SENTINEL_NAME))
                    .forEach(p -> {
                        try { Files.deleteIfExists(p); } catch (IOException ignored) {}
                    });
        } catch (IOException ignored) {}
        Path scriptFile = projectDir.resolve(".jvengine").resolve("guard_script.ps1");
        try { Files.deleteIfExists(scriptFile); } catch (IOException ignored) {}
    }
}
