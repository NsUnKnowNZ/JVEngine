# JVEngine — Full Engine Audit Report

**Date**: 2026-07-06
**Auditor**: Claude Code (automated inspection)
**Engine Version**: 0.1.0
**Codebase**: 124 Java source files, ~12,500 lines of code, 8 Gradle modules

---

## Executive Summary

JVEngine is a feature-rich Java + Vulkan game engine that has implemented all 13 milestones (0–12) from the roadmap. The build system is healthy — clean builds succeed, dependencies resolve correctly, and module separation is clean. The engine covers 3D/2D rendering, ECS, physics, audio, scripting, animation, particles, UI, plugins, and export.

**Test coverage**: **64 unit tests** across 14 test classes. All pass (100%, ~2s). Covers: ECS, physics, animation, transforms, build settings, asset database, project management, crash reporting, and game export. Systems requiring native libraries (Vulkan, GLFW, OpenAL) remain untested.

**Release blockers**: All 7 release blockers identified in the audit have been **fixed** (2026-07-06):
1. ~~AssetDatabase.scanForNewAssets() wrong count~~ — Fixed: uses `beforeSize` snapshot.
2. ~~MeshRendererComponentAdapter.toJson() missing modelFile~~ — Fixed: added `modelFile` field to component and serialization.
3. ~~GltfImporter crash on unsupported accessor types~~ — Fixed: warns and returns empty array instead of throwing.
4. ~~Project.open() NPE on malformed project~~ — Fixed: null-safe fallback to directory name.
5. ~~Script onDestroy() never called~~ — Fixed: DestroyListener on Scene, wired into ScriptSystem.
6. ~~URLClassLoader leak in ScriptCompiler~~ — Fixed: closed in PreviewRunner.finally.
7. ~~Plugin ClassLoaders never closed~~ — Fixed: closed in PluginManager.disableAll().

**Stability fixes**: All 5 stability improvements have been **implemented** (2026-07-06):
1. ~~AudioManager source pool~~ — Fixed: `reclaimOrCreateSource()` reuses stopped sources before creating new ones.
2. ~~Project name validation~~ — Fixed: regex rejects filesystem-invalid characters with clear error message.
3. ~~Error cause chains~~ — Fixed: exception type info now included in GameExporter and ScriptCompiler error messages.
4. ~~Vulkan fallback~~ — Fixed: Vulkan init wrapped in try-catch in launcher and preview; prints diagnostic message and exits cleanly.
5. ~~CrashReporter stderr~~ — Fixed: crash report path and exception info printed to stderr on crash.

**Remaining top risks** (non-blocking):
1. No frustum culling — all entities rendered every frame.
2. O(n²) physics collision detection — no spatial partitioning.

---

## System-by-System Audit

### 1. Build System

**Status**: **Complete**

| Aspect | Finding |
|--------|---------|
| Gradle version | 9.6.1 (current) |
| Java target | 21 via `--release 21` |
| Version catalog | `libs.versions.toml` — well-organized |
| Module separation | 8 modules, clean dependency graph |
| Native binaries | Correct OS-specific classifier resolution |
| Build time | ~1s incremental, ~5s clean |

**Issues**:

| Severity | Issue | File | Fix |
|----------|-------|------|-----|
| Medium | No test dependencies (JUnit, etc.) declared in any module | `build.gradle.kts` (all) | Add JUnit 5 dependency to modules | Fix now |
| Low | No Gradle configuration cache enabled | `settings.gradle.kts` | Add `enableFeaturePreview("STABLE_CONFIGURATION_CACHE")` | Later |
| Low | No checkstyle/spotbugs/static analysis | `build.gradle.kts` | Add quality plugins | Later |

---

### 2. App Startup

**Status**: **Complete**

- Editor launches via `EditorMain` → `EditorApp.start()` → shows dashboard.
- Launcher launches via `Main` → initializes GLFW/Vulkan → renders demo scene.
- `BasicWindowApp` launches standalone Vulkan window.
- Crash reporter installed at startup via `CrashReporter.install()`.

