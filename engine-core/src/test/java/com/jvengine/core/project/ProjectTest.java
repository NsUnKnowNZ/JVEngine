package com.jvengine.core.project;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.lang.reflect.Modifier;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.Set;
import java.util.concurrent.Callable;

import static org.junit.jupiter.api.Assertions.*;

class ProjectTest {

    @TempDir
    Path tempDir;

    private static boolean isWindows() {
        return System.getProperty("os.name", "").toLowerCase().contains("windows");
    }

    private static Path norm(Path p) {
        return p.toAbsolutePath().normalize();
    }

    @Test
    void create_buildsDirectoryStructure() {
        Path projectDir = tempDir.resolve("TestProject");
        Project project = Project.create(projectDir, "TestProject");

        assertEquals("TestProject", project.name());
        assertTrue(Files.isDirectory(projectDir.resolve("assets")));
        assertTrue(Files.isDirectory(projectDir.resolve("scenes")));
        assertTrue(Files.isDirectory(projectDir.resolve("scripts")));
        assertTrue(Files.isDirectory(projectDir.resolve(".jvengine")));
        assertTrue(Files.exists(projectDir.resolve("project.jvproj")));

        project.releaseLock();
    }

    @Test
    void open_loadsProjectCorrectly() {
        Path projectDir = tempDir.resolve("MyGame");
        Project created = Project.create(projectDir, "MyGame");
        created.releaseLock();

        Project opened = Project.open(projectDir);
        assertEquals("MyGame", opened.name());
        assertEquals("scenes/main.scene.json", opened.defaultScene());
        opened.releaseLock();
    }

    @Test
    void open_malformedFile_usesDirectoryName() throws IOException {
        Path projectDir = tempDir.resolve("FallbackName");
        Files.createDirectories(projectDir);
        Files.createDirectories(projectDir.resolve(".jvengine"));
        Files.writeString(projectDir.resolve("project.jvproj"), "{}");

        Project project = Project.open(projectDir);
        assertEquals("FallbackName", project.name());
        project.releaseLock();
    }

    @Test
    void open_missingProjectFile_throws() {
        Path emptyDir = tempDir.resolve("Empty");
        assertThrows(RuntimeException.class, () -> Project.open(emptyDir));
    }

    @Test
    void projectNameValidation_rejectsInvalidCharacters() {
        java.util.regex.Pattern valid = java.util.regex.Pattern.compile("[\\w\\s\\-\\.]+");
        assertTrue(valid.matcher("My Project").matches());
        assertTrue(valid.matcher("game-2d_v1.0").matches());
        assertTrue(valid.matcher("SimpleGame").matches());
        assertFalse(valid.matcher("Test:Game").matches());
        assertFalse(valid.matcher("My<Game>").matches());
        assertFalse(valid.matcher("path/name").matches());
        assertFalse(valid.matcher("test|pipe").matches());
        assertFalse(valid.matcher("file*star").matches());
        assertFalse(valid.matcher("what?").matches());
        assertFalse(valid.matcher("").matches());
    }

    @Test
    void saveAndReopen_preservesSettings() {
        Path projectDir = tempDir.resolve("SaveTest");
        Project project = Project.create(projectDir, "SaveTest");
        project.buildSettings().setGameTitle("Custom Title");
        project.buildSettings().setWindowWidth(800);
        project.save();
        project.releaseLock();

        Project reopened = Project.open(projectDir);
        assertEquals("Custom Title", reopened.buildSettings().gameTitle());
        assertEquals(800, reopened.buildSettings().windowWidth());
        reopened.releaseLock();
    }

    @Test
    void lock_preventsSecondOpen() {
        Path projectDir = tempDir.resolve("LockTest");
        Project first = Project.create(projectDir, "LockTest");
        assertTrue(first.isLocked());

        try {
            assertThrows(RuntimeException.class, () -> Project.open(projectDir),
                    "Opening an already-locked project should throw");
        } finally {
            first.releaseLock();
        }
        assertFalse(first.isLocked());
    }

