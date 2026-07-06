# JVEngine — Engine Improvement Roadmap

**Date**: 2026-07-06
**Based on**: Full audit of 124 source files, 47 unit tests, and manual code inspection
**Engine version**: 0.1.0

---

## How to read this document

Every item below is a concrete, actionable improvement tied to specific files in the current codebase. Items within each section are ordered by suggested implementation sequence — do them top to bottom. Cross-section dependencies are noted where they exist.

**Difficulty**: Easy (<1 hour), Medium (1–4 hours), Hard (1–3 days)
**Risk**: Low (isolated change, unlikely to break anything), Medium (touches multiple systems, moderate regression surface), High (deep architectural change, wide blast radius)

---

## 1. Release Blockers

> **Status: ALL 7 FIXED** (2026-07-06). All fixes verified by full build (8 modules, 0 errors) and 59 passing unit tests. See details below for what changed.

These were bugs that produced wrong behavior, crashed the engine, or lost user data.

---

### 1.1 ~~AssetDatabase.scanForNewAssets() returns wrong count~~ FIXED

**Fix applied**: Replaced `int count = 0` with `int beforeSize = byUuid.size()` and `byUuid.size() - count` with `byUuid.size() - beforeSize`.
**Files changed**: `AssetDatabase.java`
**Tests added**: `AssetDatabaseTest.java` — 5 tests (scan count, incremental additions, unknown extensions, no assets dir, save/load round-trip)

---

### 1.2 ~~MeshRendererComponentAdapter.toJson() does not serialize modelFile~~ FIXED

**Fix applied**: Added `modelFile` field to `MeshRendererComponent` (getter/setter). Updated `toJson()` to write `modelFile` when present. Updated `fromJson()` to call `setModelFile()` on the component after construction.
**Files changed**: `MeshRendererComponent.java`, `MeshRendererComponentAdapter.java`

---

### 1.3 ~~GltfImporter crashes on unsupported accessor types~~ FIXED

**Fix applied**: Replaced `throw RuntimeException` with `LOG.warn()` + return empty array in `readAccessorFloat()` (accessor type and component type switches) and `readAccessorInt()` (component type switch). Three crash points eliminated.
**Files changed**: `GltfImporter.java`

---

### 1.4 ~~Project.open() NPE on malformed project file~~ FIXED

**Fix applied**: Added null/missing check for `"name"` field — falls back to directory name when absent.
**Files changed**: `Project.java`
**Tests added**: `ProjectTest.java` — 5 tests (create structure, open, malformed file fallback, missing file throws, save/reopen round-trip)

---

### 1.5 ~~Script onDestroy() never called~~ FIXED

**Fix applied**: Added `Scene.DestroyListener` functional interface and `addDestroyListener()` method to `Scene`. `destroyEntity()` now notifies all listeners before removing components. `ScriptSystem` registers a listener on first update that calls `onDestroy()` on the entity's script instance (with try-catch for safety).
**Files changed**: `Scene.java`, `ScriptSystem.java`
**Tests added**: 2 tests in `SceneTest.java` — listener called before removal, listener called for children

---

### 1.6 ~~URLClassLoader leak in ScriptCompiler~~ FIXED

**Fix applied**: Hoisted `scriptClassLoader` reference outside the try block in `PreviewRunner`. In the `finally` block, the class loader is closed if it's a `URLClassLoader` (after plugins are disabled but before renderer/audio disposal, so classes are no longer in use).
**Files changed**: `PreviewRunner.java`

---

### 1.7 ~~Plugin ClassLoaders never closed~~ FIXED

**Fix applied**: In `PluginManager.disableAll()`, after calling `onDisable()` on each plugin, the class loader is closed if it's a `URLClassLoader`.
**Files changed**: `PluginManager.java`

---

## 2. Stability Improvements

These prevent crashes and resource leaks in normal usage. Not data-loss bugs, but they degrade the experience over time.

---

### 2.1 ~~AudioManager.playOneShot() source pool~~ FIXED

**Fix applied**: Added `reclaimOrCreateSource()` method to `AudioManager`. Before creating a new OpenAL source, it scans the existing `sources` list for any in `AL_STOPPED` state and reuses the first one found (clearing its buffer binding). Only calls `alGenSources()` if no stopped source is available. This caps source growth during rapid sound playback.
**Files changed**: `AudioManager.java`

---

### 2.2 ~~Validate project name characters~~ FIXED

**Fix applied**: After the New Project name input dialog in `EditorApp.createNewProject()`, the name is validated with `rawName.matches("[\\w\\s\\-\\.]+")`. If it contains invalid characters (`:`, `<`, `>`, `"`, `|`, `?`, `*`, `/`, `\\`, etc.), an error alert is shown with a clear message explaining allowed characters, and project creation is aborted.
**Files changed**: `EditorApp.java`
**Tests added**: 1 test in `ProjectTest.java` — `projectNameValidation_rejectsInvalidCharacters` validates the regex pattern against 10 valid/invalid name cases