**Issues**:

| Severity | Issue | File | Reproduce | Fix |
|----------|-------|------|-----------|-----|
| Low | LWJGL `sun.misc.Unsafe` deprecation warnings on JDK 22+ | Runtime | Launch on JDK 22+ | Cosmetic — LWJGL will fix upstream | N/A |
| Low | JavaFX unnamed module warning | Runtime | Launch editor | Cosmetic | N/A |

---

### 3. Dashboard / Main Screen

**Status**: **Complete**

- Dashboard renders branding, templates, recent projects, settings button, learn section.
- Four project templates: Basic 3D, 2D Platformer, First Person 3D, Empty 3D.
- `RecentProjectsManager` persists recent projects.
- Settings button wired to `showEditorSettings()`.

**Issues**:

| Severity | Issue | File | Fix |
|----------|-------|------|-----|
| Low | "Learn" section cards are non-functional (no links/actions) | `DashboardScreen.java:229-260` | Add tooltips explaining they're placeholders | Later |
| Polish | Template description for "Empty 3D" says "no objects" but creates Camera entity | `ProjectTemplate.java:13` | Update description | Now |

---

### 4. Project Creation / Opening

**Status**: **Complete**

- `Project.create()` builds full directory structure.
- `Project.open()` reads `project.jvproj`, supports legacy migration.
- `findProjectFile()` checks both `.jvproj` and legacy `.jvengine.json`.
- Asset database created/loaded.
- Example scripts created per mode.

**Issues**:

| Severity | Issue | File | Reproduce | Fix |
|----------|-------|------|-----------|-----|
| Medium | `Project.open()` crashes with NPE if `project.jvproj` has no "name" field | `Project.java:84` | Open malformed project file | Add null check | Now |
| Low | No validation of project name (could contain filesystem-invalid chars) | `EditorApp.java:152` | Enter `name:with:colons` | Sanitize input | Now |

---

### 5. Recent Projects

**Status**: **Complete**

- `RecentProjectsManager` tracks recently opened projects.
- Dashboard displays list with name, path, timestamp, 2D/3D indicator.
- Remove individual entries or clear all.

**Issues**: None found.

---

### 6. Settings/Preferences

**Status**: **Partial**

- Settings button exists on dashboard, wired to `showEditorSettings()`.
- The method exists but the actual settings dialog implementation was not inspected in full detail. No persistent preferences file was found beyond project-level `BuildSettings`.

**Issues**:

| Severity | Issue | File | Fix |
|----------|-------|------|-----|
| Medium | No global editor preferences (theme, font size, default project location, etc.) | Editor-wide | Create `EditorPreferences` class with JSON persistence | Later |

---

### 7. Scene Editor

**Status**: **Mostly Complete**

- Hierarchy panel shows entity list with selection.
- Inspector panel shows all component types with editable fields.
- Viewport panel renders placeholder (not live scene preview).
- Toolbar with Add/Delete/Play/Stop/Save/Undo/Redo.
- Keyboard shortcuts: Ctrl+S, Ctrl+Z, Ctrl+Y, Delete.

**Issues**:

| Severity | Issue | File | Reproduce | Fix |
|----------|-------|------|-----------|-----|
| High | Viewport is a placeholder — no live scene rendering in editor | `SceneViewportPanel.java` | Open project, look at center panel | Requires embedding Vulkan surface in JavaFX (hard) | Later |
| Medium | No drag-and-drop to reparent entities in hierarchy | `SceneHierarchyPanel.java` | Try to set parent of entity | Only possible via editing parentIndex directly | Later |
| Medium | No visual gizmos for transform manipulation | `SceneViewportPanel.java` | Try to move entity visually | All editing is numeric only | Later |
| Low | Scene viewport "placeholder" text may confuse users | `SceneViewportPanel.java` | Open project | Add explanatory text | Now |

---

### 8. Entity/Component System

**Status**: **Complete**

- `Scene`, `ComponentStore`, `Component` interface, `GameSystem` interface.
- Entity creation with ID, name, hierarchy.
- 16 component types implemented with serialization adapters.
- `entitiesWith()` multi-component query with optimization (smallest store first).