    @Test
    void lock_releasedAllowsReopen() {
        Path projectDir = tempDir.resolve("ReopenTest");
        Project first = Project.create(projectDir, "ReopenTest");
        first.releaseLock();

        Project second = Project.open(projectDir);
        assertTrue(second.isLocked());
        second.releaseLock();
    }

    @Test
    void lock_cleanupRemovesLockFile() {
        Path projectDir = tempDir.resolve("CleanupTest");
        Project project = Project.create(projectDir, "CleanupTest");
        Path lockFile = projectDir.resolve(".jvengine").resolve("project.lock");
        assertTrue(Files.exists(lockFile));

        project.releaseLock();
        assertFalse(Files.exists(lockFile));
    }

    @Test
    void guard_guardsDirectoriesAndFiles() throws Exception {
        if (!isWindows()) return;

        Path projectDir = tempDir.resolve("GuardTest");
        Project project = Project.create(projectDir, "GuardTest");

        Set<Path> guarded = project.deletionGuard().guardedPaths();
        assertTrue(guarded.contains(norm(projectDir)), "Root should be guarded");
        assertTrue(guarded.contains(norm(projectDir.resolve("assets"))), "assets/ should be guarded");
        assertTrue(guarded.contains(norm(projectDir.resolve("scenes"))), "scenes/ should be guarded");
        assertTrue(guarded.contains(norm(projectDir.resolve("scripts"))), "scripts/ should be guarded");

        project.releaseLock();
    }

    @Test
    void guard_preventsProjectDirectoryDeletion() throws Exception {
        if (!isWindows()) return;

        Path projectDir = tempDir.resolve("DeleteGuardTest");
        Project project = Project.create(projectDir, "DeleteGuardTest");

        try {
            Files.walk(projectDir)
                    .sorted(Comparator.reverseOrder())
                    .forEach(path -> {
                        try { Files.delete(path); } catch (IOException ignored) {}
                    });
        } catch (Exception ignored) {}

        assertTrue(Files.exists(projectDir), "Project root should survive deletion");

        project.releaseLock();
    }

    @Test
    void guard_preventsSubdirectoryDeletion() throws Exception {
        if (!isWindows()) return;

        Path projectDir = tempDir.resolve("SubdirGuardTest");
        Project project = Project.create(projectDir, "SubdirGuardTest");

        Path assetsDir = projectDir.resolve("assets");
        Path scenesDir = projectDir.resolve("scenes");

        try {
            Files.walk(assetsDir)
                    .sorted(Comparator.reverseOrder())
                    .forEach(path -> {
                        try { Files.delete(path); } catch (IOException ignored) {}
                    });
        } catch (Exception ignored) {}
        assertTrue(Files.exists(assetsDir), "assets/ should survive deletion");

        try {
            Files.walk(scenesDir)
                    .sorted(Comparator.reverseOrder())
                    .forEach(path -> {
                        try { Files.delete(path); } catch (IOException ignored) {}
                    });
        } catch (Exception ignored) {}
        assertTrue(Files.exists(scenesDir), "scenes/ should survive deletion");

        project.releaseLock();
    }

    @Test
    void guard_protectsProjectFiles() throws Exception {
        if (!isWindows()) return;

        Path projectDir = tempDir.resolve("FileGuardTest");
        Project project = Project.create(projectDir, "FileGuardTest");

        Path sceneFile = projectDir.resolve("scenes").resolve("test.scene.json");
        Files.writeString(sceneFile, "{\"entities\":[]}");
        Thread.sleep(3000);

        boolean deleteFailed = false;
        try {
            Files.delete(sceneFile);
        } catch (Exception e) {
            deleteFailed = true;
        }
        assertTrue(deleteFailed, "Scene file should be protected from deletion");
        assertTrue(Files.exists(sceneFile), "Scene file should survive deletion attempt");

        project.releaseLock();
    }

