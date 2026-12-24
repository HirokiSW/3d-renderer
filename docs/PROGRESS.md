# Port progress

## S0: Capture JVM baselines (2026-12-21)
- Result: done
- Commits: `5dba55d` `test: capture JVM baseline renders and hashes` (on `master`); tag `jvm-baseline` points at original untouched commit `7cbdd50e71dec6b677888189a040d40bbeb9bca8`
- Verified:
  - `git tag jvm-baseline 7cbdd50` before adding any S0 file; tag object is `7cbdd50e71dec6b677888189a040d40bbeb9bca8`
  - Compiled the untouched sources + `tools/BaselineDump.kt` with `kotlinc-jvm 2.3.21` on JDK `23.0.1+11-39` and ran `java -cp "target/baseline-tool.jar;src/main/resources" BaselineDumpKt` twice
  - `baseline/hashes.txt` (9 TestScene hashes: 3 poses x LIGHT/COLOR/SMOOTH) and `baseline/motion.txt` were byte-identical between the two runs
  - All 25 PNGs in `baseline/` open as 640x360 PNGs; total `baseline/` size ~232 KB (under 5 MB)
  - Motion baseline: fresh `Canvas` (startup `SolarSystemScene`, start `(0, 20, -150)`, speed 40), hold W, 40 x `Canvas.updatePositions(25)` -> final camera position `(0.0, 20.0, -70.0)` (documents quirk Q1 double update; without it z would be -110)
  - `git diff jvm-baseline -- src/ pom.xml` is empty (0 lines); no renderer or build file changed
- Deviations from the plan:
  - Used the locally installed `kotlinc-jvm 2.3.21` (JDK 23.0.1) to compile the untouched sources + tool, because Maven and Gradle were not installed. `pom.xml` declares Kotlin `2.3.10`; recorded both versions in `docs/BASELINE.md`.
  - Added `baseline/motion.txt` (machine-readable motion baseline) next to the required `baseline/` PNGs and `hashes.txt`; also documented in `docs/BASELINE.md`.
  - `docs/PROGRESS.md` created in S0 per section 5 of the plan.
- Open questions for the user: none
- Notes for the next session:
  - Create `kmp-web` from `master` including commit `5dba55d` and tag `jvm-baseline` on `7cbdd50`.
  - `baseline/hashes.txt` format: `<test_<pose>_<mode>> <lowercase sha256>` with `#` header lines; encoding is in `docs/BASELINE.md` (raw `ZBuffer.pixels`, 230400 Ints, 4 little-endian bytes each, 921600 bytes; PNGs are composited over black).
  - TestScene poses: `default`, `left_overview`, `right_close`; exact vectors are in `docs/BASELINE.md`.
  - SolarSystem PNGs use unseeded `Random` (differ per run) and are visual references only; Mountains PNGs are visual references only. Only the 9 TestScene LIGHT/COLOR/SMOOTH hashes are golden.
  - `tools/BaselineDump.kt` reads the untouched app's private `ZBuffer.pixels` via reflection (no app code was modified); S8 can move or delete it as planned.
  - `Properties.NEXT_SCENE_REQUESTED = true; canvas.updatePositions(0)` advances scenes via the app's key-6 path; `Canvas.updatePositions(0)` also syncs the TestScene/Mountains flashlight to a posed camera without moving anything.

## S1: Toolchain spike (2026-12-22)
- Result: done (all local acceptance checks pass and live GitHub Pages hello-world verified)
- Commits: `3e2b3b6` `build: add Gradle KMP multi-module skeleton`, `5f99996` `docs: record S1 toolchain spike progress`, `184538c` `ci: queue Pages deployments instead of cancelling in-progress runs` (all on `kmp-web`); push/follow-up docs commits at the tip
- Verified:
  - Official docs checks (2026-12-22): Kotlin Gradle plugin 2.3.10 compatibility table supports Gradle 7.6.3–9.0.0; Gradle Java compatibility matrix says Java 23 requires Gradle 8.10+ (Java 24 requires 8.14+). Chose Gradle 8.14.3, which runs on local JDK 23.0.1+11-39.
  - Bootstrapped wrapper with downloaded `gradle-8.14.3-bin.zip` (`gradle wrapper --gradle-version 8.14.3 --distribution-type bin`); `.\gradlew.bat --version` reports Gradle 8.14.3, Launcher JVM 23.0.1.
  - Kotlin/JS setup docs say the plugin downloads Node/Yarn and recommends committing `kotlin-js-store` with `yarn.lock`. Committed `kotlin-js-store/yarn.lock` (147,652 bytes); not ignored.
  - `kotlinx-browser` checked: README latest 0.6.1 requires Kotlin 2.2.20-Beta2+; tested `:webApp:compileKotlinJs` with the dependency removed and it succeeded (Kotlin 2.3.10 JS stdlib still exposes `kotlinx.browser.document`), so no extra dependency was added.
  - `.\gradlew.bat build` -> BUILD SUCCESSFUL. Also `.\gradlew.bat clean build --no-daemon` with empty `YARN_CACHE_FOLDER` -> BUILD SUCCESSFUL in 3m 34s.
  - `.\gradlew.bat :jvmApp:run` -> printed `Hello from shared (JVM + JS)!`.
  - `.\gradlew.bat :webApp:jsBrowserDevelopmentRun` -> served `http://localhost:8080/` (HTTP 200); headless Chrome DOM showed `<p id="hello">Hello from shared (JVM + JS)!</p>`.
  - `.\gradlew.bat :webApp:jsBrowserDistribution` -> created `webApp/build/dist/js/productionExecutable/` with `index.html`, `renderer.js`, `renderer.js.map`. Copied to temp `/sub/`, served with `python -m http.server`; `/sub/` and `/sub/renderer.js` both HTTP 200; headless Chrome showed the shared greeting.
  - `git push -u origin kmp-web` succeeded; `git ls-remote origin` shows `refs/heads/kmp-web` matching local. `git ls-files -s gradlew` -> mode `100755`; `git ls-files --eol gradlew` -> `i/lf w/lf` (runnable on Linux CI).
  - Hosting: the user made `HirokiSW/3d-renderer` public and enabled GitHub Pages (Source: GitHub Actions). GitHub Actions run 50868497718 (sha `769504c`) completed `success`: Ubuntu `build` job (checkout, Temurin 21, setup-gradle, `:webApp:jsBrowserDistribution`, upload artifact) and `deploy` job (`actions/deploy-pages@v5`). `https://hirokisw.github.io/3d-renderer/` returns HTTP 200, `/renderer.js` returns 200 (2,287 bytes), and headless Chrome showed `<p id="hello">Hello from shared (JVM + JS)!</p>`.
- Deviations from the plan:
  - Added the minimal `.github/workflows/deploy-pages.yml` (triggered by `kmp-web` pushes and `workflow_dispatch`). Action versions checked via GitHub API on 2026-12-22: `actions/checkout@v7`, `actions/setup-java@v6` (Temurin 21), `gradle/actions/setup-gradle@v6`, `actions/upload-pages-artifact@v5`, `actions/deploy-pages@v5`.
  - Reviewer follow-up: `concurrency.cancel-in-progress` changed from `true` to `false` (commit `184538c`) so a push does not cancel an in-flight Pages deployment; the earlier run 50867537356 was cancelled that way. `gradlew` executable bit/LF endings were already correct (`100755`, `i/lf`).
  - First `.\gradlew.bat build` failed in `:kotlinNpmInstall` with Yarn `ENETUNREACH` fetching a tarball; a retry stalled in the same task with `--ignore-scripts --network-concurrency 1 --mutex network`. Running Yarn install manually in `build/js` without those flags finished in 22s and generated `yarn.lock`; subsequent Gradle builds and the clean build with empty Yarn cache succeeded. Recorded in `docs/TOOLCHAIN.md`.
  - Set JVM target 17 explicitly in the S1 skeleton (`jvmApp` and `shared` JVM target), so S2 does not need to choose again.
  - `kotlinx-browser` not added (checked and not required on Kotlin 2.3.10 JS stdlib).
  - Workflow file was included in the single S1 `build:` commit; Appendix F listed only `build: add Gradle KMP multi-module skeleton`.
- Open questions for the user: none
- Notes for the next session:
  - Branch `kmp-web` now has S0 baseline + S1 skeleton. Use `.\gradlew.bat` in PowerShell on Windows (Gradle 8.14.3, Kotlin 2.3.10, local JDK 23; CI uses Temurin 21).
  - `.gitignore` adds `.gradle/`, `**/node_modules/`, `local.properties`; `kotlin-js-store/` is tracked and must stay tracked.
  - Current `jvmApp` main is the hello-world `renderer.MainKt`; S2 should `git mv` the original `src/main/kotlin/renderer/**` and `src/main/resources/models/**` into `jvmApp/src/main/...`, replace the skeleton `Main.kt` appropriately, and keep the explicit JVM 17 target.
  - `webApp` already sets `outputFileName = "renderer.js"` and has `index.html` referencing `renderer.js`; S9 will add full web config/assets.
  - `shared` currently only contains `renderer/Hello.kt`; S7 will move the pure renderer code there.
  - `docs/TOOLCHAIN.md` has exact versions, commands, Yarn issue, `kotlinx-browser` finding, `kotlin-js-store` docs quote, CI run result, and live hosting verification.

## S2: Move to Gradle, JVM only (2026-12-22)
- Result: done
- Commits: `3212349` `build: move JVM app into Gradle module`, `49a81f9` `chore: remove Maven build` (both on `kmp-web`)
- Verified:
  - On `kmp-web` (clean tree before start). `git rm` the S1 hello-world `jvmApp/src/main/kotlin/renderer/Main.kt`, then `git mv src/main/kotlin/renderer/Main.kt` and all subdirectories (`classifications`, `constants`, `core`, `entity`, `math`, `mesh`, `scene`, `utility`, `window`) into `jvmApp/src/main/kotlin/renderer/`, and `git mv src/main/resources/models` into `jvmApp/src/main/resources/models`. `git diff --cached --summary` shows 36 renames at 100%; `git ls-files src` is empty.
  - Package names unchanged; renderer sources/binary content unchanged (only `Main.kt` replaced the hello-world). `jvmApp/build.gradle.kts` from S1 already had `application { mainClass.set("renderer.MainKt") }` and JVM 17 target, so no build file change was needed. JVM target stays 17 (chosen in S1).
  - `.\gradlew.bat :jvmApp:build` -> BUILD SUCCESSFUL. Resources land in `jvmApp/build/resources/main/models/` (all 5 OBJ files).
  - Baseline verification: compiled `tools/BaselineDump.kt` with `kotlinc-jvm 2.3.21` against `jvmApp/build/classes/kotlin/main`, `shared/build/classes/kotlin/jvm/main` (run from a scratch dir in the temp folder so the repo `baseline/` was not overwritten), classpath added `jvmApp/build/resources/main`. Ran twice: `hashes.txt` and `motion.txt` identical between runs and identical to the committed S0 `baseline/hashes.txt` (9 TestScene LIGHT/COLOR/SMOOTH hashes) and `baseline/motion.txt` (final pos `(0.0, 20.0, -70.0)`).
  - PNG comparison vs `baseline/`: TestScene 15/15 byte-identical, Mountains 5/5 byte-identical, SolarSystem 5/5 differ as expected (unseeded `Random` for stars/planets/orbits); visual check of `solar_start_light.png` shows the same scene.
  - App launch smoke test: `.\gradlew.bat :jvmApp:installDist` then ran `jvmApp\build\install\jvmApp\bin\jvmApp.bat`; the GUI process stayed alive 8 s with empty stdout/stderr (no exceptions) and was then terminated. `.\gradlew.bat :jvmApp:run` also started the app and ran for 20 s until terminated by the test harness (task then reported non-zero exit `-1` solely from that termination).
  - Removed `pom.xml` in its own commit after verification. `target/` stays ignored in `.gitignore` (`git status` clean; local `target/` from S0 is untracked/ignored).