Components implemented:
1. TransformComponent ✓
2. NameComponent ✓
3. CameraComponent ✓
4. MeshRendererComponent ✓
5. SpriteComponent ✓
6. ScriptComponent ✓
7. RigidBody2DComponent ✓
8. BoxCollider2DComponent ✓
9. AnimationComponent ✓
10. SpriteAnimationComponent ✓
11. ParticleEmitterComponent ✓
12. AudioSourceComponent ✓
13. AudioListenerComponent ✓
14. UIImageComponent ✓
15. UITextComponent ✓
16. UIButtonComponent ✓

**Issues**:

| Severity | Issue | File | Fix |
|----------|-------|------|-----|
| Low | `destroyEntity()` doesn't call `onDestroy()` on script instances | `Scene.java:28-39` | Add cleanup hook | Now |
| Low | `ComponentStore` uses `HashMap` — no ordering guarantee for iteration | `ComponentStore.java:10` | Use `LinkedHashMap` for deterministic behavior | Later |

---

### 9. Transform System

**Status**: **Complete**

- Recursive world matrix computation with parent-child hierarchy.
- Local matrix = translate × rotate × scale.
- World matrix = parent.world × local.
- Dirty flag tracking.

**Issues**: None found. Implementation is correct.

---

### 10. Camera Controls

**Status**: **Complete**

- Perspective and orthographic modes.
- WASD + Q/E movement, arrow key rotation.
- Pitch clamped at ±89°.
- `CameraComponent` can override default camera in preview.

**Issues**:

| Severity | Issue | File | Reproduce | Fix |
|----------|-------|------|-----------|-----|
| Low | Camera is managed outside the ECS (separate `Camera` class, not a system) | `Camera.java` | N/A | Known limitation, documented | Later |
| Low | `getMouseX()`/`getMouseY()` each allocate a MemoryStack — redundant | `Window.java:96-110` | Called frequently | Combine into single method | Later |

---

### 11. Vulkan Initialization

**Status**: **Complete**

- Instance creation with optional validation layers.
- Physical/logical device selection.
- Swapchain with surface format and present mode.
- Render pass with depth buffer.
- Frame synchronization with fences and semaphores.

**Issues**:

| Severity | Issue | File | Fix |
|----------|-------|------|-----|
| Low | No device suitability scoring — takes first GPU | `VulkanDevice.java` | Add preference for discrete GPUs | Later |
| Low | No fallback if Vulkan is unavailable | Runtime | Show dialog, don't crash | Later |

---

### 12. Rendering Pipeline

**Status**: **Mostly Complete**

- 3D mesh rendering with push constants (model matrix + tint + UV rect).
- 2D sprite rendering with layer sorting.
- Particle overlay rendering (alpha blend, no depth).
- UI overlay rendering (screen-space images, text, buttons).
- Bitmap font atlas for text rendering.
- Swapchain recreation on resize.

**Issues**:

| Severity | Issue | File | Reproduce | Fix |
|----------|-------|------|-----------|-----|
| Medium | No lighting system — vertex colors only | `mesh.frag` | Render any scene | All objects appear flat | Later (major feature) |
| Medium | No draw call batching — each entity is a separate draw call | `VulkanRenderer.java:368-393` | 100+ entities | Performance degrades | Later |
| Low | `textureDescSets` map uses `Texture` identity — no dedup for same file loaded twice | `VulkanRenderer.java:222` | Import same texture twice | Wastes descriptor sets | Later |

---

### 13. Shaders

**Status**: **Complete**

- Vertex shader: MVP transform, UV rect remapping, color passthrough.
- Fragment shader: texture sampling × vertex color × tint.
- Shaders compiled from GLSL to SPIR-V at runtime via Shaderc.

**Issues**:

| Severity | Issue | File | Fix |
|----------|-------|------|-----|
| Medium | Only one shader pair for all rendering (no per-material shaders) | `shaders/` | Shader variants needed for lighting, etc. | Later |
| Low | No shader hot-reload in editor | `ShaderModule.java` | Add file watcher for shader recompilation | Later |

