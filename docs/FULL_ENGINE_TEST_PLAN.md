# JVEngine — Full Engine Test Plan

**Date**: 2026-07-06
**Engine Version**: 0.1.0
**Test Environment**: Windows 11 Pro, JDK 25 (targeting Java 21), AMD Radeon RX 7800 XT

---

## 1. Build System Tests

| ID | Test | Method | Expected Result |
|----|------|--------|-----------------|
| B-01 | Clean build | `gradlew clean build` | All 8 modules compile, zero errors |
| B-02 | Incremental build | `gradlew build` after no changes | All tasks UP-TO-DATE |
| B-03 | Single module build | `gradlew :engine-core:build` | Only engine-core compiles |
| B-04 | Version catalog resolution | Check `libs.versions.toml` | LWJGL 3.3.4, JOML 1.10.8, SLF4J 2.0.16, Gson 2.11.0, JavaFX 24 |
| B-05 | Native classifier | Build on Windows/Linux/macOS | Correct natives selected per OS |
| B-06 | Unit test execution | `gradlew test` | All tests pass (currently: NO-SOURCE) |
| B-07 | Distribution packaging | `gradlew :engine-editor:distZip` | Produces runnable distribution ZIP |

## 2. App Startup Tests

| ID | Test | Method | Expected Result |
|----|------|--------|-----------------|
| S-01 | Editor launch | `gradlew :engine-editor:run` | JavaFX window opens, dashboard shown |
| S-02 | Launcher launch | `gradlew :engine-launcher:run` | GLFW/Vulkan window opens, cube renders |
| S-03 | Basic window example | `gradlew :examples-basic-window:run` | Window with clear color appears |
| S-04 | 2D launcher | `gradlew :engine-launcher:run --args="2d"` | Platformer scene renders |
| S-05 | No Vulkan fallback | Run on machine without Vulkan | Readable error, no crash |

## 3. Dashboard / Main Screen Tests

| ID | Test | Method | Expected Result |
|----|------|--------|-----------------|
| D-01 | Dashboard renders | Launch editor | JVEngine logo, version, templates, recent list |
| D-02 | New Project button | Click "New Project" | Name dialog → directory chooser → editor opens |
| D-03 | Import Project button | Click "Import Project" | File chooser for .jvproj files |
| D-04 | Template cards | Click each template card | Creates correct 2D/3D project |
| D-05 | Settings button | Click gear icon | Settings dialog appears |
| D-06 | Learn section | Inspect learn cards | Cards render (non-functional links OK) |
| D-07 | Empty recent state | No recent projects | "No Recent Projects" message |

## 4. Project Management Tests

| ID | Test | Method | Expected Result |
|----|------|--------|-----------------|
| P-01 | Create 3D project | New Project → "My Test" → pick dir | project.jvproj created, scenes/main.scene.json created |
| P-02 | Create 2D project | Template: 2D Platformer | 2D scene with Player, Ground, platforms; PlatformerController.java |
| P-03 | Open existing project | Import → navigate to project.jvproj | Scene loads, entities appear in hierarchy |
| P-04 | Recent projects list | Open a project, return to dashboard | Project appears in recent list with correct timestamp |
| P-05 | Remove recent | Click × on recent project | Entry removed |
| P-06 | Legacy migration | Open project with project.jvengine.json | Migrated to project.jvproj, old file deleted |
| P-07 | Project directory structure | Inspect after creation | assets/, scenes/, scripts/, .jvengine/ exist |
| P-08 | Asset database | Open project with assets | .jvengine/asset-db.json loads correctly |

## 5. Scene Editor Tests

