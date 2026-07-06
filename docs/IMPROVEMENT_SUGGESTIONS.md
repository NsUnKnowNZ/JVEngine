# JVEngine — Improvement Suggestions

**Date**: 2026-07-06
**Based on**: Full engine audit of 124 source files across 8 modules

---

## Priority 1: Must-Fix Before Release

These are bugs or gaps that would cause real problems for users.

### 1.1 OpenAL Source Leak (Critical)
- **Files**: `AudioManager.java:68-79`, `AudioSystem.java`
- **Problem**: `playOneShot()` creates a new OpenAL source each call. `cleanupFinished()` exists but is never called anywhere in the game loop. Sources accumulate until hitting the OpenAL limit (~256), after which audio silently fails.
- **Fix**: Call `audioManager.cleanupFinished()` every frame in `AudioSystem.update()`. Alternatively, maintain a source pool of fixed size.

### 1.2 Test Coverage — Partially Addressed
- **Files**: `engine-core/src/test/java/` — 9 test classes, 47 tests
- **Status**: JUnit 5 added, initial test suite created and passing (100%). Coverage now includes: Scene, ComponentStore, TransformComponent, TransformSystem, SpriteAnimationComponent, AnimationClip, Physics2DSystem, Raycast2D, BuildSettings.
- **Remaining gap**: Systems requiring native libraries (Vulkan renderer, audio, windowing, scripting, project I/O, scene serialization) have no automated tests. Consider headless/mock patterns for these.

### 1.3 AssetDatabase.scanForNewAssets() Bug (Medium)
- **File**: `AssetDatabase.java:74-99`
- **Problem**: `count` is initialized to 0, never updated. Return value `byUuid.size() - count` always returns total count, not new count.
- **Fix**: `int beforeSize = byUuid.size();` before walk, `return byUuid.size() - beforeSize;` after.

### 1.4 MeshRendererComponentAdapter Loses modelFile (Medium)
- **File**: `MeshRendererComponentAdapter.java:21-31`
- **Problem**: `toJson()` serializes only `mesh` and `material` names. If the runtime's SceneSerializer saves a scene with imported 3D models, the `modelFile` path is lost — reload falls back to `builtin:cube`.
- **Fix**: Store `modelFile` in the `MeshRendererComponent` or pass it through the adapter. Add `obj.addProperty("modelFile", ...)` in `toJson()`.

### 1.5 GltfImporter Crashes on Unsupported Accessor Types (Medium)
- **File**: `GltfImporter.java:287-293, 301-306, 325-329`
- **Problem**: `readAccessorFloat()` and `readAccessorInt()` throw `RuntimeException` on unsupported accessor types (MAT2, MAT3, MAT4) or component types, crashing the entire engine.
- **Fix**: Log a warning and skip unsupported accessors instead of throwing.

### 1.6 Project.open() NPE on Malformed Project File (Medium)
- **File**: `Project.java:84`
- **Problem**: `root.get("name").getAsString()` throws NPE if "name" field is missing.
- **Fix**: Add null check: `root.has("name") ? root.get("name").getAsString() : directory.getFileName().toString()`.

### 1.7 Script onDestroy() Never Called (Medium)
- **Files**: `Scene.java:28-39`, `ScriptSystem.java`
- **Problem**: `destroyEntity()` removes components but never calls `onDestroy()` on script instances. Game scripts can't clean up resources.
- **Fix**: Before removing components, check for ScriptComponent and call `instance.onDestroy()`.

### 1.8 URLClassLoader Leak in ScriptCompiler (Medium)
- **File**: `ScriptCompiler.java:80-87`
- **Problem**: Each `compile()` call creates a new `URLClassLoader` that is never closed. Over many Play/Stop cycles, this leaks memory and file handles.
- **Fix**: Return the loader from `CompileResult` and close it when preview stops (in `PreviewRunner.finally`). Or track previous loader and close it before creating a new one.

---

## Priority 2: Important Improvements

These would significantly improve the user experience or code quality.

### 2.1 Live Scene Viewport
- **Files**: `SceneViewportPanel.java`
- **Current**: Placeholder canvas — no live rendering.
- **Suggested**: Embed an off-screen Vulkan render target and blit to JavaFX `WritableImage`, or use GLFW hidden window + pixel readback. This is the single biggest UX gap — users must click Play to see anything.
- **Effort**: High (Vulkan-JavaFX integration is complex)

### 2.2 Lighting System
- **Files**: `mesh.vert`, `mesh.frag`, `VulkanRenderer.java`
- **Current**: No lights — vertex colors and texture only.
- **Suggested**: Add directional light as UBO uniform. Modify fragment shader: `outColor = texColor * tint * max(dot(normal, lightDir), ambient)`. Requires passing normals through vertex shader.
- **Effort**: Medium

### 2.3 Draw Call Batching / Instancing
- **Files**: `VulkanRenderer.java:360-393`
- **Current**: One draw call per entity. 100 cubes = 100 draw calls.
- **Suggested**: Group entities by mesh+material, use instanced rendering with instance buffer for per-entity transforms.
- **Effort**: Medium-High

### 2.4 Transform Gizmos in Viewport
- **Files**: `SceneViewportPanel.java`
- **Current**: All transform editing is numeric text fields.
- **Suggested**: Render translate/rotate/scale gizmos that can be dragged. Requires live viewport first.
- **Effort**: High

### 2.5 Entity Drag-Drop in Hierarchy
- **Files**: `SceneHierarchyPanel.java`
- **Current**: No way to set parent visually — parentIndex is hidden.
- **Suggested**: Add TreeView drag-drop to reparent entities.
- **Effort**: Low-Medium