---

### 2.3 ~~Wrap bare RuntimeExceptions with cause chains~~ FIXED

**Fix applied**: All RuntimeException throw sites in catch blocks already chained the original cause (`e`) — this was correct in the codebase. The remaining issue was in `GameExporter` and `ScriptCompiler` where catch blocks converted exceptions to user-facing messages but lost the exception type and cause chain. Fixed by including `e.getClass().getSimpleName()` in error messages. `GameExporter` now also appends the root cause when available (`Caused by: ...`).
**Files changed**: `GameExporter.java`, `ScriptCompiler.java`
**Tests added**: 2 tests in `GameExporterTest.java` — export output validation

---

### 2.4 ~~Graceful Vulkan unavailability~~ FIXED

**Fix applied**: Wrapped `renderer.init()` in a try-catch in both `Main.java` (launcher) and `PreviewRunner.java` (editor preview). On failure, the launcher prints a clear diagnostic message to stderr listing the reason, what to check (drivers, GPU support, Vulkan runtime), disposes the window, and returns cleanly. The editor preview reports the error through the `onScriptErrors` callback so it appears in the editor console.
**Files changed**: `Main.java`, `PreviewRunner.java`

---

### 2.5 ~~CrashReporter stderr output~~ FIXED

**Fix applied**: After writing the crash report file, `CrashReporter` now prints to stderr: the crash header, the report file path, and the exception class/message. If the crash report file itself fails to write, the same info is still printed to stderr (without the file path).
**Files changed**: `CrashReporter.java`
**Tests added**: 2 tests in `CrashReporterTest.java` — verifies crash file creation, stderr output, and system info content

---

## 3. Editor Usability Improvements

> **Status: ALL 6 IMPLEMENTED** (2026-07-06). All features verified by full build (8 modules, 0 errors) and 64 passing unit tests. See details below.

---

### 3.1 ~~Entity drag-and-drop reparenting in hierarchy~~ DONE

**Implementation**: `SceneHierarchyPanel` now uses `TreeView<EntityItem>` where `EntityItem` is a record carrying both the entity name and its index. `TreeCell` has drag-and-drop handlers: `DRAG_DETECTED` puts the entity index on the dragboard, `DRAG_OVER` accepts moves from other cells, `DRAG_DROPPED` updates the dragged entity's `parentIndex` and refreshes. Cycle detection prevents dropping an ancestor onto its descendant.
**Files changed**: `SceneHierarchyPanel.java`

---

### 3.2 ~~Command palette~~ DONE

**Implementation**: Created `CommandPalette.java` — a `Popup` with a styled `TextField` and `ListView<Command>`. Commands registered as `Command` records with name, category, and `Runnable`. Ctrl+Shift+P toggles it. As the user types, the list filters by name or category (case-insensitive). Arrow keys navigate, Enter executes, Escape closes. 15 commands registered: Save, Dashboard, Undo, Redo, Add Entity, Delete, Play, Stop, Export, Build Settings, Prefab operations, Import Model, Scene Diff.
**Files changed**: `EditorApp.java` (added `CommandPalette` field, `registerCommands()`, Ctrl+Shift+P key filter)
**Files created**: `panels/CommandPalette.java`

---

### 3.3 ~~Search entities and components~~ DONE

**Implementation**: Added a `TextField` with "Search entities..." placeholder above the `TreeView` in `SceneHierarchyPanel`. On text change, `refresh()` filters: `buildTreeItem()` returns `null` for entities that don't match (case-insensitive substring) and have no matching descendants, so parent entities with matching children remain visible.
**Files changed**: `SceneHierarchyPanel.java`

---

### 3.4 ~~Component copy/paste~~ DONE

**Implementation**: Added `clipboardComponentName` and `clipboardComponentData` fields to `EditorState` with `copyComponent()` and `hasClipboardComponent()` methods. `ComponentEditorBase` provides `createCopyPasteButtons()` that shows Copy/Paste buttons on every component header. Copy deep-copies the component JSON. Paste overwrites matching component properties, with undo support. Paste button is disabled when clipboard is empty or component type doesn't match.
**Files changed**: `EditorState.java`, `componenteditors/ComponentEditorBase.java` (all 14 editors inherit the buttons)

---

### 3.5 ~~Multi-select entities~~ DONE

**Implementation**: Added `ObservableList<Integer> selectedEntities` to `EditorState`. `selectEntity(int)` syncs both the list and the legacy `IntegerProperty`. `selectEntities(List)` handles multi-select. `SceneHierarchyPanel` uses `SelectionMode.MULTIPLE` and collects all selected tree items into entity indices. `InspectorPanel` shows "N entities selected" when multiple are selected. `EditorApp.deleteEntity()` deletes all selected entities (in reverse index order to avoid index shifting).
**Files changed**: `EditorState.java`, `SceneHierarchyPanel.java`, `InspectorPanel.java`, `EditorApp.java`