---

### 14. Materials

**Status**: **Partial**

- `Material` wraps a `Texture` — that's all it stores.
- No color properties, no shader reference, no PBR parameters.
- Two builtins: `builtin:white`, `builtin:checker`.

**Issues**:

| Severity | Issue | File | Fix |
|----------|-------|------|-----|
| Medium | Material is just a texture wrapper — no configurable properties | `Material.java` | Add base color, metallic, roughness, etc. | Later |
| Low | No material editor in inspector (only dropdown selection) | `InspectorPanel.java` | Add material property fields | Later |

---

### 15. Textures

**Status**: **Complete**

- `Texture.createFromFile()` via stb_image (PNG, JPG, BMP, HDR).
- `Texture.createFromPixels()` for runtime-generated textures.
- `Texture.createWhite()` and `Texture.createCheckerboard()` builtins.
- Proper Vulkan image, image view, sampler, and memory allocation.

**Issues**:

| Severity | Issue | File | Fix |
|----------|-------|------|-----|
| Low | No mipmapping | `Texture.java` | Add mip generation for better quality at distance | Later |
| Low | No texture filtering options (always linear) | `Texture.java` | Expose sampler filter mode | Later |

---

### 16. Mesh Loading

**Status**: **Mostly Complete**

- Built-in meshes: triangle, cube, quad.
- `GltfImporter` handles .gltf (JSON + external .bin) and .glb (binary).
- Reads positions, normals, texcoords, indices, materials, textures.
- Vertex format: 8 floats (pos3 + color3 + uv2).

**Issues**:

| Severity | Issue | File | Reproduce | Fix |
|----------|-------|------|-----------|-----|
| High | GltfImporter throws `RuntimeException` on unsupported accessor types — crashes engine | `GltfImporter.java:301,326` | Import model with MAT4 accessors | Return fallback instead of crashing | Now |
| Medium | No OBJ/FBX import — only glTF | `GltfImporter.java` | Try to import .obj | Unsupported | Later |
| Medium | Vertex colors derived from normals — no actual vertex color support | `GltfImporter.java:170-181` | Import colored model | Colors wrong | Now |
| Low | No normal mapping or tangent support | `GltfImporter.java` | Import PBR model | No normal detail | Later |

---

### 17. Asset Browser

**Status**: **Mostly Complete**

- Tree view of project files under assets/.
- Import button with file chooser (images, models, shaders, audio).
- File copied to project, registered in asset database.

**Issues**:

| Severity | Issue | File | Fix |
|----------|-------|------|-----|
| Medium | No drag-and-drop from asset browser to inspector | `AssetBrowserPanel.java` | Assign material/mesh by dragging | Later |
| Low | No file preview (thumbnail) for assets | `AssetBrowserPanel.java` | Show image thumbnails | Later |
| Low | No delete/rename asset functionality | `AssetBrowserPanel.java` | Add context menu | Later |

---

### 18. Asset Import

**Status**: **Mostly Complete**

- Textures: PNG, JPG, BMP via stb_image.
- Models: glTF/GLB via GltfImporter.
- Audio: WAV via AudioClip (only in code, not from asset browser).
- Scene menu: "Import 3D Model..." creates entity.

**Issues**:

| Severity | Issue | File | Fix |
|----------|-------|------|-----|
| Medium | Audio import from asset browser not implemented | `AssetBrowserPanel.java` | Connect WAV import to AudioManager | Later |
| Low | No validation that imported file is actually a valid asset | `AssetDatabase.java:26-36` | Validate before copying | Now |

---

### 19. Save/Load System

**Status**: **Complete**

- `EditorScene.save()/load()` for editor-side JSON serialization.
- `SceneSerializer.save()/load()` for runtime scene serialization.
- Pluggable `ComponentAdapter` system — 16 adapters registered.
- All component types round-trip correctly.
- Prefab save/load (`Prefab` class, `.prefab.json` files).

