# AI Development Task: Java + Vulkan Game Engine

## 1. Project Goal

Build a modern installable game engine application with a Java-based engine backend and Vulkan rendering support. The long-term goal is to create a full game-development ecosystem inspired by the capabilities of Godot, Unity, Unreal Engine, and other professional engines, while still having its own unique identity, workflow, editor design, and developer experience.

This project should be developed through clear milestones, starting with a realistic minimum viable engine and gradually expanding toward a complete professional-grade toolset.

The engine should be:

- Powerful enough for 2D and 3D games.
- Easy for beginners to learn.
- Flexible enough for advanced developers.
- Modern, visually distinct, and pleasant to use.
- Designed as an installable desktop application.
- Built around a Java backend while allowing a different technology for the editor frontend if beneficial.
- Structured so games can be exported and distributed independently from the editor.

## 2. Important Reality Constraint

Do not attempt to build a full Unity/Godot/Unreal competitor in a single step.

Instead, create a long-term roadmap where each milestone produces a usable and testable result. The first version should focus on a small but solid engine core, then expand into editor tools, scripting, asset workflows, physics, animation, audio, networking, and exports.

The target is not to copy existing engines directly. The target is to build a new engine with a clear identity and a simpler, cleaner workflow.

## 3. Core Product Vision

The engine should feel like a modern creative workspace rather than a traditional cluttered engine UI.

### Design Principles

- Clean layout with minimal visual noise.
- Beginner-friendly defaults.
- Advanced features available without overwhelming new users.
- Fast project creation.
- Real-time editing and preview.
- Strong search, command palette, and keyboard-first workflows.
- Visual scene editing.
- Scriptable game objects and components.
- Asset drag-and-drop support.
- Clear error reporting.
- Helpful onboarding and templates.

### Differentiation From Other Engines

The engine should aim to be:

- Easier than Unreal.
- More visually modern than Godot.
- More open and lightweight than Unity.
- Java-friendly for developers who prefer JVM tooling.
- Modular enough that users can replace or extend parts of the engine.

## 4. High-Level Technical Direction

### Backend

Use Java as the main backend language for the engine core.

Recommended technologies:

- Java 21 or newer.
- Gradle for builds.
- LWJGL for Vulkan, GLFW, OpenAL, and native bindings.
- Vulkan as the primary rendering API.
- Optional fallback rendering backend later, such as OpenGL or WebGPU, only after Vulkan is stable.
- JOML for math.
- ECS architecture for game objects and systems.
- Modular engine packages.

### Frontend / Editor UI Options

It is possible to mix a Java backend with a different frontend technology while keeping the engine as an installable desktop app.

Recommended frontend approaches:

#### Option A: Java Backend + Web-Based Editor UI

Use an embedded web frontend for the editor, such as:

- React
- Svelte
- Vue
- TypeScript
- Embedded Chromium through JCEF or a similar technology

The app would still be installed as a desktop application. The frontend would communicate with the Java backend through local APIs, IPC, WebSocket, or an internal message bus.

Benefits:

- Very modern UI possibilities.
- Easier to create polished interfaces.
- Large ecosystem of UI libraries.
- Easier theming and customization.

Drawbacks:

- More complex integration.
- Higher memory usage.
- Need to carefully manage communication between frontend and backend.

#### Option B: Java Backend + Native JVM UI

Use a JVM-based desktop UI framework such as:

- Jetpack Compose Desktop
- JavaFX
- Swing only for internal/debug tools, not recommended for final modern UI

Benefits:

- Simpler Java integration.
- Easier packaging.
- Fewer moving parts.

Drawbacks:

- Harder to achieve a highly modern custom UI.
- Smaller ecosystem compared to web frontend frameworks.

#### Recommended Direction

Use a hybrid architecture:

- Java backend for the engine runtime, renderer, asset pipeline, project management, and game execution.
- TypeScript + React or Svelte for the editor frontend.
- Desktop shell using embedded Chromium or a lightweight desktop wrapper.
- Local communication layer between editor UI and Java engine services.

The editor should be an installable desktop application, not a browser-only tool.

## 5. Proposed Architecture

