# Coding Standards

## Java Style

- 4-space indentation, no tabs.
- UTF-8 source encoding.
- One top-level class per file.
- Opening brace on the same line.
- Use `final` on classes not designed for extension.
- Prefer records for value types.

## Naming

- Packages: `com.jvengine.<module>.<subpackage>`
- Classes: `PascalCase`
- Methods and fields: `camelCase`
- Constants: `UPPER_SNAKE_CASE`

## Modules

- Keep rendering API abstractions separate from game logic.
- Use `Disposable` for anything that holds native resources.
- Editor-only code lives in `engine-editor-backend`, not in the runtime modules.
- Interfaces for replaceable systems (renderer, physics, audio).

## Comments

- Add comments for complex Vulkan synchronization and resource management.
- Do not comment obvious code.

## Dependencies

- All LWJGL modules must go through the version catalog (`gradle/libs.versions.toml`).
- Native classifiers use the `lwjglNatives` extra property from the root build.

## Testing

- Add tests where practical.
- Test classes mirror source layout under `src/test/java`.

## Validation

- Enable Vulkan validation layers in debug builds.
- Use the engine `Logger` for all diagnostic output — never `System.out`.
