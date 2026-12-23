package renderer

import renderer.constants.RenderMode
import renderer.core.Camera
import renderer.core.Game
import renderer.core.InputKey
import renderer.jvmtest.JvmTestPaths
import renderer.jvmtest.readBaselineHashes
import renderer.jvmtest.registerJvmModels
import renderer.jvmtest.sha256OfPixels
import renderer.math.Vector3
import renderer.testutil.RecordingPainter
import renderer.testutil.resetGlobalState
import renderer.utility.Rng
import java.io.File
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

private class Pose(
    val name: String,
    val pos: Vector3,
    val forward: Vector3,
    val right: Vector3,
    val up: Vector3
)

private fun poseLookingAt(name: String, pos: Vector3, target: Vector3): Pose {
    val forward = (target - pos).normalize()
    val right = Vector3.worldUp().cross(forward).normalize()
    val up = forward.cross(right).normalize()
    return Pose(name, pos, forward, right, up)
}

private val POSES = listOf(
    Pose(
        "default",
        Vector3(0.0, 0.0, 0.0),
        Vector3.worldForward(),
        Vector3.worldRight(),
        Vector3.worldUp()
    ),
    poseLookingAt(
        "left_overview",
        Vector3(-8.0, 4.0, -6.0),
        Vector3(3.0, 0.0, 10.0)
    ),
    poseLookingAt(
        "right_close",
        Vector3(6.0, 1.0, 2.0),
        Vector3(2.0, 0.0, 10.0)
    )
)

class GoldenTest {
    @Test
    fun testSceneGoldenHashesMatchBaseline() {
        val baseline = readBaselineHashes()
        val modes = listOf(RenderMode.LIGHT, RenderMode.COLOR, RenderMode.SMOOTH)
        var checked = 0
        for (pose in POSES) {
            for (mode in modes) {
                val frame = renderTestScene(pose, mode)
                assertEquals(WIDTH * HEIGHT, frame.size)
                assertTrue(frame.any { it != 0 }, "Expected non-empty TestScene frame for ${pose.name} ${mode.name}")

                val key = "test_${pose.name}_${mode.name.lowercase()}"
                val expected = baseline[key] ?: error("Missing baseline hash entry for $key")
                assertEquals(expected, sha256OfPixels(frame), "Golden hash mismatch for $key")
                checked++
            }
        }
        assertEquals(POSES.size * modes.size, checked)
    }

    @Test
    fun motionBaselineMatchesBaselineFile() {
        resetGlobalState()
        Rng.random = Random(0)
        registerJvmModels()
        val game = Game()
        assertEquals(80.0, game.pov.speed)
        assertEquals(0.0, game.pov.pos.x)
        assertEquals(20.0, game.pov.pos.y)
        assertEquals(-150.0, game.pov.pos.z)

        game.press(InputKey.W)
        repeat(40) { game.update(25) }
        game.release(InputKey.W)

        val motionFile = File(JvmTestPaths.baselineDir, "motion.txt")
        assertTrue(motionFile.isFile, "Missing motion baseline: ${motionFile.absolutePath}")
        val finalLine = motionFile.readLines(Charsets.UTF_8)
            .map { it.trim() }
            .firstOrNull { it.startsWith("final_pos ") }
            ?: error("motion.txt has no final_pos line")
        val parts = finalLine.removePrefix("final_pos ").trim().split(Regex("\\s+"))
        assertEquals(3, parts.size)
        assertEquals(parts[0].toDouble(), game.pov.pos.x, 1e-9)
        assertEquals(parts[1].toDouble(), game.pov.pos.y, 1e-9)
        assertEquals(parts[2].toDouble(), game.pov.pos.z, 1e-9)
        assertEquals(0.0, game.pov.pos.x, 1e-9)
        assertEquals(20.0, game.pov.pos.y, 1e-9)
        assertEquals(-70.0, game.pov.pos.z, 1e-9)
    }

    companion object {
        const val WIDTH = 640
        const val HEIGHT = 360
    }
}

private fun renderTestScene(pose: Pose, mode: RenderMode): IntArray {
    resetGlobalState()
    Rng.random = Random(0)
    registerJvmModels()
    val game = Game()
    game.setViewport(GoldenTest.WIDTH, GoldenTest.HEIGHT)
    // Fresh Game starts on SolarSystemScene; key 6 advances to TestScene on update.
    game.press(InputKey.NUM_6)
    game.update(0)
    game.release(InputKey.NUM_6)
    applyPose(game.pov, pose)
    RenderMode.switchTo(mode)
    val painter = RecordingPainter()
    game.render(painter)
    return requireNotNull(painter.lastFrame) { "Render did not present a frame" }
}

private fun applyPose(pov: Camera, pose: Pose) {
    pov.reset()
    pov.pos = pose.pos
    pov.forward = pose.forward
    pov.right = pose.right
    pov.up = pose.up
}
