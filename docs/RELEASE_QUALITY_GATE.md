# JVEngine — Release Quality Gate

**Version**: 0.1.0
**Last updated**: 2026-07-06

This document is the single source of truth for proving the engine works before a release. Every step must pass before code ships.

---

## How to use this document

1. Run the automated gates first (Sections 1–2). These are fast and catch most regressions.
2. Run the smoke-test script (Section 3). This launches the launcher and editor in sequence with expected-output checks.
3. Walk through the manual checklist (Section 4) for anything requiring human eyes.
4. Record results in the summary table (Section 5).
5. If a step fails, see Section 7 before investigating.

**Time estimate**: ~20 minutes total (2 min automated, 3 min smoke script, 15 min manual).

---

## Prerequisites

Before running any gate:

```
java -version          # Must be JDK 21+ (currently using JDK 25 targeting 21)
gradlew --version      # Must resolve Gradle 9.6.1
```

Vulkan-capable GPU with up-to-date drivers must be present for rendering tests.

---

## 1. Clean Build Gate

This gate proves all 8 modules compile from a clean state.

### Command

```cmd
gradlew clean build
```

### Pass criteria

- Exit code 0
- Output contains `BUILD SUCCESSFUL`
- All 8 modules listed as executed:
  - `engine-core`
  - `engine-renderer-vulkan`
  - `engine-editor-backend`
  - `engine-editor`
  - `engine-launcher`
  - `engine-runtime`
  - `examples-basic-window`
  - `examples-example-plugin`
- No `FAILED` tasks
- No compiler warnings about deprecated API usage in engine modules (warnings in dependencies are acceptable)

### Expected output (key lines)

```
> Task :engine-core:build
> Task :engine-renderer-vulkan:build
> Task :engine-editor-backend:build
> Task :engine-editor:build
> Task :engine-launcher:build
> Task :engine-runtime:build
> Task :examples-basic-window:build
> Task :examples-example-plugin:build
BUILD SUCCESSFUL in Xs
```

### Failure signs

| Symptom | Likely cause |
|---------|-------------|
| `Could not resolve` dependency | Network issue or version catalog mismatch in `libs.versions.toml` |
| `error: cannot find symbol` | Missing import or renamed API — check the class mentioned in the error |
| `natives-windows` not found | LWJGL platform classifier wrong — check `build.gradle.kts` root `extra["lwjglNatives"]` |
| JavaFX resolution failure | `javafxPlatform` detection wrong — check `engine-editor/build.gradle.kts` |

---

## 2. Test Gate

This gate runs all automated unit tests.

### Command

```cmd
gradlew test
```

### Pass criteria

- Exit code 0
- **64 tests** pass (as of 2026-07-06; recount with `@Test` annotation grep if stale)
- 0 failures
- 0 errors

### Current test inventory

| Test class | Count | What it covers |
|-----------|-------|----------------|
| `ComponentStoreTest` | 5 | ECS component storage and retrieval |
| `TransformComponentTest` | 5 | Transform position/rotation/scale |
| `TransformSystemTest` | 2 | Parent-child world matrix propagation |
| `SceneTest` | 16 | Entity CRUD, hierarchy, systems, destroy listeners |
| `SpriteAnimationComponentTest` | 3 | Frame management and playback state |
| `BuildSettingsTest` | 6 | Build config defaults and resolution |
| `Physics2DSystemTest` | 4 | Gravity, collision detection, grounded state |
| `Raycast2DTest` | 3 | Ray casting against box colliders |
| `AnimationClipTest` | 5 | Keyframe tracks, sampling, interpolation |
| `AssetDatabaseTest` | 5 | Asset scanning, registration, save/load |
| `ProjectTest` | 6 | Project creation, open, save, validation |
| `CrashReporterTest` | 2 | Crash file creation, stderr output |
| `GameExporterTest` | 2 | Export output directory and manifest |
| **Total** | **64** | |

### How to run a single test class

```cmd
gradlew :engine-core:test --tests "com.jvengine.core.ecs.SceneTest"
```

### How to see detailed output on failure

```cmd
gradlew test --info
```

Or open the HTML report at:
```
engine-core/build/reports/tests/test/index.html
```

### Failure signs

| Symptom | Likely cause |
|---------|-------------|
| `AssertionFailedError` | Logic bug — read the test name to understand what broke |
| `NoClassDefFoundError` | Dependency wiring changed — check `build.gradle.kts` |
| `IllegalArgumentException` in Scene tests | ECS API contract changed — check `Scene.java` |
| Tests compile but crash | Constructor or method signature changed without updating tests |

---

## 3. Smoke Tests

