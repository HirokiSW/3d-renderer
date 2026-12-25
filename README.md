# 3d-renderer

**Live demo: [hirokisw.github.io/3d-renderer](https://hirokisw.github.io/3d-renderer/)**

[![CI and Pages deployment](https://github.com/HirokiSW/3d-renderer/actions/workflows/deploy-pages.yml/badge.svg)](https://github.com/HirokiSW/3d-renderer/actions/workflows/deploy-pages.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

A software 3D renderer written in Kotlin that runs both as a desktop Swing application on the JVM
and in the browser through Kotlin/JS and Canvas 2D, from one shared Kotlin Multiplatform codebase.
It loads OBJ models, transforms and clips triangles through a hand-written vector/matrix pipeline,
rasterizes them into an `IntArray` z-buffer with per-pixel smooth lighting, and presents the frame
through a small platform-neutral `Painter` interface.

| SolarSystemScene — SMOOTH | SolarSystemScene — WIREFRAME |
| --- | --- |
| ![Desktop browser showing SolarSystemScene in SMOOTH mode](docs/screenshots/desktop-smooth.png) | ![Desktop browser showing SolarSystemScene in WIREFRAME mode](docs/screenshots/desktop-wireframe.png) |

<p align="center">
  <img src="docs/screenshots/touch-phone.png" width="560" alt="Phone landscape layout with overlay touch controls over SolarSystemScene">
</p>

## Features

- **One shared renderer core.** Renderer math and processing — matrix transforms, clipping,
  culling, rasterization, lighting and the framebuffer — live in the shared Kotlin Multiplatform
  module and are used by both the JVM desktop app and the web app.
- **Five render modes:** `WIREFRAME` (outlines), `SOLID` (flat fill + outline), `LIGHT` (z-buffer
  lighting over the default fill colour), `COLOR` (z-buffer lighting with each mesh's colour) and
  `SMOOTH` (per-pixel, perspective-correct lighting).
- **Software 3D pipeline:** matrix transforms, backface culling, near-plane and screen-space
  clipping, depth sorting and a z-buffer rasterizer.
- **OBJ models:** parser with vertex-normal computation, quad triangulation and degenerate-face
  skipping, loading `ship.obj`, `planet_ring.obj`, `low_poly_sphere.obj` and `cube.obj`.
- **Lighting:** ambient, directional, point lights with range falloff and spot lights.
- **Scenes:** `SolarSystemScene` (sun, eight planets, Saturn's ring, an orbiting ship and 100
  background stars) and `TestScene` (a low-poly sphere, a rotating cube and a moving cube with
  three lights).
- **Controls:** keyboard and an on-screen touch overlay with movement pad, elevation, roll,
  drag-to-look, collapsible menu and fullscreen.

## Controls

| Action | Keyboard | Touch (on phones and tablets) |
| --- | --- | --- |
| Move forward / back / strafe | `W` / `S` / `A` / `D` | On-screen D-pad (bottom-left) |
| Move up / down | `Space` / `Shift` | `Up` / `Down` buttons (bottom-right) |
| Look around | Arrow keys | Drag on the game view |
| Roll | `Q` / `E` | Roll buttons (top corners) |
| Render mode | `1` Wireframe, `2` Solid, `3` Light, `4` Color, `5` Smooth | `Menu` → mode buttons |
| Next scene | `6` | `Menu` → Scene selector |
| Toggle FPS overlay | — (no key; use the `FPS` button) | `Menu` → `FPS` |
| Fullscreen | — | `Fullscreen` button when supported |

## Architecture

- **`shared`** — Kotlin Multiplatform library holding game state, scene management, render-mode
  logic, geometry math, clipping, rasterization and the framebuffer format. It imports nothing from
  the JVM, the DOM or the browser.
- **`jvmApp`** — desktop Swing application: window, `Timer` loop, AWT key mapping and
  `BufferedImage` frame presentation.
- **`webApp`** — browser application: `requestAnimationFrame` loop, Canvas 2D presentation, DOM
  input, touch controls and overlay UI.

See [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) for the contracts, pipeline details, platform
adapters and model asset pipeline.

## Build and run

Requires JDK 17 or newer.

```bash
git clone https://github.com/HirokiSW/3d-renderer.git
cd 3d-renderer

# Desktop
./gradlew :jvmApp:run

# Web dev server → http://localhost:8080/
./gradlew :webApp:jsBrowserDevelopmentRun
```

On Windows use `.\gradlew.bat` instead of `./gradlew`.

## License

[MIT](LICENSE) © 2026 HirokiSW