### 2.6 Material System Expansion
- **Files**: `Material.java`, `InspectorPanel.java`
- **Current**: Material = texture wrapper.
- **Suggested**: Add base color, metallic/roughness, emission, shader reference. Material editor panel.
- **Effort**: Medium

### 2.7 Hot-Reload Scripts
- **Files**: `PreviewRunner.java`, `ScriptCompiler.java`
- **Current**: Must stop/start preview to pick up script changes.
- **Suggested**: Watch scripts directory, recompile on change, swap class instances. Needs careful handling of script state.
- **Effort**: Medium-High

### 2.8 Audio Asset Import
- **Files**: `AudioManager.java`, `AudioClip.java`, `GameRunner.java`
- **Current**: Only 3 hardcoded procedural tones. WAV loading exists in code but isn't wired to asset pipeline.
- **Suggested**: Scan project assets/audio/ for .wav files, load as named clips. Add OGG support via stb_vorbis.
- **Effort**: Low-Medium

### 2.9 Frustum Culling
- **Files**: `VulkanRenderer.java:360-393`
- **Current**: All entities rendered every frame regardless of visibility.
- **Suggested**: AABB frustum test before each draw call. Reject entities outside view.
- **Effort**: Low-Medium

### 2.10 Editor Preferences
- **Files**: New `EditorPreferences.java`
- **Current**: No persistent editor settings (theme, font size, default project location, last window size).
- **Suggested**: JSON file in user home (`.jvengine/editor-prefs.json`).
- **Effort**: Low

---

## Priority 3: Nice-to-Have Polish

These improve the experience but aren't blockers.

### 3.1 Command Palette
- Add Ctrl+Shift+P command palette for quick access to all editor actions.
- Effort: Low-Medium

### 3.2 Search Everywhere
- Add Ctrl+F to search entities, components, assets by name.
- Effort: Low-Medium

### 3.3 Asset Thumbnails
- Show image previews in asset browser for textures.
- Effort: Low

### 3.4 Undo History Panel
- Visual list of undo/redo history with descriptions.
- Effort: Low

### 3.5 InspectorPanel Refactor
- Split 1,711-line file into per-component editor classes.
- Effort: Medium (no behavior change, pure refactor)

### 3.6 Project Templates with Preview Images
- Show screenshot/thumbnail for each template on dashboard.
- Effort: Low

### 3.7 Improved Error Dialogs
- Show errors as styled dialogs instead of console-only messages.
- Effort: Low

### 3.8 Multi-Select Entities
- Allow selecting and manipulating multiple entities at once.
- Effort: Medium

### 3.9 Component Copy/Paste
- Copy component JSON from one entity, paste to another.
- Effort: Low

### 3.10 Scene Statistics Bar
- Status bar showing entity count, component count, memory usage.
- Effort: Low

### 3.11 Viewport Grid
- Render reference grid in scene viewport.
- Effort: Low (once live viewport exists)

### 3.12 Keyboard Shortcut Customization
- Allow users to rebind shortcuts.
- Effort: Medium

### 3.13 Theme System
- Support light/dark themes and custom themes.
- Effort: Medium

### 3.14 README Accuracy
- Clarify that tilemaps, skeletal animation, terrain, and some other roadmap items are not yet implemented.
- Effort: Trivial

---

## Priority 4: Future Advanced Features

These are large-scope features from the roadmap that require significant effort.

### 4.1 3D Physics Integration
- Integrate a 3D physics library (e.g., JBullet or custom).
- Rigid bodies, mesh colliders, raycasting in 3D.

### 4.2 Skeletal Animation
- Bone hierarchy, skinned mesh rendering, animation blending.
- Requires shader changes and new component types.

### 4.3 Terrain System
- Heightmap-based terrain with texture splatting.
- Requires new mesh generation and LOD system.

### 4.4 Visual Scripting
- Node-based visual scripting editor.
- Requires significant UI work.

### 4.5 Networking
- Multiplayer networking foundation.
- State synchronization, RPCs, lobby system.

### 4.6 Package Manager / Marketplace
- Plugin registry with install/update from remote.
- Version management and dependency resolution.

### 4.7 Multi-Platform Export
- Bundle platform-specific natives for Windows/Linux/macOS in single export.
- JRE bundling via jlink/jpackage.

### 4.8 WebGPU/OpenGL Fallback
- Alternative rendering backend for systems without Vulkan.

### 4.9 Tilemap System
- Tile-based level editor with collision generation.
- Required for polished 2D game support.

### 4.10 Normal Mapping / PBR
- Normal maps, metallic-roughness workflow.
- Requires shader expansion and material system.

### 4.11 Shadow Mapping
- Directional and point light shadows.
- Requires extra render passes and framebuffers.

### 4.12 Scene Graph Optimization
- Spatial partitioning (octree/BVH) for large scenes.
- Reduces both rendering and physics cost.

---

## Implementation Order Recommendation

For the best impact-to-effort ratio, address in this order:

1. **Fix the 8 must-fix items** (1-2 days) — eliminates bugs and resource leaks
2. **Add unit tests** (2-3 days) — creates safety net for everything else
3. **Audio asset import** (0.5 day) — low-effort, high user value
4. **Frustum culling** (1 day) — easy performance win
5. **Lighting** (2-3 days) — dramatically improves visual quality
6. **Entity hierarchy drag-drop** (1 day) — key editor usability
7. **Editor preferences** (0.5 day) — expected feature
8. **Live viewport** (1-2 weeks) — biggest UX improvement but most complex