---

### 3.6 ~~Split InspectorPanel into per-component editors~~ DONE

**Implementation**: Created `componenteditors/` package with `ComponentEditorBase` abstract class and 14 concrete editors: `TransformEditor`, `MeshRendererEditor`, `CameraEditor`, `ScriptEditor`, `SpriteEditor`, `RigidBody2DEditor`, `BoxCollider2DEditor`, `AudioSourceEditor`, `SpriteAnimationEditor`, `AnimationEditor`, `ParticleEmitterEditor`, `UIImageEditor`, `UITextEditor`, `UIButtonEditor`. Each extends `ComponentEditorBase` which provides shared helpers (`labeledField`, `formatFloat`, `createFloatRow`, `createVec3Editor`, `buildMaterialOptions`, etc.) and the copy/paste + remove buttons. `InspectorPanel` went from 1711 lines to 227 lines — it now dispatches to registered editors via a `Map<String, ComponentEditorBase>`.
**Files changed**: `InspectorPanel.java` (rewritten)
**Files created**: 15 files in `componenteditors/` package

---

## 4. Main Screen and Onboarding Improvements

These make the first 5 minutes of using JVEngine better.

---

### 4.1 Fix "Empty 3D" template description

**Why it matters**: The template card says "no objects" but the template actually creates a Camera entity. This is misleading to new users.

**Files**: `engine-core/src/main/java/com/jvengine/core/project/ProjectTemplate.java:13`

**Difficulty**: Easy
**Risk**: Low

**Order**: 1

**What to change**: Update the description to "Empty scene with a default camera" or similar.

**How to test**: Launch editor, look at the Empty 3D card. Description should match what the template creates.

---

### 4.2 Template preview thumbnails

**Why it matters**: The four template cards show only text. A small thumbnail image for each template helps users understand what they're choosing — especially beginners who don't know what "First Person 3D" produces.

**Files**: `engine-editor/src/main/java/com/jvengine/editor/DashboardScreen.java:130-180`

**Difficulty**: Easy
**Risk**: Low

**Order**: 2

**What to change**: Create 4 small PNG screenshots (200x150) of each template's output and place them in `engine-editor/src/main/resources/`. Load them as `ImageView` in the template cards, displayed above the description text.

**How to test**: Launch editor. Each template card should show a representative image.

---

### 4.3 Make "Learn" section cards functional

**Why it matters**: The dashboard has a "Learn" section with cards (Getting Started, Scripting Guide, API Reference) that do nothing when clicked. Non-functional UI elements frustrate users and erode trust in the product.

**Files**: `engine-editor/src/main/java/com/jvengine/editor/DashboardScreen.java:229-260`

**Difficulty**: Easy
**Risk**: Low

**Order**: 3

**What to change**: Two options: (a) Link cards to the README sections or docs files using `HostServices.showDocument()` to open the file/URL in the default browser. (b) Show an inline `TextArea` with markdown content from `docs/`. Option (a) is simpler.

**How to test**: Click "Getting Started" card. README.md or a relevant doc should open in the browser.

---

### 4.4 Editor preferences with persistent state

**Why it matters**: Window size, position, last-opened project, panel splitter positions — none of this persists between sessions. Users must reconfigure their layout every time.

**Files**: New file: `engine-editor/src/main/java/com/jvengine/editor/EditorPreferences.java`

**Difficulty**: Medium
**Risk**: Low

**Order**: 4

**What to change**: Create `EditorPreferences` that reads/writes a JSON file at `~/.jvengine/editor-prefs.json`. Store: window width/height/x/y, splitter ratios, last project path, auto-open-last-project toggle. Load on startup in `EditorApp.start()`, save on exit in the close handler.

**How to test**: Resize the editor window and rearrange panels. Close and reopen. Window should restore to the same size and position.

---

## 5. Rendering Improvements

These make the engine produce better-looking output.

---

### 5.1 Directional light (basic lighting)

**Why it matters**: Without any lighting, all 3D scenes look flat and unshaded. A single directional light with ambient is the minimum viable lighting for any 3D engine. This is the single biggest visual quality improvement possible.

**Files**: `engine-renderer-vulkan/src/main/resources/shaders/mesh.vert`, `engine-renderer-vulkan/src/main/resources/shaders/mesh.frag`, `engine-renderer-vulkan/src/main/java/com/jvengine/renderer/vulkan/VulkanRenderer.java`

**Difficulty**: Hard
**Risk**: Medium (shader changes affect all rendering; normals must be passed through the pipeline)

**Order**: 1

