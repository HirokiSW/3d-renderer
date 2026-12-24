package renderer.web

import kotlinx.browser.window
import org.w3c.dom.events.KeyboardEvent
import renderer.core.Game
import renderer.core.InputKey

/**
 * DOM keyboard adapter. Maps `KeyboardEvent.code` values to shared [InputKey]s, attaches the
 * listeners to `window`, prevents the browser default action for game keys (so arrows and Space
 * do not scroll the page), and releases every held key when the window loses focus.
 */
class WebInput(private val game: Game) {
    private val keyDownListener: (KeyboardEvent) -> Unit = { event ->
        val key = mapKeyCode(event.code)
        if (key != null) {
            event.preventDefault()
            game.press(key)
        }
    }

    private val keyUpListener: (KeyboardEvent) -> Unit = { event ->
        val key = mapKeyCode(event.code)
        if (key != null) {
            event.preventDefault()
            game.release(key)
        }
    }

    private val blurListener: () -> Unit = {
        game.releaseAll()
    }

    fun attach() {
        window.asDynamic().addEventListener("keydown", keyDownListener)
        window.asDynamic().addEventListener("keyup", keyUpListener)
        window.asDynamic().addEventListener("blur", blurListener)
    }
}

internal fun mapKeyCode(code: String): InputKey? = when (code) {
    "KeyW" -> InputKey.W
    "KeyA" -> InputKey.A
    "KeyS" -> InputKey.S
    "KeyD" -> InputKey.D
    "Space" -> InputKey.SPACE
    "ShiftLeft", "ShiftRight" -> InputKey.SHIFT
    "ArrowUp" -> InputKey.UP
    "ArrowDown" -> InputKey.DOWN
    "ArrowLeft" -> InputKey.LEFT
    "ArrowRight" -> InputKey.RIGHT
    "KeyQ" -> InputKey.Q
    "KeyE" -> InputKey.E
    "Digit1" -> InputKey.NUM_1
    "Digit2" -> InputKey.NUM_2
    "Digit3" -> InputKey.NUM_3
    "Digit4" -> InputKey.NUM_4
    "Digit5" -> InputKey.NUM_5
    "Digit6" -> InputKey.NUM_6
    else -> null
}