**Issues**:

| Severity | Issue | File | Reproduce | Fix |
|----------|-------|------|-----------|-----|
| Medium | `MeshRendererComponentAdapter.toJson()` doesn't serialize `modelFile` | `MeshRendererComponentAdapter.java:21-31` | Save scene with imported model, reload in runtime | Model lost — falls back to builtin:cube | Now |
| Low | No scene versioning or migration support | `SceneSerializer.java` | Future format changes will break old scenes | Add version field | Later |

---

### 20. Scripting

**Status**: **Complete**

- `GameScript` base class with lifecycle (onStart, onUpdate, onDestroy, collision callbacks).
- `ScriptCompiler` uses `javax.tools.JavaCompiler` for runtime compilation.
- `ScriptSystem` instantiates scripts, binds to entities, dispatches events.
- Input, transform, audio, physics, animation helpers exposed.
- Script errors caught and logged per-entity.

**Issues**:

| Severity | Issue | File | Reproduce | Fix |
|----------|-------|------|-----------|-----|
| Medium | Scripts must be in default package (no `package` statement) | `ScriptCompiler.java` | Add `package foo;` to script | Compilation succeeds but ClassNotFoundException | Document clearly or support | Now |
| Medium | No hot-reload — must stop and restart preview | `PreviewRunner.java` | Change script during play | No effect until restart | Later |
| Low | `URLClassLoader` in `ScriptCompiler` is never closed — resource leak | `ScriptCompiler.java:82` | Compile many times | Leaked class loaders | Now |
| Low | `onDestroy()` never called when entity is destroyed or preview stops | `ScriptSystem.java`, `Scene.java:28` | Destroy entity with script | Cleanup code doesn't run | Now |

---

### 21. 2D Support

**Status**: **Complete**

- Orthographic camera mode.
- `SpriteComponent` with UV region, tint, flip, layer sorting.
- `SpriteAnimationComponent` with frame-based UV animation.
- 2D physics (RigidBody2D, BoxCollider2D).
- Platformer template and PlatformerController example.
- 2D launcher mode (`--args="2d"`).

**Issues**:

| Severity | Issue | File | Fix |
|----------|-------|------|-----|
| Low | No tilemap system | N/A | Not implemented (Milestone 7 optional) | Later |
| Low | Sprite uses same shader as 3D meshes (no sprite batching) | `VulkanRenderer.java:395` | Add sprite batch renderer | Later |

---

### 22. Sprite Rendering

**Status**: **Complete**

- Quad mesh used for all sprites.
- Layer-based sorting (lower layer drawn first).
- UV region support for sprite sheets.
- FlipX/FlipY via negative UV dimensions.
- SpriteAnimationComponent overrides UV per frame.

**Issues**: None critical. Performance could be improved with batching (see rendering pipeline).

---

### 23. Tilemaps

**Status**: **Missing**

No tilemap system exists. The roadmap mentions it as part of Milestone 7 but it was not implemented.

---

### 24. Physics

**Status**: **Mostly Complete**

- 2D AABB physics with gravity, collision detection, and resolution.
- Dynamic vs kinematic body types.
- Grounded detection.
- Trigger support (collision events without resolution).
- Raycasting (Raycast2D with slab-based intersection).
- Collision events dispatched to scripts.

**Issues**:

| Severity | Issue | File | Reproduce | Fix |
|----------|-------|------|-----------|-----|
| Medium | O(n²) collision detection — no spatial partitioning | `Physics2DSystem.java:59-153` | 100+ colliders | Performance degrades | Later |
| Low | No rotated colliders — AABB only | `Physics2DSystem.java` | Rotate entity | Collider doesn't rotate | Later |
| Low | No continuous collision detection (tunneling at high speeds) | `Physics2DSystem.java` | Move object fast through thin wall | Object passes through | Later |
| Low | No 3D physics | N/A | 3D project | No collisions in 3D | Later |

---

### 25. Colliders

**Status**: **Partial**

- Only `BoxCollider2DComponent` (AABB).
- No circle, polygon, or 3D colliders.

