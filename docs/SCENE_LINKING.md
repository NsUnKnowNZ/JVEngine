# Scene Linking

## How Scenes Are Linked

Scenes are linked by their unique ID (UUID), not by file path. This means:
- Renaming a scene file does not break links
- Moving a scene file within the `scenes/` directory does not break links
- The ID is stable and generated when the scene is created

## Linking Mechanisms

### 1. SceneTransitionComponent

Attach a `SceneTransition` component to an entity with a collider. When a physics event matches the trigger mode, the target scene is loaded.

```json
{
    "SceneTransition": {
        "targetSceneId": "550e8400-e29b-41d4-a716-446655440000",
        "triggerMode": "ON_TRIGGER_ENTER"
    }
}
```

**Trigger modes:**
- `ON_TRIGGER_ENTER` — Load when an entity enters the trigger zone
- `ON_TRIGGER_EXIT` — Load when an entity exits the trigger zone
- `ON_COLLISION_ENTER` — Load when a collision begins
- `ON_COLLISION_EXIT` — Load when a collision ends

**Requirements:** The entity also needs a `BoxCollider2D` (with `trigger: true` for trigger modes) and a `RigidBody2D` component.

### 2. Script API

User scripts can trigger scene transitions programmatically:

```java
public class DoorScript extends GameScript {
    @Override
    public void onTriggerEnter(int otherEntity) {
        loadScene("550e8400-e29b-41d4-a716-446655440000");
    }
}
```

Available methods in `GameScript`:
- `loadScene(String sceneId)` — Load a scene by its UUID
- `loadSceneByName(String displayName)` — Load a scene by its display name
- `reloadCurrentScene()` — Reload the currently active scene

### 3. Startup Scene

The project file stores a `startupSceneId`. At runtime, this scene is loaded first. In the editor, use **Scene > Set as Startup Scene** to configure this.

## Finding Scene IDs

### In the Editor
- **Scene > Manage Scenes** shows all scenes with their IDs
- The scene ID is displayed in the Scene Manager dialog

### In Scene Files
Open any `.scene.json` file and look at the `metadata.id` field.

### At Runtime
Use `SceneManager.findSceneIdByName("Level Name")` to look up an ID by display name.

## Broken Links

If a scene ID references a file that no longer exists:
- At runtime, `SceneManager.processPendingLoad()` logs an error and returns null
- The game continues running the current scene
- No crash occurs

If a scene file exists but has no metadata:
- A new UUID is generated on load
- The display name is derived from the filename
- The scene is still functional
