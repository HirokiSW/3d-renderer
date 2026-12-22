package renderer.core

import renderer.constants.Direction
import renderer.constants.Properties
import renderer.constants.RenderMode

class Controller(val pov: Camera) {
    fun press(key: InputKey) {
        when (key) {
            InputKey.D     -> pov.isMoving[Direction.RIGHT]      = true
            InputKey.A     -> pov.isMoving[Direction.LEFT]       = true
            InputKey.W     -> pov.isMoving[Direction.FORWARD]    = true
            InputKey.S     -> pov.isMoving[Direction.BACKWARD]   = true
            InputKey.SPACE -> pov.isMoving[Direction.UP]         = true
            InputKey.SHIFT -> pov.isMoving[Direction.DOWN]       = true

            InputKey.RIGHT -> pov.isRotating[Direction.RIGHT]    = true
            InputKey.LEFT  -> pov.isRotating[Direction.LEFT]     = true
            InputKey.E     -> pov.isRotating[Direction.FORWARD]  = true
            InputKey.Q     -> pov.isRotating[Direction.BACKWARD] = true
            InputKey.UP    -> pov.isRotating[if (Properties.INVERTED_PITCH) Direction.DOWN else Direction.UP] = true
            InputKey.DOWN  -> pov.isRotating[if (Properties.INVERTED_PITCH) Direction.UP else Direction.DOWN] = true

            InputKey.NUM_1 -> RenderMode.switchTo(RenderMode.WIREFRAME)
            InputKey.NUM_2 -> RenderMode.switchTo(RenderMode.SOLID)
            InputKey.NUM_3 -> RenderMode.switchTo(RenderMode.LIGHT)
            InputKey.NUM_4 -> RenderMode.switchTo(RenderMode.COLOR)
            InputKey.NUM_5 -> RenderMode.switchTo(RenderMode.SMOOTH)
            InputKey.NUM_6 -> Properties.NEXT_SCENE_REQUESTED = true
        }
    }

    fun release(key: InputKey) {
        when (key) {
            InputKey.D     -> pov.isMoving[Direction.RIGHT]      = false
            InputKey.A     -> pov.isMoving[Direction.LEFT]       = false
            InputKey.W     -> pov.isMoving[Direction.FORWARD]    = false
            InputKey.S     -> pov.isMoving[Direction.BACKWARD]   = false
            InputKey.SPACE -> pov.isMoving[Direction.UP]         = false
            InputKey.SHIFT -> pov.isMoving[Direction.DOWN]       = false

            InputKey.RIGHT -> pov.isRotating[Direction.RIGHT]    = false
            InputKey.LEFT  -> pov.isRotating[Direction.LEFT]     = false
            InputKey.E     -> pov.isRotating[Direction.FORWARD]  = false
            InputKey.Q     -> pov.isRotating[Direction.BACKWARD] = false
            InputKey.UP    -> pov.isRotating[if (Properties.INVERTED_PITCH) Direction.DOWN else Direction.UP] = false
            InputKey.DOWN  -> pov.isRotating[if (Properties.INVERTED_PITCH) Direction.UP else Direction.DOWN] = false

            InputKey.NUM_1, InputKey.NUM_2, InputKey.NUM_3,
            InputKey.NUM_4, InputKey.NUM_5, InputKey.NUM_6 -> { }
        }
    }

    fun releaseAll() {
        pov.isMoving.clear()
        pov.isRotating.clear()
    }
}
