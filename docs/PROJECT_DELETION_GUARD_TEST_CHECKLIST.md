# Project Deletion Guard — Test Checklist

## Build and Test Commands

```cmd
REM Full build (all modules, all tests):
gradlew build

REM Run only the deletion guard unit tests:
gradlew :engine-core:test --tests "com.jvengine.core.project.ProjectTest"

REM Launch the editor for manual testing:
gradlew :engine-editor:run
```

## Automated Tests

23 tests in `ProjectTest.java`:

| Test | What it verifies |
|------|-----------------|
| `create_buildsDirectoryStructure` | Project creation creates assets/, scenes/, scripts/, .jvengine/ |
| `open_loadsProjectCorrectly` | Project open loads name and default scene |
| `open_malformedFile_usesDirectoryName` | Fallback name from directory when project file is empty |
| `open_missingProjectFile_throws` | Missing project file throws RuntimeException |
| `projectNameValidation_rejectsInvalidCharacters` | Regex rejects `<>:|?*/` characters |
| `saveAndReopen_preservesSettings` | Build settings persist across save/reopen |
| `lock_preventsSecondOpen` | FileLock prevents second editor instance |
| `lock_releasedAllowsReopen` | Released lock allows reopen |
| `lock_cleanupRemovesLockFile` | Lock file deleted on release |
| `guard_guardsDirectoriesAndFiles` | Root, assets/, scenes/, scripts/ are in guarded set |
| `guard_preventsProjectDirectoryDeletion` | Recursive delete leaves project root alive |
| `guard_preventsSubdirectoryDeletion` | assets/ and scenes/ survive deletion attempts |
| `guard_protectsProjectFiles` | Scene file deletion blocked by native handle |
| `guard_guardsNewDirectories` | New directory detected by watcher and guarded |
| `guard_releasesAllLocksOnClose` | Everything deletable after releaseLock() |
| `guard_cleansStaleSentinelsOnOpen` | Stale legacy sentinel files cleaned on open |
| `guard_editorDeleteProjectFile` | Editor delete via Project API succeeds; external delete is blocked |
| `guard_editorRenameProjectFile` | Editor rename via Project API succeeds; new location is guarded |
| `guard_resumesAfterFailedOperation` | Guard re-engages after a failed rename (target parent missing) |
| `guard_externalDeleteBlockedAfterEditorOperation` | Other files remain protected after an editor delete |
| `guard_suspendResumeNotPublic` | suspendGuard, resumeGuard, runUnguarded are not public (reflection) |
| `guard_excludedDirsNotGuarded` | build/ and its files are not guarded, deletable while open |
| `startupSceneId_persistsAcrossReopen` | Startup scene ID survives save/reopen |

---

## Manual Windows Explorer Test Procedure

### Prerequisites

- Windows 10 or 11
- JDK 21+
- Build the project: `gradlew build`
- Have Windows File Explorer open alongside the editor

### Test 1: Open a Project

1. Launch the editor: `gradlew :engine-editor:run`
2. Create a new 3D project (e.g., "GuardTest")
3. Check the console output — look for:
   ```
   Project deletion guard active for: <path> (<N> handles)
   ```
4. Note the project directory path shown in the console

### Test 2: Try Deleting the Project Root

1. In File Explorer, navigate to the project's **parent** directory
2. Right-click the project folder (e.g., "guardtest") → **Delete**
3. **Expected**: Explorer shows an error: "The action can't be completed because the folder or a file in it is open in another program"
4. Verify the project folder still exists with all its contents

### Test 3: Try Deleting assets/

