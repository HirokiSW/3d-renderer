# JVM baseline (S0)

Reference output captured from the untouched JVM app on `master` at commit
`7cbdd50e71dec6b677888189a040d40bbeb9bca8` (tag `jvm-baseline`), before any
refactoring or port work.

## Environment

- OS: Windows (PowerShell)
- JDK: `java version "23.0.1" 2024-10-15`; runtime `build 23.0.1+11-39`; VM
  `Java HotSpot(TM) 64-Bit Server VM (build 23.0.1+11-39, mixed mode, sharing)`
- Kotlin compiler used: `kotlinc-jvm 2.3.21 (JRE 23.0.1+11-39)`.
  The repository's `pom.xml` declares Kotlin `2.3.10`. Neither Maven nor Gradle
  was installed in the S0 environment, so the untouched sources and the capture
  tool were compiled with the locally installed Kotlin `2.3.21` compiler.
- Tool source: `tools/BaselineDump.kt` (committed; throwaway tool).
- Renderer sources/resources: read directly from `src/main/kotlin` and
  `src/main/resources`; no application source or `pom.xml` was changed.

Build and run from the repository root:

```powershell
$files = Get-ChildItem src/main/kotlin -Recurse -Filter *.kt | ForEach-Object { $_.FullName }
kotlinc $files tools/BaselineDump.kt -include-runtime -d target/baseline-tool.jar
java -cp "target/baseline-tool.jar;src/main/resources" BaselineDumpKt
```

The tool was run twice; `baseline/hashes.txt` and `baseline/motion.txt` were
byte-identical between runs.

> **S2 update (2026-12-22):** the JVM sources and models moved into the `jvmApp`
> Gradle module (`jvmApp/src/main/kotlin/renderer/**` and
> `jvmApp/src/main/resources/models/**`), and `pom.xml` was removed. The
> commands above are the historical S0 record; for the current build-and-run
> command see the header comment in `tools/BaselineDump.kt` and the S2 entry
> in `docs/PROGRESS.md`. Run the tool in a scratch directory so the unseeded
> `SolarSystemScene` PNGs do not overwrite `baseline/`.
>
> **S2 scene cleanup (2026-12-22, user request):** `TestScene` is now a
> placeholder with only `low_poly_sphere.obj` (teapot and flashlight removed),
> and `MountainsScene`, `Flashlight`, `teapot.obj` and `mountains.obj` were
> deleted. The S0 `test_*` hashes/PNGs and `mountains_start_*` PNGs are
> **historical references only** and are not reproducible against the current
> app. They were later removed from `baseline/` (see the S4 cleanup notes in
> `docs/PROGRESS.md`; they remain in git history at tag `jvm-baseline`).
> `solar_start_*` visual references and the motion baseline still hold. S8
> will capture fresh TestScene goldens (or drop TestScene goldens) per the S2
> note in `docs/PROGRESS.md`. See `docs/PROGRESS.md` (S2) for details.

> **S8 update (2026-12-23):** fresh `TestScene` golden hashes were captured from
> the post-Q1-fix build (single update pass, doubled speeds, seeded `Rng`) and
> written to `baseline/hashes.txt` (9 entries, same naming and byte encoding as
> below). `tools/BaselineDump.kt` was deleted; the golden test now lives in
> `shared/src/jvmTest/kotlin/renderer/GoldenTest.kt` and uses a test
> `RecordingPainter`. The S0 `test_*` hashes remain historical at tag
> `jvm-baseline`. See the S8 notes below and `docs/PROGRESS.md` (S8).
>
> **S10 update (2026-12-24):** S10 needs `baseline/test_<pose>_<mode>.png` for
> web-vs-JVM pixel comparisons, but the S0 TestScene PNGs were historical old
> teapot/flashlight captures removed in S4. Fresh post-S2 placeholder
> `TestScene` PNGs (15 files, 3 poses x 5 modes) were captured on 2026-12-24
> through the current JVM `SwingPainter` path using the S8 golden setup (seeded
> `Rng = Random(0)`, same reset/model registration/key-6 scene switch/pose/mode
> sequence, 640x360 viewport) and added to `baseline/`. A parallel raw-frame
> capture from the same sequence matched all 9 `LIGHT`/`COLOR`/`SMOOTH` hashes
> in `baseline/hashes.txt`. All 15 PNGs are opaque composited frames (alpha-0
> framebuffer pixels appear black). These new `test_*` PNGs are **not** the
> historical S0 teapot PNGs (historical copies remain only at tag
> `jvm-baseline`); see `docs/PROGRESS.md` (S10).

