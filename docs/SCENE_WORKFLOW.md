# Scene Workflow Guide

## Creating a Multi-Scene Game

### Step 1: Create Your Scenes

1. Open your project in the JVEngine Editor
2. Go to **Scene > New Scene**
3. Enter a name (e.g., "Main Menu")
4. Add entities as needed
5. Save with **Ctrl+S**
6. Repeat for each scene (e.g., "Level 1", "Level 2", "Game Over")

### Step 2: Set the Startup Scene

1. Open the scene you want to load first (typically "Main Menu")
2. Go to **Scene > Set as Startup Scene**
3. The project file is updated with this scene's ID

### Step 3: Link Scenes

#### Option A: Using SceneTransitionComponent (No Code)

1. Create an entity at a door/portal location
2. Add a `BoxCollider2D` component (set `trigger: true`)
3. Add a `RigidBody2D` component (set `kinematic: true`)
4. Add a `SceneTransition` component
5. Paste the target scene's UUID into the "Target Scene" field
6. Choose the trigger mode (e.g., `ON_TRIGGER_ENTER`)

#### Option B: Using Scripts

Create a script that calls `loadScene()`:

```java
import com.jvengine.core.scripting.GameScript;
import com.jvengine.core.Input;

public class MenuController extends GameScript {
    @Override
    public void onUpdate(float deltaTime) {
        if (isKeyPressed(Input.KEY_ENTER)) {
            loadSceneByName("Level 1");
        }
        if (isKeyPressed(Input.KEY_ESCAPE)) {
            loadSceneByName("Main Menu");
        }
    }
}
```

### Step 4: Find Scene IDs

To get a scene's UUID for the SceneTransition component:
- Go to **Scene > Manage Scenes**
- Each scene shows its UUID in the dialog
- Copy the ID and paste it into the SceneTransition component

### Step 5: Test

1. Click **Play** to preview
2. Walk your character into the trigger zone or press the key
3. The scene should switch

## Scene Management

### Opening a Different Scene
**Scene > Open Scene** — Shows a list of all scenes in the project

### Duplicating a Scene
**Scene > Duplicate Scene** — Creates a copy with a new UUID

### Renaming a Scene
**Scene > Rename Scene** — Changes the display name (not the filename)

### Deleting a Scene
**Scene > Delete Scene** — Permanently removes the scene file

### Viewing All Scenes
**Scene > Manage Scenes** — Shows all scenes with names, file paths, and IDs

## Command Palette

All scene operations are available via the command palette (**Ctrl+Shift+P**):
- `New Scene`
- `Open Scene`
- `Rename Scene`
- `Duplicate Scene`
- `Delete Scene`
- `Set Startup Scene`
- `Manage Scenes`

## Tips

- Each scene gets a unique UUID when created — this never changes
- Renaming or moving scene files doesn't break links (links use UUIDs)
- Legacy scenes without metadata are auto-upgraded when loaded
- The editor title bar shows the current project and scene name
- Unsaved changes are indicated with an asterisk (*) in the title bar