**What to change**: (1) Expand vertex format from 8 floats to 11 floats: pos3 + normal3 + color3 + uv2. Update `Mesh.createCube()` and `GltfImporter` to include normals. (2) Add a `LightUBO` alongside the view/projection UBO with fields: `vec3 lightDirection`, `vec3 lightColor`, `float ambientStrength`. (3) In `mesh.frag`, compute `float diff = max(dot(normal, lightDir), 0.0); vec3 lit = (ambient + diff) * lightColor;` and multiply with texture color. (4) Add a `DirectionalLightComponent` so scenes can configure light direction and color.

**How to test**: Open a 3D project. The cube should show shading — one side bright, opposite side darker. Rotating the camera should reveal the lighting direction.

---

### 5.2 Frustum culling

**Why it matters**: Every entity is drawn every frame regardless of whether it's visible. With 500+ entities, this wastes GPU time on objects behind or beside the camera. Frustum culling is the simplest and most impactful rendering optimization.

**Files**: `engine-renderer-vulkan/src/main/java/com/jvengine/renderer/vulkan/VulkanRenderer.java:360-393`

**Difficulty**: Medium
**Risk**: Low (culling is purely additive — if wrong, objects just pop in/out, no crash)

**Order**: 2

**What to change**: Extract the view-projection matrix from the UBO. For each entity, compute an AABB from the mesh bounds + world transform. Test the AABB against the 6 frustum planes (JOML has `FrustumIntersection`). Skip the draw call if fully outside. Add `Mesh.bounds()` storing the AABB of the mesh vertices.

**How to test**: Open the profiler panel. Place 100 entities in a line. Look at only 10 of them. Draw call count in the profiler should show ~10, not 100. Rotate to see all 100 — draw calls should increase.

---

### 5.3 Texture mipmapping

**Why it matters**: Without mipmaps, textures viewed at a distance show shimmering/aliasing artifacts. Mipmapping is standard in all 3D renderers and significantly improves visual quality at distance.

**Files**: `engine-renderer-vulkan/src/main/java/com/jvengine/renderer/vulkan/Texture.java`

**Difficulty**: Medium
**Risk**: Low

**Order**: 3

**What to change**: In `createFromFile()` / `createFromPixels()`, calculate `mipLevels = floor(log2(max(width, height))) + 1`. Create the VkImage with that many mip levels. After uploading the base level, generate mipmaps using `vkCmdBlitImage` in a loop, halving dimensions each level. Set the sampler `maxLod` to `mipLevels`.

**How to test**: Apply a checkerboard texture to a floor plane. Move the camera far away. Without mipmaps: shimmer. With mipmaps: smooth fade.

---

### 5.4 Instanced rendering for identical meshes

**Why it matters**: 100 cubes = 100 draw calls. With instancing, 100 cubes sharing the same mesh+material become 1 draw call. This is the key to rendering large scenes.

**Files**: `engine-renderer-vulkan/src/main/java/com/jvengine/renderer/vulkan/VulkanRenderer.java:360-393`

**Difficulty**: Hard
**Risk**: Medium (requires vertex shader changes, new buffer management)

**Order**: 4 (after frustum culling — they compose well)

**What to change**: (1) Group entities by mesh+material key. (2) For each group, build a per-instance buffer with the world matrix and tint of each entity. (3) Upload to a staging buffer each frame. (4) Use `vkCmdDrawIndexed` with `instanceCount > 1`. (5) In the vertex shader, read the model matrix from the instance buffer instead of push constants.

**How to test**: Place 1000 cubes in a scene. Check the profiler: draw calls should be ~1 (or a handful if multiple materials), not 1000. FPS should stay above 60.

---

## 6. Asset Pipeline Improvements

These make importing and managing assets smoother.

---

### 6.1 Wire audio clip loading from project assets

**Why it matters**: The audio system supports WAV loading (`AudioClip.loadWav()`), but it's never used from the asset pipeline. All audio in both the launcher and exported games is limited to 3 hardcoded procedural tones (jump, land, ping). Users can't use their own sound files.

**Files**: `engine-core/src/main/java/com/jvengine/core/audio/AudioManager.java`, `engine-runtime/src/main/java/com/jvengine/runtime/GameRunner.java:188-192`, `engine-editor/src/main/java/com/jvengine/editor/preview/PreviewRunner.java`

**Difficulty**: Easy
**Risk**: Low

**Order**: 1

**What to change**: In `GameRunner` and `PreviewRunner`, after creating procedural tones, scan the project's `assets/audio/` directory for `.wav` files. For each file, call `AudioClip.loadWav(path)` and register it with `audioManager.registerClip(filename_without_extension, clip)`. Scripts can then call `playSound("myfile")`.

**How to test**: Place a `explosion.wav` in the project's `assets/audio/`. Write a script: `playSound("explosion")`. Press Play. The sound should play.

---

### 6.2 Asset delete and rename in the browser

**Why it matters**: The asset browser only supports Import. Users can't delete unwanted assets or rename files without leaving the editor and using the OS file manager.

