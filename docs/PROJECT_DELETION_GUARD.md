# Project Deletion Guard

## Overview

The Project Deletion Guard prevents accidental deletion of project files and directories from Windows Explorer while a project is open in the JVEngine editor.

**Windows**: Full prevention via native Win32 file handles (JNA).
**Linux/macOS**: No prevention (the OS allows deletion of open files). The guard is not activated.

## How It Works

When a project is opened on Windows, the guard:

1. **Opens native Win32 handles** on all project directories and files using `CreateFileW` via JNA, with `FILE_SHARE_READ | FILE_SHARE_WRITE` (no `FILE_SHARE_DELETE`). This prevents any process from deleting these paths while handles are open.
2. **Opens directory handles** using `FILE_FLAG_BACKUP_SEMANTICS`, which directly prevents directory deletion without needing sentinel files.
3. **Starts a WatchService** that monitors the project directory tree for new files, new directories, and external deletions.
4. **Guards new content automatically** — when a new file or directory is created (e.g., importing an asset, creating a scene), the watcher detects it and opens a native handle to protect it.
5. **Detects external deletions** — if a guarded path is deleted externally, the editor logs a warning and shows a dialog.
6. **Handles WatchService overflow** — if the OS reports too many changes at once, the guard rescans the entire project tree to pick up any missed paths.

### Why Native Handles

Java's standard file I/O on Windows opens files with `FILE_SHARE_DELETE`, which allows other processes to delete them even while they're open. Java's `FileLock` is advisory and doesn't prevent deletion either. Memory-mapped files are bypassed by JDK 25's POSIX-style deletion on Windows 11. NTFS ACL DENY entries are bypassed via the parent directory's `DELETE_CHILD` permission.

The only reliable mechanism is opening file handles **without** `FILE_SHARE_DELETE`. The guard uses JNA to call Win32 `CreateFileW` directly, bypassing Java's forced `FILE_SHARE_DELETE` behavior.

### Architecture

```
EditorApp / Project
    |
    v
ProjectDeletionGuard (orchestrator)
    |-- WindowsNativeDeletionGuard --- Win32 handles via JNA (CreateFileW/CloseHandle)
    |-- DeletionGuardPolicy         --- decides what to guard (skip build/cache/temp)
    +-- WatchService thread         --- monitors for new files / external deletions
```

### Path Normalization

All guarded paths are normalized to `toAbsolutePath().normalize()` before being stored as handle map keys. This prevents duplicate handles for the same file referred to by different path representations (e.g., `C:\foo\bar\..\baz` vs `C:\foo\baz`). On Windows, `Path.equals()` and `Path.hashCode()` are case-insensitive, so case differences are handled correctly.

### What Gets Guarded

**Directories:** All project directories except build/cache/IDE directories at the project root level:
- `build/` — Gradle build output (regenerable)
- `out/` — IDE output (regenerable)
- `.gradle/` — Gradle cache (regenerable)
- `.idea/` — IntelliJ IDEA files (regenerable)
- `node_modules/` — npm dependencies (regenerable)

These exclusions apply ONLY to direct children of the project root. A directory named `build/` deep inside `assets/` WOULD be guarded.

**Files:** All project files except:
- `project.lock` — editor's own lock file
- `.engine-folder.lock` — legacy sentinel files (cleaned on open)
- `guard_script.ps1` — legacy PowerShell script (cleaned on open)
- `*.log`, `*.tmp`, `*.bak` — temporary/log files

Files inside excluded directories (e.g., `build/output.jar`) are NOT guarded.

### Guard Policy

The `DeletionGuardPolicy` class controls what gets guarded. It has a configurable handle limit (default 10,000) to stay well below the Windows per-process handle limit (~16,384). When the limit is reached, a warning is logged and additional files are skipped. Directories are always guarded regardless of the handle count.

### File Protection

All guarded files are opened with `GENERIC_READ` and shared `FILE_SHARE_READ | FILE_SHARE_WRITE` access. This means:
- The editor can still read and write project files normally (Java NIO opens with all share flags)
- External tools can read the files
- No process can delete or rename guarded files while the project is open

### What Happens When Explorer Tries to Delete

**Right-click → Delete (Recycle Bin):**
Explorer attempts to move the folder. Since it contains files and directories with open handles that don't share delete access, the move fails immediately. Explorer shows "The action can't be completed because the folder or a file in it is open in another program."

**Shift+Delete (Permanent):**
Explorer recursively attempts to delete files. Every directory has a native handle preventing deletion, and every important file has a handle preventing deletion. The entire project structure survives.

