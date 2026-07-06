# JVEngine

A modern game engine built with Java and Vulkan.

## Prerequisites

- **JDK 21 or newer** (tested with JDK 25)
- **Vulkan-capable GPU** with up-to-date drivers
- Windows, Linux, or macOS

## Build

```bash
./gradlew build
```

On Windows:

```cmd
gradlew.bat build
```

## Run

Launch the visual editor:

```bash
./gradlew :engine-editor:run
```

Launch the standalone renderer demo:

```bash
./gradlew :engine-launcher:run
```

Run the basic window example:

```bash
./gradlew :examples-basic-window:run
```

### Editor Workflow

1. Launch the editor (`./gradlew :engine-editor:run`).
2. On the dashboard, click **New Project** or **Open Project**.
3. Use the **Scene Hierarchy** to view entities; click to select.
4. Use the **Inspector** to edit transform, mesh, material, and script properties.
5. Use **Scene > Add Entity** or the toolbar to add new entities.
6. Click **Play** to compile scripts and open a Vulkan preview window.
7. Click **Stop** or close the preview window to return to editing.
8. Press **Ctrl+S** or click **Save** to persist changes.

### Scripting

Scripts are Java classes that extend `GameScript` and are stored in the project's `scripts/` directory. New projects include an example `PlayerController.java`.

```java
import com.jvengine.core.scripting.GameScript;
import com.jvengine.core.Input;

public class PlayerController extends GameScript {
    @Override
    public void onStart() {
        log("Ready!");
    }

    @Override
    public void onUpdate(float deltaTime) {
        if (isKeyPressed(Input.KEY_I)) transform().position().add(0, 0, -5 * deltaTime);
        transform().markDirty();
    }
}
```

Attach a script to an entity by adding a **Script** component in the Inspector and entering the class name. Scripts are compiled at runtime when Play is pressed. Compilation errors are shown in the Console panel.

### Preview Controls

- **WASD** — Move camera forward/back/left/right
- **Q/E** — Move camera down/up
- **Arrow keys** — Rotate camera
- **IJKL / UO** — Move scripted entity (PlayerController example)
- Close the window to stop preview

### 2D Launcher Demo

Run with `2d` argument:

```bash
./gradlew :engine-launcher:run --args="2d"
```

- **A/D** or **Left/Right** — Move player
- **Space** — Jump
- **Arrow keys** — Pan camera

### Plugins

Plugins extend the engine with custom components, systems, and editor panels. Place plugin JARs in your project's `plugins/` directory.

**Creating a plugin:**

1. Create a Java library project with `engine-core` as a compile-only dependency.
2. Implement `EnginePlugin` and register your systems/adapters in `onLoad()`:

```java
public class HealthPlugin implements EnginePlugin {
    @Override
    public void onLoad(PluginContext context) {
        context.registerSystem(new HealthSystem());
        context.registerAdapter(new HealthComponentAdapter());
    }
}
```

3. Add a `plugin.json` to your JAR root:

```json
{
    "id": "com.example.health",
    "name": "Health System",
    "version": "1.0.0",
    "mainClass": "com.example.plugin.HealthPlugin",
    "type": "runtime"
}
```

4. Build the JAR and copy it to `<project>/plugins/`.

See `examples/example-plugin/` for a complete example. Build it with `./gradlew :examples-example-plugin:jar`.

### Exporting a Game

From the editor: **Build > Export Game...** — choose an output directory, and the engine packages everything into a standalone distributable.

From the command line:

```bash
./gradlew :engine-launcher:run --args="--export path/to/output"
```

The exported game directory contains:
- `game.json` — game manifest (title, window size, mode, main scene)
- `scenes/` — scene files
- `scripts/` — compiled script classes
- `assets/` — game assets
- `plugins/` — plugin JARs (if any)
- `lib/` — engine and dependency JARs
- Launcher scripts (`.bat` for Windows, `.sh` for Linux/macOS)

Run the exported game:

```bash
cd MyGame
./MyGame.sh        # Linux/macOS
MyGame.bat         # Windows
```

Requires JDK 21+ on the target machine.

## Project Structure

