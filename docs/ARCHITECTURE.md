# Architecture

A short map of the codebase. The full session-by-session history and decisions live in
[`PROGRESS.md`](PROGRESS.md), and toolchain details in [`TOOLCHAIN.md`](TOOLCHAIN.md).

## Modules

```
3d-renderer/                         (branch kmp-web)
├── shared/                          Kotlin Multiplatform library (JVM + JS)
│   ├── build.gradle.kts
│   └── src/
│       ├── commonMain/kotlin/renderer/
│       │   ├── math/                  Vector3, Matrix4, Plane
│       │   ├── mesh/                  Mesh3D (OBJ loader/parser), Triangle3D
│       │   ├── core/                  Camera, Controller, Game, InputKey, Light
│       │   ├── entity/                Planet, PlanetRing, Ship, Star
│       │   ├── scene/                 SolarSystemScene, TestScene
│       │   ├── utility/               Projector, Clipper, ZBuffer, Rng
│       │   ├── constants/             Screen, Perspective, RenderMode, Properties, LightType, Direction
│       │   ├── classifications/       Buildable, Renderable, Updatable, Drawable
│       │   ├── graphics/              Color, Painter
│       │   └── platform/              ModelResources (name -> OBJ text registry)
│       ├── commonMain/resources/models/  single copy of the .obj files
│       ├── commonTest/                pure logic tests + shared test utilities
│       └── jvmTest/                   golden hash tests, motion baseline
├── jvmApp/                          Swing desktop adapter (JVM 17)
│   └── src/main/kotlin/renderer/
│       ├── Main.kt                    entry point: register models, open Frame
│       ├── platform/JvmModelResources.kt  classpath reads of /models/index.txt and OBJ files
│       └── window/                    Frame, Canvas, SwingPainter, AwtInput
├── webApp/                          Kotlin/JS browser adapter
│   └── src/jsMain/
│       ├── kotlin/renderer/web/       WebMain, WebLoop, WebInput, CanvasPainter,
│       │                              ControlsUi, TouchControls, PerfOverlay, DevTools
│       └── resources/                 index.html, style.css, favicon.svg, favicon-32x32.png,
│                                      apple-touch-icon.png, social-preview.png
├── baseline/                        golden hashes, motion baseline, visual reference PNGs
├── docs/                            PROGRESS, BASELINE, TOOLCHAIN, PERFORMANCE, ARCHITECTURE
└── .github/workflows/deploy-pages.yml  tests -> web build -> GitHub Pages deploy
```

## Dependency rules

- `shared` imports nothing from `java.*`, `javax.*`, the DOM or the browser. It owns game state,
  scene management, render-mode logic, geometry math, clipping, rasterization and the framebuffer
  format.
- `jvmApp` and `webApp` hold only adapters and entry points: window or canvas, event loop, key
  mapping, drawing primitives, framebuffer presentation and asset transport.
- Both platform apps depend on `project(":shared")`. From `commonMain`, the same compiled renderer
  runs on the JVM and in the browser.

## Contracts

```kotlin
// shared
data class Color(val red: Int, val green: Int, val blue: Int) {
    val rgb: Int // 0xAARRGGBB, alpha 0xFF
}

interface Painter {
    fun clear(color: Color)
    fun fillTriangle(x1: Double, y1: Double, x2: Double, y2: Double, x3: Double, y3: Double, color: Color)
    fun strokeTriangle(x1: Double, y1: Double, x2: Double, y2: Double, x3: Double, y3: Double, color: Color, width: Float)
    fun presentFrame(pixels: IntArray, width: Int, height: Int) // 0xAARRGGBB, alpha 0 = empty
}

enum class InputKey { W, A, S, D, SPACE, SHIFT, UP, DOWN, LEFT, RIGHT, Q, E, NUM_1, NUM_2, NUM_3, NUM_4, NUM_5, NUM_6 }

class Game {
    fun setViewport(width: Int, height: Int)
    fun press(key: InputKey)
    fun release(key: InputKey)
    fun releaseAll()
    fun update(elapsedMs: Int)
    fun render(painter: Painter)
    fun setRenderMode(mode: RenderMode)
    fun selectScene(index: Int)
    val sceneNames: List<String>
    val currentSceneIndex: Int
}

object ModelResources {
    fun register(name: String, objText: String)
    fun read(name: String): String?
}
```

`Triangle3D.draw(painter)` uses the painter primitives only for the non-z-buffered modes:
`WIREFRAME` strokes with the outline color and width; `SOLID` fills with
`Properties.DEFAULT_FILL_COLOR` and then strokes; the z-buffer modes draw through `ZBuffer` and
`presentFrame`.

## Per-frame pipeline

1. **Input**: `AwtInput` (AWT `KeyEvent`) or `WebInput` (`KeyboardEvent.code`) maps a key to
   `InputKey` and calls `Game.press` / `Game.release`. `TouchControls` presses the same keys and
   feeds drag deltas through `Camera.look(dx, dy)`. Keys `1`-`5` call `Game.setRenderMode`; key `6`
   sets `Properties.NEXT_SCENE_REQUESTED`, handled at the start of the next `Game.update`.
2. **Update**: `Game.update(elapsedMs)` toggles the scene if requested and runs each `Updatable`
   once (`Camera` is first in the list; then scene entities such as planets, ring, ship). Elapsed
   time is clamped to `0..100` ms by the platform loop.