Smoke tests verify that the engine actually starts, renders, and shuts down. These require a Vulkan GPU and human presence to close windows.

### 3A. Launcher 3D smoke test

```cmd
gradlew :engine-launcher:run
```

**Watch for** (within 5 seconds of launch):

1. A GLFW window titled "JVEngine" opens (1280x720)
2. Dark blue-gray background renders (Vulkan clear color)
3. White triangle visible at left, checkerboard cube at right
4. Console shows:
   ```
   [main] INFO ... - Vulkan renderer initialized
   [main] INFO ... - Audio initialized: ...
   [main] INFO ... - JVEngine starting (3D mode)...
   [main] INFO ... - Scene ready with N entities
   ```
5. WASD keys move the camera
6. Arrow keys rotate the camera
7. IJKL keys move the cube (if script compiles)
8. Window resize works without crash
9. Close the window — console shows:
   ```
   [main] INFO ... - JVEngine shut down
   ```

**Pass**: All 9 items above.

### 3B. Launcher 2D smoke test

```cmd
gradlew :engine-launcher:run --args="2d"
```

**Watch for**:

1. Window opens with orthographic camera
2. Player sprite visible near top
3. Green ground platform at bottom
4. Blue and red platforms visible
5. Torch particle emitter on left (orange particles rising)
6. HUD text "JVEngine - M9 Demo" in top-left
7. Player falls due to gravity, lands on ground
8. A/D keys move player left/right
9. Space jumps (if grounded)
10. Close window cleanly

**Pass**: All 10 items above.

### 3C. Editor startup smoke test

```cmd
gradlew :engine-editor:run
```

**Watch for**:

1. JavaFX window opens (1400x900)
2. Dashboard appears with:
   - JVEngine logo or title
   - Version "v0.1.0"
   - Template cards (Basic 3D, 2D Platformer, First Person 3D, Empty 3D)
   - Recent projects section
   - Settings gear icon
3. Dark theme applied (dark background, light text)
4. No exceptions in console

**Pass**: All 4 items above.

### 3D. New project smoke test (in editor)

Starting from the editor dashboard:

1. Click "Basic 3D Scene" template card
2. Enter project name: `SmokeTest`
3. Choose a temporary directory (e.g., `C:\Temp\`)
4. Editor switches to main layout:
   - Left: Scene Hierarchy showing Camera, Triangle, Cube
   - Right: Inspector (click an entity to see components)
   - Bottom: Project Files, Console, Profiler, Version Control tabs
5. Title bar: "JVEngine Editor — SmokeTest"
6. Console shows: "Created project: SmokeTest"
7. File system check: `C:\Temp\smoketest\` contains:
   - `project.jvproj`
   - `assets/` with subdirectories
   - `scenes/main.scene.json`
   - `scripts/PlayerController.java`
   - `.jvengine/`

**Pass**: All 7 items above.

### 3E. Save/load scene smoke test (in editor)

Starting from an open project:

1. Click "Add Entity" in toolbar — new entity appears in hierarchy
2. Title bar or state reflects unsaved changes
3. Press Ctrl+S — console shows "Scene saved: main.scene.json"
4. File > Back to Dashboard
5. Click the project in Recent Projects
6. Editor reopens — all entities present including the one you added
7. Ctrl+Z undoes the last action (if available)

**Pass**: All 7 items above.

### 3F. Preview (rendering + scripting + audio + physics) smoke test

Starting from an open 2D project:

1. Click "Play" button
2. A second Vulkan window opens
3. Console shows "Compiled N script(s)" (or no errors)
4. Player sprite appears and falls (physics working)
5. Player lands on ground (collision working)
6. Press A/D — player moves (scripting working)
7. Press Space — player jumps, tone plays (audio working)
8. Particles visible from Torch entity (particles working)
9. HUD text visible in top-left (UI overlay working)
10. Close the preview window
11. Editor returns to normal state, "Preview stopped" in console

**Pass**: All 11 items above.

### 3G. Asset import smoke test (in editor)

Starting from an open 3D project:

1. Scene > Import 3D Model
2. Select any `.glb` or `.gltf` file
3. Console shows "Imported model: filename.glb as entity 'filename'"
4. New entity appears in hierarchy
5. Entity's MeshRenderer component has `modelFile` property set
6. File copied to `assets/models/`

If no model file is available, verify the menu item opens the file chooser without errors.

**Pass**: Import completes or file chooser opens without error.

### 3H. Export smoke test

Starting from an open project:

1. Build > Build Settings — dialog opens with title, version, resolution, mode, scene fields
2. Close the dialog
3. Build > Export Game
4. Choose an output directory (e.g., `C:\Temp\export\`)
5. Console shows progress: "Creating output directory...", "Compiling scripts...", "Done!"
6. Dialog: "Game Exported Successfully"
7. Output directory contains:
   - `game.json` (manifest)
   - `lib/` (engine JARs)
   - `scenes/` (scene files)
   - `scripts/` (compiled classes if scripts exist)
   - `[GameName].bat` and `[GameName].sh`
8. Run the `.bat` file — game window opens and renders the scene

**Pass**: All 8 items above. If step 8 fails but 1–7 pass, note as partial pass.

---

## 4. Manual Regression Checklist

Check these items that cannot be automated. Mark PASS / FAIL / SKIP.

### Editor operations

- [ ] Click entity in hierarchy — inspector populates
- [ ] Edit Transform position fields — values update on save/reload
- [ ] Change MeshRenderer mesh dropdown — changes persist
- [ ] Add Script component with className "PlayerController"
- [ ] Ctrl+Z undoes, Ctrl+Y redoes
- [ ] Delete key removes selected entity
- [ ] Unsaved changes produce confirmation dialog on close

### Component coverage

- [ ] All 16 component types visible in "Add Component" inspector section:
  Transform, MeshRenderer, Script, Sprite, RigidBody2D, BoxCollider2D,
  SpriteAnimation, AudioSource, AudioListener, Animation, ParticleEmitter,
  UIImage, UIText, UIButton, Camera, Name

### Error scenarios

- [ ] Create project with invalid name (e.g., `Test:Game`) — error dialog shown, no directory created
- [ ] Open non-existent project path — error dialog
- [ ] Introduce syntax error in script, press Play — errors in console, no crash
- [ ] Force a crash (if testable) — crash report file created, path printed to stderr

### Plugin system

- [ ] `gradlew :examples-example-plugin:jar` produces JAR
- [ ] Place JAR in project's `plugins/` directory
- [ ] Reopen project — "Loaded 1 plugin(s)" in console

---

## 5. Results Summary

Fill this out for each release test pass.

```
Date:       ____________
Tester:     ____________
Platform:   ____________
JDK:        ____________
GPU:        ____________

Gate 1 — Clean build:    PASS / FAIL    Notes: ________________
Gate 2 — Unit tests:     PASS / FAIL    Tests: __/64 passed
Gate 3A — Launcher 3D:   PASS / FAIL    Notes: ________________
Gate 3B — Launcher 2D:   PASS / FAIL    Notes: ________________
Gate 3C — Editor start:  PASS / FAIL    Notes: ________________
Gate 3D — New project:   PASS / FAIL    Notes: ________________
Gate 3E — Save/load:     PASS / FAIL    Notes: ________________
Gate 3F — Preview:       PASS / FAIL    Notes: ________________
Gate 3G — Asset import:  PASS / FAIL    Notes: ________________
Gate 3H — Export:        PASS / FAIL    Notes: ________________
Gate 4 —  Manual checks: PASS / FAIL    Items: __/__ passed

OVERALL: PASS / FAIL
Blocking issues: ____________________________________________
```

### Release decision criteria

- **PASS**: Gates 1, 2 pass with 0 failures. All smoke tests (3A–3H) pass. Manual checklist has no FAIL on editor operations or error scenarios.
- **CONDITIONAL PASS**: Gates 1, 2 pass. Smoke tests mostly pass. Manual checklist has minor issues that are documented as known limitations.
- **FAIL**: Any automated gate fails, OR any smoke test crashes, OR a data-loss scenario is found.

---

## 6. Expected Log Output Reference

### Launcher startup (normal)

```
[main] INFO  c.j.core.profiler.CrashReporter - Crash reporter installed (reports go to demo-project\crash-reports)
[main] INFO  c.j.renderer.vulkan.VulkanInstance - Vulkan instance created (debug=true)
[main] INFO  c.j.renderer.vulkan.VulkanDevice - Selected GPU: [GPU Name]
[main] INFO  c.j.renderer.vulkan.VulkanDevice - Graphics queue family: 0
[main] INFO  c.j.renderer.vulkan.VulkanRenderer - Vulkan renderer initialized
[main] INFO  c.j.core.audio.AudioManager - Audio initialized: [Device Name]
[main] INFO  c.j.launcher.Main - JVEngine starting (3D mode)...
[main] INFO  c.j.launcher.Main - Scene ready with N entities
```

### Launcher shutdown (normal)

```
[main] INFO  c.j.launcher.Main - JVEngine shut down
```

### Vulkan init failure

```
=== Vulkan Initialization Failed ===
Vulkan is not available on this system.
Reason: [specific error]

Please check:
  - Your GPU drivers are up to date
  - Your GPU supports Vulkan
  - Vulkan runtime is installed
```

### Crash report output

```
=== JVEngine crashed ===
Report saved to: [absolute path to crash-reports/crash-YYYY-MM-DD_HH-mm-ss.txt]
Exception: [ExceptionType]: [message]
```

### Script compilation failure (preview)

```
[JVEngine-Preview] ERROR c.j.core.scripting.ScriptCompiler - Script error: Filename.java:NN — [error message]
```

### Export progress

```
[JVEngine-Export] [Export] Creating output directory...
[JVEngine-Export] [Export] Compiling scripts...
[JVEngine-Export] [Export] Copying scenes...
[JVEngine-Export] [Export] Copying compiled scripts...
[JVEngine-Export] [Export] Copying assets...
[JVEngine-Export] [Export] Copying plugins...
[JVEngine-Export] [Export] Generating game manifest...
[JVEngine-Export] [Export] Collecting engine libraries...
[JVEngine-Export] [Export] Generating launcher scripts...
[JVEngine-Export] [Export] Done!
```

---

## 7. What to Do if a Step Fails

### Gate 1 fails (build)

1. Read the compiler error — it names the file and line.
2. Check if a recently changed file broke an API that other modules depend on.
3. Run `gradlew :engine-core:compileJava` to isolate whether the failure is in core or downstream.
4. Check `libs.versions.toml` if the error is about unresolved dependencies.

### Gate 2 fails (tests)

1. Run the failing test in isolation:
   ```cmd
   gradlew :engine-core:test --tests "com.jvengine.core.ecs.SceneTest.failingMethodName" --info
   ```
2. Open the HTML report: `engine-core/build/reports/tests/test/index.html`
3. The test name tells you what contract broke. Read the test body to understand the expected behavior.
4. If a test fails because the API changed intentionally, update the test — do not delete it.

### Smoke test crashes on launch

1. Check stderr for the Vulkan init failure message. If present, it's a driver/GPU issue, not a code issue.
2. Check `crash-reports/` for a crash file — it contains the exception, system info, and engine state.
3. Check `demo-project/` exists (the launcher creates it on first run).
4. Try `gradlew :examples-basic-window:run` — if this fails too, the issue is in Window/Vulkan init, not game logic.

### Editor won't open

1. Check for JavaFX errors in stderr — common cause is missing JavaFX natives.
2. Verify `engine-editor/build.gradle.kts` resolves the correct `javafxPlatform`.
3. Try `java --module-path ... --add-modules javafx.controls -jar ...` manually to see the raw error.

### Preview window opens but nothing renders

1. Check console for script compilation errors.
2. Check that `scenes/main.scene.json` exists and contains valid JSON.
3. Check that the scene has at least one entity with a MeshRenderer or Sprite component.
4. Try the standalone launcher (`gradlew :engine-launcher:run`) — if that renders, the issue is in PreviewRunner's scene loading.

### Export fails

1. Check the console for the specific error message. Since the stability fixes, it now includes the exception type.
2. Common causes:
   - No JDK available for script compilation → install JDK, not JRE
   - Output directory not writable → choose a different directory
   - Classpath jars locked by another process → close other instances
3. The export thread runs on a daemon thread — editor errors won't crash the editor itself.

### Tests pass but manual tests fail

This means a behavioral regression that tests don't cover. Document the failure and add a test for it before fixing.

---

## 8. Quick-Reference Commands

All commands run from the repository root (`C:\JVEngine`).

```cmd
:: Full quality gate (automated portion)
gradlew clean build

:: Unit tests only
gradlew test

:: Single test class
gradlew :engine-core:test --tests "com.jvengine.core.ecs.SceneTest"

:: Test report (open after test failure)
start engine-core\build\reports\tests\test\index.html

:: Launcher - 3D mode
gradlew :engine-launcher:run

:: Launcher - 2D mode
gradlew :engine-launcher:run --args="2d"

:: Editor
gradlew :engine-editor:run

:: Basic window (minimal Vulkan test)
gradlew :examples-basic-window:run

:: Build example plugin
gradlew :examples-example-plugin:jar

:: Export game from CLI
gradlew :engine-launcher:run --args="--export C:\Temp\export"

:: Distribution ZIP (for sharing)
gradlew :engine-editor:distZip
gradlew :engine-launcher:distZip
```

---

## 9. Maintaining This Document

- When you add a test class, update the test inventory table in Section 2.
- When you add a smoke test step, add it to Section 3 and the summary in Section 5.
- When you fix a bug found by this gate, add the failure symptom to the relevant "Failure signs" table.
- When expected log output changes, update Section 6.
- The test count in Section 2 must match `gradlew test` output. If they diverge, the document is stale.