1. In Explorer, open the project folder
2. Right-click **assets/** → **Delete**
3. **Expected**: Deletion fails with "file in use" error
4. Verify assets/ still exists

### Test 4: Try Deleting scenes/

1. Right-click **scenes/** → **Delete**
2. **Expected**: Deletion fails
3. Verify scenes/ still exists

### Test 5: Try Deleting a Scene File

1. In the editor, create and save a new scene (Scene → New Scene)
2. Wait 3 seconds for the watcher to detect it
3. In Explorer, find the `.scene.json` file inside scenes/
4. Right-click → **Delete**
5. **Expected**: Deletion fails — native handle blocks it
6. Verify the file still exists

### Test 6: Try Deleting project.jvproj

1. In Explorer, right-click **project.jvproj** → **Delete**
2. **Expected**: Deletion fails
3. Verify the file still exists

### Test 7: Try Renaming a Guarded Folder

1. In Explorer, right-click **assets/** → **Rename**
2. Try to rename it to "assets2"
3. **Expected**: Rename fails — Windows blocks rename on handles without FILE_SHARE_DELETE
4. Verify assets/ still has its original name

### Test 8: Try Renaming a Guarded File

1. Right-click **project.jvproj** → **Rename**
2. Try to rename it to "project.old"
3. **Expected**: Rename fails
4. Verify the file still has its original name

### Test 9: Create New Folder While Project is Open

1. In Explorer, create a new folder inside the project (e.g., "levels")
2. Wait 3 seconds for the watcher to detect it
3. Try to delete the new folder
4. **Expected**: Deletion fails — watcher detected it and opened a native handle
5. Verify the folder still exists

### Test 10: Create New File While Project is Open

1. In Explorer or a text editor, create a new file inside scenes/ (e.g., "test.txt")
2. Wait 3 seconds for the watcher to detect it
3. Try to delete the new file
4. **Expected**: Deletion fails — watcher detected it and opened a native handle
5. Verify the file still exists

### Test 11: Shift+Delete (Permanent Delete)

1. Select the project folder in Explorer
2. Press **Shift+Delete** (bypasses Recycle Bin)
3. **Expected**: Operation fails or partially fails
4. Verify the project folder still exists
5. Verify subdirectories still exist

### Test 12: Excluded Directories ARE Deletable

1. Create a "build" folder inside the project via Explorer
2. Create a file inside "build/" (e.g., "output.jar")
3. Wait 3 seconds
4. Try to delete "build/"
5. **Expected**: Deletion succeeds — build/ is an excluded directory
6. This is correct behavior — build artifacts are regenerable

### Test 13: Editor-Owned Delete/Rename

1. If the editor has a "delete scene" feature, try using it
2. **Expected**: The editor uses `Project.deleteProjectFile()` internally, so editor-owned deletes work
3. After the editor delete, the guard should re-engage for remaining files

### Test 14: Close the Project

1. Return to the dashboard (File → Dashboard)
2. Check the console for: `Deletion guard stopped for: <path>`
3. In Explorer, try to delete the project folder
4. **Expected**: Deletion succeeds — all handles released
5. Verify the project folder is fully deleted

### Test 15: Crash/Restart Scenario

1. Open a project in the editor
2. Kill the editor process from Task Manager (simulate crash)
3. Wait a few seconds
4. In Explorer, try to delete the project folder
5. **Expected**: Deletion succeeds — OS closed all handles when the process died
6. Recreate or reopen the project in the editor
7. Verify it opens normally (stale legacy sentinels are cleaned)

### Test 16: Second Editor Instance

1. Open a project in one editor instance
2. Open another editor instance: `gradlew :engine-editor:run`
3. Try to open the same project
4. **Expected**: Second instance shows "Project is already open in another editor instance"
5. First instance continues working normally

---

## Expected Results Summary

| Action | Expected Result |
|--------|----------------|
| Delete project root from Explorer | **Fails** — native handles block deletion |
| Delete assets/ from Explorer | **Fails** — directory handle blocks deletion |
| Delete scenes/ from Explorer | **Fails** — directory handle blocks deletion |
| Delete a scene file from Explorer | **Fails** — file handle blocks deletion |
| Delete project.jvproj from Explorer | **Fails** — file handle blocks deletion |
| Rename guarded folder from Explorer | **Fails** — handle blocks rename |
| Rename guarded file from Explorer | **Fails** — handle blocks rename |
| Create new folder while open | Gets guarded within ~3 seconds |
| Create new file while open | Gets guarded within ~3 seconds |
| Delete build/ from Explorer | **Succeeds** — excluded directory |
| Close project, then delete | **Succeeds** — all handles released |
| Crash and reopen | OS cleans handles; project opens normally |
| Second editor instance | **Blocked** — FileLock prevents double open |