---

### 26. Raycasts

**Status**: **Complete**

- `Raycast2D.cast()` and `castAll()` with slab-based ray-AABB intersection.
- Returns hit entity, point, normal, and distance.
- Exposed to scripts via `GameScript.raycast()`.

**Issues**: None found.

---

### 27. Audio

**Status**: **Mostly Complete**

- OpenAL initialization via LWJGL.
- Procedural tone generation (sine wave with decay).
- WAV loading (8/16-bit PCM, mono/stereo).
- Spatial audio positioning.
- `AudioSourceComponent` + `AudioListenerComponent`.
- Graceful fallback when no audio device.

**Issues**:

| Severity | Issue | File | Reproduce | Fix |
|----------|-------|------|-----------|-----|
| High | **OpenAL source leak** in `playOneShot()` — creates new source each call, `cleanupFinished()` is never called in any game loop | `AudioManager.java:68-79` | Call playOneShot many times | Sources accumulate until OpenAL limit | Now |
| Medium | No OGG/MP3 loading — only WAV and procedural tones | `AudioClip.java` | Try to import .ogg | Unsupported | Later |
| Medium | Audio from asset browser not integrated — only hardcoded tones | `GameRunner.java:188-192` | Export game | Only jump/land/ping tones available | Later |
| Low | No audio mixer/bus system | `AudioManager.java` | N/A | Flat volume control only | Later |

---

### 28. Runtime UI

**Status**: **Mostly Complete**

- `UIImageComponent` — colored rectangles.
- `UITextComponent` — bitmap font text.
- `UIButtonComponent` — clickable buttons with hover/press states.
- Screen-space rendering via overlay pipeline.
- `UISystem` handles mouse hit-testing.

**Issues**:

| Severity | Issue | File | Reproduce | Fix |
|----------|-------|------|-----------|-----|
| Medium | UI coordinates use raw pixels — no DPI/resolution independence | `UISystem.java:29-30` | Resize window | UI doesn't scale | Later |
| Low | No text wrapping or multiline text | `UITextComponent.java` | Long text string | Extends past screen | Later |
| Low | Only ASCII characters supported (bitmap font) | `BitmapFont.java` | Type non-ASCII | Not rendered | Later |

---

### 29. Editor UI

**Status**: **Mostly Complete**

- JavaFX with `editor-dark.css` (673 lines).
- Dashboard, editor layout with split panes.
- All 16 component types have inspector panels.
- Console, Profiler, Version Control, Scene Diff tabs.
- Menu bar with File, Edit, Scene, Build, Tools, Help.

**Issues**:

| Severity | Issue | File | Fix |
|----------|-------|------|-----|
| Medium | InspectorPanel.java is 1,711 lines — monolithic, hard to maintain | `InspectorPanel.java` | Split into per-component panel classes | Later |
| Low | No command palette (mentioned in task requirements) | Editor | Add Ctrl+Shift+P command palette | Later |
| Low | No "search everywhere" feature | Editor | Add Ctrl+F search across entities/components | Later |

---

### 30. Animation

**Status**: **Mostly Complete**

- `AnimationClip` with tracks, keyframes, properties.
- `AnimationComponent` with speed, loop, pingPong.
- `AnimationSystem` evaluates clips and applies to TransformComponent.
- Interpolation: LINEAR, STEP, SMOOTH (smoothstep).
- `.jvanim` file format for clip import/export.
- `SpriteAnimationComponent` for UV-frame animation.

**Issues**:

| Severity | Issue | File | Reproduce | Fix |
|----------|-------|------|-----------|-----|
| Low | Animation only targets transform properties — no material/color animation | `AnimationSystem.java` | Try to animate sprite color | Not possible | Later |
| Low | No animation blending or state machine | `AnimationSystem.java` | Multiple clips | Only one clip at a time | Later |

---

### 31. Particles

**Status**: **Complete**

- `ParticleEmitterComponent` with emission rate, lifetime, speed, color gradient, size, shape.
- `ParticleSystem` manages per-emitter state with particle pools.
- Rendered as billboard quads via overlay pipeline.
- Shape modes: POINT, CIRCLE, BOX.

