# Performance report (S12 snapshot)

> This document is the S12 measurement record from 2026-12-24, with the S13 layout update appended below. The 25-test count in the verification sections describes the suite at measurement time; the current suite has 32 tests. The live web default is now the responsive layout described in the S13 update.

Date: 2026-12-24. Branch: `kmp-web`. Scene: `SolarSystemScene` in `SMOOTH` mode (default startup, fixed default pose).

## Target and result

- Acceptance target (S12 pre-decisions): steady-state average **>= 30 fps** in `SMOOTH` mode at the default **640x360 CSS / DPR 1** resolution (230,400 pixels), after warm-up.
- Result: **met**. Final 3-run average at 640x360 is **44.13 fps** (runs: 39.47, 41.83, 51.09); every run is above 30 fps. No resolution/pixel-budget fallback was needed, so the default 640x360 canvas and `PIXEL_BUDGET = 500_000` are unchanged.
- The 960x540 CSS configuration is reported as **"960x540 CSS / 500k-capped"**: the existing 500k budget scales the canvas backing store to **942x530** (499,260 pixels). Final 3-run average there is **37.33 fps** (38.70, 36.06, 37.24).
- Baseline (S11 build plus only the dev `?fps` overlay) at 640x360 was **14.50 fps** average (15.48, 13.83, 14.18). The shared allocation/range optimization reduced frame cost by about 3x and brought the target within range.

## Environment and measurement method

| Item | Value |
|---|---|
| OS | Microsoft Windows 11 Home Single Language, 10.0.26300 |
| CPU | AMD Ryzen 7 7435HS (8 cores / 16 threads, 3.1 GHz max) |
| RAM | 8 GB (7.8 GiB visible) |
| Browser | Google Chrome 159.0.8154.113 (headless, `--headless=new --disable-gpu --no-sandbox`) |
| Node / Python | Node v22.13.1 / Python 3.13.1 |
| JVM toolchain | JDK 23.0.1, Gradle 8.14.3, Kotlin 2.3.10 |

Protocol (from the locked S12 pre-decisions):

1. Build the production distribution with `.\gradlew.bat :webApp:jsBrowserDistribution` and serve `webApp/build/dist/js/productionExecutable` locally with `python -m http.server --bind 127.0.0.1`.
2. Open `/?fps&run=N#mode=5` in headless Chrome with a 1000x800 viewport, DPR 1, and the canvas at its default 640x360 backing/CSS size. `#mode=5` selects `SMOOTH` on `SolarSystemScene`; each run is a fresh navigation.
3. Wait a 2 s warm-up (excluded), then sample `requestAnimationFrame` timestamps for 10 s (excluded startup/warm-up frames) and collect Chrome `Performance.getMetrics` deltas for script/task time and heap.
4. Report steady-state average FPS, average frame time, and p95/worst frame intervals as diagnostics; repeat 3 times per configuration.
5. For "960x540 CSS / 500k-capped", set the canvas inline CSS size to 960x540, dispatch `resize`, and verify the internal backing store is 942x530 before sampling.
6. The throttled-CPU run uses CDP `Emulation.setCPUThrottlingRate({ rate: 4 })` at 640x360 and is **informational only** (not an acceptance gate).

This environment is headless Chrome with software rendering, so absolute frame times are specific to this machine/configuration; all comparisons above use the same setup.

## Baseline (S11 renderer, overlay only)

The S11 build already contained the two earlier planned items: `PIXEL_BUDGET = 500_000` in `WebLoop` and the typed-array (`Uint32Array`) blit fast path in `CanvasPainter` (with per-byte fallback). Both were verified intact here; no code change was needed for them. The baseline below is the S11 renderer with only the dev `?fps` overlay enabled, so it shares the exact measurement harness with the final result.

### 640x360 CSS, DPR 1 (230,400 px)

| Run | Avg FPS | Avg frame (ms) | Median (ms) | p95 (ms) | Worst (ms) | Script (ms/s) | Heap used/total (MB) |
|---|---:|---:|---:|---:|---:|---:|---:|
| 1 | 15.48 | 64.608 | 66.6 | 83.4 | 133.4 | 1002.9 | 16.97 / 94.00 |
| 2 | 13.83 | 72.300 | 66.7 | 83.4 | 116.7 | 999.1 | 50.50 / 99.50 |
| 3 | 14.18 | 70.509 | 66.7 | 83.5 | 100.0 | 999.2 | 22.67 / 118.75 |
| **Avg** | **14.50** | **69.14** | | | | | |

Overlay readings after each sample were `15.9 fps / work avg 61.7 ms`, `14.5 fps / work avg 66.5 ms`, and `13.5 fps / work avg 74.0 ms`, consistent with the protocol summary. A pre-overlay baseline pass on the same S11 build gave the same range (14.88, 13.38, 12.92 fps; avg frame 67.2–77.4 ms; p95 83.3–116.6 ms; worst 100.1–166.7 ms; script ~1001–1007 ms/s; heap grew 49.7 -> 79.4 MB across runs).

