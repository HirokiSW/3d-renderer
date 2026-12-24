package renderer.core

import renderer.testutil.resetGlobalState
import kotlin.math.cos
import kotlin.math.sin
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CameraLookTest {
    @BeforeTest
    fun setUp() {
        resetGlobalState()
    }

    @AfterTest
    fun tearDown() = resetGlobalState()

    @Test
    fun lookTurnsRightAndLooksUp() {
        val camera = Camera()
        camera.look(0.5, 0.0)
        assertNear(sin(0.5), camera.forward.x)
        assertNear(0.0, camera.forward.y)
        assertNear(cos(0.5), camera.forward.z)

        val pitchCamera = Camera()
        pitchCamera.look(0.0, 0.5)
        assertNear(0.0, pitchCamera.forward.x)
        assertNear(sin(0.5), pitchCamera.forward.y)
        assertNear(cos(0.5), pitchCamera.forward.z)
        assertNear(1.0, pitchCamera.up.length())
        assertNear(1.0, pitchCamera.right.length())
    }

    @Test
    fun lookDoesNotAlterHeldKeysOrSceneState() {
        val camera = Camera()
        camera.look(0.0, 0.0)
        assertEquals(0.0, camera.forward.x)
        assertEquals(0.0, camera.forward.y)
        assertEquals(1.0, camera.forward.z)
        assertTrue(camera.isMoving.isEmpty())
        assertTrue(camera.isRotating.isEmpty())
        assertEquals(renderer.constants.Properties.DEFAULT_CAMERA_SPEED, camera.speed)
        assertEquals(renderer.constants.Properties.DEFAULT_CAMERA_ROT_SPEED, camera.rotSpeed)
    }

    @Test
    fun keyboardLookStillMatchesLookAngles() {
        // Default INVERTED_PITCH = true means ArrowUp looks up (positive pitch in Camera.look).
        val keyboardCamera = Camera()
        val controller = Controller(keyboardCamera)
        controller.press(InputKey.UP)
        keyboardCamera.updateObject(1000)
        controller.release(InputKey.UP)

        val dragCamera = Camera()
        dragCamera.look(0.0, keyboardCamera.rotSpeed * 1.0)

        assertNear(dragCamera.forward.x, keyboardCamera.forward.x)
        assertNear(dragCamera.forward.y, keyboardCamera.forward.y)
        assertNear(dragCamera.forward.z, keyboardCamera.forward.z)
    }

    private fun assertNear(expected: Double, actual: Double) {
        assertTrue(kotlin.math.abs(expected - actual) < 1e-9, "Expected $expected but was $actual")
    }
}
