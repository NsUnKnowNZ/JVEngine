# Scene System — Manual Test Checklist

## Scene CRUD Operations

- [ ] **Create new scene**: Scene > New Scene, enter name, verify file appears in `scenes/`
- [ ] **Create scene with duplicate name**: Should show error dialog
- [ ] **Open scene**: Scene > Open Scene, select from list, verify entities load correctly
- [ ] **Save scene**: Ctrl+S, verify `.scene.json` contains `metadata` block with `id` and `displayName`
- [ ] **Rename scene**: Scene > Rename Scene, verify display name updates in title bar
- [ ] **Duplicate scene**: Scene > Duplicate Scene, verify new file has different UUID
- [ ] **Delete scene**: Scene > Delete Scene, confirm dialog, verify file removed
- [ ] **Delete last scene**: After deletion, a new empty `main.scene.json` is created

## Scene Metadata

- [ ] **New scene has UUID**: Check `metadata.id` in the scene JSON file
- [ ] **UUIDs are unique**: Create two scenes, compare their `metadata.id` values
- [ ] **Display name preserved**: Rename scene, save, close project, reopen — name should persist
- [ ] **Legacy scene upgrade**: Open a scene file without `metadata` block — should still load, metadata generated

## Scene Linking

- [ ] **Set startup scene**: Scene > Set as Startup Scene, verify `startupSceneId` in `project.jvproj`
- [ ] **SceneTransition component**: Add to entity in inspector, set target scene ID and trigger mode
- [ ] **SceneTransition serialization**: Save scene, reload — SceneTransition values preserved

## Editor UI

- [ ] **Title bar shows scene name**: Verify format "JVEngine Editor — ProjectName — SceneName"
- [ ] **Dirty indicator**: Make a change, title shows asterisk (*); save, asterisk disappears
- [ ] **Scene Manager dialog**: Scene > Manage Scenes, verify all scenes listed with names, paths, IDs
- [ ] **Startup scene indicator**: In Scene Manager, startup scene shows [STARTUP] label
- [ ] **Open from Scene Manager**: Click Open button, scene loads
- [ ] **Unsaved changes prompt**: With unsaved changes, creating/opening scene asks to save first
- [ ] **Command palette**: Ctrl+Shift+P, all scene commands available

## Inspector — SceneTransition Component

- [ ] **Add component**: "+ Add SceneTransition" button appears for entities without it
- [ ] **Edit target scene ID**: Text field accepts UUID
- [ ] **Edit trigger mode**: Dropdown with ON_TRIGGER_ENTER, ON_TRIGGER_EXIT, ON_COLLISION_ENTER, ON_COLLISION_EXIT
- [ ] **Remove component**: Remove button works
- [ ] **Copy/paste**: Component copy and paste works

## Runtime Scene Switching (Preview)

- [ ] **SceneTransitionComponent adapter registered**: Preview loads scenes with SceneTransition components without errors
- [ ] **Script API**: `loadScene()`, `loadSceneByName()`, `reloadCurrentScene()` available in scripts

## Save/Load Safety

- [ ] **Missing scene file**: Runtime logs error, continues with current scene
- [ ] **Invalid scene JSON**: Does not crash, logs error
- [ ] **Scene with no entities**: Loads as empty scene
- [ ] **Scene with unknown components**: Unknown components logged as warnings, other components load fine

## Backward Compatibility

- [ ] **Existing projects**: Open a project created before scene system — should work unchanged
- [ ] **Existing scenes**: Scenes without metadata load successfully
- [ ] **Project file**: `project.jvproj` without `startupSceneId` opens normally
- [ ] **Export**: Game export still works with scene metadata in files