### 960x540 CSS / 500k-capped (942x530, 499,260 px), pre-overlay baseline

| Run | Avg FPS | Avg frame (ms) | p95 (ms) | Worst (ms) | Script (ms/s) | Heap used/total (MB) |
|---|---:|---:|---:|---:|---:|---:|
| 1 | 14.25 | 70.160 | 83.4 | 116.6 | 1005.7 | 71.35 / 112.50 |
| 2 | 14.68 | 68.138 | 83.4 | 116.6 | 1002.7 | 47.91 / 112.50 |
| 3 | 14.36 | 69.652 | 100.0 | 133.3 | 1006.5 | 40.73 / 116.75 |
| **Avg** | **14.43** | **69.32** | | | | |

### Baseline audit

A CDP sampling profiler run (200 µs sampling interval, 2 s warm-up, 5 s sample) on the S11 build attributed most time to the geometry pipeline and draw path: matrix/vector transforms, per-triangle normals/centroids, clipping, and triangle drawing (top self-time entries were 12.6%, 6.9%, 6.1% garbage collector, 5.5%, 3.0%, and 2.2% of sampled time; the remaining entries are minified production-bundle symbols). Garbage collection was about **6.1%** (323 ms of 5.34 s sampled), and JS heap grew from ~50 MB to ~79 MB across runs. Script time was ~1000 ms/s of wall time, i.e. the baseline was CPU-bound and frame delivery was limited by JS/geometry work, not display vsync. This justified an allocation audit and shared renderer changes despite the web-first preference in S12.

## Ordered fixes and measurements

| Step | Change | Outcome |
|---|---|---|
| 1 | Pixel budget cap (`PIXEL_BUDGET = 500_000`, `WebLoop.computeViewportSize`) | Already present from S11; verified 640x360 stays 640x360 and 960x540 CSS is capped to 942x530 (499,260 px). No code change. |
| 2 | Typed-array blit fast path (`CanvasPainter`: `Uint32Array` over `ImageData`, little-endian ABGR, per-byte fallback) | Already present from S11 (validated by S10 parity and S11 functional suite). No code change; verified still active. |
| 3 | Minimal dev-only `?fps` overlay (`PerfOverlay.kt`, hidden `#fps-overlay` in `index.html`/`style.css`, wired in `WebMain`/`WebLoop`) | Added. Shows rolling FPS, frame avg/max, and JS work avg, updated at most every 500 ms. Hidden with no per-frame DOM write when `?fps` is absent. The baseline above was measured with the overlay enabled. |
| 4 | Allocation/range audit in shared geometry pipeline (`Clipper.kt`, `Projector.kt`, `Game.kt`) | Applied after baseline profiling (below). Re-measured final 640x360 and 960x540-capped tables below. Met the 30 fps target, so stopped per the S12 timebox/stop rule. |
| 5 | Canvas 2D path batching for WIREFRAME/SOLID | Deferred/skipped: target is met for SMOOTH; WIREFRAME/SOLID are not part of the S12 acceptance target. |
| 6 | Object pooling for GC pauses | No further pooling added. The audit showed per-triangle intermediate allocations and reusable buffers; removing those sufficed to meet target and removed most geometry churn. No dedicated stop-the-world pause trace was added; sampling GC share was ~6.1% baseline and ~6.5% post-change in the same 5 s profile methodology (while delivered FPS tripled). |

### Shared allocation/range audit (Step 4)

- `Projector.transform`: replaced `tri.copy()`, `triWorld *= world`, `normal()`, `centroid()`, and `rotateNormal()` intermediate `Vector3`/`Matrix4` allocations with direct scalar math and one output `Triangle3D` per triangle. Preserves the original arithmetic, `Vector3.w` propagation, zero-length fallbacks, and field values.
- `Projector.cull`: removed the per-triangle copy plus `Matrix4.view` multiply and per-triangle result list from `Clipper.depthClip`; the view matrix is computed once per call, facing/cull checks use the same formulas, points are transformed directly, and results are appended into one pre-sized output list via `Clipper.clipDepth(tri, out)`.
- `Projector.project`: computes the projection once, projects each point directly, and streams each projected triangle into the output list using reusable `current`/`next` clip buffers via `Clipper.clipScreen(...)` instead of allocating a `Plane` array, `ArrayDeque`, index/point/normal/world `List`s, and result lists per triangle.
- `Clipper`: cached screen planes (invalidated and rebuilt when `Screen.WIDTH`/`Screen.HEIGHT` changes), removed the per-plane temporary lists and array/slice allocations, and kept the original clipping algorithm/order (top, bottom, left, right; depth plane), inside/outside index selection, interpolation formulas, and edge-case behavior. Public `depthClip(tri)` / `screenClip(tri)` wrappers remain for tests/callers.
- `Game.render`: reuse a single `allTris` list field across frames (cleared each `render`) instead of allocating a new list each frame. No list contents are retained across frames by the renderer.

