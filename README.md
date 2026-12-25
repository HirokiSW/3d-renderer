# 3d-renderer

**Live demo: [hirokisw.github.io/3d-renderer](https://hirokisw.github.io/3d-renderer/)**

[![CI and Pages deployment](https://github.com/HirokiSW/3d-renderer/actions/workflows/deploy-pages.yml/badge.svg)](https://github.com/HirokiSW/3d-renderer/actions/workflows/deploy-pages.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

A software 3D renderer written in Kotlin that runs both as a desktop Swing application on the JVM
and in the browser through Kotlin/JS and Canvas 2D, from one shared Kotlin Multiplatform codebase.
It loads OBJ models, transforms and clips triangles through a hand-written vector/matrix pipeline,
rasterizes them into an `IntArray` z-buffer with per-pixel smooth lighting, and presents the frame
through a small platform-neutral `Painter` interface. No WebGL, no WebGPU, no game engine — just a
software rasterizer shared between desktop and web.

| SolarSystemScene — SMOOTH | SolarSystemScene — WIREFRAME |
| --- | --- |
| ![Desktop browser showing SolarSystemScene in SMOOTH mode](docs/screenshots/desktop-smooth.png) | ![Desktop browser showing SolarSystemScene in WIREFRAME mode](docs/screenshots/desktop-wireframe.png) |

<p align="center">
  <img src="docs/screenshots/touch-phone.png" width="560" alt="Phone landscape layout with overlay touch controls over SolarSystemScene">
</p>

## Features

- **One shared renderer, two targets.** `shared` is a Kotlin Multiplatform library consumed by
  `jvmApp` (Swing) and `webApp` (Kotlin/JS + Canvas 2D). No fork and no rewrite.
- **Five render modes:** `WIREFRAME` (outlines), `SOLID` (flat fill + outline),
  `LIGHT` (z-buffer lighting over the default fill colour), `COLOR` (z-buffer lighting with each
  mesh's colour) and `SMOOTH` (per-pixel, perspective-correct lighting).
- **Real 3D pipeline:** world/View/Projection matrices, backface culling (`SOLID`), near-plane
  depth clipping, screen-space clipping with attribute interpolation, painter's-order drawing for
  wireframe/solid modes, and a z-buffer rasterizer for the shaded modes.
- **OBJ loading:** a small parser with vertex-normal computation, quad fan triangulation, degenerate
  face skipping and a single shared copy of the models (`ship.obj`, `planet_ring.obj`,
  `low_poly_sphere.obj`). JVM loads from the classpath; the web build fetches the same files over
  relative URLs.
- **Lighting:** ambient, directional, point (with range falloff) and spot lights.
- **Scenes:** `SolarSystemScene` (sun, eight planets, Saturn's ring, an orbiting ship and 100
  background stars) and `TestScene` (currently a placeholder low-poly sphere with three lights).
- **Controls:** keyboard and an on-screen touch overlay (movement pad, elevation, roll, drag-to-look,
  collapsible menu with modes/scene/FPS, best-effort fullscreen with landscape lock).
- **Responsive web presentation:** 16:9 canvas up to 960 CSS px wide; backing store follows CSS size
  × `devicePixelRatio`, capped at 500,000 pixels (see [Performance](#performance)).
- **Tests:** 30 shared tests covering math, OBJ parsing, clipping, update timing, render
  determinism, colour modes and SHA-256 golden hashes for `TestScene` (`LIGHT`, `COLOR`, `SMOOTH`
  at three camera poses) plus a motion baseline.
- **CI/CD:** GitHub Actions runs the tests, builds the static web distribution and deploys it to
  GitHub Pages in a separate deploy job.

## Controls

| Action | Keyboard | Touch (shown on touch-capable devices) |
| --- | --- | --- |
| Move forward / back / strafe | `W` / `S` / `A` / `D` | On-screen D-pad (bottom-left) |
| Move up / down | `Space` / `Shift` | `Up` / `Down` buttons (bottom-right) |
| Look around | Arrow keys | Drag on the game view |
| Roll | `Q` / `E` | Roll buttons (top corners) |
| Render mode | `1` Wireframe, `2` Solid, `3` Light, `4` Color, `5` Smooth | `Menu` → mode buttons |
| Next scene | `6` | `Menu` → Scene selector |
| Toggle FPS overlay | — (no key; use the `FPS` button) | `Menu` → `FPS`, or `?fps` in the URL |
| Fullscreen | — | `Fullscreen` button when supported |

`INVERTED_PITCH` is enabled by default, so `ArrowUp` and an upward drag pitch the view up. Buttons
and the scene selector blur after activation so keyboard shortcuts keep working. Touch controls
appear when the browser reports touch capability (`maxTouchPoints > 0`, a coarse primary pointer, or
the first touch pointer event).

## Architecture

```
shared (KMP: JVM + JS)                       shared/src/commonMain/kotlin/renderer/
  math/ mesh/ core/ scene/ entity/ utility/ constants/ classifications/
  graphics/Color  graphics/Painter  utility/ZBuffer (IntArray)
  core/Game  core/InputKey  platform/ModelResources (registry)

jvmApp (Swing)                               jvmApp/src/main/kotlin/renderer/
  Main, platform/JvmModelResources
  window/{Frame, Canvas, SwingPainter, AwtInput}

webApp (Kotlin/JS)                           webApp/src/jsMain/
  kotlin/renderer/web/{WebMain, WebLoop, WebInput, CanvasPainter,
                       ControlsUi, TouchControls, PerfOverlay, DevTools}
  resources/{index.html, style.css, favicon.svg, favicon-32x32.png,
             apple-touch-icon.png, social-preview.png}
  (models/*.obj and models/index.txt are copied from shared into the
   build directory by the syncWebModels task)
```

- **`shared`** owns game state, scene management, render-mode logic, geometry math, clipping,
  rasterization and the framebuffer format. It imports nothing from `java.*`, `javax.*`, the DOM
  or the browser.
- **`jvmApp`** owns only the Swing window, the Swing `Timer` loop, AWT key mapping and the
  `BufferedImage` presenter (`SwingPainter`).
- **`webApp`** owns the `requestAnimationFrame` loop, Canvas 2D presentation (`CanvasPainter`),
  DOM input/touch controls, the overlay UI, optional FPS overlay and the dev baseline harness.

A frame flows through `Game.press`/`release` → `Game.update(elapsedMs)` (one pass over
`Updatable`s, camera first) → `Game.render(painter)` (`Projector.transform` → `cull` →
`clipDepth` → `project` → `clipScreen` → sort → `ZBuffer` or `Painter.draw` → `presentFrame`).
See [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) for the contracts, pipeline details, platform
adapters and model asset pipeline.

## Build and run

### Prerequisites

- **JDK 17 or newer** (CI uses Temurin 21; the port was developed and verified on JDK 23.0.1).
  Check with `java -version`.
- **No Gradle, Node.js or Yarn installation is required.** The committed Gradle wrapper (8.14.3)
  and Kotlin Gradle plugin (2.3.10) fetch everything else; the first Kotlin/JS build downloads its
  own Node and Yarn.
- Internet access on the first build (Gradle distribution, Maven dependencies, npm packages).
  JS dependency resolution is locked by the committed `kotlin-js-store/yarn.lock`.

The default branch is `kmp-web` (the active port and deploy branch). `master` is kept frozen as the
pre-port JVM baseline; see [Project history and deployment](#project-history-and-deployment).

### Commands

| Task | Linux / macOS | Windows (PowerShell) |
| --- | --- | --- |
| Run the desktop app | `./gradlew :jvmApp:run` | `.\gradlew.bat :jvmApp:run` |
| Run the web dev server | `./gradlew :webApp:jsBrowserDevelopmentRun` | `.\gradlew.bat :webApp:jsBrowserDevelopmentRun` |
| Build the static web distribution | `./gradlew :webApp:jsBrowserDistribution` | `.\gradlew.bat :webApp:jsBrowserDistribution` |
| Run the test suite | `./gradlew :shared:jvmTest` | `.\gradlew.bat :shared:jvmTest` |
| Compile shared tests for JS | `./gradlew :shared:compileTestKotlinJs` | `.\gradlew.bat :shared:compileTestKotlinJs` |

```bash
git clone https://github.com/HirokiSW/3d-renderer.git
cd 3d-renderer

# Desktop (Swing window)
./gradlew :jvmApp:run

# Web dev server → http://localhost:8080/
./gradlew :webApp:jsBrowserDevelopmentRun

# Static production build → webApp/build/dist/js/productionExecutable/
./gradlew :webApp:jsBrowserDistribution

# Tests (30 tests, includes golden hash comparisons)
./gradlew :shared:jvmTest
```

**Desktop distribution:** `./gradlew :jvmApp:installDist` creates runnable scripts at
`jvmApp/build/install/jvmApp/bin/jvmApp` (`jvmApp.bat` on Windows).

**Previewing the production web build:** the output uses relative URLs and must be served over
HTTP (opening `index.html` from `file://` blocks the model fetches). Serve the folder with any
static file server, for example Python's built-in server:

```bash
python -m http.server 8000 --directory webApp/build/dist/js/productionExecutable
# open http://localhost:8000/
```

The distribution contains `index.html`, `style.css`, `renderer.js`, `renderer.js.map`,
`favicon.svg`, `favicon-32x32.png`, `apple-touch-icon.png`, `social-preview.png`, `models/index.txt`
and the three OBJ files, so the same folder works at a site root or under a sub-path such as
GitHub Pages' `/3d-renderer/`.

### Dev-only URL options

These are optional helpers for testing and do not change normal live mode:

- `?fps` — start with the FPS/frame-time overlay enabled (same as the `FPS` button).
- `#mode=1..5` or `#mode=wireframe|solid|light|color|smooth` — select the initial render mode.
- `#pose=0..2` or `#pose=default|left_overview|right_close` — activate the baseline harness:
  pin the canvas to 640×360, switch to the placeholder `TestScene` and apply that camera pose.
- `#compare=1` — combine with a pose/mode to load `baseline/test_<pose>_<mode>.png` from the
  server and print differing pixels and the largest channel difference. Serve the repository's
  `baseline/` folder next to `index.html` (for example copy it into the build output) when using
  this; `WIREFRAME` and `SOLID` use Canvas 2D fills and strokes, so their edge anti-aliasing differs
from the JVM PNG baselines.

## Performance

The renderer is a single-threaded software rasterizer running on the CPU, so frame cost scales
with pixel count and triangle count. The web loop keeps the canvas backing store at
CSS size × `devicePixelRatio`, uniformly reduced to **`PIXEL_BUDGET = 500,000` pixels**. At the
default desktop layout (1000×800 viewport, DPR 1) the canvas is 960×540 CSS with an internal
942×530 (499,260 pixels) framebuffer. Highlights for `SolarSystemScene` in `SMOOTH` mode, measured
in headless Chrome 159 with software rendering on an AMD Ryzen 7 7435HS (2 s warm-up, 10 s sample,
3 fresh runs):

| Configuration | Average FPS |
| --- | ---: |
| 640×360 CSS / DPR 1 (230,400 internal pixels) | **44.13 fps** |
| 960×540 CSS / 500k-capped (942×530 internal) | **37.33 fps** (quick S13 re-check at the default layout: **41.73 fps**) |
| 640×360 with 4× CPU throttling (informational) | 6.56 fps |

The ≥ 30 fps target at the default desktop layout is met in that environment. The `FPS` toggle
(or `?fps`) shows rolling FPS, average/maximum frame interval and JS work time; it does no
per-frame timing or DOM work while disabled. Full protocol, tables, baseline comparison and the
shared allocation/range optimization are in [`docs/PERFORMANCE.md`](docs/PERFORMANCE.md).

## Known limits

- **CPU software rasterizer only.** No WebGL/WebGPU, WebAssembly, Web Workers or OffscreenCanvas.
  Performance on lower-end devices depends on JavaScript speed; the 500k pixel budget keeps SMOOTH
  mode usable on phones.
- **Flat colours, no materials.** Colours come from mesh constants tinted per triangle; there are
  no textures, UV mapping, shadows or post-processing. `LIGHT`/`COLOR`/`SMOOTH` have hard pixel
  edges; `WIREFRAME`/`SOLID` use platform 2D primitives (AWT or Canvas 2D) and may differ slightly
  in anti-aliased triangle edges between JVM and browser.
- **Two scenes.** `SolarSystemScene` and the placeholder `TestScene`. The earlier `MountainsScene`
  and teapot demo were removed during the port and remain only in history at tag `jvm-baseline`.
  `TestScene` is kept simple until a showcase scene is added.
- **Web platform details.** Touch controls appear only on touch-capable devices. Fullscreen is
  best-effort (unsupported browsers hide the button; portrait shows a rotate hint). There is no
  PWA/offline mode, and analytics are intentionally not included.
- **Tests and determinism.** Golden hashes cover the seeded placeholder `TestScene` on the JVM.
  `SolarSystemScene` uses seeded-by-default RNG hooks but unseeded randomness in production, so its
  screenshots are visual references only. JVM and JS floating point can differ in the last bit, so
  golden hashes are only compared within the JVM.

## Project history and deployment

- **`jvm-baseline` tag** — the untouched original JVM app before the port; `master` also holds the
  additive S0 baseline commit. `master` was frozen by choice after S15 and is not merged into.
- **`kmp-web` branch** — the default branch, containing the Kotlin Multiplatform port, tests, web
  build, overlay/touch UI and deployment workflow. All port history (one logical change per
  commit) is preserved.
- **CI/CD** — [`.github/workflows/deploy-pages.yml`](.github/workflows/deploy-pages.yml) runs on
  pushes to `kmp-web` (and PRs, which run tests only): `:shared:jvmTest`, then
  `:webApp:jsBrowserDistribution`, uploads `webApp/build/dist/js/productionExecutable/` as the
  Pages artifact, and deploys in a separate `deploy` job (`actions/deploy-pages@v5`). Live site:
  <https://hirokisw.github.io/3d-renderer/>.
- **Fallback host** — the build output uses relative URLs and can move to Cloudflare Pages by
  changing only the upload/deploy step; see [`docs/TOOLCHAIN.md`](docs/TOOLCHAIN.md) for exact
  steps and hosting limits checked against provider docs.
- **Release** — tag **`v1.0`**.

## Documentation

- [`docs/ARCHITECTURE.md`](docs/ARCHITECTURE.md) — module map, contracts, pipeline, adapters, assets.
- [`docs/TOOLCHAIN.md`](docs/TOOLCHAIN.md) — exact toolchain versions, compatibility checks, CI,
  hosting limits and Cloudflare fallback.
- [`docs/PERFORMANCE.md`](docs/PERFORMANCE.md) — measurement protocol, results and optimizations.
- [`docs/BASELINE.md`](docs/BASELINE.md) — golden hashes, frame encoding, camera poses and history.
- [`docs/PROGRESS.md`](docs/PROGRESS.md) — session-by-session port log, decisions and deviations.

## License

[MIT](LICENSE) © 2026 HirokiSW
