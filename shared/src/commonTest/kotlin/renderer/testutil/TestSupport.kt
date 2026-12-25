package renderer.testutil

import renderer.constants.Perspective
import renderer.constants.Properties
import renderer.constants.RenderMode
import renderer.constants.Screen
import renderer.graphics.Color
import renderer.platform.ModelResources
import renderer.utility.Rng
import renderer.utility.ZBuffer
import kotlin.random.Random

object TestDefaults {
    const val WIDTH = 800
    const val HEIGHT = 600
    const val OUTLINE_WIDTH = 1.0f
    val OUTLINE_COLOR = Color.WHITE
    val DEFAULT_FILL_COLOR = Color.GRAY
    const val DEFAULT_CAMERA_SPEED = 10.0
    const val DEFAULT_CAMERA_ROT_SPEED = 2.0
    const val INVERTED_PITCH = true
    val BACKGROUND_COLOR = Color.BLACK
    const val NEXT_SCENE_REQUESTED = false
}

/** Resets all global mutable renderer state to its production defaults. */
fun resetGlobalState() {
    Screen.WIDTH = TestDefaults.WIDTH
    Screen.HEIGHT = TestDefaults.HEIGHT
    Perspective.ASPECT_RATIO = TestDefaults.WIDTH.toDouble() / TestDefaults.HEIGHT
    RenderMode.current = RenderMode.SOLID
    Properties.OUTLINE_WIDTH = TestDefaults.OUTLINE_WIDTH
    Properties.OUTLINE_COLOR = TestDefaults.OUTLINE_COLOR
    Properties.DEFAULT_FILL_COLOR = TestDefaults.DEFAULT_FILL_COLOR
    Properties.DEFAULT_CAMERA_SPEED = TestDefaults.DEFAULT_CAMERA_SPEED
    Properties.DEFAULT_CAMERA_ROT_SPEED = TestDefaults.DEFAULT_CAMERA_ROT_SPEED
    Properties.INVERTED_PITCH = TestDefaults.INVERTED_PITCH
    Properties.BACKGROUND_COLOR = TestDefaults.BACKGROUND_COLOR
    Properties.NEXT_SCENE_REQUESTED = TestDefaults.NEXT_SCENE_REQUESTED
    ModelResources.clear()
    Rng.random = Random.Default
    ZBuffer.clear()
}

private val CUBE_OBJ = """
    v -1 -1 -1
    v 1 -1 -1
    v 1 1 -1
    v -1 1 -1
    v -1 -1 1
    v 1 -1 1
    v 1 1 1
    v -1 1 1
    f 5 6 7 8
    f 1 4 3 2
    f 1 5 8 4
    f 2 3 7 6
    f 4 8 7 3
    f 1 2 6 5
""".trimIndent()

/** Registers small inline versions of the four model files required by [renderer.core.Game]. */
fun registerInlineModels() {
    ModelResources.register("low_poly_sphere.obj", CUBE_OBJ)
    ModelResources.register("ship.obj", CUBE_OBJ)
    ModelResources.register("planet_ring.obj", CUBE_OBJ)
    ModelResources.register("cube.obj", CUBE_OBJ)
}
