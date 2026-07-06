# Technology Decisions

Decisions made during Milestone 0. Each entry records the choice and rationale.

## Language and Runtime

**Java 21+ (targeting 21 API, building with JDK 25)**

Java 21 is the latest LTS with records, sealed classes, pattern matching, and virtual threads.
We compile with `--release 21` so any JDK >= 21 can build the project.

## Build System

**Gradle 9.x with Kotlin DSL**

Gradle's multi-module support, version catalogs, and toolchain management fit a modular engine.
Kotlin DSL provides type-safe build scripts with IDE autocompletion.

## Vulkan Binding

**LWJGL 3.3.4**

LWJGL provides zero-overhead JNI bindings for Vulkan, GLFW, OpenAL, stb, and Shaderc.
It is the standard choice for high-performance graphics in Java.
No practical alternative exists for Vulkan on the JVM.

## Windowing

**GLFW via LWJGL**

GLFW handles window creation, input, and Vulkan surface creation.
Bundled with LWJGL — no extra dependency.

## Math

**JOML 1.10.x**

Designed for real-time graphics: vectors, matrices, quaternions.
Mutable API avoids allocation pressure in hot loops.
Works naturally with LWJGL's buffer-based Vulkan API.

## Logging

**SLF4J 2.x API + slf4j-simple**

Thin facade lets us swap backends (Logback, Log4j2) later without changing engine code.
`slf4j-simple` keeps the initial dependency count low.

## Editor Frontend (deferred)

Decision deferred until Milestone 5. The task document recommends TypeScript + React/Svelte
with embedded Chromium, but this needs evaluation once the engine runtime is stable.
The launcher is a plain Java application for now.

## Shader Compilation

**Shaderc via LWJGL**

Compiles GLSL to SPIR-V at build time or runtime.
Required for the Vulkan pipeline (Milestone 2).

## Project Structure

Multi-module Gradle project with clear separation:

- `engine-core` — windowing, config, logging, math, shared interfaces
- `engine-renderer-vulkan` — Vulkan rendering backend
- `engine-editor-backend` — editor services (placeholder until Milestone 5)
- `engine-launcher` — application entry point
- `examples/basic-window` — standalone example