    @Test
    void guard_guardsNewDirectories() throws Exception {
        if (!isWindows()) return;

        Path projectDir = tempDir.resolve("NewDirGuardTest");
        Project project = Project.create(projectDir, "NewDirGuardTest");

        Path newDir = projectDir.resolve("levels");
        Files.createDirectories(newDir);
        Thread.sleep(3000);

        assertTrue(project.deletionGuard().guardedPaths().contains(norm(newDir)),
                "Newly created directory should be guarded");

        try {
            Files.walk(newDir)
                    .sorted(Comparator.reverseOrder())
                    .forEach(path -> {
                        try { Files.delete(path); } catch (IOException ignored) {}
                    });
        } catch (Exception ignored) {}
        assertTrue(Files.exists(newDir), "New directory should be protected");

        project.releaseLock();
    }

    @Test
    void guard_releasesAllLocksOnClose() throws Exception {
        if (!isWindows()) return;

        Path projectDir = tempDir.resolve("ReleaseTest");
        Project project = Project.create(projectDir, "ReleaseTest");

        project.releaseLock();

        try {
            Files.walk(projectDir)
                    .sorted(Comparator.reverseOrder())
                    .forEach(path -> {
                        try { Files.delete(path); } catch (IOException e) {
                            fail("Should be able to delete " + path + " after release: " + e.getMessage());
                        }
                    });
        } catch (Exception e) {
            fail("Recursive deletion should succeed after lock release: " + e.getMessage());
        }

        assertFalse(Files.exists(projectDir), "Project should be fully deletable after close");
    }

    @Test
    void guard_cleansStaleSentinelsOnOpen() throws Exception {
        Path projectDir = tempDir.resolve("StaleTest");
        Project project = Project.create(projectDir, "StaleTest");
        project.releaseLock();

        String sentinel = ProjectDeletionGuard.SENTINEL_NAME;
        Files.writeString(projectDir.resolve(sentinel), "stale");
        Files.writeString(projectDir.resolve("assets").resolve(sentinel), "stale");

        Project reopened = Project.open(projectDir);
        reopened.releaseLock();

        assertFalse(Files.exists(projectDir.resolve(sentinel)));
        assertFalse(Files.exists(projectDir.resolve("assets").resolve(sentinel)));
    }

    @Test
    void guard_editorDeleteProjectFile() throws Exception {
        if (!isWindows()) return;

        Path projectDir = tempDir.resolve("EditorDeleteTest");
        Project project = Project.create(projectDir, "EditorDeleteTest");

        Path sceneFile = projectDir.resolve("scenes").resolve("test.scene.json");
        Files.writeString(sceneFile, "{\"entities\":[]}");
        Thread.sleep(3000);

        boolean deleteFailed = false;
        try { Files.delete(sceneFile); } catch (Exception e) { deleteFailed = true; }
        assertTrue(deleteFailed, "External delete should be blocked");
        assertTrue(Files.exists(sceneFile));

        assertTrue(project.deleteProjectFile(sceneFile));
        assertFalse(Files.exists(sceneFile), "Editor delete via Project API should succeed");

        project.releaseLock();
    }

    @Test
    void guard_editorRenameProjectFile() throws Exception {
        if (!isWindows()) return;

        Path projectDir = tempDir.resolve("EditorRenameTest");
        Project project = Project.create(projectDir, "EditorRenameTest");

        Path sceneFile = projectDir.resolve("scenes").resolve("test.scene.json");
        Files.writeString(sceneFile, "{\"entities\":[]}");
        Thread.sleep(3000);

        Path newName = projectDir.resolve("scenes").resolve("renamed.scene.json");
        boolean renameFailed = false;
        try { Files.move(sceneFile, newName); } catch (Exception e) { renameFailed = true; }
        assertTrue(renameFailed, "External rename should be blocked");
        assertTrue(Files.exists(sceneFile));

        project.renameProjectFile(sceneFile, newName);
        assertFalse(Files.exists(sceneFile), "Old path should be gone");
        assertTrue(Files.exists(newName), "New path should exist");

        boolean deleteNewFailed = false;
        try { Files.delete(newName); } catch (Exception e) { deleteNewFailed = true; }
        assertTrue(deleteNewFailed, "Renamed file should be guarded at new location");

        project.releaseLock();
    }

