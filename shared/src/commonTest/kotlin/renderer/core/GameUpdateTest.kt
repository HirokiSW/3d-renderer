package renderer.core

import renderer.classifications.Updatable
import renderer.constants.RenderMode
import renderer.testutil.registerInlineModels
import renderer.testutil.resetGlobalState
import renderer.utility.Rng
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GameUpdateTest {
    @BeforeTest
    fun setUp() {
        resetGlobalState()
        registerInlineModels()
        Rng.random = Random(2026)
    }

    @AfterTest
    fun tearDown() = resetGlobalState()

    @Test
    fun eachUpdatableIsUpdatedExactlyOncePerUpdate() {
        val game = Game()
        var calls = 0
        var lastElapsed = -1
        val counter = object : Updatable {
            override fun updateObject(timeElapsedInMillis: Int) {
                calls++
                lastElapsed = timeElapsedInMillis
            }
        }
        game.updatables.add(counter)

        game.update(25)
        assertEquals(1, calls)
        assertEquals(25, lastElapsed)

        game.update(25)
        assertEquals(2, calls)
        assertEquals(25, lastElapsed)
    }

    @Test
    fun cameraMovesOncePerUpdateAtSceneSpeed() {
        val game = Game()
        assertEquals(80.0, game.pov.speed)
        assertEquals(0.0, game.pov.pos.x)
        assertEquals(20.0, game.pov.pos.y)
        assertEquals(-150.0, game.pov.pos.z)

        game.press(InputKey.W)
        game.update(25)
        // One pass: 80.0 * 0.025 = 2.0 (the old double pass gave 4.0).
        assertNear(-148.0, game.pov.pos.z)
        game.update(25)
        assertNear(-146.0, game.pov.pos.z)
        game.release(InputKey.W)
        game.update(25)
        assertNear(-146.0, game.pov.pos.z)
    }

    @Test
    fun testSceneCameraUsesDefaultSpeedAndRotationPerUpdate() {
        val game = Game()
        // Switch to TestScene (key 6 is handled at the start of update).
        game.press(InputKey.NUM_6)
        game.update(0)
        game.release(InputKey.NUM_6)
        assertEquals(0.0, game.pov.pos.z)
        assertEquals(10.0, game.pov.speed)
        assertEquals(2.0, game.pov.rotSpeed)

        game.press(InputKey.W)
        game.update(25)
        assertNear(0.25, game.pov.pos.z)
        game.release(InputKey.W)

        game.press(InputKey.RIGHT)
        game.update(1000)
        assertNear(sin(2.0), game.pov.forward.x)
        assertNear(0.0, game.pov.forward.y)
        assertNear(cos(2.0), game.pov.forward.z)
        game.release(InputKey.RIGHT)
    }

    @Test
    fun motionBaselineHoldWFor40UpdatesOf25ms() {
        val game = Game()
        assertEquals(0.0, game.pov.pos.x)
        assertEquals(20.0, game.pov.pos.y)
        assertEquals(-150.0, game.pov.pos.z)

        game.press(InputKey.W)
        repeat(40) { game.update(25) }
        game.release(InputKey.W)

        assertNear(0.0, game.pov.pos.x)
        assertNear(20.0, game.pov.pos.y)
        assertNear(-70.0, game.pov.pos.z)
    }

    @Test
    fun sceneApiSelectsSceneAndReportsNames() {
        val game = Game()
        assertEquals(listOf("SolarSystemScene", "TestScene"), game.sceneNames)
        assertEquals(0, game.currentSceneIndex)
        assertEquals(80.0, game.pov.speed)
        assertEquals(-150.0, game.pov.pos.z)

        game.selectScene(1)
        assertEquals(1, game.currentSceneIndex)
        assertEquals(10.0, game.pov.speed)
        assertEquals(0.0, game.pov.pos.z)

        game.selectScene(5)
        game.selectScene(-1)
        assertEquals(1, game.currentSceneIndex)

        game.selectScene(0)
        assertEquals(0, game.currentSceneIndex)
        assertEquals(80.0, game.pov.speed)
        assertEquals(-150.0, game.pov.pos.z)
    }

    @Test
    fun renderModeApiAndNumberKeysShareTheSamePath() {
        val game = Game()
        game.setRenderMode(RenderMode.SMOOTH)
        assertEquals(RenderMode.SMOOTH, RenderMode.current)
        game.press(InputKey.NUM_3)
        game.release(InputKey.NUM_3)
        assertEquals(RenderMode.LIGHT, RenderMode.current)
        game.press(InputKey.NUM_1)
        game.release(InputKey.NUM_1)
        assertEquals(RenderMode.WIREFRAME, RenderMode.current)
    }

    private fun assertNear(expected: Double, actual: Double) {
        assertTrue(abs(expected - actual) < 1e-9, "Expected $expected but was $actual")
    }
}