> **Post-S16 update (2026-12-25):** `TestScene` now renders a rotating cube at `(0, 0, 10)`, a
> moving cube at `(5, 0, 10)` (oscillating along x) and the low-poly sphere at `(10, 0, 10)`, using
> the added `cube.obj` model. `baseline/hashes.txt` (9 entries) and all 15
> `baseline/test_<pose>_<mode>.png` files were re-captured with the same golden sequence (seeded
> `Rng = Random(0)`, 640x360, 3 poses x 5 modes, `update(0)` so the cubes are at their initial
> state) and the same naming/encoding. Non-zero pixel counts are 3493 (`default`, bbox x 302-526,
> y 159-198), 765 (`left_overview`, bbox x 284-371, y 166-191) and 8291 (`right_close`, bbox
> x 264-617, y 158-226); web-vs-JVM comparisons match exactly for `LIGHT`/`COLOR`/`SMOOTH`.

## How the frames were generated

- The tool sets `Screen.WIDTH = 640`, `Screen.HEIGHT = 360`, and
  `Perspective.ASPECT_RATIO = 640.0 / 360.0`.
- Rendering is fully offscreen with no visible window: it constructs a
  `renderer.window.Canvas`, calls `setSize(640, 360)`, creates an offscreen
  `BufferedImage(640, 360, TYPE_INT_ARGB)`, and invokes `canvas.paint(g2d)`.
  That runs the app's real `paintComponent` path (same rendering hints,
  background clear, and `renderGraphics` dispatch) into the image.
- `RenderMode.current` is set explicitly before every render. `ZBuffer.clear()`
  runs inside `renderGraphics` for every z-buffer mode (`LIGHT`, `COLOR`,
  `SMOOTH`), so modes and frames do not leak into each other.
- Each PNG is the **full composited frame**, saved losslessly with `ImageIO`
  PNG: the canvas clears to `Properties.BACKGROUND_COLOR` (black) and then draws
  the frame. In z-buffer modes, empty framebuffer pixels have alpha 0 and
  therefore appear as opaque black in the PNG.
- Hashes are SHA-256 of the **raw `ZBuffer.pixels` array** of the untouched app
  after rasterizing (read from the object's actual private buffer via
  reflection, not from a copy or from the composited PNG).

### PNG naming

- `test_<pose>_<mode>.png`: `TestScene`, 3 poses x 5 modes (15 files). The
  original S0 files were the old teapot/flashlight version, removed from
  `baseline/` and historical at tag `jvm-baseline`; the current files are the
  fresh post-S2 placeholder captures added in S10 (see the S10 update above).
- `solar_start_<mode>.png`: `SolarSystemScene` startup pose, 5 modes.
- `mountains_start_<mode>.png`: `MountainsScene` startup pose, 5 modes
  (removed from `baseline/`; historical copies remain at tag `jvm-baseline`).
- `<mode>` is lowercase: `wireframe`, `solid`, `light`, `color`, `smooth`.

### TestScene poses

Each pose is applied through the public `Camera` API: `Camera.reset()`, then
the public `pos`, `forward`, `right`, `up` fields are set. For
`left_overview` and `right_close`, `forward = normalize(target - pos)`,
`right = normalize(worldUp.cross(forward))`, `up = normalize(forward.cross(right))`.
After applying a pose, `Canvas.updatePositions(0)` runs so the scene's
`Flashlight` light is synchronized with the camera pose (dt = 0, nothing moves).

