# JVM baseline

Current golden reference for the shared renderer. Historical S0 capture notes and the full session log are in [`PROGRESS.md`](PROGRESS.md); the original untouched capture remains available at tag `jvm-baseline`.

## What is stored

- `baseline/hashes.txt`: 9 SHA-256 hashes for `TestScene` at 3 poses in `LIGHT`, `COLOR` and `SMOOTH` modes.
- `baseline/test_<pose>_<mode>.png`: 15 visual reference PNGs for `TestScene` at 3 poses in all 5 modes.
- `baseline/solar_start_<mode>.png`: 5 visual reference PNGs for `SolarSystemScene` at startup. These are not hashed because the scene uses random star and planet values.
- `baseline/motion.txt`: the camera position after 40 updates of 25 ms while moving forward in `SolarSystemScene`.

The current `TestScene` contains the low poly sphere at `(10, 0, 10)`, a rotating cube at `(0, 0, 10)` and a moving cube that starts at `(5, 0, 10)` and oscillates along x. All 15 `test_*` PNGs and all 9 hashes were recaptured after the cube scene was added, using the same setup described below with `update(0)` so the cubes are in their initial state.

## How frames are generated

The golden test uses the same shared `Game` path as the apps:

1. Reset global state (`resetGlobalState()`), seed `Rng.random = Random(0)` and register the real OBJ files from `shared/src/commonMain/resources/models/`.
2. Construct `Game()`, set the viewport to `640x360`, press key `6` and call `update(0)` to switch from `SolarSystemScene` to `TestScene`.
3. Apply one of the three camera poses, switch to the render mode and call `game.render(RecordingPainter())`.
4. Hash the raw `0xAARRGGBB` pixels recorded from `presentFrame`.

The 15 `test_<pose>_<mode>.png` files are opaque composited 640x360 JVM captures from the same sequence. `LIGHT`, `COLOR` and `SMOOTH` match the browser output exactly in the web comparison harness; `WIREFRAME` and `SOLID` differ only in anti-aliased edge pixels.

### Poses

| Pose | pos | forward | right | up |
|---|---|---|---|---|
| `default` | (0.0, 0.0, 0.0) | (0.0, 0.0, 1.0) | (1.0, 0.0, 0.0) | (0.0, 1.0, 0.0) |
| `left_overview` | (-8.0, 4.0, -6.0) | (0.5548765995358501, -0.2017733089221273, 0.8070932356885092) | (0.8240419241993675, 0.0, -0.5665288228870652) | (0.11431039519368096, 0.9794322497276755, 0.1662696657362632) |
| `right_close` | (6.0, 1.0, 2.0) | (-0.4444444444444444, -0.1111111111111111, 0.8888888888888888) | (0.8944271909999159, -0.0, 0.4472135954999579) | (-0.04969039949999533, 0.9938079899999066, 0.09938079899999067) |

`left_overview` looks from `(-8, 4, -6)` toward `(3, 0, 10)` and `right_close` looks from `(6, 1, 2)` toward `(2, 0, 10)`.

Current non-zero pixel counts and bounding boxes at 640x360:

| Pose | Non-zero pixels | Bounding box |
|---|---:|---|
| `default` | 3493 | x 302-526, y 159-198 |
| `left_overview` | 765 | x 284-371, y 166-191 |
| `right_close` | 8291 | x 264-617, y 158-226 |

### Hash byte encoding

- Buffer: raw frame pixels (`IntArray`), `640 * 360 = 230400` values, row-major (`idx = y * 640 + x`).
- Each value is `0xAARRGGBB`; untouched pixels are `0x00000000`.
- Each value is serialized as 4 little-endian bytes, for 921600 hashed bytes.
- The digest is lowercase SHA-256, written as `<test_<pose>_<mode>> <sha256>`.

## Motion baseline

Captured from a fresh `Game` in `SolarSystemScene`:

- Start camera position: `(0.0, 20.0, -150.0)`, forward speed `80.0`.
- Hold `W` (`game.press(InputKey.W)`), call `game.update(25)` 40 times, then release `W`.
- Final camera position: `(0.0, 20.0, -70.0)`.

`Game.update` runs one update pass. Each 25 ms update advances the camera by `80.0 * 0.025 = 2.0`, for `40 * 2.0 = 80.0` total. The `final_pos` line in `baseline/motion.txt` is still byte-identical to the original S0 file; its header text is historical.

## Tests

`./gradlew :shared:jvmTest` (or `.\gradlew.bat :shared:jvmTest` on Windows) runs 32 tests: 30 in `commonTest` and 2 in `jvmTest`. The `jvmTest` cases are the golden hash test and the motion baseline check; `commonTest` covers OBJ parsing, math, clipping, update timing, render determinism, colour modes and the scene/render mode API. `./gradlew :shared:compileTestKotlinJs` compiles the shared tests for JS.