3. **Render**: `Game.render(painter)` collects triangles from every `Renderable`
   (`Mesh3D.trisToRender`):
   - `Projector.transform` builds world-space triangles and transforms vertex normals.
   - `Projector.cull` applies backface culling for `Properties.CULLED_MODES` (`SOLID`) and depth
     clipping near the camera plane through `Clipper.clipDepth`.
   - `Projector.project` projects to screen space and clips against the screen through
     `Clipper.clipScreen`, interpolating normals, world attributes and `w` at cut points.
   - `LIGHT`, `COLOR` and `SMOOTH`: sort front-to-back by view depth, `ZBuffer.clear()`,
     `ZBuffer.rasterize` each triangle with per-pixel depth testing. `SMOOTH` interpolates
     normals/world positions perspective-correctly and shades per pixel; `LIGHT`/`COLOR` shade per
     triangle. Then clear the background and `presentFrame(ZBuffer.pixels, w, h)`.
   - `WIREFRAME` / `SOLID`: clear the background, sort back-to-front by view depth, and call
     `draw(painter)` per triangle. (The legacy `drawables` list is always empty.)
4. **Present**: the platform adapter composites the frame. Empty framebuffer pixels are
   `0x00000000` (alpha 0); `SwingPainter` copies the `IntArray` into a reused `BufferedImage`
   (drawing it over the cleared background) and `CanvasPainter` writes an `ImageData` (alpha-0
   pixels become the opaque background color) via a little-endian ABGR `Uint32Array` fast path
   with a per-byte fallback.

## Platform adapters

- **jvmApp**: `Main.kt` calls `JvmModelResources.registerAll()` before constructing `Frame`
  (which creates `Game` and `Canvas`). `Frame` is a `JFrame` with a Swing `Timer`; `Canvas` is a
  `JComponent` whose `paintComponent` runs `painter.begin(g2d, w, h)`, `game.setViewport(w, h)`,
  `game.render(painter)` and `painter.end()`; `AwtInput` is a key listener, and `Frame` calls
  `game.releaseAll()` when the window loses focus.
- **webApp**: `WebMain.kt` enables the touch layout early when touch is detected, fetches
  `models/index.txt`, fetches every model in parallel (`Promise.all`), logs triangle counts,
  registers the OBJ text in `ModelResources`, then creates `Game`, attaches `WebInput` and
  `TouchControls`, `ControlsUi` and optional `PerfOverlay`, and starts `WebLoop`. `WebLoop` drives
  `requestAnimationFrame` with the rAF timestamp (`Double` -> clamped `Int` ms), pauses while the
  document is hidden (calling `game.releaseAll()`), and recomputes the viewport only on CSS size or
  devicePixelRatio changes. The backing-store size is CSS size x real `devicePixelRatio`, uniformly
  scaled down to `PIXEL_BUDGET = 500_000` pixels (`computeViewportSize`). `ControlsUi` mirrors
  keyboard-driven mode/scene/FPS state in the DOM without per-frame writes; `PerfOverlay` is off by
  default and only enabled by `?fps` or the FPS button. `DevTools` holds the dev-only baseline
  harness (`#mode`, `#pose`, `#compare`).

## Model asset pipeline

There is one copy of each OBJ file: `shared/src/commonMain/resources/models/` (`ship.obj`,
`planet_ring.obj`, `low_poly_sphere.obj`).

- **JVM**: `shared` resources land in `shared-jvm.jar`; `jvmApp`'s `generateModelIndex` task scans
  the real files and writes `models/index.txt` into `jvmApp` resources. `JvmModelResources` reads
  the index from the classpath and registers each `/models/<name>` text before `Game` builds scenes.
- **Web**: `webApp`'s `syncWebModels` task copies the real files and writes `models/index.txt` into
  a generated resource directory included in the JS distribution. `WebMain` fetches the index and
  all models over HTTP relative URLs before constructing `Game`, showing loading and error states.

To add a model, drop the `.obj` file in `shared/src/commonMain/resources/models/`; both index tasks
pick it up automatically.

## State, randomness and tests

Mutable globals (`Screen`, `Perspective.ASPECT_RATIO`, `RenderMode.current`, `Properties`,
`ZBuffer`, `ModelResources`, `Rng.random`) are the existing model. Tests call
`resetGlobalState()` (`shared/src/commonTest/kotlin/renderer/testutil/TestSupport.kt`) before
building a `Game`, and seed `Rng.random` for deterministic `SolarSystemScene` renders.

- `commonTest` covers OBJ parsing, math, clipping, update timing/motion, render determinism, colour
  modes and the scene/render-mode API. It runs on JVM and compiles for JS.
- `jvmTest` compares the SHA-256 of raw `ZBuffer.pixels` for the placeholder `TestScene` at three
  poses in `LIGHT`, `COLOR` and `SMOOTH` against `baseline/hashes.txt`, and checks the motion
  baseline in `baseline/motion.txt`. See [`BASELINE.md`](BASELINE.md).

Run `./gradlew :shared:jvmTest` (or `.\gradlew.bat :shared:jvmTest` on Windows) and
`./gradlew :shared:compileTestKotlinJs` to compile the shared tests for JS.

## Deployment

`.github/workflows/deploy-pages.yml` runs `:shared:jvmTest`, builds
`:webApp:jsBrowserDistribution`, uploads `webApp/build/dist/js/productionExecutable/` as the Pages
artifact, and deploys it in a separate job (`actions/deploy-pages@v5`). Pushes to `kmp-web`
(the default and deploy branch) publish to <https://hirokisw.github.io/3d-renderer/>. All web URLs
are relative, so the same distribution also works under a sub-path or on another static host; see
[`TOOLCHAIN.md`](TOOLCHAIN.md) for the Cloudflare Pages fallback.
