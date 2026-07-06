# JVEngine — Manual Test Checklist

**Date**: 2026-07-06 | **Tester**: ____________ | **Platform**: Windows 11 / Linux / macOS

Use this checklist when doing a manual test pass. Mark each item: PASS / FAIL / SKIP / N/A.

---

## Pre-Flight

- [ ] JDK 21+ installed and on PATH (`java -version`)
- [ ] Vulkan GPU drivers up to date
- [ ] Repository built successfully (`gradlew build`)

---

## 1. Editor Launch & Dashboard

- [ ] `gradlew :engine-editor:run` opens the editor window
- [ ] Dashboard displays: JVEngine logo, version "v0.1.0", templates, recent list
- [ ] "New Project" button shows name dialog then directory chooser
- [ ] "Import Project" button opens file chooser filtered to .jvproj
- [ ] Settings gear icon opens settings dialog
- [ ] 4 template cards displayed: Basic 3D, 2D Platformer, First Person 3D, Empty 3D
- [ ] Each template shows correct 2D/3D badge and tags
- [ ] "No Recent Projects" message when list is empty
- [ ] Recent projects show name, path, timestamp, and 2D/3D indicator

## 2. Project Creation

### 2.1 — 3D Project
- [ ] Click "Basic 3D Scene" template → enter name → pick directory
- [ ] Project directory created with: project.jvproj, assets/, scenes/, scripts/, .jvengine/
- [ ] PlayerController.java created in scripts/
- [ ] Scene has 3 entities: Camera, Triangle, Cube
- [ ] Editor opens with hierarchy panel populated
- [ ] Title bar shows "JVEngine Editor — [ProjectName]"

### 2.2 — 2D Project
- [ ] Click "2D Platformer" template
- [ ] Scene has Camera (orthographic), Player (sprite+physics+script), Ground
- [ ] PlatformerController.java created in scripts/
- [ ] Build mode set to "2D"

## 3. Editor Interface

- [ ] Menu bar: File, Edit, Scene, Build, Tools, Help
- [ ] Toolbar: Undo, Redo, Add Entity, Delete, Play, Stop, Save
- [ ] Left panel: Scene Hierarchy
- [ ] Center: Scene Viewport (placeholder)
- [ ] Right panel: Inspector
- [ ] Bottom tabs: Project Files, Console, Profiler, Version Control
- [ ] Panel splitters can be dragged to resize
- [ ] Dark theme applied consistently

## 4. Entity Operations

- [ ] Click entity in hierarchy → inspector shows its components
- [ ] Scene > Add Empty Entity → new entity with Transform appears
- [ ] Toolbar "Add Entity" → entity with Transform + MeshRenderer
- [ ] Select entity → press Delete → entity removed
- [ ] Edit entity name in inspector text field → name updates in hierarchy
- [ ] Ctrl+Z undoes the last action
- [ ] Ctrl+Y redoes the undone action

## 5. Component Editing

### 5.1 — Transform
- [ ] Position X/Y/Z fields are editable
- [ ] Rotation quaternion fields are editable
- [ ] Scale X/Y/Z fields are editable
- [ ] Changes persist after save/reload

### 5.2 — MeshRenderer
- [ ] Mesh dropdown shows: builtin:triangle, builtin:cube, builtin:quad
- [ ] Material dropdown shows: builtin:white, builtin:checker
- [ ] "Import..." button opens file chooser for .glb/.gltf
- [ ] Changing mesh/material updates preview

### 5.3 — Script
- [ ] ClassName text field is editable
- [ ] Setting valid class → script runs in preview
- [ ] Setting invalid class → error in console

### 5.4 — Sprite
- [ ] Material, color (RGBA), UV region, flip, layer fields visible
- [ ] "Import..." button for texture file

### 5.5 — Physics
- [ ] RigidBody2D: velocityX/Y, gravityScale, kinematic checkbox
- [ ] BoxCollider2D: halfWidth/Height, offsetX/Y, trigger checkbox

### 5.6 — Audio
- [ ] AudioSource: clip name, volume, pitch, loop, spatial, playOnStart

### 5.7 — Animation
- [ ] Animation component shows clip selector, speed, loop, pingPong
- [ ] Track list visible with property names and keyframes
- [ ] "+ Add Track" button adds new track with default keyframes
- [ ] Keyframe time/value fields are editable
- [ ] Import/Export clip buttons function