| ID | Test | Method | Expected Result |
|----|------|--------|-----------------|
| E-01 | Entity list display | Open a project | All entities shown in hierarchy panel |
| E-02 | Add empty entity | Scene → Add Empty Entity | Entity "New Entity" appears with Transform |
| E-03 | Add entity with mesh | Toolbar "Add Entity" | Entity with Transform + MeshRenderer |
| E-04 | Delete entity | Select entity, press Delete | Entity removed from hierarchy |
| E-05 | Rename entity | Double-click name in inspector | Name field editable, saves correctly |
| E-06 | Entity selection | Click entity in hierarchy | Inspector shows its components |
| E-07 | Parent-child hierarchy | Drag entity onto another (if supported) | parentIndex set correctly |
| E-08 | Undo/Redo | Ctrl+Z / Ctrl+Y after changes | State reverts/re-applies |
| E-09 | Save scene | Ctrl+S | File written, dirty flag cleared |
| E-10 | Close confirmation | Click X on editor window | "Are you sure?" dialog appears |
| E-11 | Dirty state tracking | Modify entity, check title | Title/dialog reflects unsaved state |

## 6. Entity/Component System Tests

| ID | Test | Method | Expected Result |
|----|------|--------|-----------------|
| C-01 | Add component | Inspector → "+ Add [Component]" | Component JSON added, inspector refreshes |
| C-02 | Remove component | Inspector → Remove button | Component JSON removed |
| C-03 | Transform editing | Modify position/rotation/scale | Values persist in JSON, preview reflects changes |
| C-04 | MeshRenderer editing | Change mesh dropdown | Entity switches to new mesh in preview |
| C-05 | Material editing | Change material dropdown | Texture changes in preview |
| C-06 | Script component | Set className | Script compiles and runs in preview |
| C-07 | Sprite component | Set material, UV, flip, tint | Sprite renders with correct appearance |
| C-08 | Camera component | Set mode, fov, orthoSize | Preview camera uses component values |
| C-09 | All component types | Add each type via inspector | 16 component types all serialize/deserialize correctly |

## 7. Rendering Pipeline Tests

| ID | Test | Method | Expected Result |
|----|------|--------|-----------------|
| R-01 | Vulkan initialization | Launch renderer | VK_SUCCESS, validation layers enabled in debug |
| R-02 | Clear color | Empty scene preview | Dark blue-gray background renders |
| R-03 | Triangle rendering | Basic-3d template | White triangle at (-1.5, 0, 0) |
| R-04 | Cube rendering | Basic-3d template | Checkerboard cube at (1.5, 0, 0) |
| R-05 | Sprite rendering | 2D project | Quads with correct textures/UVs |
| R-06 | Window resize | Drag window border | Swapchain recreated, no crash, no artifacts |
| R-07 | Minimized window | Minimize window | Render loop skips frames (width/height==0 check) |
| R-08 | Particle rendering | Scene with ParticleEmitter | Colored quads emitting from source |
| R-09 | UI overlay rendering | Scene with UIImage/UIText | Screen-space UI elements visible |
| R-10 | Depth buffer | Overlapping 3D objects | Correct z-ordering |
| R-11 | Push constants | Inspect tint/UV values | 96-byte push constants work correctly |
| R-12 | Texture loading | Import PNG texture | Texture renders on mesh/sprite |
| R-13 | glTF model import | Import .glb file | Model mesh renders with correct geometry |

## 8. Camera Tests

| ID | Test | Method | Expected Result |
|----|------|--------|-----------------|
| CAM-01 | Perspective mode | Default 3D project | Perspective projection with fov=45 |
| CAM-02 | Orthographic mode | 2D project | Orthographic projection, no perspective distortion |
| CAM-03 | WASD movement | Press WASD in preview | Camera moves forward/back/left/right |
| CAM-04 | Q/E elevation | Press Q/E | Camera moves down/up |
| CAM-05 | Arrow key rotation | Arrow keys | Camera rotates yaw/pitch |
| CAM-06 | Pitch clamping | Look up/down past 89° | Pitch clamped at ±89° |

## 9. Scripting Tests