These shared changes are behavior-preserving by design and were guarded by the existing JVM golden hashes and 25-test suite (see Verification).

### Final 640x360 CSS, DPR 1 (230,400 px)

| Run | Avg FPS | Avg frame (ms) | Median (ms) | p95 (ms) | Worst (ms) | Script (ms/s) | Heap used/total (MB) |
|---|---:|---:|---:|---:|---:|---:|---:|
| 1 | 39.47 | 25.337 | 33.2 | 33.4 | 66.5 | 978.4 | 46.28 / 92.00 |
| 2 | 41.83 | 23.905 | 16.7 | 33.4 | 66.6 | 975.9 | 34.74 / 101.25 |
| 3 | 51.09 | 19.574 | 16.7 | 33.4 | 50.0 | 974.4 | 31.82 / 102.00 |
| **Avg** | **44.13** | **22.94** | | | | | |

Overlay readings after each sample: `34.0 fps / frame avg 29.4 ms, max 33.4 ms / work avg 28.9 ms`, `44.5 fps / frame avg 22.5 ms, max 33.4 ms / work avg 21.7 ms`, `50.0 fps / frame avg 20.0 ms, max 33.4 ms / work avg 19.7 ms`. All runs have p95 33.4 ms and worst 50.0–66.6 ms (no multi-hundred-ms stalls); the minimum frame interval is ~16.5 ms (60 Hz rAF cadence).

### Final 960x540 CSS / 500k-capped (942x530, 499,260 px)

| Run | Avg FPS | Avg frame (ms) | Median (ms) | p95 (ms) | Worst (ms) | Script (ms/s) | Heap used/total (MB) |
|---|---:|---:|---:|---:|---:|---:|---:|
| 1 | 38.70 | 25.839 | 33.3 | 33.4 | 66.7 | 983.2 | 24.84 / 78.75 |
| 2 | 36.06 | 27.730 | 33.3 | 33.4 | 50.1 | 980.1 | 44.50 / 83.25 |
| 3 | 37.24 | 26.853 | 33.3 | 33.4 | 66.6 | 981.4 | 52.59 / 88.50 |
| **Avg** | **37.33** | **26.81** | | | | | |

The 500k cap keeps 960x540 CSS just under 500k internal pixels (942x530); per pre-decisions no budget raise or uncapped diagnostic was attempted. Both required configurations are above 30 fps after the change.

### Throttled-CPU informational run (640x360, CDP rate 4)

| Run | Avg FPS | Avg frame (ms) | Median (ms) | p95 (ms) | Worst (ms) | Script (ms/s) |
|---|---:|---:|---:|---:|---:|---:|
| 1 | 6.94 | 144.043 | 149.9 | 166.6 | 216.7 | 999.7 |
| 2 | 6.11 | 163.705 | 166.6 | 200.0 | 233.3 | 1006.8 |
| 3 | 6.62 | 150.990 | 150.0 | 166.7 | 200.0 | 1005.0 |
| **Avg** | **6.56** | **152.91** | | | | |

As expected, 4x CPU throttling makes this software-rendered headless run fall well below 30 fps; this is informational only and shows the frame budget remains CPU/JS-sensitive on slower hardware. Overlay text for these runs read 5.8–6.5 fps.

## Verification

- `.\gradlew.bat :shared:jvmTest --rerun-tasks` -> BUILD SUCCESSFUL, **25 tests**, 0 failures, 0 errors. Includes `renderer.GoldenTest` pixel hashes for `TestScene` `LIGHT`/`COLOR`/`SMOOTH` at all 3 poses and the motion baseline (`baseline/hashes.txt`, `baseline/motion.txt`) unchanged.
- `.\gradlew.bat :shared:compileTestKotlinJs :jvmApp:build :jvmApp:installDist` -> BUILD SUCCESSFUL.
- `.\gradlew.bat :webApp:jsBrowserDistribution` -> BUILD SUCCESSFUL (production distribution `index.html`, `style.css`, `renderer.js`, `renderer.js.map`, `models/`).
- Headless Chrome S11 functional harness re-run on the final production distribution: **55/55 checks passed**, including all 15 `TestScene` baseline comparisons matching the S10 table and zero console/network errors (excluding the known unrelated `/favicon.ico` 404).
- Dev overlay smoke checks: without `?fps` `#fps-overlay` is `hidden=true` with empty text and normal rendering; with `?fps` it is visible and updates with rolling FPS/frame/work text; `?fps` combined with `#mode=3&pose=1&compare=1` still reports `Comparison test_left_overview_light: 0 / 230400 pixels differ (0%), max channel difference 0`; zero console errors.
- Desktop smoke: `jvmApp\build\install\jvmApp\bin\jvmApp.bat` stayed alive for 6 s with empty stdout/stderr, then was terminated.

