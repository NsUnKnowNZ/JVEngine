# JVEngine Scene System

## Overview

The scene system manages game scenes — self-contained collections of entities with components. Each scene has a unique ID and display name stored as metadata in the scene file.

## Scene File Format

Scene files use JSON with a `.scene.json` extension and are stored in the project's `scenes/` directory.

```json
{
    "metadata": {
        "id": "550e8400-e29b-41d4-a716-446655440000",
        "displayName": "Level 1"
    },
    "entities": [
        {
            "name": "Player",
            "parentIndex": -1,
            "components": {
                "Transform": { "position": [0, 0, 0], "rotation": [0, 0, 0, 1], "scale": [1, 1, 1] },
                "MeshRenderer": { "mesh": "builtin:cube", "material": "builtin:white" }
            }
        }
    ]
}
```

### Metadata Fields

| Field | Type | Description |
|-------|------|-------------|
| `id` | String (UUID) | Unique identifier for the scene. Used for linking scenes. |
| `displayName` | String | Human-readable name shown in the editor. |

### Backward Compatibility

Scene files without a `metadata` block are supported. When loaded, a UUID is generated and the display name is derived from the filename (e.g., `main.scene.json` becomes `main`).

## Core Classes

### `SceneMetadata`
Location: `engine-core/src/main/java/com/jvengine/core/ecs/SceneMetadata.java`

Holds the scene's ID and display name.

### `SceneManager`
Location: `engine-core/src/main/java/com/jvengine/core/ecs/SceneManager.java`

Runtime scene registry and switching manager.

- `registerScene(id, path)` — Register a scene file by its ID
- `scanScenesDir(path)` — Auto-discover all `.scene.json` files
- `requestLoadScene(sceneId)` — Queue a scene transition
- `requestReloadCurrentScene()` — Queue a reload of the active scene
- `processPendingLoad()` — Execute the pending scene load (called in game loop)
- `activeScene()` / `activeMetadata()` — Get the currently active scene
- `listScenes()` — List all registered scenes with metadata
- `findSceneIdByName(name)` — Look up a scene ID by display name

### `SceneSerializer`
Location: `engine-core/src/main/java/com/jvengine/core/serialization/SceneSerializer.java`

- `save(scene, file, metadata)` — Save scene with metadata
- `loadWithMetadata(file)` — Load scene and parse metadata
- `readMetadata(file)` — Read only metadata without loading entities (static method)

### `SceneTransitionComponent`
Location: `engine-core/src/main/java/com/jvengine/core/ecs/SceneTransitionComponent.java`

A component that triggers a scene load when a physics event occurs.

Fields:
- `targetSceneId` — The UUID of the scene to load
- `triggerMode` — One of: `ON_TRIGGER_ENTER`, `ON_TRIGGER_EXIT`, `ON_COLLISION_ENTER`, `ON_COLLISION_EXIT`

### `SceneTransitionSystem`
Location: `engine-core/src/main/java/com/jvengine/core/ecs/SceneTransitionSystem.java`

Processes `SceneTransitionComponent` entities and requests scene loads via `SceneManager`.

## Project Configuration

The project file (`project.jvproj`) stores:
- `defaultScene` — Path to the default scene file (e.g., `scenes/main.scene.json`)
- `startupSceneId` — UUID of the startup scene (used for scene-ID-based lookup)

## Editor Operations

The editor (Scene menu) supports:
- **New Scene** — Create an empty scene with a name
- **Open Scene** — Browse and open any scene in the project
- **Rename Scene** — Change the display name of the current scene
- **Duplicate Scene** — Copy the current scene with a new ID
- **Delete Scene** — Remove the scene file (with confirmation)
- **Set as Startup Scene** — Mark the current scene as the project's startup scene
- **Manage Scenes** — View all scenes with their IDs and paths