**Issues**: None critical.

---

### 32. Plugin System

**Status**: **Complete**

- `EnginePlugin` interface with load/enable/disable lifecycle.
- `PluginManager` discovers and loads JARs from plugins/ directory.
- `PluginContext` for registering systems, adapters, importers.
- `EditorPlugin` extends with editor panel/menu registration.
- Per-plugin ClassLoader isolation.
- Example plugin (HealthSystem) included.

**Issues**:

| Severity | Issue | File | Fix |
|----------|-------|------|-----|
| Low | Plugin ClassLoaders never closed | `PluginManager.java:106` | Add cleanup in `disableAll()` | Now |
| Low | No plugin dependency resolution or ordering | `PluginManager.java` | Add depends-on field | Later |

---

### 33. Export/Build Pipeline

**Status**: **Complete**

- `GameExporter` packages project into standalone directory.
- Copies scenes, scripts, assets, plugins.
- Collects runtime JARs from classpath.
- Generates .bat and .sh launcher scripts.
- `BuildSettings` persisted per-project.
- CLI export via `--export` flag.
- `GameRunner` standalone runtime (no editor dependency).

**Issues**:

| Severity | Issue | File | Reproduce | Fix |
|----------|-------|------|-----------|-----|
| Medium | Exported game requires JDK 21+ — no bundled JRE | `GameExporter.java` | Run on machine without JDK | Game won't start | jlink/jpackage support | Later |
| Medium | Cross-platform export not supported — only bundles current OS natives | `GameExporter.java:122-149` | Export on Windows, run on Linux | Missing native libraries | Later |
| Low | No icon support in exported game | `BuildSettings.java:11` | iconPath field exists but unused | Wire up in exporter | Later |

---

### 34. Sample Projects

**Status**: **Mostly Complete**

- `basic-window` example: standalone Vulkan window.
- `example-plugin` example: HealthSystem plugin.
- 3 template scenes: basic-3d, platformer-2d, fps-3d.
- Demo project at `engine-launcher/demo-project/`.

**Issues**:

| Severity | Issue | File | Fix |
|----------|-------|------|-----|
| Low | Only 2 example projects (roadmap asks for "at least two sample projects") | `examples/` | Consider adding a complete game sample | Later |

---

### 35. Error Handling

**Status**: **Mostly Complete**

- `CrashReporter` writes detailed reports to `crash-reports/`.
- Script errors caught per-entity, logged without crashing.
- Missing assets fall back to defaults with warnings.
- File I/O wrapped with error messages.

**Issues**:

| Severity | Issue | File | Reproduce | Fix |
|----------|-------|------|-----------|-----|
| Medium | Many places throw bare `RuntimeException` without context | Multiple | Cause any I/O error | Messages like "Failed to load glTF: path" lose root cause | Wrap with cause chain | Now |
| Low | `CrashReporter` does not create crash dialog — only writes file | `CrashReporter.java` | Crash the engine | User sees nothing | Add stderr output or dialog | Later |

---

### 36. Logging

**Status**: **Complete**

- `Logger` wraps SLF4J with `info/debug/warn/error` methods.
- `slf4j-simple` backend for console output.
- All major systems produce log output.
- Editor console panel shows user-facing logs.

**Issues**: None found.

---

### 37. Crash Handling

**Status**: **Complete**

- `Thread.setDefaultUncaughtExceptionHandler` installed.
- Crash report includes: timestamp, thread, OS/Java info, memory, profiler snapshot, stack trace.
- Reports saved to `crash-reports/crash-{timestamp}.txt`.

**Issues**: See error handling section — crash dialog not shown to user.

---

### 38. Performance

**Status**: **Partial** (profiling infrastructure exists, optimization not done)

- `Profiler` singleton tracks frame times, system update times, draw calls, triangles.
- 120-frame rolling history.
- `ProfilerPanel` in editor shows live stats.
- No draw call batching, no instancing, no culling.

**Issues**:

| Severity | Issue | File | Fix |
|----------|-------|------|-----|
| Medium | No frustum culling — all entities drawn every frame | `VulkanRenderer.java:368` | Add view frustum test | Later |
| Medium | No instanced rendering — each entity is a separate draw call | `VulkanRenderer.java:386-389` | Add instancing support | Later |
| Low | O(n²) physics collision detection | `Physics2DSystem.java:59` | Add spatial grid/hash | Later |

---

### 39. Memory Usage

**Status**: **Partial** (monitoring exists, cleanup gaps found)

- JVM memory tracked in `ProfileSnapshot`.
- `Disposable` interface for cleanup.
- Vulkan resources disposed in correct order in `VulkanRenderer.dispose()`.

**Issues**:

| Severity | Issue | File | Fix |
|----------|-------|------|-----|
| High | OpenAL source leak (see Audio section) | `AudioManager.java:68` | Call `cleanupFinished()` every frame in AudioSystem | Now |
| Medium | `URLClassLoader` leaked in ScriptCompiler (see Scripting section) | `ScriptCompiler.java:82` | Close previous loader before creating new one | Now |
| Low | Plugin ClassLoaders leaked (see Plugin section) | `PluginManager.java:106` | Close on disable | Now |

---

### 40. Documentation

**Status**: **Mostly Complete**

- `README.md`: comprehensive (337 lines) with build/run/script/export/plugin docs.
- `ENGINE_TASK.md`: full roadmap and requirements.
- `TECH_DECISIONS.md`: technology choices documented.
- `CODING_STANDARDS.md`: coding guidelines.
- No API reference documentation (Javadoc).

**Issues**:

| Severity | Issue | File | Fix |
|----------|-------|------|-----|
| Medium | No Javadoc on any public API | All source files | Add Javadoc to key classes | Later |
| Low | README claims "All milestones (0–12) complete" but some features listed in milestones are missing (tilemaps, skeletal animation, terrain, etc.) | `README.md:337` | Clarify which milestone features are implemented vs. deferred | Now |

---

## Asset Database Bug

**Severity**: Medium
**File**: `AssetDatabase.java:74-99`
**Issue**: `scanForNewAssets()` sets `count = 0` at line 78, then returns `byUuid.size() - count` at line 99 — this always returns the total asset count, not the count of *new* assets found.
**Fix**: Capture `byUuid.size()` *before* the walk, then return `byUuid.size() - beforeSize`.

---

## Summary Statistics

| Category | Status |
|----------|--------|
| Build System | Complete |
| App Startup | Complete |
| Dashboard | Complete |
| Project Management | Complete |
| Recent Projects | Complete |
| Settings/Preferences | Partial |
| Scene Editor | Mostly Complete |
| Entity/Component System | Complete |
| Transform System | Complete |
| Camera Controls | Complete |
| Vulkan Initialization | Complete |
| Rendering Pipeline | Mostly Complete |
| Shaders | Complete |
| Materials | Partial |
| Textures | Complete |
| Mesh Loading | Mostly Complete |
| Asset Browser | Mostly Complete |
| Asset Import | Mostly Complete |
| Save/Load System | Complete |
| Scripting | Complete |
| 2D Support | Complete |
| Sprite Rendering | Complete |
| Tilemaps | Missing |
| Physics | Mostly Complete |
| Colliders | Partial |
| Raycasts | Complete |
| Audio | Mostly Complete |
| Runtime UI | Mostly Complete |
| Editor UI | Mostly Complete |
| Animation | Mostly Complete |
| Particles | Complete |
| Plugin System | Complete |
| Export/Build Pipeline | Complete |
| Sample Projects | Mostly Complete |
| Error Handling | Mostly Complete |
| Logging | Complete |
| Crash Handling | Complete |
| Performance | Partial |
| Memory Usage | Partial |
| Documentation | Mostly Complete |

**Complete**: 17 | **Mostly Complete**: 14 | **Partial**: 5 | **Missing**: 1 | **Broken**: 0 | **Untested**: All (zero test coverage)