- Deviations from the plan:
  - Updated the usage/run comment at the top of `tools/BaselineDump.kt` to the new `jvmApp` paths and added a note to run it in a scratch directory (comment-only change, no code change; the tool is still at `tools/BaselineDump.kt` until S8).
  - Reviewer follow-up: added an S2 update note in `docs/BASELINE.md` (commit `5170de9`) so its historical S0 commands point to the updated `tools/BaselineDump.kt` header and this S2 progress entry instead of the removed root `src/` and `pom.xml`.
- Open questions for the user: none
- Notes for the next session:
  - Renderer sources now live under `jvmApp/src/main/kotlin/renderer/` and models under `jvmApp/src/main/resources/models/`; root `src/` is empty (untracked empty dirs only) and can be deleted locally.
  - `shared` still has only `renderer/Hello.kt`; `jvmApp` depends on `:shared`.
  - `pom.xml` is gone; only Gradle builds remain.
  - To re-verify hashes before S8 tests exist: build with `.\gradlew.bat :jvmApp:build`, compile `tools/BaselineDump.kt` against the jvmApp/shared class dirs with `kotlinc`, copy it to a temp dir, and run it there; compare generated `hashes.txt` and `motion.txt` with `baseline/`.

### Additional S2 user-requested change: scene cleanup (2026-12-22)
- Result: done
- Commits: `a45e6cb` `chore: remove test scene teapot/flashlight and MountainsScene` (code/assets), followed by a `docs: record S2 scene cleanup and baseline impact` commit (docs)
- **IMPORTANT for every later session (S3-S16):** the user asked for this during S2, overriding the "no visual changes during the port" rule for this one change. The app now has **2 scenes, not 3**:
  - `Canvas.buildables` is `[SolarSystemScene, TestScene]` only. Key `6` alternates between them (SolarSystem -> TestScene -> SolarSystem). Do not re-add `MountainsScene`.
  - `TestScene` is now a near-empty **placeholder** until the user creates a new showcase scene: only the `low_poly_sphere.obj` mesh at `Vector3(10.0, 0.0, 10.0)` plus its existing lights (green ambient 0.2, light-gray directional 0.3, white point light at `(0, 5, 5)` with range 30, intensity 1.0). The teapot and the `Flashlight` were removed from it.
  - `Flashlight.kt` (entity) was removed because it had no remaining callers. `MountainsScene.kt` was deleted.
  - Deleted OBJ files: `teapot.obj` and `mountains.obj`. Remaining models in `jvmApp/src/main/resources/models/`: `low_poly_sphere.obj`, `planet_ring.obj`, `ship.obj`.
  - User plans to add a new presentable scene later; `TestScene` stays as the placeholder in the meantime. Do not add renderer features or scenes as part of the port.
- Baseline impact (critical for S8 and any parity checks):
  - The S0 `baseline/test_*` hashes and PNGs are **historical only** now: TestScene no longer matches them (teapot and flashlight removed). Do not expect S8 golden tests or later smoke checks to reproduce `baseline/hashes.txt` against the current app. S8 must either capture a new golden set from the post-cleanup app or drop TestScene goldens per the user's direction; record the choice in `docs/PROGRESS.md`.
  - The S0 `baseline/mountains_start_*.png` images refer to the deleted `MountainsScene` and can never be reproduced again; they stay as history only.
  - `baseline/solar_start_*.png` remain valid visual references (unseeded randomness, visual only) and the S0 motion baseline still holds: startup scene is still `SolarSystemScene` with camera `(0.0, 20.0, -70.0)` after 40 x 25 ms W updates.
  - `tools/BaselineDump.kt` still compiles, but its `captureMountainsScene()` now wraps key 6 back to `SolarSystemScene` (only 2 buildables) and its TestScene hashes will not match S0. S8 should move/delete/replace it as planned.
- Verified:
  - `.\gradlew.bat :jvmApp:build` -> BUILD SUCCESSFUL (after deleting `MountainsScene.kt`, `Flashlight.kt`, `teapot.obj`, `mountains.obj`; no other references remained).
  - Offscreen temp check: fresh `Canvas`, cycled the key-6 path 4 times -> scene alternates SolarSystem/TestScene, all 5 modes render in both scenes with no exceptions, no "Model not found" message. Render of TestScene in LIGHT shows only the sphere on the right side (at x=10) over black.
  - `git ls-files` confirms only `low_poly_sphere.obj`, `planet_ring.obj`, `ship.obj` remain in `jvmApp/src/main/resources/models/` and `jvmApp/build/resources/main/models/` contains the same 3.
- Deviations from the plan:
  - Renderer content changed during S2 at the user's explicit request (overrides global rule 1 for this one change): removed teapot + Flashlight from TestScene, removed MountainsScene and the unused `teapot.obj`/`mountains.obj`, removed now-unused `Flashlight.kt`, reduced `Canvas.buildables` to 2 scenes.
  - Later sessions' parity matrices in the plan ("3 scenes x 5 modes") must be read as "2 scenes x 5 modes" until the user adds the new scene.
- Open questions for the user: none
- Notes for the next session:
  - S3 (`Color` replacement): `Flashlight` and `MountainsScene` no longer exist, so the `java.awt.Color` replacement list is the remaining files (`Properties`, `Light`, `Projector`, `ZBuffer`, `Triangle3D`, `TestScene`, `SolarSystemScene`, `Canvas` etc.) plus any search hits; do not recreate the deleted classes.

## S3: Own `Color` type (2026-12-22)
- Result: done
- Commits: `b71a96e` `refactor: replace java.awt.Color with renderer Color`, followed by `docs: record S3 Color type progress` (docs)
- Verified:
  - Added `jvmApp/src/main/kotlin/renderer/graphics/Color.kt`: data class with `red`/`green`/`blue` Int, `require` 0..255 in red/green/blue order (same `IllegalArgumentException` as AWT), `rgb = 0xFF000000 or (r shl 16) or (g shl 8) or b`, and constants `WHITE`, `BLACK`, `GRAY`, `LIGHT_GRAY`, `DARK_GRAY`, `RED`, `GREEN`, `BLUE`, `PINK` with exact AWT values. `Color.pink` was not present in the post-cleanup TestScene, so no rename was needed.
  - Replaced `java.awt.Color` imports with `renderer.graphics.Color` in `Properties`, `Light`, `Projector`, `ZBuffer`, `Triangle3D`, `TestScene`, `SolarSystemScene`. `Mesh3D` inferred the new type automatically.
  - AWT conversion kept only in AWT drawing code: `Triangle3D.draw` converts `OUTLINE_COLOR` / `DEFAULT_FILL_COLOR` to `java.awt.Color` inline (nullable outline behavior unchanged until S4 moves this to `SwingPainter`), and `Canvas.paintComponent` converts `Properties.BACKGROUND_COLOR` for `g2d.background`. Repo-wide search confirms no `import java.awt.Color` remains.
  - `.\gradlew.bat :jvmApp:clean :jvmApp:build` -> BUILD SUCCESSFUL (a first incremental `:jvmApp:build` failed with stale type errors against `java.awt.Color`; a clean build resolved it).
  - Behavior comparison against pre-S3 HEAD `9b060ee` in a temporary git worktree: built both, compiled `tools/BaselineDump.kt` with `kotlinc-jvm 2.3.21` against each build, ran in separate temp scratch dirs. All 9 TestScene LIGHT/COLOR/SMOOTH hashes are identical between pre-S3 and post-S3, all 15 TestScene PNGs (all 5 modes x 3 poses) are byte-identical, and `motion.txt` is identical (`final_pos (0.0, 20.0, -70.0)`). SolarSystem PNGs remain unseeded-random visual references and rendered without errors.
  - `.\gradlew.bat :jvmApp:installDist` then launched `jvmApp.bat`: process stayed alive 5 s with empty stdout/stderr, then terminated.
  - Independent reviewer subagent found no issues.
- Deviations from the plan:
  - The S3 block still names "the three scenes" and `Flashlight`; per the S2 scene cleanup only `TestScene` and `SolarSystemScene` exist, so only those were changed. `DARK_GRAY`/`RED`/`PINK` etc. were added as constants even where currently unused.
  - The S3 acceptance says S0 hashes should still match; because S2's user-requested scene cleanup already invalidated the S0 TestScene goldens (historical only), parity was verified as pre-S3 build vs post-S3 build (all 9 hashes and all 15 PNGs identical). S0 golden hashes remain historical until S8.
- Open questions for the user: none
- Notes for the next session:
  - `Color` lives in `renderer.graphics` under `jvmApp/src/main/kotlin` (moves to `shared` in S7).
  - `ZBuffer.shade` still constructs a `Color` per smooth pixel, exactly as before; S4 will change it to return `Int` directly without allocation and must keep the same `rgb` value.
  - `ZBuffer` still owns a `BufferedImage`/`Graphics2D` `draw`, and `Triangle3D.draw` still uses `Graphics2D`/`Path2D`/`BasicStroke`; both are S4 targets now that their `Color` type is platform-neutral.