## Chosen defaults and trade-offs

- Default web canvas is **640x360 CSS** in S12; S13 raises the live canvas ceiling to a responsive **16:9, up to 960 CSS px wide** (fits the available viewport width/height) with the controls panel below it. See the S13 update below. The internal-resolution policy is unchanged: backing store = CSS size × real `devicePixelRatio`, uniformly capped at **`PIXEL_BUDGET = 500_000` pixels**. At 1000x800 DPR 1 the S13 default is 960x540 CSS / **942x530 internal** (499,260 px), the S12 960x540 CSS / 500k-capped configuration.
- `960x540` CSS is intentionally scaled to **942x530** (499,260 px) by the existing 500k cap; this is the documented configuration, not an uncapped benchmark result.
- Shared renderer optimizations were kept because the profile showed geometry processing dominated and web-side cap/blit were already present; all shared changes preserve arithmetic/order and pass the 25 JVM tests and golden hashes.
- WIREFRAME/SOLID Canvas 2D batching and further object pooling were not added in S12; they remain optional follow-ups if later profiling or lower-throttle hardware requires them. Web Workers, OffscreenCanvas, and Wasm were not used (out of scope).

## S13 update: overlay UI layout and canvas ceiling (2026-12-24)

- S13 changes the live presentation: the canvas is a responsive 16:9 element capped at **960 CSS px wide** (fits available viewport width/height), canvas centered with a compact controls panel below it. The internal resolution policy (`WebLoop`) is unchanged (CSS size × real DPR, uniform cap at `PIXEL_BUDGET = 500_000`): at 1000x800 DPR 1 the live default CSS canvas is 960x540 -> internal **942x530** (499,260 px), which is the same configuration measured in S12 as "960x540 CSS / 500k-capped" at **37.33 fps** average (38.70, 36.06, 37.24).
- Quick post-S13 check at the new default (same protocol/environment as S12: headless Chrome 159.0.8154.113 `--headless=new --disable-gpu --no-sandbox`, 1000x800 viewport, DPR 1, `SolarSystemScene` `SMOOTH` `#mode=5`, `?fps`, 2 s warm-up, 10 s rAF sample, 3 fresh-navigation runs): **40.00, 43.37, 41.83 fps; average 41.73 fps** (avg frame 24.999, 23.055, 23.905 ms; p95 33.4 ms all runs; worst 50.0, 33.5, 50.0 ms; CSS 960x540 / internal 942x530, 0 console errors). The >= 30 fps SMOOTH target is met at the new desktop default; no broader S12 matrix re-run was done.
- Dev harness compatibility: whenever `#pose` or `#compare` activates the S10/S11 TestScene baseline harness, the page sets `body.harness` and pins the canvas to **640x360 CSS/internal** regardless of DPR. All 15 baseline comparisons still match the S10 table (LIGHT/COLOR/SMOOTH 0 differing pixels, max channel diff 0; WIREFRAME/SOLID counts unchanged), so the S12 640x360 tables remain valid for that pinned harness only, not the new live default.
- FPS overlay is now controlled by the compact **FPS toggle** in the controls panel. Default off unless `?fps` is in the URL; turning it off hides `#fps-overlay`, clears it, skips per-frame DOM writes, and `WebLoop` skips the overlay clock/work measurements when disabled. No CI performance gate was added.

## Deviations from the older plan wording

- Scene scope follows the locked S12 pre-decisions: **`SolarSystemScene` only** for performance measurement. The plan's older mention of `SolarSystemScene` and `MountainsScene` / three scenes is stale after S2 cleanup (only `SolarSystemScene` and `TestScene` exist; `TestScene` was a placeholder at measurement time and now has the cube scene); `TestScene` was not benchmarked here (it is covered by golden/functional parity checks).
- The 960x540 run is labeled **"960x540 CSS / 500k-capped"** at internal 942x530 per pre-decisions; no budget increase and no uncapped diagnostic was performed.
- The pixel budget cap and typed-array blit fast path were already implemented in S11; S12 verified them rather than re-implementing them. The only new runtime performance change after baseline was the shared allocation/range optimization, measured as one logical change; intermediate per-fix measurements for the pre-existing items were not applicable.
- The S12 overlay is minimal and dev-only (`?fps`), with no CI performance gate; a polished overlay UI and optional FPS toggle remain S13 work.
- Performance numbers are from headless Chrome with software rendering on the stated machine; throttled-CPU results are informational only.
