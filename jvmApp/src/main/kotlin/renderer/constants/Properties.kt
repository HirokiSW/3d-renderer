package renderer.constants

import renderer.graphics.Color

object Properties {
    var OUTLINE_WIDTH = 1.0f
    var OUTLINE_COLOR: Color? = Color.WHITE
    var DEFAULT_FILL_COLOR: Color = Color.GRAY
    var DEFAULT_CAMERA_SPEED = 5.0
    var DEFAULT_CAMERA_ROT_SPEED = 1.0
    var INVERTED_PITCH = true
    val CULLED_MODES = listOf(RenderMode.SOLID)
    var BACKGROUND_COLOR: Color = Color.BLACK
    var SMOOTH_SHADING = true
    var NEXT_SCENE_REQUESTED = false
}