| Pose | pos | forward | right | up |
|---|---|---|---|---|
| `default` | (0.0, 0.0, 0.0) | (0.0, 0.0, 1.0) | (1.0, 0.0, 0.0) | (0.0, 1.0, 0.0) |
| `left_overview` | (-8.0, 4.0, -6.0) | (0.5548765995358501, -0.2017733089221273, 0.8070932356885092) | (0.8240419241993675, 0.0, -0.5665288228870652) | (0.11431039519368096, 0.9794322497276755, 0.1662696657362632) |
| `right_close` | (6.0, 1.0, 2.0) | (-0.4444444444444444, -0.1111111111111111, 0.8888888888888888) | (0.8944271909999159, -0.0, 0.4472135954999579) | (-0.04969039949999533, 0.9938079899999066, 0.09938079899999067) |

`left_overview` looks from (-8, 4, -6) toward (3, 0, 10).
`right_close` looks from (6, 1, 2) toward (2, 0, 10).
`default` is the camera after `Camera.reset()`.

For each pose, PNGs are written for all five modes; hashes are recorded only
for `LIGHT`, `COLOR`, and `SMOOTH` (the z-buffer modes). `WIREFRAME` and `SOLID`
are visual references only.

### Fresh TestScene goldens (S8)

Captured from the post-Q1-fix build on 2026-12-23 with the post-S2 placeholder
`TestScene` (`low_poly_sphere.obj` at `(10.0, 0.0, 10.0)`, environment lights
unchanged). The capture path is the same as the golden test:
`resetGlobalState()`, `Rng.random = Random(0)`, register the three real OBJ files
from `jvmApp/src/main/resources/models` into `ModelResources`, construct `Game`,
`setViewport(640, 360)`, switch to `TestScene` through key 6 + `update(0)`, apply
the pose, switch to the mode, and render through `RecordingPainter`. The hashed
buffer is the `presentFrame` argument copied raw (`0xAARRGGBB`, alpha 0 = empty).

- The S0 poses were kept unchanged (`default`, `left_overview`, `right_close`).
- The placeholder sphere is visible in every pose: non-zero pixel counts at
  640x360 are 1355 (`default`, bbox x 477-526, y 162-197), 175 (`left_overview`,
  bbox x 356-371, y 166-180) and 5501 (`right_close`, bbox x 509-617, y 160-226).
- `baseline/hashes.txt` has 9 fresh entries (`test_<pose>_<light|color|smooth>`);
  the historical S0 file with the teapot/flashlight is only at tag `jvm-baseline`.
- Golden test: `.\gradlew.bat :shared:jvmTest` (25 tests total; the same task
  also compiles `commonTest` for JS via `.\gradlew.bat :shared:compileTestKotlinJs`).

### Hash byte encoding

- Buffer: `ZBuffer.pixels` (`IntArray`), size `640 * 360 = 230400` Int values.
- Order: row-major, index `idx = y * 640 + x`.
- Each 32-bit Int value (`0xAARRGGBB`; untouched pixels are `0x00000000`) is
  serialized as **4 little-endian bytes**, i.e. bits 0-7, bits 8-15, bits
  16-23, bits 24-31. Total hashed bytes: `230400 * 4 = 921600`.
- SHA-256 digest is written as lowercase hex.
- At S0, `baseline/hashes.txt` had lines `<test_<pose>_<mode>> <sha256>` (9
  entries). That file was removed with the obsolete TestScene artifacts after
  S2. At S8 it was recreated with fresh TestScene placeholder hashes using the
  same format; historical S0 copies remain at tag `jvm-baseline`.

### Visual-only scenes