```text
GameEngine/
├── engine-core/
│   ├── ecs/
│   ├── scene/
│   ├── math/
│   ├── input/
│   ├── assets/
│   ├── serialization/
│   └── runtime/
│
├── engine-renderer-vulkan/
│   ├── device/
│   ├── swapchain/
│   ├── pipelines/
│   ├── shaders/
│   ├── materials/
│   ├── meshes/
│   └── framegraph/
│
├── engine-editor-backend/
│   ├── project-service/
│   ├── asset-service/
│   ├── scene-service/
│   ├── build-service/
│   └── editor-api/
│
├── engine-editor-frontend/
│   ├── ui/
│   ├── panels/
│   ├── scene-view/
│   ├── inspector/
│   ├── asset-browser/
│   └── command-palette/
│
├── engine-scripting/
│   ├── java-scripting/
│   ├── kotlin-support/
│   └── visual-scripting-later/
│
├── engine-physics/
├── engine-audio/
├── engine-networking/
├── engine-exporters/
├── templates/
├── examples/
└── docs/
```

## 6. Core Engine Features

### Required From the Start

- Window creation.
- Vulkan initialization.
- Render loop.
- Input handling.
- Scene object system.
- Component system.
- Basic transform component.
- Basic camera.
- Mesh rendering.
- Material system.
- Asset loading foundation.
- Project file format.
- Logging and diagnostics.

### Important Early Features

- Scene serialization.
- Entity hierarchy.
- Inspector panel.
- Asset browser.
- File watcher for assets.
- Shader loading and hot reload.
- Basic lighting.
- Texture loading.
- Game preview mode.
- Project templates.

### Later Advanced Features

- Animation system.
- Skeletal animation.
- Terrain tools.
- Particle system.
- Visual scripting.
- Physics integration.
- Audio engine.
- Networking tools.
- UI system for games.
- Plugin system.
- Marketplace or package registry.
- Team collaboration tools.
- Cloud build support.
- Multi-platform export pipeline.

## 7. Milestone Roadmap

## Milestone 0: Research and Foundation

### Goal

Create the technical foundation and confirm the engine architecture.

### Tasks

- Choose Java version and build system.
- Choose Vulkan binding strategy, preferably LWJGL.
- Choose math library.
- Choose editor frontend strategy.
- Create repository structure.
- Create coding standards.
- Create logging system.
- Create basic project documentation.

### Deliverables

- Repository initialized.
- Gradle multi-module project created.
- Basic documentation created.
- Technology choices documented.
- Empty installable desktop app shell planned.

### Acceptance Criteria

- Project builds successfully.
- Modules are clearly separated.
- Development environment setup is documented.

---

## Milestone 1: Vulkan Window and Render Loop

### Goal

Create the first working engine runtime that opens a window and renders using Vulkan.

### Tasks

- Create desktop window using GLFW through LWJGL.
- Initialize Vulkan instance.
- Select physical device.
- Create logical device.
- Create swapchain.
- Create render pass.
- Create command buffers.
- Render a clear color.
- Handle resize events.
- Implement frame synchronization.

### Deliverables

- A running Java application with a Vulkan window.
- Stable render loop.
- Basic error handling.

### Acceptance Criteria

- App launches without crashing.
- Window can resize.
- Vulkan validation layers can be enabled in development.
- Clear color renders every frame.

---

## Milestone 2: Basic Rendering Engine

### Goal

Render basic 3D objects with a camera.

### Tasks

- Load and compile shaders.
- Create graphics pipeline abstraction.
- Create vertex and index buffers.
- Render a triangle.
- Render a cube.
- Add perspective camera.
- Add transform math.
- Add basic mesh abstraction.
- Add texture loading.
- Add simple material abstraction.

### Deliverables

- 3D cube rendered with camera.
- Basic shader and material system.
- Mesh rendering pipeline.

### Acceptance Criteria

- Engine renders multiple objects.
- Camera can move.
- Basic textures display correctly.
- Rendering code is separated from game logic.

---

## Milestone 3: Entity Component System

### Goal

Create the core game object model.

### Tasks

- Implement entities.
- Implement components.
- Implement systems.
- Create TransformComponent.
- Create MeshRendererComponent.
- Create CameraComponent.
- Create Scene class.
- Add entity hierarchy.
- Add update loop.

### Deliverables

- ECS-based scene runtime.
- Basic object creation and update logic.

### Acceptance Criteria

- Scene can contain many entities.
- Entities can have components.
- Systems can process components.
- Scene updates and renders correctly.

---

## Milestone 4: Project and Asset System

### Goal

Allow users to create projects and import assets.

### Tasks

- Define project file format.
- Define asset metadata format.
- Implement asset database.
- Add file watching.
- Support textures, models, and shaders.
- Add asset UUIDs.
- Add import pipeline foundation.
- Add scene save and load.

### Deliverables

- Projects can be created and opened.
- Assets can be imported.
- Scenes can be saved and loaded.