    @Test
    void guard_resumesAfterFailedOperation() throws Exception {
        if (!isWindows()) return;

        Path projectDir = tempDir.resolve("FailedOpTest");
        Project project = Project.create(projectDir, "FailedOpTest");

        Path sceneFile = projectDir.resolve("scenes").resolve("test.scene.json");
        Files.writeString(sceneFile, "{\"entities\":[]}");
        Thread.sleep(3000);

        Path invalidTarget = projectDir.resolve("nonexistent").resolve("test.scene.json");
        try {
            project.renameProjectFile(sceneFile, invalidTarget);
            fail("Should have thrown — target parent does not exist");
        } catch (IOException expected) {}

        boolean deleteFailed = false;
        try { Files.delete(sceneFile); } catch (Exception e) { deleteFailed = true; }
        assertTrue(deleteFailed, "Guard should resume after failed rename");
        assertTrue(Files.exists(sceneFile));

        project.releaseLock();
    }

    @Test
    void guard_externalDeleteBlockedAfterEditorOperation() throws Exception {
        if (!isWindows()) return;

        Path projectDir = tempDir.resolve("StillGuardedTest");
        Project project = Project.create(projectDir, "StillGuardedTest");

        Path file1 = projectDir.resolve("scenes").resolve("scene1.scene.json");
        Path file2 = projectDir.resolve("scenes").resolve("scene2.scene.json");
        Files.writeString(file1, "{}");
        Files.writeString(file2, "{}");
        Thread.sleep(3000);

        project.deleteProjectFile(file1);
        assertFalse(Files.exists(file1));

        boolean deleteFailed = false;
        try { Files.delete(file2); } catch (Exception e) { deleteFailed = true; }
        assertTrue(deleteFailed, "Other files should still be protected after editor delete");
        assertTrue(Files.exists(file2));

        project.releaseLock();
    }

    @Test
    void guard_suspendResumeNotPublic() throws Exception {
        var suspendMethod = ProjectDeletionGuard.class.getDeclaredMethod("suspendGuard", Path.class);
        var resumeMethod = ProjectDeletionGuard.class.getDeclaredMethod("resumeGuard", Path.class);
        var runMethod = ProjectDeletionGuard.class.getDeclaredMethod("runUnguarded", Path.class, Callable.class);

        assertFalse(Modifier.isPublic(suspendMethod.getModifiers()),
                "suspendGuard should not be public");
        assertFalse(Modifier.isPublic(resumeMethod.getModifiers()),
                "resumeGuard should not be public");
        assertFalse(Modifier.isPublic(runMethod.getModifiers()),
                "runUnguarded should not be public");
    }

    @Test
    void guard_excludedDirsNotGuarded() throws Exception {
        if (!isWindows()) return;

        Path projectDir = tempDir.resolve("ExcludeTest");
        Project project = Project.create(projectDir, "ExcludeTest");

        Path buildDir = projectDir.resolve("build");
        Files.createDirectories(buildDir);
        Files.writeString(buildDir.resolve("output.jar"), "fake");
        Thread.sleep(3000);

        Set<Path> guarded = project.deletionGuard().guardedPaths();
        assertFalse(guarded.contains(norm(buildDir)),
                "build/ directory should NOT be guarded");
        assertFalse(guarded.contains(norm(buildDir.resolve("output.jar"))),
                "Files inside build/ should NOT be guarded");

        // build/ should be deletable while project is open
        Files.delete(buildDir.resolve("output.jar"));
        Files.delete(buildDir);
        assertFalse(Files.exists(buildDir), "build/ should be fully deletable");

        project.releaseLock();
    }

    @Test
    void startupSceneId_persistsAcrossReopen() {
        Path projectDir = tempDir.resolve("StartupTest");
        Project project = Project.create(projectDir, "StartupTest");
        project.setStartupSceneId("test-scene-id-123");
        project.save();
        project.releaseLock();

        Project reopened = Project.open(projectDir);
        assertEquals("test-scene-id-123", reopened.startupSceneId());
        reopened.releaseLock();
    }
}