| ID | Test | Method | Expected Result |
|----|------|--------|-----------------|
| SC-01 | Script compilation | Press Play with valid script | Script compiles, entity moves |
| SC-02 | Compile error | Invalid Java in script | Errors shown in console, preview doesn't crash |
| SC-03 | Missing class | Set className to nonexistent class | Error logged, entity skipped |
| SC-04 | Script lifecycle | onStart/onUpdate called | Log messages appear, entity behavior works |
| SC-05 | Input handling | Press keys in preview | isKeyPressed returns correct values |
| SC-06 | Collision callbacks | 2D scene with colliders | onCollisionEnter/onTriggerEnter fire |
| SC-07 | Audio from script | playSound("jump") | Tone plays |
| SC-08 | Script error recovery | throw in onUpdate | Error logged per-entity, other entities continue |

## 10. Physics Tests

| ID | Test | Method | Expected Result |
|----|------|--------|-----------------|
| PH-01 | Gravity | RigidBody2D with gravityScale=1 | Entity falls over time |
| PH-02 | Collision detection | Two AABB colliders | CollisionEvent.ENTER fires |
| PH-03 | Collision resolution | Dynamic vs kinematic | Dynamic pushed out, velocity zeroed |
| PH-04 | Grounded detection | Entity lands on platform | rb.isGrounded() returns true |
| PH-05 | Trigger events | Collider with trigger=true | Events fire without physics resolution |
| PH-06 | Raycast | Raycast2D.cast() | Hit result returns correct entity and distance |

## 11. Audio Tests

| ID | Test | Method | Expected Result |
|----|------|--------|-----------------|
| AU-01 | Audio init | Launch with audio device | "Audio initialized" log message |
| AU-02 | No audio device | Disable audio device | "Failed to open audio device" warning, engine continues |
| AU-03 | Procedural tones | Play jump/land/ping | Audible tones at correct frequencies |
| AU-04 | AudioSourceComponent | Entity with AudioSource | Audio plays from component |
| AU-05 | Master volume | Set masterVolume | Audio volume changes |

## 12. Animation Tests

| ID | Test | Method | Expected Result |
|----|------|--------|-----------------|
| AN-01 | Property animation | AnimationComponent with POSITION_Y track | Entity bounces up and down |
| AN-02 | Loop mode | loop=true | Animation repeats continuously |
| AN-03 | Ping-pong | pingPong=true | Animation reverses direction at end |
| AN-04 | Interpolation modes | LINEAR/STEP/SMOOTH | Correct easing behavior |
| AN-05 | Sprite animation | SpriteAnimationComponent with frames | UV region cycles through frames |
| AN-06 | Animation clip import | Import .jvanim file | Clip loads, tracks play |

## 13. Particle Tests

| ID | Test | Method | Expected Result |
|----|------|--------|-----------------|
| PT-01 | Emission | ParticleEmitter with emissionRate>0 | Particles spawn and move |
| PT-02 | Color gradient | startColor → endColor | Particles fade between colors over lifetime |
| PT-03 | Size interpolation | startSize → endSize | Particles shrink/grow |
| PT-04 | Shape modes | POINT/CIRCLE/BOX | Particles spawn from correct positions |
| PT-05 | Gravity modifier | gravityModifier > 0 | Particles affected by gravity |

## 14. Asset System Tests

| ID | Test | Method | Expected Result |
|----|------|--------|-----------------|
| AS-01 | Import texture | Import PNG via asset browser | File copied to assets/, registered in DB |
| AS-02 | Import model | Import .glb via Scene menu | File copied to assets/models/, entity created |
| AS-03 | Asset UUIDs | Check asset-db.json | Each asset has unique UUID |
| AS-04 | File watcher | Add file to assets/ externally | Detected on next poll |
| AS-05 | Missing asset | Reference non-existent asset | Readable error, fallback to default |

## 15. Save/Load Tests