### Acceptance Criteria

- Restarting the editor preserves project state.
- Assets have stable identifiers.
- Missing assets produce readable errors.

---

## Milestone 5: Editor MVP

### Goal

Create the first usable visual editor.

### Tasks

- Create desktop editor application.
- Connect editor frontend to Java backend.
- Add project browser.
- Add scene hierarchy panel.
- Add inspector panel.
- Add asset browser.
- Add viewport panel.
- Allow entity creation and deletion.
- Allow transform editing.
- Allow assigning meshes and materials.
- Add play/stop mode.

### Deliverables

- Installable editor MVP.
- Simple scene creation workflow.

### Acceptance Criteria

- User can create a project.
- User can import a mesh and texture.
- User can place objects in a scene.
- User can press Play and preview the game.
- User can save and reopen the project.

---

## Milestone 6: Scripting

### Goal

Allow users to write gameplay code.

### Tasks

- Add Java scripting workflow.
- Add hot reload or fast reload if practical.
- Expose engine API to game scripts.
- Create lifecycle methods such as `onStart`, `onUpdate`, and `onDestroy`.
- Allow scripts to be attached to entities.
- Consider Kotlin scripting support.
- Add script error reporting in the editor.

### Deliverables

- Script components.
- Java gameplay API.
- Example player controller.

### Acceptance Criteria

- User can create a script.
- User can attach script to an entity.
- Script can move an object in the scene.
- Script errors are visible and understandable.

---

## Milestone 7: 2D Game Support

### Goal

Make the engine useful for 2D games, not only 3D.

### Tasks

- Add orthographic camera.
- Add sprite renderer.
- Add tilemap support.
- Add 2D physics integration.
- Add sprite animation.
- Add 2D lighting later if practical.

### Deliverables

- 2D scene support.
- Simple platformer or top-down demo.

### Acceptance Criteria

- User can create a 2D project.
- User can place sprites.
- User can move a character.
- User can build a small playable demo.

---

## Milestone 8: Physics and Audio

### Goal

Add core gameplay systems.

### Tasks

- Integrate a physics engine.
- Add rigid bodies.
- Add colliders.
- Add triggers.
- Add raycasting.
- Add audio playback.
- Add spatial audio.
- Add audio mixer foundation.

### Deliverables

- Physics components.
- Audio components.
- Demo scene with collision and sound.

### Acceptance Criteria

- Objects collide correctly.
- Trigger events work.
- Sounds can play from entities.
- Basic audio controls work.

---

## Milestone 9: UI, Animation, and Particles

### Goal

Add common game production features.

### Tasks

- Add runtime UI system.
- Add buttons, text, panels, and images.
- Add animation timeline.
- Add property animation.
- Add skeletal animation support.
- Add particle system.

### Deliverables

- UI system.
- Animation system.
- Particle system.

### Acceptance Criteria

- User can create menus.
- User can animate entities.
- User can add particle effects.

---

## Milestone 10: Export and Packaging

### Goal

Allow games to be exported outside the editor.

### Tasks

- Create build pipeline.
- Export desktop game builds.
- Package runtime with game assets.
- Add Windows export.
- Add Linux export.
- Add macOS export if feasible.
- Add project settings for builds.
- Add icon and metadata support.

### Deliverables

- Exported playable game.
- Build settings UI.

### Acceptance Criteria

- User can export a game.
- Exported game runs without the editor.
- Assets are packaged correctly.

---

## Milestone 11: Plugins and Extensibility

### Goal

Allow developers to extend the engine.

### Tasks

- Create plugin API.
- Add editor plugin support.
- Add runtime plugin support.
- Add custom panels.
- Add custom components.
- Add custom importers.
- Add package manager foundation.

### Deliverables

- Plugin system.
- Example plugin.

### Acceptance Criteria

- Developer can create a plugin.
- Plugin can add editor functionality.
- Plugin can add runtime functionality.

---

## Milestone 12: Professional Workflow Features

### Goal

Move toward professional production usage.

### Tasks

- Add version control helpers.
- Add team collaboration features.
- Add prefab system.
- Add scene diffing tools.
- Add performance profiler.
- Add memory profiler.
- Add render debugger.
- Add crash reporting.
- Add documentation website.
- Add sample projects.

### Deliverables

- Production workflow tools.
- Profiling tools.
- Stable documentation.

### Acceptance Criteria

- Teams can use the engine more comfortably.
- Performance issues can be diagnosed.
- Users have enough documentation to build real projects.