```
JVEngine/
├── engine-core/                Core: windowing, config, logging, camera, ECS
│   ├── ecs/                    Entity Component System + sprite animation
│   ├── animation/              Property animation (keyframes, clips, tracks)
│   ├── particles/              Particle emitter + simulation system
│   ├── ui/                     Screen-space UI (image, text, button)
│   ├── project/                Project management + templates
│   ├── prefab/                 Prefab system (entity templates)
│   ├── scene/                  Scene diffing tools
│   ├── vcs/                    Version control helpers (git status)
│   ├── profiler/               Performance profiler, memory stats, crash reporter
│   ├── assets/                 Asset database and file watching
│   ├── audio/                  Audio engine (OpenAL, clips, sources, spatial)
│   ├── physics2d/              2D physics, collision events, raycasting
│   ├── scripting/              Runtime scripting (compile + execute user scripts)
│   └── serialization/          Scene serialization framework
├── engine-renderer-vulkan/     Vulkan rendering backend (3D meshes + 2D sprites + overlay UI/particles)
│   └── resources/shaders/      GLSL shaders (compiled at runtime)
├── engine-runtime/             Standalone game runner (reads game.json, no editor)
├── engine-editor/              Visual editor (JavaFX)
│   ├── panels/                 Hierarchy, Inspector, Assets, Console, Profiler, VCS, Diff
│   ├── plugin/                 Editor plugin API (EditorPlugin, EditorPluginContext)
│   └── preview/                Vulkan preview window runner
├── engine-editor-backend/      Editor services (placeholder)
├── engine-launcher/            Development demo launcher
├── examples/basic-window/      Standalone example
├── examples/example-plugin/    Example plugin (Health System)
├── templates/                  Project templates (basic-3d, platformer-2d, fps-3d)
└── docs/                       Architecture and decisions
```

## Current Status

**Milestone 12 — Professional Workflow Features** (complete)

- **Performance Profiler**: `Profiler` singleton tracks frame times, system update times (per-GameSystem), draw call counts, and triangle counts. Rolling 120-frame history for frame time graphs. FPS computed over 0.5s intervals.
- **Memory Profiler**: `ProfileSnapshot` captures JVM heap used/free/max with convenience methods for MB and percentage display.
- **Profiler Panel**: Editor tab with live stats (FPS, frame time, draw calls, triangles, heap usage), per-system timing breakdown, and a frame time bar graph with 16ms/33ms reference lines color-coded green/yellow/red.
- **Render Stats**: `VulkanRenderer` reports draw calls and triangle counts per frame to the profiler at each `vkCmdDrawIndexed` call (scene meshes, sprites, particles, UI rects, UI text glyphs).
- **Crash Reporter**: `CrashReporter` installs an uncaught exception handler that writes detailed crash reports to `crash-reports/` including system info (OS, Java, JVM, memory, processors), engine state (FPS, frame time, draw calls, frame number), and full stack trace.
- **Prefab System**: `Prefab` class stores entity templates (name + components as JSON) with save/load to `.prefab.json` files. Supports nested children. Editor integration via Scene menu: "Save Entity as Prefab..." and "Instantiate Prefab...".
- **Scene Diff**: `SceneDiffer` compares two scene JSON files by entity name, detecting added/removed entities and modified components with field-level detail. Editor integration via Tools menu: "Scene Diff..." with a dialog showing color-coded results (green=added, red=removed, yellow=modified).
- **Version Control Panel**: `VcsStatus` helper runs `git status --porcelain` to detect branch, ahead/behind counts, and file states (Modified/Added/Deleted/Untracked/Renamed/Staged). Editor tab shows live git status with refresh button.
- **Project Templates**: `ProjectTemplate` records with 4 built-in templates (Basic 3D Scene, 2D Platformer, First Person 3D, Empty 3D). Dashboard updated with template selection showing descriptions. Template scene files in `templates/` directory.
- **Profiled Game Loop**: `Profiler.beginFrame()`/`endFrame()` wrapping main loop in launcher, game runner, and preview runner. Per-system timing via `Scene.update()` profiling each `GameSystem` by class name.

**Milestone 11 — Plugins and Extensibility** (complete)

- **Plugin API**: `EnginePlugin` interface with `onLoad(PluginContext)`, `onEnable()`, `onDisable()` lifecycle methods. JAR-based plugins with `plugin.json` descriptor (id, name, version, author, description, mainClass, type).
- **Plugin Manager**: `PluginManager` discovers and loads plugin JARs from a project's `plugins/` directory. Per-plugin `URLClassLoader` isolation prevents class conflicts between plugins.
- **Plugin Context**: `PluginContext` provides registration methods for `GameSystem`, `ComponentAdapter`, and `AssetImporter`. Each plugin gets a logger and a data directory.
- **Editor plugins**: `EditorPlugin` extends `EnginePlugin` with `onEditorLoad(EditorPluginContext)`. Editor plugins can register custom panels (tabs) and menu items that are applied to the editor UI dynamically.
- **Full integration**: Plugins are loaded and enabled in the launcher, editor, preview runner, and exported game runtime. Plugin systems and adapters are registered into the ECS and serializer.
- **Export support**: Game exporter copies plugin JARs from the project's plugins directory to the exported game.
- **Example plugin**: `examples/example-plugin` — Health System plugin with `HealthComponent` (health, maxHealth, regenRate, damage/heal/isDead), `HealthSystem` (regeneration over time), and `HealthComponentAdapter` (JSON serialization).
- **Plugin descriptor**: `plugin.json` in each JAR root specifies plugin metadata and main class. Supports `runtime` and `editor` types.