## S4: Framebuffer and `Painter` (2026-12-22)
- Result: done
- Commits: `411a85f` `refactor: add Painter and plain-array ZBuffer`, followed by a `docs: record S4 framebuffer and Painter progress` commit (docs)
- Verified:
  - Added `jvmApp/src/main/kotlin/renderer/graphics/Painter.kt` with `clear`, `fillTriangle`, `strokeTriangle`, `presentFrame` matching Appendix A. Redefined `Drawable.draw(painter: Painter)`.
  - Rewrote `ZBuffer` as an `object` with `pixels: IntArray` and private `depth: DoubleArray`; `clear()` resizes on viewport change and fills depth with `Double.MAX_VALUE` and pixels with `0x00000000`; `rasterize` logic unchanged; `shade` returns `Int` directly with no `Color` allocation and clamps the light multiplier to `0..1` (identical output for valid non-negative lighting). Removed all AWT imports from `ZBuffer`, `Triangle3D`, `Drawable`, `Painter` (`git grep` confirms none).
  - Added `jvmApp/src/main/kotlin/renderer/window/SwingPainter.kt` with `begin(g2d, width, height)` (sets the same `KEY_ANTIALIASING=OFF` / `KEY_RENDERING=SPEED` hints as old `Canvas`), `end()`, `clear`, `fillTriangle`/`strokeTriangle` (`Path2D` + `BasicStroke(width, CAP_ROUND, JOIN_ROUND)`), and `presentFrame` reusing one `BufferedImage`/`DataBufferInt` and copying then `drawImage`ing over the cleared background. `Triangle3D.draw` uses `Properties.OUTLINE_COLOR ?: Color.WHITE` and `Properties.OUTLINE_WIDTH`; fill-then-stroke order in SOLID unchanged.
  - `Canvas` now owns one `SwingPainter`, clears the background via `painter.clear(Properties.BACKGROUND_COLOR)`, renders through `Painter`, and presents the z-buffer through `painter.presentFrame(ZBuffer.pixels, Screen.WIDTH, Screen.HEIGHT)`; `begin`/`end` wrapped in `try/finally`.
  - `.\gradlew.bat :jvmApp:build` and `.\gradlew.bat :jvmApp:clean :jvmApp:build` -> BUILD SUCCESSFUL.
  - Parity vs pre-S4 HEAD `ea521cd` (temporary worktree, compiled `tools/BaselineDump.kt` against both builds with `kotlinc-jvm 2.3.21`, ran in separate temp scratch dirs): all 9 TestScene LIGHT/COLOR/SMOOTH hashes identical, `motion.txt` identical (`final_pos (0.0, 20.0, -70.0)`), and all 15 TestScene PNGs (all 5 modes x 3 poses, including WIREFRAME/SOLID) byte-identical. SolarSystem/key-6-repeat PNGs differ only by the known unseeded random (visual references only). S0 golden hashes remain historical per the S2 scene cleanup.
  - Resize check (temp offscreen tool against post-S4 build): fresh `Canvas`, both scenes, sizes `640x360`, `800x600`, `321x199`, back to `640x360`, all 5 modes = 40 renders with no exceptions; `ZBuffer.pixels.size == width*height` each time, non-empty output, and LIGHT frames still contain `0x00000000` empty pixels (transparent over the cleared background). Empty-pixel counts scaled with size as expected.
  - App smoke test: `.\gradlew.bat :jvmApp:installDist` then launched `jvmApp\build\install\jvmApp\bin\jvmApp.bat`; process stayed alive 6 s with empty stdout/stderr, then terminated.
  - Independent reviewer subagent found no critical/high/medium issues; its three low findings were fixed: `shade` clamps negative light multipliers to 0, `presentFrame` requires `pixels.size >= width*height`, and `SwingPainter` now documents `begin` and has `end()` called in `finally` (with `g2d` validated before mutating the image buffer).
- Deviations from the plan:
  - None of substance. The plan says WIREFRAME/SOLID should match S0 PNGs by eye; comparison was done against the pre-S4 build byte-for-byte instead because S0 TestScene/Mountains PNGs are historical since S2. Key-6 "mountains" captures now render SolarSystemScene due to 2 scenes.
- Open questions for the user: none
- Notes for the next session:
  - `Painter` and `SwingPainter` live under `jvmApp/src/main/kotlin/renderer/{graphics,window}` and will move to `shared` (Painter) during S7; `SwingPainter` stays in `jvmApp`.
  - `ZBuffer.pixels` is now a public getter (`private set`) for `presentFrame`/tests; `ZBuffer.depth` remains private. `ZBuffer` no longer implements `Drawable` and has no `image`/`draw`; `SwingPainter.presentFrame` owns the JVM image. `tools/BaselineDump.kt`'s reflective `pixels` read still works, though its "private" comment is stale (S8 will move/delete it).
  - `Canvas.painter` is a single reused `SwingPainter`; `renderGraphics(painter: Painter)` replaces the old `renderGraphics(g2d)` signature.
  - `Drawable.draw(painter)` is ready for S5's `Game`; only `Triangle3D` implements it and the unused `drawables` list remains (Q2).

### Additional S4 user-requested cleanup: remove obsolete Mountains PNGs (2026-12-22)
- Result: done
- Commits: `chore: remove obsolete MountainsScene baseline PNGs` (code/assets), followed by docs in the same change.
- Removed the 5 `baseline/mountains_start_*.png` files (~114 KB) for the scene deleted in S2; they were historical-only and are still recoverable from tag `jvm-baseline`. Updated `docs/BASELINE.md` to mark them removed. `baseline/solar_start_*.png`, `baseline/motion.txt`, `baseline/hashes.txt` and the `test_*` PNGs are unchanged.
- Verified: `git status` clean after commit; no source/build files reference the removed files (`tools/BaselineDump.kt` still has its S2/S8 historical capture function, unchanged).

### Additional S4 user-requested cleanup: remove obsolete TestScene baseline (2026-12-22)
- Result: done
- Commits: `chore: remove obsolete TestScene baseline artifacts` (assets + docs in the same change).
- Removed the 15 `baseline/test_*.png` files (S0 TestScene with the now-deleted teapot/flashlight) and `baseline/hashes.txt` (9 historical hashes). Updated `docs/BASELINE.md` to mark them removed; historical copies remain at tag `jvm-baseline`. `baseline/` now contains only `solar_start_*.png` (visual references for the still-existing SolarSystemScene) and `motion.txt` (still valid).
- Verified: `git status` clean after commit; `tools/BaselineDump.kt` still compiles/behaves as before (unchanged; S8 will move/replace/delete it and capture fresh TestScene goldens).

## S5: Input and `Game` extraction (2026-12-22)
- Result: done
- Commits: `7e44041` `refactor: extract Game and platform-neutral input`, followed by a `docs: record S5 input and Game progress` commit (docs)
- Verified:
  - Added `renderer.core.InputKey` (all 18 Appendix A keys), `renderer.core.Game` (setViewport/press/release/releaseAll/update/render), `renderer.window.AwtInput` (KeyListener mapping KeyEvent codes to InputKey), and rewrote `renderer.core.Controller` to `press(InputKey)`/`release(InputKey)` plus `releaseAll()` (clears `Camera.isMoving`/`isRotating`), keeping mode keys 1-5, scene key 6 (`NEXT_SCENE_REQUESTED` flag only) and movement/look/inverted-pitch mappings.
  - `Game` owns `pov`, `controller`, `renderables`/`drawables`/`updatables`/`buildables`/`lights`, scene loading (`Camera.reset`, camera added first in `updatables`), `update` (scene switch at start of `update`, then two explicit `updatables.forEach` passes in a private function with `QUIRK Q1` comment) and render dispatch (same sort order, `ZBuffer.clear`/rasterize/presentFrame or clear/draw, trailing `drawables` loop). `Game.pov` is public for tests/baseline tool; `Game`/`Controller`/`InputKey` have no `java.*`/Swing imports.
  - `Canvas` is a thin JComponent adapter (`Canvas(game)`, preferred size/focusable, SwingPainter begin/end, `game.setViewport(width,height)` and `game.render(painter)`); `Frame` owns `Game`/`Canvas`/`AwtInput`, attaches key listener, calls `game.releaseAll()` from `WindowFocusListener.windowLostFocus`, timer calls `game.update(elapsed)` with the existing 100 ms clamp.
  - `.\gradlew.bat :jvmApp:clean :jvmApp:build` -> BUILD SUCCESSFUL. `.\gradlew.bat :jvmApp:installDist` then launching `jvmApp.bat` stayed alive 6 s with empty stdout/stderr (terminated afterwards).
  - Offscreen acceptance harness (temp, JDK headless) against the S5 build: 2 scenes x 5 modes x sizes `640x360`, `800x600`, `321x199`, back to `640x360` = 40 renders with no exceptions, non-empty images, `ZBuffer.pixels.size == w*h` in z-buffer modes, `Screen`/`Perspective` updated, key 1-5 mode switching, key 6 deferred to `update(0)` and cycling SolarSystem -> TestScene -> SolarSystem with camera reset. All 12 movement/look keys (W/A/S/D/SPACE/SHIFT/UP/DOWN/LEFT/RIGHT/Q/E) change camera on press+update and stop on release+update; `releaseAll` stops held movement/rotation; synthetic AwtInput KeyEvents map all 12 camera keys, keys 1-5, key 6, ignore unknown keys and `keyTyped`; double-update motion check gives final pos `(0.0, 20.0, -70.0)` from `(0.0, 20.0, -150.0)` after 40 x 25 ms W.
  - Parity vs pre-S5 HEAD `d93e314` (temp git worktree, `tools/BaselineDump.kt` compiled with `kotlinc-jvm 2.3.21` against each build and run in separate temp scratch dirs): `hashes.txt` byte-identical (all 9 TestScene LIGHT/COLOR/SMOOTH hashes), all 15 TestScene PNGs (all 5 modes x 3 poses) byte-identical, `motion.txt` byte-identical and identical to committed `baseline/motion.txt`. SolarSystem/Mountains-historical captures differ only by known unseeded random.
  - Independent reviewer subagent found no significant issues; one low cosmetic note about historical references in `tools/BaselineDump.kt`'s generated `motion.txt` header was deliberately left unchanged (with a source comment) so `motion.txt` stays byte-identical to committed `baseline/motion.txt`.
- Deviations from the plan:
  - S5 acceptance says "3 scenes times 5 modes"; per global rule 10 (S2 scene cleanup) only 2 scenes exist (`SolarSystemScene`, `TestScene`), so the matrix covers 2 scenes x 5 modes.
  - S0 TestScene hashes are historical/removed since S2, so parity was checked as pre-S5 vs post-S5 (all 9 hashes and 15 PNGs identical) and motion against committed `baseline/motion.txt` (`final_pos 0.0 20.0 -70.0`).
  - `tools/BaselineDump.kt` (outside S5's listed source scope) was adapted from `Canvas.pov`/`Canvas.updatePositions` to `Game`/`InputKey` so it still compiles; its `motion.txt` output header text was kept historical for baseline byte-parity.
  - `Game.render` clears the background via `painter.clear(Properties.BACKGROUND_COLOR)` before `presentFrame` in z-buffer modes too (the S5 text lists clear only in the non-z-buffer path), preserving the S4 `Canvas` clear-then-present behavior and offscreen/PNG parity.
- Open questions for the user: none
- Notes for the next session:
  - `Game`, `InputKey`, `Controller` live in `jvmApp/src/main/kotlin/renderer/core/`; `Canvas`, `Frame`, `AwtInput`, `SwingPainter` in `renderer/window/`. `Canvas` constructor now requires a `Game` (`Canvas(game)`); `Game.pov` is public.
  - `Frame` has the only `System.currentTimeMillis` timing (`Timer` -> `game.update(elapsed)` with 100 ms clamp); `AwtInput` is attached to `Canvas`, and `windowLostFocus` calls `Game.releaseAll()`.
  - S6 model loading registry next: `Mesh3D.loadOBJ` still uses `getResourceAsStream`; `Matrix4.toString` still uses `String.format` (verify with search). `tools/BaselineDump.kt` still compiles and will need attention in S8 as planned.
  - `baseline/` contains only `solar_start_*.png` (visual references) and `motion.txt` (still valid).

### Post-S5 planning decision: resolve Q1 in S8 (2026-12-22)
- Result: decision recorded (no code change yet)
- User chose Option A: resolve the double-update quirk (`QUIRK Q1`, Appendix C) at the start of S8, before S8 writes permanent tests or captures its golden harness. Plan R11/Appendix C updated accordingly.
- S8 first commit should: remove the duplicate `updatables.forEach` loop in `Game.update`; double the camera, sun, planet, and ship per-second rates to preserve apparent speed; accept the tiny Ship smoothing transient (linear camera/planet/star motion remains exact; motion baseline should stay `final_pos 0.0 20.0 -70.0`); remove the `QUIRK Q1` comment.
- S8 then writes its permanent tests/goldens against the fixed single-update contract (including a counting-updatable test, camera displacement per update, and the 40 x 25 ms motion baseline) and records the deviation from global rule 1 in its progress entry.
- S6 and S7 stay as planned; because S8 precedes S10/S11, the web app should never inherit the quirk and no web-specific retuning should be needed.

## S6: Model loading registry (2026-12-22)
- Result: done
- Commits: `refactor: add ModelResources registry and pure OBJ parser`, followed by a `docs: record S6 model loading progress` commit (docs)
- Verified:
  - Added `jvmApp/src/main/kotlin/renderer/platform/ModelResources.kt` (`object` with `register(name, objText)` and `read(name): String?`).
  - Split `Mesh3D.loadOBJ(fileName, pos)`: it now reads text through `ModelResources` (missing model still prints `Model not found: /models/<name>` and returns an empty `Mesh3D(pos)`) and delegates to pure `Mesh3D.parseOBJ(text, pos = Vector3())`. Hoisted `WHITESPACE = Regex("\\s+")` out of the per-line loop; kept `lineSequence()` reading, degenerate-face skip (`faceNormal.length() > minCross`), vertex normal computation, and quad fan splitting/order unchanged. (Explicit UTF-8 is used by the JVM loader; the three OBJ files are ASCII.)
  - Model index choice: classpath directory listing is unreliable inside a packaged jar, so `jvmApp/build.gradle.kts` adds `generateModelIndex`, which scans `jvmApp/src/main/resources/models` recursively from the real files (relative `/`-separated names, sorted, currently `low_poly_sphere.obj`, `planet_ring.obj`, `ship.obj`) and writes `models/index.txt` under `jvmApp/build/generated/modelIndex`; that dir is added to the `jvmApp` main resource source set and `processResources` depends on the task. No model names are hardcoded.
  - Added `jvmApp/src/main/kotlin/renderer/platform/JvmModelResources.kt`: `registerAll()` reads `/models/index.txt` and registers each `/models/<name>` text in `ModelResources`. `Main.kt` calls it before constructing `Frame` (which constructs `Game`/`Canvas`/scenes); `tools/BaselineDump.kt` calls it at the start of `main()` (adapted outside S6's source list per rule 7) so its offscreen runs keep working.
  - Removed `Matrix4.toString()` (it used JVM-only `"%.4f".format` and had no callers; `git grep` confirmed none) and removed the now-unused `kotlin.math`-related formatter need. `equals`/`hashCode` kept.
  - `.\gradlew.bat :jvmApp:clean :jvmApp:build :jvmApp:installDist` -> BUILD SUCCESSFUL. `jvmApp/build/resources/main/models/index.txt` and `jvmApp/build/install/jvmApp/lib/jvmApp.jar` both contain `index.txt` plus the 3 OBJ files.
  - `parseOBJ` triangle counts via temporary `CountPre.kt` (old `loadOBJ`) vs `CountPost.kt` (`ModelResources.registerAll()` + `parseOBJ` + `loadOBJ`): `ship.obj` 98, `planet_ring.obj` 2304, `low_poly_sphere.obj` 80 for both; `loadOBJ` with a non-default `pos` returned that position; missing model printed `Model not found: /models/missing.obj` and returned 0 tris at the requested position.
  - Parity vs pre-S6 HEAD `118e024` (temp scratch dirs, `tools/BaselineDump.kt` compiled with `kotlinc-jvm 2.3.21` against each build): `hashes.txt` byte-identical (all 9 TestScene LIGHT/COLOR/SMOOTH hashes), all 15 TestScene PNGs (5 modes x 3 poses) byte-identical, `motion.txt` byte-identical (`final_pos 0.0 20.0 -70.0`). SolarSystem PNGs remain unseeded-random visual references. Also ran the post-S6 tool against the packaged `installDist` jars only (`jvmApp.jar`, `shared-jvm.jar`, `kotlin-stdlib`, `annotations`) in a clean scratch dir: hashes and motion still byte-identical to pre-S6, confirming `/models/index.txt` + OBJ reads work from the jar.
  - App smoke test: `.\gradlew.bat :jvmApp:installDist` then launched `jvmApp\build\install\jvmApp\bin\jvmApp.bat`; stayed alive 6 s with empty stdout/stderr (no "Model not found"/index errors), then terminated.
  - JVM-only API sweep (`git grep -n -E "System\\.|String\\.format|\\.format\\(|@JvmStatic|@Jvm|java\\.|javax\\.|getResourceAsStream|Thread\\.|synchronized|::class\\.java|Math\\." -- jvmApp/src shared/src tools`): remaining hits are only `jvmApp/src/main/kotlin/renderer/window/{AwtInput,Canvas,Frame,SwingPainter}.kt` (Swing/AWT/key/window/time platform layer), `jvmApp/src/main/kotlin/renderer/platform/JvmModelResources.kt` (classpath resource reads in the JVM adapter), `Main.kt` calling it, and `tools/BaselineDump.kt` (historical S0 tool). No JVM-only API remains in the pure renderer code (math/mesh/core/utility/scene/entity/constants/classifications/graphics).
  - Independent reviewer subagent found no blocking issues; low findings: recursive model scan fixed in `generateModelIndex`; the "classpath without generated index yields empty models" footgun is accepted/documented because all Gradle paths (`run`, `installDist`, jars, BaselineDump per its header) use `processResources` output containing the generated index; adding a probe fallback would hardcode names, which the plan forbids; unit tests for `parseOBJ` are deferred to S8 as planned.
- Deviations from the plan:
  - None of substance. `tools/BaselineDump.kt` was adapted outside the listed scope (rule 7) to call `JvmModelResources.registerAll()` at startup. `Matrix4.toString` was deleted (plan allowed delete if unused). JVM classpath reading lives in `jvmApp` in `renderer/platform/JvmModelResources.kt`; `ModelResources` itself has no platform API and moves to `shared` in S7.
- Open questions for the user: none
- Notes for the next session:
  - `ModelResources` (`renderer.platform`) and `Mesh3D.parseOBJ` are platform-neutral and ready to move to `shared` in S7. Keep `JvmModelResources` in `jvmApp` (it uses `getResourceAsStream` + `/models/index.txt`); S7's `Main`/`BaselineDump` should keep calling it before `Game` construction.
  - Any JVM invocation of the app/tools must include Gradle's processed resources (`jvmApp/build/resources/main`), not raw `src/main/resources`, because the generated `models/index.txt` only exists in the processed resources/jar.
  - `ModelResources` currently has no `clear()` reset; S8 tests will need to register/reset it explicitly (global mutable state rule 5).
  - `Mesh3D.parseOBJ(text, pos)` is ready for S8 unit tests (fan order, degenerate-face skip, normal computation). S8 golden harness/tools should call `JvmModelResources.registerAll()` (or register via `ModelResources`) before constructing `Game`.

## S7: Move pure code to shared (2026-12-22)
- Result: done
- Commits: `43d2cf3` `refactor: move platform-neutral core to shared`, followed by a `docs: record S7 shared move progress` commit (docs)
- Verified:
  - `git mv` moved all 32 platform-neutral files from `jvmApp/src/main/kotlin/renderer/` to `shared/src/commonMain/kotlin/renderer/` with 0 content changes: `classifications/*`, `constants/*`, `core/{Camera,Controller,Game,InputKey,Light}`, `entity/*`, `graphics/{Color,Painter}`, `math/*`, `mesh/*`, `scene/*`, `utility/*`, `platform/ModelResources.kt`. `jvmApp/src/main/kotlin/renderer/` now contains only `Main.kt`, `platform/JvmModelResources.kt`, and `window/{AwtInput,Canvas,Frame,SwingPainter}.kt`.
  - `jvmApp` and `webApp` already depended on `project(":shared")` from S1; no build-file change was needed. `shared` already declares `jvm()` and `js(IR) { browser(); binaries.library() }`.
  - `.\gradlew.bat :shared:compileKotlinJs :shared:compileKotlinJvm :jvmApp:clean :jvmApp:build` -> BUILD SUCCESSFUL. The JS compiler rejected nothing; no source fixes were required.
  - `.\gradlew.bat :webApp:compileKotlinJs` -> BUILD SUCCESSFUL. Full `.\gradlew.bat build :jvmApp:installDist` -> BUILD SUCCESSFUL (JVM + JS production webpack build).
  - `Get-ChildItem shared/src/commonMain -Recurse -Filter *.kt | Select-String "import java|import javax"` printed nothing. Reviewer audit confirmed moved files only import `renderer.*`, `kotlin.math.*`, `kotlin.random.Random`; no browser APIs, no `expect`/`actual`.
  - Parity vs pre-S7 HEAD `8d955c9` (temporary worktree, both builds, `tools/BaselineDump.kt` compiled with `kotlinc-jvm 2.3.21` and run in separate scratch dirs): `hashes.txt` (all 9 TestScene LIGHT/COLOR/SMOOTH) byte-identical, all 15 TestScene PNGs (5 modes x 3 poses) byte-identical, `motion.txt` byte-identical (`final_pos 0.0 20.0 -70.0`). SolarSystem captures differ only by known unseeded randomness.
  - App smoke test: `.\gradlew.bat :jvmApp:installDist` then launched `jvmApp\build\install\jvmApp\bin\jvmApp.bat`; stayed alive 6 s with empty stdout/stderr, then terminated.
  - Independent reviewer subagent found no significant issues.
- Deviations from the plan:
  - The S0 TestScene hashes/PNGs were already removed as historical in S4 (S2 scene cleanup), so "S0 hashes still match" was verified as pre-S7 vs post-S7 parity (all 9 hashes + 15 PNGs identical) and motion against `baseline/motion.txt`.
  - `shared/src/commonMain/kotlin/renderer/Hello.kt` was kept because `webApp/WebMain.kt` still calls `hello()` until S9 replaces it.
- Open questions for the user: none
- Notes for the next session:
  - Pure renderer code now lives in `shared/src/commonMain/kotlin/renderer/`; `jvmApp` retains only `Main.kt`, `platform/JvmModelResources.kt` (classpath reads + `/models/index.txt`) and `window/*` Swing/AWT adapters.
  - Model OBJ files remain at `jvmApp/src/main/resources/models/{low_poly_sphere,planet_ring,ship}.obj`; the generated index/pipeline stays in `jvmApp/build.gradle.kts`. S9 will choose the single shared location.
  - `ModelResources` is in `shared` (`renderer.platform`) and still has no `clear()`; S8 tests need explicit registration/reset.
  - `Game.update` still has the two-pass `updatables.forEach` (QUIRK Q1); S8 starts by removing it and doubling camera/sun/planet/ship rates per R11 before capturing new goldens.
  - No tests exist yet; S8 adds `commonTest`/`jvmTest` and moves or deletes `tools/BaselineDump.kt`.

### S7/S8 handoff decisions (user-confirmed, 2026-12-22)
- Scope: these decisions are for S8 (next session), not changes made in S7. S8 remains a separate session.
- User approved all S8 pre-harness recommendations from the S7 review:
  - Capture fresh TestScene golden hashes from the post-Q1-fix build into root `baseline/hashes.txt`; update `docs/BASELINE.md` (S0 TestScene hashes remain historical/unreproducible). Verify the placeholder sphere is visible in the chosen poses.
  - Delete `tools/BaselineDump.kt` in S8 (historical; imports jvmApp/AWT and cannot move into `shared/jvmTest`). Build the golden test with a `RecordingPainter` in `shared/jvmTest`.
  - Do not move OBJ files in S8; keep them at `jvmApp/src/main/resources/models/` until S9 chooses the single shared location. S8 `shared:jvmTest` loads the three OBJ files via a test-only helper (Gradle-provided path/system property) and registers them in `ModelResources` before constructing `Game()` (the `Game()` constructor builds `SolarSystemScene` and needs all three models).
  - Add `ModelResources.clear()` for test reset; include it in the global reset helper.
  - Add `kotlin("test")` to `shared` test source sets; pass baseline/model paths to the JVM test task; SHA-256 golden tests live in `jvmTest`, pure logic tests in `commonTest`.
  - Resolve QUIRK Q1 first in S8: single update pass and double camera/sun/planet/ship rates (including `SolarSystemScene`'s `pov.speed = 40.0 -> 80.0`, planet `revSpeed`/`rotSpeed`, sun `rotSpeed`, Ship `posFollow`/`rotFollow`/`effectFollow`; do not double amplitudes). Verify 40 x 25 ms W still ends at `final_pos 0.0 20.0 -70.0`.
  - Add `Rng` in commonMain and replace direct `Random` calls in `SolarSystemScene`, `Planet.orbitAngle` (`Planet.kt:14`), and `Mesh3D.varyShading` (`Mesh3D.kt:26`). Seed before constructing `Game`; restore `Random.Default` in test reset.
  - Global reset helper resets `Screen`, `Perspective.ASPECT_RATIO`, `RenderMode.current`, every mutable `Properties` field, `ZBuffer` (set viewport then `clear()`), `ModelResources`, and `Rng`; reset globals before constructing `Game`.
  - `RecordingPainter.presentFrame` must copy `pixels.copyOf()` and record raw `0xAARRGGBB` values (alpha 0 = empty; no background compositing).
  - Update `docs/BASELINE.md`/`docs/PROGRESS.md` for the new goldens and tool deletion.
- Dead-code policy (user request): remove code that is unused and confirmed never needed, rather than carrying it for the port. Decisions from the S7 dead-code audit:
  - `Properties.SMOOTH_SHADING` (`Properties.kt:14`): unused and has no effect; REMOVE in S8 (prefer a small separate `chore: remove unused SMOOTH_SHADING property` commit, or at least before writing the reset helper so it is not preserved there). Verify `git grep -n SMOOTH_SHADING` returns nothing.
  - `Color.DARK_GRAY`, `Color.RED`, `Color.BLUE`, `Color.PINK`: currently unused but are small palette/API constants added in S3; keep for now (not part of S8 removal) unless the user later confirms removal. Revisit at S16 cleanup if still unused.
  - `Light.createSpotLight` / `LightType.SPOT`: currently no callers after the S2 Flashlight removal, but spot-light support is an existing renderer feature and may be used by the upcoming showcase scene; KEEP (do not remove during the port).
  - `Drawable` / `Game.drawables`: intentionally retained per Appendix C Q2; KEEP.
  - `Hello.kt` in `shared`: keep until S9 replaces `WebMain.kt`, then remove in S9.
  - `Camera.reset()` not clearing `isMoving`/`isRotating`: existing behavior; do NOT change during the port. Tests should use a fresh `Game` or call `releaseAll()`.
- Suggested S8 commit order: (1) remove SMOOTH_SHADING (`chore`), (2) resolve Q1 (`refactor`), (3) add Rng + `ModelResources.clear()` (`refactor`), (4) add golden harness/unit tests/fresh baseline/delete `tools/BaselineDump.kt` (`test`), (5) docs update (`docs`).

## S8: Tests and golden harness (2026-12-23)
- Result: done
- Commits: `2500e3b` `chore: remove unused SMOOTH_SHADING property`, `47fda23` `refactor: fix double update loop and retune speeds`, `62b498f` `refactor: add Rng and ModelResources clear`, `531539e` `test: add unit tests and golden frame harness`, `adf10a4` `test: strengthen color mode and screen clip coverage`, followed by `docs: record S8 tests and golden harness progress` (all on `kmp-web`)
- Verified:
  - Removed `Properties.SMOOTH_SHADING` first (`git grep -n SMOOTH_SHADING` now only finds historical docs mentions; no code hits).
  - Resolved QUIRK Q1 per R11/user handoff: `Game.update` now runs `updatables.forEach` once; doubled per-second rates with amplitudes unchanged (`SolarSystemScene` `pov.speed` 40.0 -> 80.0, `sun.rotSpeed` -0.2 -> -0.4, planet `revSpeed`/`rotSpeed` values doubled, `Properties.DEFAULT_CAMERA_SPEED` 5.0 -> 10.0 and `DEFAULT_CAMERA_ROT_SPEED` 1.0 -> 2.0, `Ship.posFollow`/`rotFollow`/`effectFollow` 4/6/3 -> 8/12/6). Removed the `QUIRK Q1` comment. Motion baseline check: fresh `Game` (SolarSystem start `(0,20,-150)`, speed 80), press W, 40 x `update(25)` -> `(0.0, 20.0, -70.0)`, identical to `baseline/motion.txt`; `GameUpdateTest` also checks camera moves once per 25 ms update at speed 80 (2.0 per call), TestScene default speed 10/rotation 2 rad/s, and a counting `Updatable` is called once per update.
  - Added `shared/src/commonMain/kotlin/renderer/utility/Rng.kt` (`object Rng { var random: Random = Random.Default }`); replaced direct `Random` calls in `SolarSystemScene`, `Planet.orbitAngle`, `Mesh3D.varyShading`. Added `ModelResources.clear()`.
  - Test helper `resetGlobalState()` (commonTest `renderer.testutil.TestSupport`) resets `Screen`, `Perspective.ASPECT_RATIO`, `RenderMode.current`, all mutable `Properties` fields (to production defaults), `ModelResources`, `Rng` (to `Random.Default`) and `ZBuffer` (via `Screen` reset then `clear()`). `RecordingPainter` (commonTest `renderer.testutil`) copies `presentFrame`'s `IntArray` (`pixels.copyOf()`), records width/height and raw values (alpha 0 = empty, no compositing).
  - commonTest: `ObjParserTest` (triangle/normals, quad fan order, skipped degenerate face, `pos`, missing model), `MathTest` (`Vector3` dot/cross/length/normalize/lerp/rotate, `Matrix4` identity/rotation length/translation/multiplication), `ClipperTest` (depth and screen clip fully inside/outside/partly inside with normal, world and `w` attribute interpolation), `GameUpdateTest`, `RenderDeterminismTest` (same view twice via `RecordingPainter` gives identical hash/pixels; seeded `Rng` makes SolarSystem rendering identical across fresh games), `ColorModeRasterTest` (LIGHT uses `DEFAULT_FILL_COLOR` while COLOR uses the triangle/mesh colour, and `Projector.transform` carries the mesh colour). Common tests register inline cube OBJ texts for the three model names so they run without file IO on both targets.
  - jvmTest: `GoldenTest` renders `TestScene` at the three S0 poses for `LIGHT`, `COLOR`, `SMOOTH` through `RecordingPainter` and compares SHA-256 of raw pixels with `baseline/hashes.txt`; `motionBaselineMatchesBaselineFile` reads `baseline/motion.txt` `final_pos` and asserts `(0.0, 20.0, -70.0)`. `JvmTestSupport` loads the three real OBJ files from `jvmApp/src/main/resources/models`; `shared/build.gradle.kts` adds `implementation(kotlin("test"))` to `commonTest` and passes `test.models.dir` / `test.baseline.dir` system properties to the `jvmTest` task.
  - Fresh goldens: captured from the post-Q1-fix build into `baseline/hashes.txt` (9 entries, same naming/encoding as S0); `docs/BASELINE.md` updated with the S8 method, seed `Random(0)`, hashes note, pose visibility counts (sphere non-zero pixels: default 1355, left_overview 175, right_close 5501 at 640x360, all visible) and Q1 resolution note. `baseline/motion.txt` left byte-identical; `tools/BaselineDump.kt` deleted (`git rm`).
  - `.\gradlew.bat :shared:jvmTest` -> BUILD SUCCESSFUL, 25 tests (23 common + 2 jvm) passed. Sabotage check: swapped red/green channel shifts in `ZBuffer.shade`, reran `:shared:jvmTest` -> `GoldenTest.testSceneGoldenHashesMatchBaseline` FAILED; reverted (diff empty), reran -> BUILD SUCCESSFUL.
  - Independent reviewer subagent found no blocking issues and two low findings, both fixed in `adf10a4`: LIGHT-vs-COLOR goldens alone cannot distinguish the mesh-colour path, so `ColorModeRasterTest` was added; the screen-clip test now asserts interpolated normals, world attributes and `w` at cut points (using `Screen.WIDTH = 101`).
  - `.\gradlew.bat :shared:compileTestKotlinJs` -> BUILD SUCCESSFUL. `.\gradlew.bat :jvmApp:build` -> BUILD SUCCESSFUL.
- Deviations from the plan:
  - Per R11/user handoff, behavior changed in S8 (single update pass + doubled rates), overriding global rule 1 for this intended fix; camera `DEFAULT_CAMERA_SPEED`/`DEFAULT_CAMERA_ROT_SPEED` were doubled along with the explicitly enumerated rates to preserve apparent keyboard speed in all scenes. Ship smoothing has the accepted tiny per-step transient.
  - `Game.updatables` changed from `private val` to `internal val` so commonTest can add a counting `Updatable` without changing the public API or behavior.
  - `Rng` lives in `renderer.utility`.
  - Plan/golden notes still say 3 scenes / S0 goldens; only 2 scenes and the placeholder `TestScene` exist since S2, so goldens are freshly captured (S0 TestScene hashes remain historical at tag `jvm-baseline`).
- Open questions for the user: none
- Notes for the next session:
  - Test command: `.\gradlew.bat :shared:jvmTest` (and `.\gradlew.bat :shared:compileTestKotlinJs` to compile common tests for JS). `shared/build.gradle.kts` sets `test.models.dir` to `jvmApp/src/main/resources/models` and `test.baseline.dir` to `baseline`; if S9 moves the OBJ files to one shared location, update those properties and `JvmTestSupport` remains path-based.
  - OBJ files are still at `jvmApp/src/main/resources/models/{low_poly_sphere,planet_ring,ship}.obj` (S8 did not move them per handoff); `JvmModelResources`/generated `models/index.txt` unchanged.
  - `baseline/` contains `solar_start_*.png`, fresh `hashes.txt` (9 TestScene placeholder entries) and unchanged `motion.txt`; S0 TestScene PNGs and old hashes were already removed/historical.
  - `tools/BaselineDump.kt` no longer exists; golden/motion verification is in `shared/src/jvmTest`. `shared/src/commonTest/kotlin/renderer/testutil/` has reusable `RecordingPainter`, `resetGlobalState()`, `registerInlineModels()`; `shared/src/jvmTest` has `registerJvmModels()`, `readBaselineHashes()`, `sha256OfPixels()`.
  - `shared` still has `renderer.Hello.kt` used by `webApp` until S9 replaces it.
- Follow-up: `shared/src/jvmTest/kotlin/renderer/GoldenTest.kt` package corrected from `renderer.jvmtest` to `renderer` to match its path (helper imports now come from `renderer.jvmtest`); `.\gradlew.bat :shared:jvmTest` passed (25 tests).

## S9: Web scaffolding and asset pipeline (2026-12-23)
- Result: done
- Commits: `bef82de` `build: configure web app and model asset pipeline`, followed by a `docs: record S9 web asset pipeline progress` commit (all on `kmp-web`)
- Verified:
  - Single model location: `git mv` moved `low_poly_sphere.obj`, `planet_ring.obj`, `ship.obj` from `jvmApp/src/main/resources/models/` to `shared/src/commonMain/resources/models/` (100% renames; `models/index.txt` is generated, not checked in). `shared-jvm.jar` contains `models/*.obj` via KMP `jvmProcessResources`; `jvmApp`'s `generateModelIndex` now scans the shared folder and writes only `models/index.txt` into `jvmApp` resources (verified clean `jvmApp.jar` has `models/index.txt` only). `shared/build.gradle.kts` `test.models.dir` points at the shared folder; `JvmTestSupport` uses it.
  - `webApp/build.gradle.kts`: `js(IR)` + `browser()` + `binaries.executable()` + `outputFileName = "renderer.js"`; `syncWebModels` copies the real OBJ files and generates `models/index.txt` into `build/generated/webModels/models`, added as a `jsMain` resource directory, with `jsProcessResources`/`jsBrowser*` depending on it. `webApp/src/jsMain/resources/` has relative-URL `index.html` (canvas 640x360, loading/error/status elements) and `style.css`. `WebMain.kt` fetches `models/index.txt`, fetches all models in parallel with `Promise.all`, prints each parsed triangle count, registers them with `ModelResources`, then constructs `Game`; missing/failed fetches show the error element and hide loading. Removed unused `shared/src/commonMain/kotlin/renderer/Hello.kt` now that `WebMain.kt` replaced the hello-world.
  - `.\gradlew.bat clean :shared:jvmTest :shared:compileTestKotlinJs :jvmApp:build :jvmApp:installDist :webApp:jsBrowserDistribution` -> BUILD SUCCESSFUL; `:shared:jvmTest` 25 tests passed (0 failures), `compileTestKotlinJs` passed, distribution produced `index.html`, `renderer.js`, `renderer.js.map`, `style.css`, `models/index.txt`, and the three `.obj` files under `webApp/build/dist/js/productionExecutable/`.
  - `jsBrowserDevelopmentRun`: `http://127.0.0.1:8080/` returned 200; headless Chrome DOM showed loading hidden, error hidden, status `Loaded 3 models: low_poly_sphere.obj (80 triangles), planet_ring.obj (2304 triangles), ship.obj (98 triangles)`; console logged `Model low_poly_sphere.obj: 80 triangles`, `Model planet_ring.obj: 2304 triangles`, `Model ship.obj: 98 triangles`, `Game initialized with 3 models`.
  - Distribution under sub-path: copied `productionExecutable/*` to temp `/sub/`, served with Python `http.server`; headless Chrome loaded `http://127.0.0.1:8767/sub/` with the same status DOM and console triangle counts (no 404s).
  - Missing-assets error check: served dist without `models/`; DOM showed loading hidden and error `Failed to load models: Failed to fetch models/index.txt (HTTP 404)` (no blank page).
  - Desktop smoke test: launched `jvmApp\build\install\jvmApp\bin\jvmApp.bat` from `installDist`; stayed alive 6 s with empty stdout/stderr (models resolved from `shared-jvm.jar` + generated `index.txt`), then terminated.
- Deviations from the plan:
  - Added the Gradle `syncWebModels` copy/index task in `webApp` because Kotlin/JS does not include `shared/commonMain` resources in the distribution (explicitly allowed by plan S9 item 3). `webApp` `js(IR)` accepted by Kotlin 2.3.10.
  - Model `git mv` and updates to `jvmApp/build.gradle.kts`, `shared/build.gradle.kts`, `JvmTestSupport.kt` were necessary to implement the single-location decision; recorded in `docs/TOOLCHAIN.md`.
  - Removed `shared/src/commonMain/kotlin/renderer/Hello.kt` per the S7/S8 dead-code handoff note.
  - `WebMain.kt` walks `models/index.txt` (generated from the real files) before parallel fetching rather than hardcoding model names; `console` is declared as a small `external val console: dynamic` because Kotlin 2.3.10's stdlib DOM does not expose a global console directly.
- Open questions for the user: none
- Notes for the next session:
  - `shared/src/commonMain/resources/models/` is the single model location. JVM `generateModelIndex` and web `syncWebModels` both generate `models/index.txt` from the real file list. If OBJ files change, both tasks pick them up automatically.
  - Web `WebMain.kt` currently only loads/validates models, prints counts, initializes `Game`, and writes `status`; it does not render yet (S10 adds `CanvasPainter` and first frame in the existing `#canvas`).
  - `shared` no longer has `Hello.kt`; `webApp` has no hello-world references. `webApp` resources include `index.html`, `style.css`, and generated `models/` in dev and dist.
  - `shared/build.gradle.kts` `test.models.dir` now points to `shared/src/commonMain/resources/models`; S8 golden tests still pass. `tools/BaselineDump.kt` remains deleted.

## S10: Canvas backend and first frame (2026-12-24)
- Result: done
- Commits: `47559c9` `test: add fresh TestScene baseline PNGs`, `a10c39a` `feat(web): add Canvas 2D painter and first frame`, followed by `docs: record S10 Canvas backend progress` (all on `kmp-web`)
- Verified:
  - Added `webApp/src/jsMain/kotlin/renderer/web/CanvasPainter.kt` implementing `Painter` on Canvas 2D: `clear` fills/stores the opaque background; `fillTriangle`/`strokeTriangle` draw Canvas 2D paths with `lineWidth` and `ROUND` cap/join; `presentFrame` preallocates one `ImageData` (recreated only on size change), takes a `Uint32Array` view over its buffer and writes little-endian `ABGR` (`0xAABBGGRR` -> memory bytes R,G,B,A), with a per-byte fallback loop. Alpha-0 z-buffer pixels are written as the opaque background color from `clear`; `imageSmoothingEnabled` is false; conversion loops use `Int` only and allocate nothing per pixel.
  - Added `webApp/src/jsMain/kotlin/renderer/web/DevTools.kt`: `WEB_POSES` (same three poses/vectors as `GoldenTest`), `parseDevHash` (`mode` accepts names or keys 1-5, `pose` accepts 0-based indexes or names, `compare` trigger/URL), and `compareCanvasWithBaseline`/`compareRgbaPixels`, which load the baseline PNG through an `img` + offscreen canvas, read both RGBA arrays, and report differing pixel count/percent and maximum channel difference.
  - `WebMain.kt` now sets the fixed 640x360 canvas/viewport, advances a fresh `Game` from `SolarSystemScene` to `TestScene` via key 6 + `update(0)`, applies the selected pose and mode, renders one frame with `CanvasPainter`, updates status, and runs the comparison helper when requested. No rAF loop/input/resize yet (S11).
  - Fresh baseline PNGs (15 files, `baseline/test_<pose>_<mode>.png`): generated with a temporary JVM capture tool (not committed) using the current `SwingPainter` render path and the S8 golden sequence (`resetGlobalState`, `Rng.random = Random(0)`, real shared models, key 6 + `update(0)`, pose, mode, 640x360). All 15 are opaque 640x360 composited PNGs; a parallel raw-frame capture matched all 9 `baseline/hashes.txt` LIGHT/COLOR/SMOOTH hashes. `docs/BASELINE.md` records that these are fresh post-S2 placeholder captures, not the historical S0 teapot PNGs at tag `jvm-baseline`.
  - Web comparison harness: production distribution served with `python -m http.server`, `baseline/` copied alongside `index.html`, all 15 `#mode=1..5&pose=0..2&compare=1` combinations run in headless Chrome via Node CDP. All 15 logged `Comparison test_<pose>_<mode>: ...` status lines with zero console/page errors (apart from an unrelated `/favicon.ico` 404 in one run). Table values are `differing pixels / 230400 (percent)`; LIGHT/COLOR/SMOOTH had max channel difference `0`, WIREFRAME/SOLID had max channel difference `255`:

    | Pose | LIGHT | COLOR | SMOOTH | WIREFRAME | SOLID |
    |---|---|---|---|---|---|
    | `default` | 0 / 230400 (0%) | 0 / 230400 (0%) | 0 / 230400 (0%) | 1196 / 230400 (0.519%) | 924 / 230400 (0.401%) |
    | `left_overview` | 0 / 230400 (0%) | 0 / 230400 (0%) | 0 / 230400 (0%) | 217 / 230400 (0.094%) | 215 / 230400 (0.093%) |
    | `right_close` | 0 / 230400 (0%) | 0 / 230400 (0%) | 0 / 230400 (0%) | 3365 / 230400 (1.46%) | 2137 / 230400 (0.927%) |

  - LIGHT/COLOR/SMOOTH are exact matches on all three poses (0 differing pixels, max channel difference 0). WIREFRAME/SOLID are visually equivalent to the baseline PNGs (checked rendered frames); their differences are confined to the rendered sphere's edge/outline bounding boxes (`default` x476-527 y161-198, `left_overview` x355-372 y165-181, `right_close` x508-618 y159-227) and come from Canvas 2D anti-aliased fill/stroke coverage vs JVM `SwingPainter`'s AWT anti-aliasing-off rasterization. Interior/non-stroke pixels match; `right_close` has the most edge pixels because the sphere is largest there. This explains the >0.1% values for WIREFRAME/SOLID; the strict >0.1% LIGHT/COLOR/SMOOTH acceptance clause is met exactly at 0%.
  - Forced the per-byte fallback (`CanvasPainter(canvas, useWordFastPath = false)`) and re-ran all 15 comparisons: identical counts/results to the fast path (then restored default fast path). The fallback assigns through a `dynamic` view of `Uint8ClampedArray` because Kotlin's typed setter takes a signed `Byte` and `Uint8ClampedArray` clamps negative bytes to 0.
  - `.\gradlew.bat :shared:jvmTest --rerun-tasks` -> BUILD SUCCESSFUL, 25 tests, 0 failures/errors/skipped. `.\gradlew.bat :shared:compileTestKotlinJs` -> BUILD SUCCESSFUL. `.\gradlew.bat :jvmApp:build :jvmApp:installDist` -> BUILD SUCCESSFUL. `.\gradlew.bat :webApp:jsBrowserDistribution` -> BUILD SUCCESSFUL; dist contains `index.html`, `style.css`, `renderer.js`, `renderer.js.map`, `models/index.txt` and the 3 OBJ files.
  - `.\gradlew.bat :webApp:jsBrowserDevelopmentRun` -> served `http://127.0.0.1:8080/`; CDP smoke at `#mode=3&pose=1` reached status `Loaded 3 models: ... | Rendered TestScene with LIGHT (pose: left_overview)`, with loading/error hidden, canvas 640x360, and `nonBlack = 175` matching the JVM `left_overview` LIGHT sphere pixel count. Only console message was the unrelated `/favicon.ico` 404; no page exceptions. Server stopped and port 8080 closed afterwards.
  - Desktop smoke: launched `jvmApp\build\install\jvmApp\bin\jvmApp.bat`; stayed alive 6 s with empty stdout/stderr, then terminated.
  - Independent reviewer subagent reviewed the staged S10 diff and found no correctness, regression, edge-case, or contract issues.
- Deviations from the plan:
  - S10 inputs specified `baseline/` PNGs from S0, but the S0 TestScene PNGs were the old teapot/flashlight captures and had been removed as historical in S4. Generated fresh post-S2 placeholder `TestScene` PNGs from the current JVM build (15 files) and recorded the decision in `docs/BASELINE.md`; the historical S0 PNGs remain only at tag `jvm-baseline`.
  - The dev hash additionally accepts mode/pose names and `#compare=<url>`; `#compare` or `#compare=1` resolves `baseline/test_<pose>_<mode>.png`. The comparison helper needs `baseline/` served next to the web app (only the production comparison harness copied it); `jsBrowserDevelopmentRun` serves the app without that folder.
  - Added `useWordFastPath` constructor flag (default `true`) so the per-byte fallback could be tested without changing pixel output.
  - `shared/commonMain` and all renderer output behavior are untouched; the existing `style.css` already had `image-rendering: pixelated` for CSS scaling, so no CSS change was needed.
- Open questions for the user: none
- Notes for the next session:
  - `CanvasPainter` caches `ImageData`/`Uint32Array` and handles size changes, so it is reusable for S11 resize. `clear` uses the canvas's current `width`/`height`; S11 must update `canvas.width`/`canvas.height` and `game.setViewport(w, h)` together before rendering.
  - `WebMain.kt` currently renders one frame only. S11 still needs the `requestAnimationFrame` loop, `WebInput`, loop timing (clamp 100 ms), scene/mode switching behavior, and blur/releaseAll handling; keep the dev hash/comparison path dev-only or optional.
  - Baseline comparison assets: `baseline/test_<pose>_<mode>.png` (fresh, 15 files), `baseline/solar_start_*.png`, `baseline/hashes.txt` and `baseline/motion.txt`. To run the comparison helper manually, serve a production distribution with `baseline/` copied beside `index.html` and open `#mode=3&pose=1&compare=1` (or use explicit `compare=<url>`). The dev hash pose names and vectors match `shared/src/jvmTest/kotlin/renderer/GoldenTest.kt`.
  - Existing JVM parity and the 25-test suite remain the regression check; no web tests were added (S10 acceptance is the browser comparison harness).

## S11: Game loop, input, switching, resize (2026-12-24)
- Result: done
- Commits: `1e20e5d` `feat(web): game loop, input, scene switching, resize`, followed by a `docs: record S11 game loop progress` commit (both on `kmp-web`)
- Verified:
  - Added `webApp/src/jsMain/kotlin/renderer/web/WebLoop.kt`: `requestAnimationFrame` loop with elapsed `Int` ms from the rAF `Double` timestamp, clamped to `0..100` (`MAX_ELAPSED_MS = 100`), `game.update(elapsed)` then `game.render(painter)`; first frame after launch/resume uses elapsed 0; pending frame is cancelled and loop pauses while `document.hidden`, resumes on visible; `game.releaseAll()` on visibility loss; viewport updated on `resize` (not per frame) and on per-frame `devicePixelRatio` change; `game.setViewport(w, h)` only when internal size changes.
  - Resolution policy (`computeViewportSize`): follows CSS canvas size x `devicePixelRatio` up to `PIXEL_BUDGET = 500_000` pixels, uniformly scaled down (aspect ratio preserved), e.g. 640x360 CSS at DPR 1 -> 640x360, 500px viewport -> 468x263, DPR 2 -> 942x530 (499,260 px).
  - Added `webApp/src/jsMain/kotlin/renderer/web/WebInput.kt`: `KeyboardEvent.code` mapping for `KeyW/A/S/D`, `Space`, `ShiftLeft/ShiftRight`, `Arrow*`, `KeyQ/E`, `Digit1..Digit6`; `preventDefault()` on mapped keydown/keyup; listeners on `window`; `blur` calls `game.releaseAll()`.
  - `WebMain.kt`: default startup is now `SolarSystemScene` with the live loop (desktop parity; S10 had a single fixed TestScene frame). S10 dev hash/compare path retained: `#pose` or `#compare` selects the placeholder TestScene and applies the pose, `#compare` runs the baseline PNG comparison, `#mode` alone sets the mode on the startup scene. Status text reflects startup/harness scene.
  - `DevTools.kt`: added `poseSpecified` to `DevHashOptions` so `pose` triggers the TestScene harness; KDoc updated.
  - `.\gradlew.bat :webApp:jsBrowserDistribution` -> BUILD SUCCESSFUL. `.\gradlew.bat :shared:jvmTest --rerun-tasks` -> BUILD SUCCESSFUL (25 tests, 0 failures, 0 errors). `.\gradlew.bat :shared:compileTestKotlinJs :jvmApp:build :jvmApp:installDist` -> BUILD SUCCESSFUL.
  - Desktop smoke: launched `jvmApp\build\install\jvmApp\bin\jvmApp.bat`; stayed alive 6 s with empty stdout/stderr, then terminated.
  - Headless Chrome 159 functional harness (production distribution served with `python -m http.server` + baseline folder, Node CDP): 55/55 checks passed:
    - Startup `SolarSystemScene`/`SOLID` 640x360; rAF loop animates; 12 camera keys each move the TestScene camera on hold and stop on release.
    - All 18 game key codes mapped and `preventDefault()`ed; unmapped `KeyZ` not prevented. On a scrollable 250px viewport, `Space` and `ArrowDown` left `scrollY = 0` while unmapped `PageDown` scrolled 194px.
    - `Digit1..5` outputs match fresh `#mode=1..5` TestScene frames; `WIREFRAME`/`SOLID`/`LIGHT` distinct; SolarSystem all 5 modes render non-empty distinct frames.
    - `Digit6` switches SolarSystem -> TestScene matching the TestScene default-pose frame (then static) and back to animated SolarSystem; current mode (`LIGHT`) persists across scene switch.
    - Resize: 500x700 viewport DPR1 -> 468x263 internal; loop continues; DPR2 at 640 CSS -> 942x530 <= 500k budget; aspect ratio ~1.777; resize back restores 640x360. DPR change without resize event detected on next frame.
    - Tab switch away/back (second CDP target): frame unchanged for 500 ms while hidden, animates again after return. Synthetic `blur` while holding W stopped the camera; re-press worked; tab switch while holding W left no stuck key after return.
    - All 15 TestScene baseline comparisons (`#mode=1..5&pose=0..2&compare=1`) matched the S10 table (LIGHT/COLOR/SMOOTH 0 differing pixels/max channel diff 0; WIREFRAME/SOLID counts identical).
    - Zero console/network errors across the functional suite excluding the known unrelated `/favicon.ico` 404.
  - 5-minute soak (300 s, 931 interaction steps: mode keys, camera key pulses, scene switches, resize toggles every ~30 s, tab switch away/back every ~minute): 0 errors, 0 warnings.
  - Independent reviewer subagent found no correctness, regression, edge-case, or contract issues.
- Deviations from the plan:
  - Acceptance says "3 scenes times 5 modes"; per S2 cleanup (global rule 10) only `SolarSystemScene` and `TestScene` exist. SolarSystem was verified on a live page with keys 1-5; TestScene was verified across all 5 modes x 3 poses via the 15 baseline comparisons.
  - Default startup changed from S10's fixed TestScene frame to `SolarSystemScene` with the live loop for desktop parity; the S10 comparison behavior is preserved through `#pose`/`#compare`.
  - Headless Chrome does not emit a `window` blur event when switching tabs (only `visibilitychange` to hidden); `blur` releaseAll was verified with a dispatched `blur` event, and tab-switch stuck-key safety via the visibility-hidden `releaseAll` path.
  - DPR changes alone do not dispatch `resize` in headless Chrome, so the loop also checks `devicePixelRatio` per frame (value compare only; `setViewport` still only on actual size change).
  - `/favicon.ico` 404 remains and is excluded from the console-error check (same as S10; favicon/polish is S16).
- Open questions for the user: none
- Notes for the next session:
  - Web files now: `webApp/src/jsMain/kotlin/renderer/web/{WebMain, WebInput, WebLoop, CanvasPainter, DevTools}.kt`. `WebMain` attaches `WebInput`, starts `WebLoop`, defaults to `SolarSystemScene`; `#pose` or `#compare` keeps the TestScene baseline harness working.
  - `WebLoop.kt` owns loop timing (`MAX_ELAPSED_MS = 100`), resize/DPR handling and `PIXEL_BUDGET = 500_000`; `CanvasPainter` still caches its `ImageData` and recreates it automatically when the canvas size changes. No per-frame DOM writes or `setViewport` calls unless size/DPR changes.
  - S12 performance can build on this loop: SMOOTH at 640x360 runs on every rAF with no throttling; `?fps`/dev overlay and measurement are still to be added. S13 overlay should keep key handling on `window` and can use the existing `#status` only as initial text (currently set once at load / by the dev comparison).
  - No shared/JVM code changed in S11; the 25 JVM tests remain the regression check. The `s11-functional.js` and `s11-soak.js` scripts lived in the temp folder only (not committed).

## S12 pre-decisions (locked before S12 starts, 2026-12-24)
These decisions were agreed with the user in a separate chat. Read this section before starting S12 (Performance) on `kmp-web`; where it is more specific than the plan's S12 block, follow this section and record the deviation in the S12 entry. No S12 code has been started yet.

- **Acceptance resolution:** target 30 fps in SMOOTH mode at the default `640x360` CSS size and DPR 1 (`230,400` pixels). The existing `PIXEL_BUDGET = 500_000` is only the maximum resize/DPR cap, not the acceptance target.
- **960x540 handling:** measure the current 500k-capped result (`~942x530`) and label it "960x540 CSS / 500k-capped". Do not raise the budget for an uncapped diagnostic and do not skip the measurement.
- **30 fps definition:** steady-state average >= 30 fps after warm-up; report p95 and worst frame time as diagnostics. Suggested protocol: Chrome, 1000x800 viewport, DPR 1, fixed pose, 2 s warm-up, 10 s sample, 3 runs; record the machine/conditions. Warm-up frames and startup are excluded from the average. The throttled-CPU run is informational only and not an acceptance gate.
- **Scene scope:** measure and report `SolarSystemScene` only. Do not benchmark `TestScene` and do not recreate `MountainsScene` despite the plan's older S12 wording (only `SolarSystemScene` and `TestScene` exist after S2; record this deviation).
- **Optimization boundary:** make web-only changes first (`CanvasPainter`, `WebLoop`). Modify shared renderer code only if measurements prove it is necessary; any shared change must keep `:shared:jvmTest` (25 tests) passing and JVM/golden output unchanged. Prioritize SMOOTH mode; defer or skip WIREFRAME/SOLID Canvas 2D batching if SMOOTH already meets the target.
- **Timebox / stop rule:** one measurement pass plus the plan's ordered fixes (pixel budget cap; typed-array blit fast path; Canvas 2D batching for WIREFRAME/SOLID if needed; allocation audit and pooling only where measurements show real GC pauses), re-measuring after each change, then stop and report.
- **Fallback if still below 30 fps:** lower the default pixel budget/resolution and document the chosen resolution and trade-off in `docs/PERFORMANCE.md`; this is a valid accepted outcome. Do not escalate to Web Workers, OffscreenCanvas or Wasm in S12 (out of scope / post-v1 backlog).
- **Evidence and infrastructure:** add only a minimal dev-only `?fps` overlay and `docs/PERFORMANCE.md`; no CI performance gate. Polished overlay UI and the optional FPS toggle remain S13 work.
- **Commit:** expected S12 commit per Appendix F is `perf: tune web rendering performance` on `kmp-web`.
- **Open questions:** none for S12.

## S12: Performance (2026-12-24)
- Result: done
- Commits: `5ccae69` `perf: tune web rendering performance`, followed by a `docs: record S12 performance progress` commit (all on `kmp-web`)
- Verified:
  - Acceptable target met: `SolarSystemScene` `SMOOTH` at 640x360 CSS / DPR 1 measured in headless Chrome 159.0.8154.113 (1000x800 viewport, DPR 1, fixed default pose, 2 s warm-up, 10 s rAF timestamp sample, 3 fresh-navigation runs) with the dev `?fps` overlay: final runs 39.47, 41.83, 51.09 fps (avg frame 25.337, 23.905, 19.574 ms; p95 all 33.4 ms; worst 66.5, 66.6, 50.0 ms), average **44.13 fps**. Baseline S11 renderer + overlay was 15.48, 13.83, 14.18 fps (avg **14.50 fps**; avg frame 64.608, 72.300, 70.509 ms; p95 83.4-83.5 ms; worst 100-133.4 ms). Details, environment, and GC/profile audit are in `docs/PERFORMANCE.md`.
  - 960x540 CSS / 500k-capped (internal 942x530, 499,260 px): final runs 38.70, 36.06, 37.24 fps (avg **37.33 fps**); baseline runs 14.25, 14.68, 14.36 fps (avg 14.43 fps). No budget raise or uncapped diagnostic, per pre-decisions.
  - Throttled CPU (CDP `Emulation.setCPUThrottlingRate` rate 4, 640x360, informational): 6.94, 6.11, 6.62 fps (avg 6.56 fps).
  - Dev-only `?fps` overlay added in `webApp/src/jsMain/kotlin/renderer/web/PerfOverlay.kt` + hidden `#fps-overlay` in `index.html`/`style.css`, wired in `WebMain`/`WebLoop`; updates at most every 500 ms with fps/frame avg-max/work avg, resets on visibility change, and does no per-frame DOM write or clock call when absent. Browser smoke: without `?fps` hidden=true/text empty (even with other query params); with `?fps` visible/updating; `?fps` + `#mode=3&pose=1&compare=1` still reports `0 / 230400 pixels differ (0%), max channel difference 0`; 0 console errors.
  - Allocation/range audit applied to shared `Projector.kt`, `Clipper.kt`, `Game.kt` after the S11 profile (geometry pipeline dominant; GC ~6.1% of a 5 s sample; heap grew ~50 -> ~79 MB across runs; script ~1000 ms/s). `Projector` inlines point/normal/centroid/rotate math and streams into pre-sized lists; `Clipper` caches screen planes keyed on `Screen.WIDTH/HEIGHT`, reuses current/next buffers and writes clipped triangles directly; `Game.render` reuses an `allTris` list. Arithmetic/clipping order/edge cases preserved.
  - `.\gradlew.bat :shared:jvmTest --rerun-tasks` -> BUILD SUCCESSFUL, **25 tests**, 0 failures/errors/skipped (includes `GoldenTest` TestScene LIGHT/COLOR/SMOOTH hashes at 3 poses and motion baseline; JVM/golden output unchanged).
  - `.\gradlew.bat :shared:compileTestKotlinJs :jvmApp:build :jvmApp:installDist` -> BUILD SUCCESSFUL. `.\gradlew.bat :webApp:jsBrowserDistribution` -> BUILD SUCCESSFUL.
  - Headless Chrome S11 functional suite re-run on final production dist: **55/55 checks passed**, all 15 TestScene baseline comparisons match the S10 table, 0 console/network errors excluding known `/favicon.ico`.
  - Desktop smoke: `jvmApp\build\install\jvmApp\bin\jvmApp.bat` alive after 6 s with empty stdout/stderr, then terminated.
  - Independent reviewer subagent: no Critical/High findings; Medium (no committed unit tests for overlay logic because `webApp` has no test target) and two Low notes (Clipper screen-plane cache is revalidated by size on every use so cannot go stale; `projectPoint` retains original `1.0/w` precondition of depth-clipped triangles) were reviewed; left unchanged deliberately to keep S12 minimal and preserve behavior.
- Deviations from the plan:
  - Scene scope follows the locked pre-decisions: measured `SolarSystemScene` only; did not benchmark `TestScene` or recreate `MountainsScene` (older plan wording mentions both/MountainsScene and 3 scenes; only `SolarSystemScene` and placeholder `TestScene` exist after S2).
  - 960x540 CSS is reported as "960x540 CSS / 500k-capped" at internal 942x530 per pre-decisions; no pixel-budget increase/uncapped diagnostic.
  - Pixel budget cap (`PIXEL_BUDGET = 500_000`) and `CanvasPainter` typed-array blit fast path already existed from S11; verified here rather than re-implemented, so there were no separate intermediate measurements for them. The only new runtime perf change after the overlay baseline was the shared allocation/range audit, measured as one logical change; profile justified shared edits under the pre-decisions.
  - WIREFRAME/SOLID Canvas 2D path batching and further object pooling were deferred/skipped because SMOOTH met the >= 30 fps target under the S12 stop rule. No Web Workers/OffscreenCanvas/Wasm. Perf measurements are from headless Chrome with software rendering; throttled-CPU run informational only.
  - Added only the minimal `?fps` overlay and `docs/PERFORMANCE.md`; no CI perf gate and no polished overlay UI (remains S13). `webApp` has no committed unit tests for `PerfOverlay` (its JS test target is unconfigured; verification was via browser smoke/perf harness).
- Open questions for the user: none
- Notes for the next session:
  - `docs/PERFORMANCE.md` holds baseline/final/per-change tables, protocol/environment, 960-capped and throttled results, audit rationale, and deviations. Default web viewport/budget are unchanged (640x360 CSS, `PIXEL_BUDGET = 500_000`); 960x540 CSS caps to 942x530. No resolution fallback was needed.
  - Web files now include `webApp/src/jsMain/kotlin/renderer/web/PerfOverlay.kt`; `WebMain` creates it only when `window.location.search` has `?fps`, passes it to `WebLoop`. `PerfOverlay` updates at most every 500 ms (FPS, frame avg/max, work avg) and resets on visibility change. S13 overlay polish should keep `#fps-overlay` hidden by default and preserve `?fps` behavior; `?fps` does not affect `#mode/#pose/#compare` parsing.
  - Shared changes are in `Projector.kt` (inline arithmetic + pre-sized lists), `Clipper.kt` (cached screen planes keyed on Screen size, reusable clip buffers, direct output), and `Game.kt` (reusable `allTris`). Keep `:shared:jvmTest` (25 tests incl. golden hashes) as the regression check. `Projector.project` expects depth-clipped input (view z/w non-zero); public `Clipper.depthClip`/`screenClip` wrappers remain.
  - Temp-only scripts (not committed): `s12-perf.js` (CDP perf harness with `--css-width/--throttle/--runs/--search`), `s12-profile.js` (sampling profile), `s12-overlay-smoke.js`. Baseline/final logs live in the temp opencode folder.

## S13 pre-decisions (locked before S13 starts, 2026-12-24)
These decisions were agreed with the user before S13 (Overlay UI) starts. Follow this section together with the S13 plan block; where this section is more specific, follow it and record any further deviation in the S13 entry. No S13 code has been started yet.

- **Canvas size / resolution policy (Option A):** treat the S13 responsive layout as the place to enlarge the canvas. Use responsive CSS for a 16:9 canvas that fits available viewport width/height, capped at about **960 CSS px wide** (up from the current fixed 640px maximum), so controls remain visible without scrolling on a typical 1000x800 desktop. Keep the existing `WebLoop` policy: backing store = CSS size × real `devicePixelRatio`, uniformly scaled down to `PIXEL_BUDGET = 500_000` pixels. At 960x540 CSS / DPR 1 this gives internal **942x530** (499,260 px), which S12 measured at ~37.3 fps average in SMOOTH. Do not add an artificial render-scale/DPR multiplier, do not force a fixed DPR, and do not keep a fixed 640x360 backing while upscaling display (Option B was rejected).
- **Layout:** canvas centered/first; compact controls panel **below the canvas** and outside it (mode buttons, scene selector, controls legend, loading/error/status), wrapping on narrow/phone screens per the S13 plan. Controls must not steal keyboard input; keyboard shortcuts and UI buttons should share the same small `Game` API where applicable.
- **FPS toggle:** include a compact FPS toggle in the S13 controls panel. Default off unless `?fps` is present in the URL; toggling shows/hides the existing `#fps-overlay` without reloading. Keep `?fps` URL behavior and the hidden-by-default/no-DOM-write-when-off behavior; disabling should avoid per-frame overlay clock/work overhead. Polished presentation is in scope; no CI performance gate.
- **Dev harness compatibility:** whenever `#pose` or `#compare` activates the S10/S11 TestScene baseline harness, pin rendering to **640x360 CSS/internal** so all 15 existing baseline PNG comparisons remain exact. Normal live mode uses the responsive desktop/phone layout. Keep `#mode`, `#pose`, `#compare`, and `?fps` parsing working independently.
- **Performance follow-up:** keep the `>= 30 fps` SMOOTH target at the new desktop default canvas; S12 already measured the 960x540 CSS / 500k-capped config at ~37.3 fps, so after S13 layout/API changes run a quick SMOOTH check at the new default and only re-run broader measurements if it regresses materially. Update `docs/PERFORMANCE.md` to note the changed default presentation/canvas ceiling and reference the 960-capped results; no full S12 matrix or CI perf gate is required.
- **Scope boundary:** S13 remains the overlay UI, responsive canvas/layout, FPS toggle, and small `Game` API. Do not add touch controls (S14), deployment/CI (S15), README polish (S16), or shared renderer behavior changes unless strictly required; keep `:shared:jvmTest` (25 tests) passing if shared code is touched.
- **Open questions:** none for S13.