## 8. Minimum Viable Product Definition

The first public MVP should include:

- Installable editor app.
- Java + Vulkan runtime.
- Scene editor.
- Entity component system.
- Asset browser.
- Inspector.
- Basic 3D rendering.
- Basic 2D rendering.
- Java scripting.
- Project save/load.
- Play mode.
- Desktop export.
- At least two sample projects.

The MVP does not need to match Unity, Godot, or Unreal. It only needs to prove that the engine has a strong foundation and a pleasant workflow.

## 9. Suggested Technology Stack

### Engine Runtime

- Java 21+
- LWJGL
- Vulkan
- GLFW
- OpenAL
- JOML
- Gradle

### Editor Backend

- Java
- Local HTTP API, WebSocket API, or IPC message bus
- JSON or binary protocol for editor communication

### Editor Frontend

Preferred:

- TypeScript
- React or Svelte
- Embedded Chromium / JCEF-style desktop shell

Alternative:

- Kotlin + Compose Desktop
- JavaFX

### Data Formats

- JSON or YAML for project files during early development.
- Binary asset cache later for performance.
- glTF for 3D model import.
- PNG, JPEG, and HDR image support.
- SPIR-V for Vulkan shaders.

## 10. Editor UX Requirements

The editor should include:

- Dashboard screen.
- Recent projects list.
- New project templates.
- Scene viewport.
- Scene hierarchy.
- Inspector.
- Asset browser.
- Console.
- Command palette.
- Search everywhere feature.
- Theme system.
- Dockable panels.
- Play, pause, and stop controls.
- Clear error messages.

The editor should avoid looking like a clone of Unity, Unreal, or Godot. It should have a distinct identity.

Suggested UI style:

- Dark modern interface by default.
- Rounded panels.
- Smooth spacing.
- Clear icons.
- Minimal toolbar clutter.
- Command palette for advanced actions.
- Project dashboard with templates and learning resources.

## 11. Developer Experience Requirements

The engine should be easy for game developers to use.

Required developer experience goals:

- Create a new project in under one minute.
- Add an object with a few clicks.
- Attach a script easily.
- Run the game instantly from the editor.
- Errors should explain what happened and how to fix it.
- Common templates should exist for 2D, 3D, first-person, third-person, platformer, and top-down games.
- Documentation should be written alongside the engine.

## 12. Coding Standards

- Use clean modular Java.
- Avoid monolithic classes.
- Keep rendering API abstractions separate from game logic.
- Use interfaces for replaceable systems.
- Add meaningful comments for complex Vulkan code.
- Prefer readable code over clever code.
- Add tests where practical.
- Use validation layers and debug logging during development.
- Separate editor-only code from runtime code.

## 13. AI Development Instructions

When working on this project, always follow this process:

1. Pick the current milestone.
2. Break it into small implementation tasks.
3. Implement one task at a time.
4. Keep the project buildable after each task.
5. Write or update documentation after each milestone.
6. Add examples when a feature is introduced.
7. Avoid skipping ahead to advanced features before the foundation is stable.
8. Explain tradeoffs before choosing major architecture decisions.
9. Keep the engine usable at every milestone.
10. Prefer a working small feature over a half-finished large feature.

## 14. First Tasks for the AI Model

Start with Milestone 0 and Milestone 1.

### Immediate Task 1

Create a Gradle multi-module Java project with the following modules:

- `engine-core`
- `engine-renderer-vulkan`
- `engine-editor-backend`
- `engine-launcher`
- `examples/basic-window`

### Immediate Task 2

Set up LWJGL dependencies for:

- Vulkan
- GLFW
- Shaderc if needed
- JOML

### Immediate Task 3

Create a basic launcher that opens a window.

### Immediate Task 4

Initialize Vulkan and render a clear color.

### Immediate Task 5

Document how to build and run the project.

## 15. Definition of Done for the First Working Prototype

The first working prototype is complete when:

- The project builds from a clean checkout.
- The app opens a window.
- Vulkan initializes successfully.
- A clear color renders to the screen.
- Resizing the window does not crash the app.
- Validation layers can be turned on in debug mode.
- The code is split into reasonable modules.
- The README explains setup and execution.

## 16. Long-Term Vision

The final engine should become a complete creative platform where developers can build 2D and 3D games using a smooth editor, Java-based runtime, Vulkan rendering, strong tooling, and an approachable workflow.

It should not simply imitate Unity, Godot, or Unreal. It should learn from them, avoid their complexity where possible, and create a cleaner experience for new developers and small teams.

