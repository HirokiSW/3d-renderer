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