### 5.8 — UI Components
- [ ] UIImage: position, size, color fields
- [ ] UIText: text, position, fontSize, color
- [ ] UIButton: label, position, size, fontSize

### 5.9 — Particles
- [ ] ParticleEmitter: emission rate, max, lifetime, speed, colors, size, shape

### 5.10 — Camera
- [ ] Mode dropdown (PERSPECTIVE/ORTHOGRAPHIC)
- [ ] Fov, orthoSize, near, far, yaw, pitch fields

## 6. Save/Load

- [ ] Ctrl+S saves scene (dirty flag cleared)
- [ ] Title bar changes to reflect saved state
- [ ] Close and reopen project → all entities/components preserved
- [ ] Save Entity as Prefab → .prefab.json file created
- [ ] Instantiate Prefab → entity created from file

## 7. Preview (Play Mode)

### 7.1 — 3D Preview
- [ ] Click "Play" → Vulkan window opens
- [ ] Triangle and cube visible in 3D
- [ ] WASD moves camera, Q/E changes elevation
- [ ] Arrow keys rotate camera
- [ ] IJKL/UO moves scripted entity (if script compiles)
- [ ] Close preview window → "Stop" state, editor returns to normal

### 7.2 — 2D Preview
- [ ] Click "Play" on 2D project → orthographic view
- [ ] Player sprite visible
- [ ] A/D or arrow keys move player
- [ ] Space jumps (if grounded)
- [ ] Player lands on ground platform
- [ ] Arrow keys pan camera

### 7.3 — Script Errors
- [ ] Introduce syntax error in script → Play shows errors in console
- [ ] Preview does not start when compilation fails

## 8. Asset Browser

- [ ] Project Files tab shows directory tree
- [ ] Import button opens file chooser (images, models, shaders, audio)
- [ ] Imported file appears in assets/ directory
- [ ] Asset is registered in asset database

## 9. Build / Export

- [ ] Build > Build Settings → dialog with title, version, window size, mode, scene, icon
- [ ] Build > Export Game → directory chooser
- [ ] Export produces: game.json, lib/, scenes/, scripts/, assets/
- [ ] Generated .bat and .sh launcher scripts
- [ ] Running exported .bat opens game window
- [ ] Scene renders correctly in exported game
- [ ] Scripts are pre-compiled (no JDK needed at game runtime for scripts)

## 10. Standalone Launcher

- [ ] `gradlew :engine-launcher:run` → 3D demo with cube/triangle
- [ ] `gradlew :engine-launcher:run --args="2d"` → 2D platformer demo
- [ ] WASD + arrow keys work in 3D mode
- [ ] A/D + Space work in 2D mode
- [ ] Window resize works without crash

## 11. Plugin System

- [ ] `gradlew :examples-example-plugin:jar` builds successfully
- [ ] Place JAR in project's plugins/ → plugin loads on preview
- [ ] Custom components from plugin serialize correctly
- [ ] Plugin systems run in update loop

## 12. Close / Exit

- [ ] Click X on editor → confirmation dialog appears
- [ ] "Are you sure?" with unsaved changes message when dirty
- [ ] Cancel keeps editor open
- [ ] OK closes editor
- [ ] File > Exit → same confirmation dialog
- [ ] Preview stops when editor closes

## 13. Error Scenarios

- [ ] Open non-existent project path → error dialog
- [ ] Delete scene file while editor open → error on next save/load
- [ ] Invalid JSON in scene file → error message, not crash
- [ ] Run on machine without Vulkan → clear error message

## 14. Performance Spot-Checks

- [ ] Editor launches in < 5 seconds
- [ ] Preview launches in < 3 seconds
- [ ] Idle FPS > 60 in preview
- [ ] No obvious memory leak (heap stays stable over 5 minutes)
- [ ] Profiler tab shows reasonable values

---

## Test Summary

| Category | Tested | Passed | Failed | Skipped |
|----------|--------|--------|--------|---------|
| Dashboard | | | | |
| Project Creation | | | | |
| Editor Interface | | | | |
| Entity Operations | | | | |
| Components | | | | |
| Save/Load | | | | |
| Preview | | | | |
| Asset Browser | | | | |
| Export | | | | |
| Plugins | | | | |
| Close/Exit | | | | |
| Error Scenarios | | | | |
| Performance | | | | |
| **TOTAL** | | | | |

**Overall result**: PASS / FAIL

**Notes**:
