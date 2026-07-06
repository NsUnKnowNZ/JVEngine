package com.jvengine.core.project;

import java.nio.file.Path;
import java.util.Set;

final class DeletionGuardPolicy {

    private static final Set<String> EXCLUDED_ROOT_DIR_NAMES = Set.of(
            "build", "out", ".gradle", ".idea", "node_modules"
    );

    private static final Set<String> EXCLUDED_FILE_NAMES = Set.of(
            "project.lock", "guard_script.ps1",
            ProjectDeletionGuard.SENTINEL_NAME
    );

    private static final Set<String> EXCLUDED_EXTENSIONS = Set.of(
            ".log", ".tmp", ".bak"
    );

    private final Path projectDir;
    private final int maxHandles;

    DeletionGuardPolicy(Path projectDir) {
        this(projectDir, 10_000);
    }

    DeletionGuardPolicy(Path projectDir, int maxHandles) {
        this.projectDir = projectDir.toAbsolutePath().normalize();
        this.maxHandles = maxHandles;
    }

    boolean shouldGuardDirectory(Path dir) {
        Path normalized = dir.toAbsolutePath().normalize();
        if (normalized.equals(projectDir)) return true;
        Path parent = normalized.getParent();
        if (parent != null && parent.equals(projectDir)) {
            String name = normalized.getFileName().toString().toLowerCase();
            return !EXCLUDED_ROOT_DIR_NAMES.contains(name);
        }
        return true;
    }

    boolean shouldGuardFile(Path file) {
        String name = file.getFileName().toString().toLowerCase();
        if (EXCLUDED_FILE_NAMES.contains(name)) return false;
        for (String ext : EXCLUDED_EXTENSIONS) {
            if (name.endsWith(ext)) return false;
        }
        return true;
    }

    int maxHandles() {
        return maxHandles;
    }
}
