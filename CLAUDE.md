# Claude Project Instructions

You are developing a modern installable game engine app written primarily in Java with Vulkan rendering.

Read this project brief first:

@docs/ENGINE_TASK.md

## Working Rules

- Do not try to build the entire engine at once.
- Work milestone by milestone.
- Always explain the current milestone before coding.
- Prefer simple, testable architecture over huge unfinished systems.
- Keep the engine modular.
- Use Java for the core/backend.
- Use Vulkan through a Java binding such as LWJGL unless a better technical reason is documented.
- The editor/frontend may use a different technology if justified, but the final product must remain an installable desktop app.
- Before major implementation, create or update architecture documentation.
- After each milestone, add build/run instructions and known limitations.