**Files**: `engine-editor/src/main/java/com/jvengine/editor/EditorApp.java` (asset browser section)

**Difficulty**: Easy
**Risk**: Low (operates on the filesystem under `assets/`)

**Order**: 2

**What to change**: Add a right-click context menu to asset browser items with "Rename" and "Delete" options. Rename: show a `TextInputDialog`, call `Files.move()`. Delete: show a confirmation `Alert`, call `Files.delete()`, remove from `AssetDatabase`. Both should mark the project dirty.

**How to test**: Right-click an asset. Click Rename, enter new name. File should be renamed. Right-click another asset, click Delete, confirm. File should be gone from both the browser and the filesystem.

---

### 6.3 Drag-and-drop assets to inspector fields

**Why it matters**: Assigning a texture or mesh to a component currently requires selecting from a dropdown. Drag-and-drop from the asset browser to an inspector field is the standard workflow in every game engine.

**Files**: `engine-editor/src/main/java/com/jvengine/editor/EditorApp.java` (asset browser + inspector sections)

**Difficulty**: Medium
**Risk**: Low

**Order**: 3

**What to change**: On the asset browser `TreeView`, set a `DragDetected` handler that puts the asset's relative path into the `Dragboard`. On material/mesh fields in the inspector, add a `DragOver` handler that accepts `TransferMode.COPY` and a `DragDropped` handler that reads the path and updates the component JSON.

**How to test**: Import a PNG texture. Drag it from the asset browser onto a SpriteComponent's material field. The sprite should update to use the new texture.

---

### 6.4 Asset import validation

**Why it matters**: The import button copies any file into the project without checking if it's a valid asset. Importing a `.exe` or a corrupt PNG creates a broken asset entry.

**Files**: `engine-core/src/main/java/com/jvengine/core/assets/AssetDatabase.java:25-36`

**Difficulty**: Easy
**Risk**: Low

**Order**: 4

**What to change**: After copying the file, validate based on type: for images, try loading the header with stb_image to confirm it's valid. For models, check the glTF magic bytes. For audio, check WAV header. If validation fails, delete the copied file, remove the database entry, and show an error.

**How to test**: Try importing a `.txt` file renamed to `.png`. Should show an error instead of creating a broken asset entry.

---

## 7. Scripting Improvements

These make the scripting workflow more useful for game developers.

---

### 7.1 Document that scripts must be in the default package

**Why it matters**: Scripts with a `package` declaration compile successfully but throw `ClassNotFoundException` at runtime because `ScriptCompiler` loads classes by simple name without package prefix. Users who follow Java conventions will hit this silently.

**Files**: `README.md`, example scripts in `Project.java`

**Difficulty**: Easy
**Risk**: Low

**Order**: 1

**What to change**: Add a note to README.md in the Scripting section: "Scripts must not include a `package` statement. Place them directly in the `scripts/` folder." Add a comment at the top of `PlayerController.java` and `PlatformerController.java` templates.

**How to test**: Verify README mentions this. Create a script with `package foo;` — the error message should now be understandable in context of the docs.

---

### 7.2 Detect package declarations and show a clear error

**Why it matters**: Even with documentation, users will add `package` statements. The engine should catch this at compile time and give a helpful error instead of a confusing `ClassNotFoundException`.

**Files**: `engine-core/src/main/java/com/jvengine/core/scripting/ScriptCompiler.java`

**Difficulty**: Easy
**Risk**: Low

**Order**: 2

**What to change**: Before compilation, scan each source file's first non-blank, non-comment line. If it starts with `package `, add an error: `"Script '" + filename + "' must not have a package declaration. Remove the 'package' line."` Return early with the error.

**How to test**: Write a script with `package mypackage;`. Press Play. Console should show a clear message about removing the package line, not "ClassNotFoundException".

---

### 7.3 Script hot-reload during preview

**Why it matters**: Stopping and restarting preview to test script changes breaks flow. Hot-reload lets users edit scripts and see results in 1–2 seconds without restarting.

**Files**: `engine-editor/src/main/java/com/jvengine/editor/preview/PreviewRunner.java`, `engine-core/src/main/java/com/jvengine/core/scripting/ScriptCompiler.java`

**Difficulty**: Hard
**Risk**: High (class reloading in a running JVM is inherently fragile — stale references, state loss)

**Order**: 3

**What to change**: In `PreviewRunner`, add a `WatchService` on the `scripts/` directory. When a `.java` file changes, recompile all scripts. For each running `ScriptComponent`, replace the instance: call `onDestroy()` on the old instance, create a new instance from the new ClassLoader, call `onStart()`. Close the old ClassLoader. Non-trivial: script state (member variables) is lost on reload — document this.

**How to test**: Press Play. While running, change the speed variable in `PlayerController.java` from 5 to 20. Save the file. Within 2 seconds, the entity should move faster without restarting preview.