**Milestone 10 — Export and Packaging** (complete)

- **Game exporter**: `GameExporter` packages projects into standalone distributable directories with scenes, compiled scripts, assets, engine JARs, and launcher scripts.
- **Standalone runtime**: `engine-runtime` module with `GameRunner` — reads `game.json` manifest, initializes Vulkan/audio/physics/scripting, loads scene, runs game loop. No editor or JavaFX dependency.
- **Build settings**: `BuildSettings` class persisted in project file — game title, version, window size, mode (2D/3D), main scene path.
- **Editor integration**: Build menu with "Build Settings..." dialog and "Export Game..." action. Settings are saved per-project.
- **CLI export**: `--export <dir>` flag on the launcher for command-line exports.
- **Classpath packaging**: Exporter scans JVM classpath, copies runtime JARs (excluding editor/JavaFX), packages class directories into JARs. Handles both Gradle dev mode and distribution mode.
- **Launcher scripts**: Generated `.bat` (Windows) and `.sh` (Linux/macOS) scripts with correct classpath and JVM flags.
- **Pre-compiled scripts**: User scripts are compiled at export time and packaged as `.class` files — exported games don't require a JDK for compilation.
- **Text rendering fix**: Per-glyph UV rect support in push constants (96 bytes) for proper font atlas sampling. Vulkan Y-axis correction for screen-space UI positioning.

**Milestone 9 — UI, Animation, and Particles** (complete)

- **Animation system**: `AnimationClip` with keyframe tracks targeting transform properties (position, scale, rotation). `AnimationComponent` + `AnimationSystem` with loop, ping-pong, speed control. Interpolation modes: LINEAR, STEP, SMOOTH (smoothstep).
- **Particle system**: `ParticleEmitterComponent` configures emission rate, lifetime, speed, color gradient (start→end), size, gravity modifier, shape (POINT/CIRCLE/BOX), angle range. `ParticleSystem` manages per-emitter state with particle pools and exposes `DrawData` records for the renderer.
- **UI system**: Screen-space overlay rendering with `UIImageComponent` (colored rectangles), `UITextComponent` (bitmap font text), `UIButtonComponent` (clickable buttons with hover/press states). `UISystem` handles mouse hit-testing.
- **Bitmap font**: Runtime font atlas generation via `java.awt.Graphics2D` — 512x512 atlas with 95 ASCII glyphs, no external font files needed.
- **Overlay pipeline**: Second Vulkan graphics pipeline with alpha blending (SRC_ALPHA/ONE_MINUS_SRC_ALPHA), no depth test/write, backface culling disabled. Used for particles and UI.
- **Push constants extended**: 64→80 bytes (mat4 model + vec4 tint) for per-draw color modulation.
- **Screen-space rendering**: Uses inverse view-projection trick — `model = inv(proj*view) * screenOrtho * elementTransform` — so the existing MVP shader produces correct screen-space output without a second UBO.
- **Serialization**: 5 new component adapters (Animation, ParticleEmitter, UIImage, UIText, UIButton).
- **Editor**: Inspector panels for all new components with add/remove buttons.
- **Delta-time clamp**: `dt` capped at 50ms to prevent physics tunneling during window drag operations.
- Demo: 9-entity 2D scene with animated platform, torch particle emitter, HUD overlay, and reset button.

**Milestone 8 — Physics and Audio** (complete)

- Collision events: `CollisionEvent` record with ENTER/EXIT types, per-frame pair tracking in `Physics2DSystem`.
- Trigger support: `BoxCollider2DComponent.trigger` flag — overlaps fire trigger events without physical resolution.
- Script collision callbacks: `onCollisionEnter/Exit(int)`, `onTriggerEnter/Exit(int)` dispatched by `ScriptSystem`.
- Raycasting: `Raycast2D.cast()` / `castAll()` with slab-based ray-vs-AABB intersection, exposed in `GameScript.raycast()`.
- Audio engine: `AudioManager` wrapping OpenAL (device, context, source pool, clip registry, master volume).
- `AudioClip`: WAV file loading (8/16-bit PCM, mono/stereo) + procedural tone generation with decay envelope.
- `AudioSourceComponent` + `AudioListenerComponent` ECS components with spatial audio support.
- `AudioSystem`: updates listener position, initializes sources, manages spatial positioning each frame.
- `GameScript` audio helpers: `playSound(name)`, `playSound(name, volume, pitch)`, `audioSource()`.
- Editor: AudioSource inspector panel (clip name, volume, loop, play-on-start), add/remove button.
- Demo: PlatformerController plays procedural tones on jump (440Hz), land (220Hz), and trigger enter (880Hz).