- `SolarSystemScene`: a fresh `Canvas` starts on this scene (index 0). Its build
  sets the camera start pose: `pov.reset()` from `loadScene()`, then
  `pos = (0, 20, -150)` and `speed = 40.0`; forward stays `(0, 0, 1)`. The
  scene is rendered immediately without `updatePositions`, from one `Canvas`
  instance for all five modes. It uses unseeded `Random` for planets/stars, so
  these PNGs can differ between runs; they are visual references only and are
  not hashed.
- `MountainsScene` (deleted in S2; its S0 PNGs were removed from `baseline/`
  and remain only at tag `jvm-baseline`): a fresh `Canvas` advanced twice via
  the key-6 path (`Properties.NEXT_SCENE_REQUESTED = true;
  updatePositions(0)`), rendered at the reset camera `(0, 0, 0)` looking `+z`,
  one PNG per mode. Visual reference only; not hashed.

## Motion baseline (QUIRK Q1)

Captured from a fresh `Canvas` in the startup scene (`SolarSystemScene`):

- start camera position: `(0.0, 20.0, -150.0)`, speed `40.0`, forward `(0, 0, 1)`
- hold W: set `canvas.pov.isMoving[Direction.FORWARD] = true` (the same camera
  state `Controller` sets for W)
- call `canvas.updatePositions(25)` 40 times (25 ms per update, the app's
  `Screen.MILLISECONDS_PER_FRAME`)
- final camera position: **`(0.0, 20.0, -70.0)`**
- stored in `baseline/motion.txt`

Per `updatePositions` call, `Canvas` runs `updatables.forEach` twice
(`Canvas` update loop quirk Q1), so the camera advances
`2 * 40.0 * 0.025 = 2.0` on z per call, `40 * 2.0 = 80.0` total. Without the
double update loop the final z would be `-110.0`. Preserve this behavior.

> **S8 update (2026-12-23):** Q1 was resolved at the start of S8 (R11): `Game.update`
> now runs one update pass, and per-second rates were doubled to preserve apparent
> speed (`pov.speed` 40.0 -> 80.0, planet `revSpeed`/`rotSpeed`, sun `rotSpeed`,
> Ship `posFollow`/`rotFollow`/`effectFollow`, `Properties.DEFAULT_CAMERA_SPEED`
> 5.0 -> 10.0 and `DEFAULT_CAMERA_ROT_SPEED` 1.0 -> 2.0; amplitudes unchanged).
> With `pov.speed = 80.0` and one pass, holding W for 40 updates of 25 ms from
> `(0, 20, -150)` still ends at `(0.0, 20.0, -70.0)`. `baseline/motion.txt` is kept
> byte-identical (its header text is historical); the jvmTest motion test reads
> `final_pos` from it and asserts the same result. The original paragraph above
> documents the S0 capture.

## Tests summary (S0 acceptance)

- Two consecutive tool runs produced identical `baseline/hashes.txt` and
  `baseline/motion.txt`.
- At S0, all 25 PNGs opened as 640x360 PNG images (verified by
  `System.Drawing.Image`). After the S4 cleanups, only the 5 `solar_start_*.png`
  visual references and `motion.txt` remain in `baseline/`.
- `git diff jvm-baseline -- src/ pom.xml` is empty (no renderer or build change).

## Tests summary (S8 acceptance)

- `.\gradlew.bat :shared:jvmTest` passed 25 tests across `commonTest` (OBJ parser,
  `Vector3`/`Matrix4`, `Clipper`, `Game.update`/camera/motion, render determinism,
  LIGHT-vs-COLOR colour selection) and `jvmTest` (TestScene golden hashes, motion
  baseline).
- Deliberately swapping two colour channels in `ZBuffer.shade` made
  `GoldenTest.testSceneGoldenHashesMatchBaseline` fail; the change was reverted
  and the suite passed again.
- `.\gradlew.bat :shared:compileTestKotlinJs` compiled the JS test sources.
- `.\gradlew.bat :jvmApp:build` still succeeds after the S8 changes.