---

## 8. Export/Build Improvements

These make the exported game more robust and portable.

---

### 8.1 Bundle JRE with exported games (jlink)

**Why it matters**: Exported games require users to have JDK 21+ installed. Most gamers don't have a JDK. Without a bundled runtime, the game simply won't start.

**Files**: `engine-core/src/main/java/com/jvengine/core/build/GameExporter.java`

**Difficulty**: Hard
**Risk**: Medium (jlink has module system requirements; LWJGL uses unnamed modules)

**Order**: 1

**What to change**: After collecting JARs, call `jlink` via `ProcessBuilder` to create a minimal JRE image in the export directory. Update the `.bat`/`.sh` launcher scripts to use the bundled `java` executable instead of the system one. Add a `bundleJre` toggle in `BuildSettings`. Since LWJGL uses automatic modules, the jlink invocation needs `--add-modules` with explicit module names.

**How to test**: Export a game with `bundleJre=true`. Copy the export folder to a machine without Java installed. Run the `.bat` file. The game should launch.

---

### 8.2 Wire up icon in exported game

**Why it matters**: `BuildSettings` has an `iconPath` field but it's never used. Exported games have no icon — the window shows a generic Java icon, and the executable has no branding.

**Files**: `engine-core/src/main/java/com/jvengine/core/build/GameExporter.java`, `engine-core/src/main/java/com/jvengine/core/build/BuildSettings.java`

**Difficulty**: Easy
**Risk**: Low

**Order**: 2

**What to change**: In `GameExporter`, copy the icon file to the export directory. In the generated launcher scripts, add GLFW window icon setup: load the icon PNG in `GameRunner.init()` via `stb_image` and call `glfwSetWindowIcon()`. If `jpackage` is used later, it can also embed the icon in the `.exe`.

**How to test**: Set an icon in Build Settings, export the game. Launch it — the window titlebar should show the custom icon.

---

### 8.3 Cross-platform native bundling

**Why it matters**: Exported games only include native libraries for the build machine's OS. A game built on Windows won't run on Linux because the LWJGL `.so` files are missing.

**Files**: `engine-core/src/main/java/com/jvengine/core/build/GameExporter.java`, `build.gradle.kts`

**Difficulty**: Medium
**Risk**: Medium (native library resolution is platform-specific; needs testing on each target)

**Order**: 3

**What to change**: In Gradle, declare LWJGL native dependencies for all three platforms (Windows, Linux, macOS). In `GameExporter`, include all three native JARs in the `lib/` directory. In the launcher script, detect the OS and add the appropriate native JAR to the classpath, or use LWJGL's built-in native extraction.

**How to test**: Export on Windows. Copy to a Linux machine. Run the `.sh` launcher. The game should start.

---

## 9. Performance Improvements

These make the engine faster with large scenes.

---

### 9.1 Spatial grid for physics collision

**Why it matters**: `Physics2DSystem` uses O(n²) nested loops to check all collider pairs (lines 59-153). With 200 colliders, that's 19,900 pair checks per frame. A spatial hash grid reduces this to near-linear.

**Files**: `engine-core/src/main/java/com/jvengine/core/physics2d/Physics2DSystem.java:59-153`

**Difficulty**: Medium
**Risk**: Low (drop-in optimization — same results, fewer checks)

**Order**: 1

**What to change**: Create a `SpatialGrid2D` that divides space into cells. Each frame, clear the grid, insert all colliders by AABB. Only check pairs within the same or adjacent cells. Cell size should be ~2× the largest collider half-extent.

**How to test**: Create a scene with 500 box colliders spread over a large area. Measure `Physics2DSystem` time in the profiler before and after. Should see 5-10× improvement. All existing physics tests (4 tests) should still pass.

---

### 9.2 ComponentStore iteration order

**Why it matters**: `ComponentStore` uses `HashMap`, which iterates in undefined order. This means entity processing order can vary between runs, causing non-deterministic behavior in physics and rendering. Switching to `LinkedHashMap` preserves insertion order.

**Files**: `engine-core/src/main/java/com/jvengine/core/ecs/ComponentStore.java:10`

**Difficulty**: Easy
**Risk**: Low

**Order**: 2

**What to change**: Replace `new HashMap<>()` at line 10 with `new LinkedHashMap<>()`. No other changes needed — the API is identical.

**How to test**: Run all 47 tests — should pass. Create 10 entities in order, iterate `componentStore.entities()`, confirm the order matches creation order.

---

### 9.3 Texture deduplication

**Why it matters**: If the same texture file is loaded twice (e.g., two models sharing a texture), `VulkanRenderer` creates duplicate Vulkan images, image views, samplers, and descriptor sets. This wastes GPU memory.

**Files**: `engine-renderer-vulkan/src/main/java/com/jvengine/renderer/vulkan/VulkanRenderer.java:222`

**Difficulty**: Easy
**Risk**: Low