| ID | Test | Method | Expected Result |
|----|------|--------|-----------------|
| SL-01 | Save scene | Ctrl+S | main.scene.json written with all entities/components |
| SL-02 | Load scene | Open project | All entities restored with correct components |
| SL-03 | Round-trip | Save → close → reopen | Identical state |
| SL-04 | Unknown component | Load scene with removed component type | Warning logged, component skipped |
| SL-05 | Prefab save | Scene → Save Entity as Prefab | .prefab.json written correctly |
| SL-06 | Prefab instantiate | Scene → Instantiate Prefab | Entity created from prefab |

## 16. Export / Build Pipeline Tests

| ID | Test | Method | Expected Result |
|----|------|--------|-----------------|
| EX-01 | Build settings dialog | Build → Build Settings | Dialog shows all fields |
| EX-02 | Export game | Build → Export Game | Output directory with game.json, lib/, scenes/, scripts/ |
| EX-03 | Launcher scripts | Check generated .bat/.sh | Correct classpath, JVM flags |
| EX-04 | Run exported game | Execute .bat file | Game window opens, scene loads |
| EX-05 | Script pre-compilation | Export with scripts | .class files in scripts/ |
| EX-06 | Plugin packaging | Export with plugins/ | Plugins copied to output |
| EX-07 | CLI export | `--args="--export path"` | Same output as editor export |

## 17. Plugin System Tests

| ID | Test | Method | Expected Result |
|----|------|--------|-----------------|
| PL-01 | Plugin discovery | Place JAR in plugins/ | Plugin loaded on project open |
| PL-02 | Plugin.json parsing | Valid plugin descriptor | Name, version, mainClass extracted |
| PL-03 | Missing plugin.json | JAR without descriptor | Warning logged, JAR skipped |
| PL-04 | Custom component | Plugin registers adapter | Component serializes/deserializes |
| PL-05 | Custom system | Plugin registers system | System runs in update loop |
| PL-06 | Editor plugin | Plugin with EditorPlugin | Custom panel/menu appears |
| PL-07 | Example plugin build | `gradlew :examples-example-plugin:jar` | HealthPlugin JAR produced |

## 18. Editor UI Tests

| ID | Test | Method | Expected Result |
|----|------|--------|-----------------|
| UI-01 | Dark theme | Launch editor | Dark background, light text, styled controls |
| UI-02 | Panel layout | Open project | Hierarchy/Viewport/Inspector/Bottom tabs |
| UI-03 | Splitter resize | Drag panel dividers | Panels resize correctly |
| UI-04 | Console messages | Perform actions | Timestamped messages appear |
| UI-05 | Profiler panel | Open Profiler tab | FPS, frame time, draw calls shown |
| UI-06 | Version control | Open VCS tab | Git status displayed |
| UI-07 | Scene diff | Tools → Scene Diff | File chooser, diff results shown |
| UI-08 | About dialog | Help → About | Version info displayed |
| UI-09 | Keyboard shortcuts | Ctrl+S, Ctrl+Z, Delete | Actions fire correctly |

## 19. Performance Tests

| ID | Test | Method | Expected Result |
|----|------|--------|-----------------|
| PF-01 | Idle frame time | Empty scene | < 2ms frame time |
| PF-02 | 100 entities | 100 cubes in scene | Stable 60fps |
| PF-03 | 1000 entities | Stress test | Identify performance cliff |
| PF-04 | Memory baseline | Launch and idle | < 500MB JVM heap used |
| PF-05 | Memory after load | Open large project | No significant leak over 5 min |

## 20. Error Handling Tests

| ID | Test | Method | Expected Result |
|----|------|--------|-----------------|
| ER-01 | Crash reporter | Trigger uncaught exception | crash-reports/ file written |
| ER-02 | Missing scene file | Delete scene file, reopen | Error dialog, empty scene created |
| ER-03 | Corrupt scene JSON | Damage scene file | Error with readable message |
| ER-04 | Missing texture | Reference non-existent texture | Fallback to white, warning logged |
| ER-05 | Vulkan validation | Enable debug mode | Validation errors logged |
