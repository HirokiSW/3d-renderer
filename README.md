# 3d renderer

[Live demo](https://hirokisw.github.io/3d-renderer/)

[![CI and Pages deployment](https://github.com/HirokiSW/3d-renderer/actions/workflows/deploy-pages.yml/badge.svg)](https://github.com/HirokiSW/3d-renderer/actions/workflows/deploy-pages.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

A software 3D renderer written in Kotlin. It runs as a desktop Swing app on the JVM and in the
browser with Kotlin/JS and Canvas 2D, using the same Kotlin Multiplatform code on both sides. OBJ
models go through a custom vector and matrix pipeline, get clipped and rasterized into an
`IntArray` depth buffer, and reach the screen through a small `Painter` interface.

<p align="center">
  <img src="docs/screenshots/desktop-smooth.png" width="49%" alt="Desktop browser showing SolarSystemScene in SMOOTH mode">
  <img src="docs/screenshots/desktop-wireframe.png" width="49%" alt="Desktop browser showing SolarSystemScene in WIREFRAME mode">
</p>

<p align="center">
  <img src="docs/screenshots/touch-phone.png" width="560" alt="Phone landscape layout with touch controls over SolarSystemScene">
</p>

## Features

Rendering runs from shared Kotlin code. Matrix math, clipping, culling, rasterization, lighting and
the framebuffer live in `shared` and are used by both the desktop and web apps. `jvmApp` and
`webApp` handle input, the window or canvas, and their platform loops.

There are five render modes. `WIREFRAME` draws outlines, `SOLID` fills faces and draws outlines,
`LIGHT` adds depth buffered lighting over the default fill colour, `COLOR` adds lighting using each
mesh colour, and `SMOOTH` does per pixel lighting with perspective correction.

The pipeline handles backface culling, near plane and screen space clipping, depth sorting and depth
buffered rasterization. The OBJ loader computes vertex normals, triangulates quads and skips
degenerate faces. The bundled models are `ship.obj`, `planet_ring.obj`, `low_poly_sphere.obj` and
`cube.obj`.

Lighting supports ambient, directional, point and spot lights, with range falloff for point lights.

`SolarSystemScene` has the sun, eight planets, Saturn's ring, an orbiting ship and 100 background
stars. `TestScene` has a low poly sphere, a rotating cube and a moving cube, lit by three lights.

On phones and tablets, the touch overlay provides a movement pad, elevation and roll controls, drag
to look, a collapsible menu and fullscreen.

## Controls

* Move: `W`, `S`, `A` and `D`. Touch users get a movement pad in the lower left corner.
* Move up and down: `Space` and `Shift`. Touch users get buttons in the lower right corner.
* Look around: arrow keys, or drag on the game view.
* Roll: `Q` and `E`, or the buttons in the upper corners.
* Render mode: `1` Wireframe, `2` Solid, `3` Light, `4` Color and `5` Smooth. Touch users pick a
  mode from the menu.
* Next scene: `6`, or use the scene selector in the menu.
* FPS overlay: there is no keyboard shortcut. Use the `FPS` button or the menu.
* Fullscreen: use the `Fullscreen` button when the browser supports it.

## Architecture

`shared` is a Kotlin Multiplatform library with game state, scene management, render mode logic,
geometry math, clipping, rasterization and the framebuffer format. It does not import anything from
the JVM, the DOM or the browser.

`jvmApp` is the desktop Swing app. It owns the window, the `Timer` loop, AWT key mapping and
`BufferedImage` presentation.

`webApp` is the browser app. It owns the `requestAnimationFrame` loop, Canvas 2D presentation, DOM
input, touch controls and overlay UI.

More detail about the contracts, pipeline, platform adapters and model asset pipeline is in
[`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md).

## Build and run

Requires JDK 17 or newer.

```bash
git clone https://github.com/HirokiSW/3d-renderer.git
cd 3d-renderer

# Desktop
./gradlew :jvmApp:run

# Web dev server: http://localhost:8080/
./gradlew :webApp:jsBrowserDevelopmentRun
```

On Windows use `.\gradlew.bat` instead of `./gradlew`.

## License

[MIT](LICENSE) © 2026 HirokiSW