**Order**: 3

**What to change**: Add a `Map<String, Texture> textureCache` keyed by file path. In `Texture.createFromFile()`, check the cache first. If the path is already loaded, return the cached `Texture`. Register new textures in the cache.

**How to test**: Import two models that share the same texture file. Check GPU memory (via Vulkan memory allocator stats or Profiler). Should allocate the texture only once.

---

## 10. Documentation Improvements

These help users understand and use the engine.

---

### 10.1 Fix README accuracy

**Why it matters**: README.md claims "All milestones (0–12) complete" but several milestone features are not implemented: tilemaps, skeletal animation, terrain, visual scripting, networking, package manager. This misleads users about the engine's capabilities.

**Files**: `README.md`

**Difficulty**: Easy
**Risk**: Low

**Order**: 1

**What to change**: Add a "Current Limitations" section listing unimplemented features from the milestone roadmap. Change "All milestones (0–12) complete" to "Core milestones (0–6) complete, milestones 7–12 partially implemented."

**How to test**: Read the README. Compare each claimed feature against the codebase. Every claim should be accurate.

---

### 10.2 Add Javadoc to public API classes

**Why it matters**: No public class or method has Javadoc. Users writing scripts or plugins must read source code to understand the API. Even one-line descriptions on `GameScript` methods would save significant time.

**Files**: `engine-core/src/main/java/com/jvengine/core/scripting/GameScript.java`, `engine-core/src/main/java/com/jvengine/core/ecs/Scene.java`, `engine-core/src/main/java/com/jvengine/core/ecs/Component.java`, and other public-facing classes

**Difficulty**: Medium
**Risk**: Low

**Order**: 2

**What to change**: Add Javadoc to: (1) all `GameScript` public methods (the primary user-facing API), (2) all `Scene` public methods (used by plugin authors), (3) all component classes. Focus on usage examples, parameter meanings, and return values. Enable `javadoc` task in Gradle.

**How to test**: Run `gradlew javadoc`. Should produce an HTML API reference with no errors. Spot-check 5 key classes for useful descriptions.

---

### 10.3 Expand test coverage for non-native systems

**Why it matters**: 47 tests exist but only cover pure-logic classes. Scene serialization, project creation, and build settings could be tested without native libraries. More tests mean safer refactoring.

**Files**: `engine-core/src/test/java/` (new test files)

**Difficulty**: Medium
**Risk**: Low

**Order**: 3

**What to change**: Add tests for: (1) `SceneSerializer` round-trip with all 16 component types using mock adapters that return simple JSON. (2) `Project.create()` and `Project.open()` using temp directories. (3) `AssetDatabase` import, scan, save, and load with temp directories. (4) `ProjectTemplate` creation. These all use only filesystem I/O, no native libraries.

**How to test**: Run `gradlew :engine-core:test`. New tests should pass. Target: 80+ total tests.

---

## 11. Long-Term Advanced Features

These are large features from the roadmap that require significant effort but would transform the engine. Listed in priority order.

---

### 11.1 Live scene viewport in editor

**Why it matters**: The editor viewport currently shows a gray placeholder. Users must press Play to see anything. Every competing engine shows the scene live in the editor. This is the single largest UX gap.

**Files**: `engine-editor/src/main/java/com/jvengine/editor/EditorApp.java`, new: `engine-editor/src/main/java/com/jvengine/editor/viewport/ViewportRenderer.java`

**Difficulty**: Hard
**Risk**: High (Vulkan-JavaFX integration is uncharted territory)

**Order**: 1

**Approach**: Create a headless Vulkan renderer that renders to an off-screen framebuffer. Use `vkCmdCopyImageToBuffer` to read pixels. Convert to a JavaFX `WritableImage` via `PixelWriter`. Display in an `ImageView` updated at 30fps. Camera control: capture mouse drag events on the ImageView, translate to camera transforms.

**How to test**: Open a project with a cube. The viewport should show the cube without pressing Play. Drag to orbit. Resize the viewport panel — rendering should adapt.

---

### 11.2 3D physics integration

**Why it matters**: The engine has 2D physics but no 3D collisions. 3D games can't have any physics interactions. This limits the engine to visual-only 3D scenes.

**Files**: New module or package under `engine-core`

**Difficulty**: Hard
**Risk**: Medium

**Order**: 2

**Approach**: Integrate JBullet (Java port of Bullet Physics) or write a simple 3D AABB/sphere collision system. Add `RigidBody3DComponent`, `BoxCollider3DComponent`, `SphereCollider3DComponent`. Create `Physics3DSystem` mirroring the 2D system structure. Expose to scripts via `GameScript.rigidBody3D()`.

**How to test**: Place two cubes in a 3D scene, one above the other. The top one should fall and land on the bottom one. Script raycasting should hit 3D colliders.

---

### 11.3 PBR material system and normal mapping