**Rename:**
Renaming a guarded directory or file in Explorer is also blocked, because Windows implements rename as a form of delete+create internally.

### Editor-Owned File Operations

The editor needs to delete/rename files for its own operations (e.g., deleting a scene, renaming an asset). The `Project` class provides safe public methods for this:

- `Project.deleteProjectFile(Path)` — suspends the guard, deletes the file, and resumes the guard. If the delete fails, the guard re-engages automatically.
- `Project.renameProjectFile(Path source, Path target)` — suspends the guard on the source, moves the file, then guards the new location. If the move fails, the guard re-engages on the source.
- `Project.runEditorFileOperation(Path, Callable<T>)` — temporarily suspends deletion protection on the given path, runs the action, and always resumes protection in a `finally` block. For trusted editor/internal use only; must not be exposed to scripts or untrusted plugins.

These methods are the **only** way for code outside the `com.jvengine.core.project` package to perform guarded file operations. The underlying suspension methods (`suspendGuard`, `resumeGuard`, `runUnguarded`) on `ProjectDeletionGuard` are package-private and inaccessible to external code.

### Why Guard Suspension Is Restricted

Game scripts (`GameScript` subclasses) and editor plugins (`EditorPlugin` subclasses) must not be able to disable deletion protection. The API enforces this through Java visibility:

1. `suspendGuard`, `resumeGuard`, and `runUnguarded` are **package-private** on `ProjectDeletionGuard` — only classes in `com.jvengine.core.project` can call them.
2. `EditorPluginContext` does not expose `Project` or `ProjectDeletionGuard`.
3. `PluginContext` does not expose `Project`.
4. `GameScript` does not have access to `Project`.

All trusted editor file operations (scene delete, asset rename, etc.) must go through the `Project.deleteProjectFile`, `Project.renameProjectFile`, or `Project.runEditorFileOperation` methods.

### JNA Availability

If JNA fails to load (missing from classpath or native library error), the guard logs a warning and continues in detection-only mode: the WatchService still monitors for changes, but no file handles are opened and deletion is not prevented.

## Project Close

When the project is closed:

1. `ProjectDeletionGuard.close()` sets the active flag to false (prevents new guard operations)
2. Closes the WatchService (stops accepting new events)
3. Interrupts and joins the watcher thread (waits up to 2 seconds for in-flight events to finish)
4. Nulls the native guard reference (prevents late watcher events from opening new handles)
5. Closes all native Win32 handles via `CloseHandle`
6. Cleans up any legacy sentinel files from previous versions

After closing, the project directory can be freely deleted or renamed.

## Crash Recovery

If the editor crashes:

1. The OS closes all file handles held by the JVM process (both Java and JNA handles)
2. There are no external subprocesses to clean up
3. Legacy sentinel files from old engine versions are cleaned up on next project open via `cleanSentinels()`

## Limitations

1. **Windows-only prevention**: The guard only prevents deletion on Windows. On Linux/macOS, the guard is not activated because those OSes allow deletion of files with open handles.

2. **JNA dependency**: Requires `net.java.dev.jna:jna` on the classpath. If unavailable, the guard degrades to detection-only mode (WatchService monitoring without prevention).

3. **Large projects**: For projects with more than ~10,000 files, some files may not be guarded. Directories are always guarded. A warning is logged when the handle limit is reached, listing the first unguarded file. The limit exists to stay below the Windows per-process handle limit (~16,384).

4. **Excluded directories deletable**: `build/`, `out/`, `.gradle/`, `.idea/`, and `node_modules/` at the project root level are intentionally NOT guarded. They are regenerable build artifacts and can be deleted while the project is open.

5. **WatchService delay**: Newly created files/directories are detected by the WatchService with a small delay (typically 1-3 seconds). During this window, new content is not yet protected.

6. **Symlinks**: Symlinks inside the project directory are guarded like regular files/directories. The guard does NOT follow symlinks or guard their targets — only the symlink entry itself is protected.

## Configuration

The guard is enabled automatically when a project is opened on Windows. There is no user-facing configuration to disable it. If JNA fails to load, the guard silently degrades and the project opens without deletion protection (logged as a warning).

## Migration From Previous Versions

Previous versions used a PowerShell subprocess with `.engine-folder.lock` sentinel files. The current version:
- No longer creates sentinel files
- No longer spawns a PowerShell subprocess
- Cleans up any stale sentinel files and guard scripts from previous versions on project open
- Uses in-process JNA calls for instant handle management (no subprocess startup delay)