**Milestone 7 — 2D Game Support** (complete)

- Orthographic camera mode on existing Camera class (perspective/orthographic toggle).
- Sprite rendering via quad mesh + layer-sorted draw order.
- SpriteComponent: material, color tint, UV region, flip, layer.
- SpriteAnimationComponent + SpriteAnimationSystem: frame-based sprite animation.
- 2D physics system: RigidBody2DComponent (velocity, gravity, kinematic), BoxCollider2DComponent (AABB), Physics2DSystem (gravity, collision detection + resolution, grounded state).
- PlatformerController example script: A/D movement, Space to jump with ground detection.
- Editor: "New 2D Project" button, Inspector panels for Sprite/RigidBody2D/BoxCollider2D, auto-orthographic camera in preview for 2D scenes.
- Standalone `--args="2d"` launcher mode with multi-platform platformer demo scene.

**Milestone 6 — Scripting** (complete)

- `GameScript` base class with lifecycle methods (`onStart`, `onUpdate`, `onDestroy`).
- `ScriptCompiler`: runtime compilation of user `.java` scripts using `javax.tools.JavaCompiler`.
- `ScriptSystem`: ECS system that instantiates, binds, and runs scripts per entity.
- `ScriptComponent`: attaches a script class name to an entity.
- `Input` class: key constants wrapping GLFW values (scripts don't need GLFW imports).
- Inspector: add/remove Script component, edit class name.
- Editor Preview: compiles scripts before launching; errors shown in Console.
- Example `PlayerController.java` created with new projects (IJKL/UO to move entity).
- Script errors are caught per-entity and logged without crashing the engine.

**Milestone 5 — Editor MVP** (complete)

- JavaFX desktop editor with dark theme.
- Dashboard screen with New Project / Open Project.
- Scene Hierarchy panel: tree view of entities with parent-child structure.
- Inspector panel: entity name editing, transform (position/rotation/scale) fields, mesh renderer (mesh + material dropdowns), script class name, add/remove components.
- Asset Browser panel: tree view of project files, import button with file chooser.
- Console panel: timestamped log messages.
- Toolbar: Add Entity, Delete, Play, Stop, Save.
- Menu bar: File (new/open/save/exit), Scene (add/delete entities), Help (about).
- Play/Stop: compiles scripts then opens a Vulkan preview window on a separate thread.
- Preview window: full Vulkan rendering with WASD camera controls.
- Keyboard shortcuts: Ctrl+S (save), Delete (remove entity).

**Milestone 4 — Project and Asset System** (complete)

- Project create/open/save with `project.jvengine.json`, asset database (UUID tracking), file watcher.
- Scene serialization with pluggable `ComponentAdapter` system.
- Resource registry on VulkanRenderer with `registerBuiltins()`.

**Milestone 3 — Entity Component System** (complete)

- ECS framework: integer-ID entities, type-safe component storage, system update loop.
- TransformSystem with recursive hierarchy-aware world matrix computation.

**Milestone 2 — Basic Rendering Engine** (complete)

- GLSL→SPIR-V compilation, full graphics pipeline, depth buffer, textures, perspective camera.

**Milestone 1 — Vulkan Window and Render Loop** (complete)

- GLFW window, Vulkan init, swapchain, render pass, synchronization, resize handling.

### Known Limitations

- LWJGL 3.3.4 emits deprecation warnings on JDK 22+ (`sun.misc.Unsafe`).
- JavaFX emits a warning about unnamed module (cosmetic, does not affect functionality).
- Editor viewport is a placeholder — scene preview requires clicking Play.
- Preview window runs on a background thread (works on Windows; macOS may require main-thread GLFW).
- No lighting system (vertex colors and textures only).
- Camera is managed outside the ECS.
- Scripts must be in the default package (no `package` statement).
- Script hot-reload requires stopping and restarting preview.
- 2D physics uses simple AABB collision — no rotated colliders or continuous detection.
- Sprite rendering uses the same shader as 3D meshes (no batching or atlas UV support yet).
- Audio requires an OpenAL-compatible device; engine continues silently if none is available.
- No OGG/MP3 audio loading — only WAV files and procedural tones.
- Exported games require JDK 21+ on the target machine (no bundled JRE yet).
- Export only packages Windows-native LWJGL binaries when exported from Windows (cross-platform export not yet supported).
- No custom icon support in exported games yet.
- Audio clips in exported games use procedural tones only — custom WAV loading from assets not yet integrated.

All milestones (0–12) complete. The engine is ready for real project development.

## Documentation

- [Technology Decisions](docs/TECH_DECISIONS.md)
- [Coding Standards](docs/CODING_STANDARDS.md)
- [Engine Task / Roadmap](docs/ENGINE_TASK.md)