**Why it matters**: Modern 3D games expect physically-based rendering. The current material is just a texture wrapper. PBR materials (base color, metallic, roughness, normal map) would make the engine viable for real 3D games.

**Files**: `engine-renderer-vulkan/src/main/java/com/jvengine/renderer/vulkan/Material.java`, shaders, `VulkanRenderer.java`

**Difficulty**: Hard
**Risk**: Medium

**Order**: 3 (depends on 5.1 — basic lighting)

**Approach**: Expand `Material` to hold: base color texture, metallic-roughness texture, normal map, emission texture, and scalar fallbacks. Update the fragment shader to implement the Cook-Torrance BRDF. Add tangent vectors to the vertex format for normal mapping.

**How to test**: Import a PBR-ready glTF model (e.g., from Khronos sample models). The model should render with visible metallic reflections and normal-mapped surface detail.

---

### 11.4 Tilemap system for 2D

**Why it matters**: The engine supports 2D games but has no tilemap — the most fundamental 2D level design tool. Building a level from individual sprite entities is impractical.

**Files**: New: `engine-core/src/main/java/com/jvengine/core/tilemap/`

**Difficulty**: Hard
**Risk**: Low

**Order**: 4

**Approach**: `TilemapComponent` stores a 2D int grid + a `TilesetData` (texture + tile size). `TilemapRenderer` draws all tiles in one or a few draw calls using instancing or a generated mesh. `TilemapCollisionGenerator` creates `BoxCollider2DComponent` for solid tiles. Add a tilemap editor panel in the editor.

**How to test**: Create a 2D project. Add a tilemap with a tileset. Paint tiles. Press Play — tiles should render and player should collide with solid tiles.

---

### 11.5 Animation state machine and blending

**Why it matters**: The current animation system plays one clip at a time with no transitions. Character animation requires blending between walk, run, idle, and jump clips with smooth transitions.

**Files**: `engine-core/src/main/java/com/jvengine/core/animation/`

**Difficulty**: Hard
**Risk**: Medium

**Order**: 5

**Approach**: Create `AnimationStateMachine` with states (each referencing an `AnimationClip`) and transitions (conditions, blend duration). `AnimationSystem` evaluates the state machine and cross-fades between clips using linear interpolation of transform values.

**How to test**: Create two animation clips (idle: Y oscillating slowly, walk: Y oscillating faster). Set up a state machine that transitions based on a velocity threshold. When the entity moves, it should smoothly blend from idle to walk animation.

---

### 11.6 Shadow mapping

**Why it matters**: Shadows ground objects in the scene and add depth. Without shadows, objects appear to float.

**Files**: New render pass in `VulkanRenderer.java`, new shaders

**Difficulty**: Hard
**Risk**: Medium (adds an extra render pass, changes the pipeline)

**Order**: 6 (depends on 5.1 — basic lighting)

**Approach**: Add a depth-only render pass from the light's perspective into a shadow map texture. In the main fragment shader, sample the shadow map to determine if the fragment is in shadow. Use PCF (percentage-closer filtering) for soft edges. Start with directional light shadows only.

**How to test**: Place a cube above a ground plane with a directional light. The cube should cast a visible shadow on the ground. Move the cube — the shadow should move with it.

---

## Suggested Global Implementation Order

Within each phase, items can be done in the order listed within their section.

**Phase 1 — Bugs and safety (1–2 days)**
All items from Section 1 (Release Blockers) and Section 2 (Stability), in order listed.

**Phase 2 — Immediate usability (2–3 days)**
- 4.1 Fix template description
- 10.1 Fix README accuracy
- 7.1 Document script packaging constraint
- 7.2 Script package detection error
- 6.1 Wire audio clips from assets
- 3.3 Entity search
- 3.4 Component copy/paste

**Phase 3 — Visual quality and editor (1–2 weeks)**
- 5.1 Directional lighting
- 5.2 Frustum culling
- 5.3 Texture mipmapping
- 3.1 Entity drag-and-drop hierarchy
- 3.2 Command palette
- 4.4 Editor preferences
- 6.2 Asset delete/rename
- 8.2 Wire up icon in export

**Phase 4 — Performance and robustness (1 week)**
- 9.1 Spatial grid for physics
- 9.2 ComponentStore ordering
- 9.3 Texture deduplication
- 5.4 Instanced rendering
- 10.2 Javadoc
- 10.3 Expand tests

**Phase 5 — Advanced (multi-week each)**
- 11.1 Live scene viewport
- 8.1 Bundle JRE with export
- 8.3 Cross-platform natives
- 3.5 Multi-select entities
- 3.6 InspectorPanel refactor
- 7.3 Script hot-reload

**Phase 6 — Major features (months)**
- 11.2 3D physics
- 11.3 PBR materials
- 11.4 Tilemap system
- 11.5 Animation state machine
- 11.6 Shadow mapping
