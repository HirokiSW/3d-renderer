package renderer.window

import renderer.core.Game
import renderer.core.InputKey
import java.awt.event.KeyEvent
import java.awt.event.KeyListener

class AwtInput(private val game: Game) : KeyListener {
    override fun keyTyped(e: KeyEvent?) { }

    override fun keyPressed(e: KeyEvent?) {
        val key = mapKey(e?.keyCode) ?: return
        game.press(key)
    }

    override fun keyReleased(e: KeyEvent?) {
        val key = mapKey(e?.keyCode) ?: return
        game.release(key)
    }

    private fun mapKey(keyCode: Int?): InputKey? = when (keyCode) {
        KeyEvent.VK_W     -> InputKey.W
        KeyEvent.VK_A     -> InputKey.A
        KeyEvent.VK_S     -> InputKey.S
        KeyEvent.VK_D     -> InputKey.D
        KeyEvent.VK_SPACE -> InputKey.SPACE
        KeyEvent.VK_SHIFT -> InputKey.SHIFT
        KeyEvent.VK_UP    -> InputKey.UP
        KeyEvent.VK_DOWN  -> InputKey.DOWN
        KeyEvent.VK_LEFT  -> InputKey.LEFT
        KeyEvent.VK_RIGHT -> InputKey.RIGHT
        KeyEvent.VK_Q     -> InputKey.Q
        KeyEvent.VK_E     -> InputKey.E
        KeyEvent.VK_1     -> InputKey.NUM_1
        KeyEvent.VK_2     -> InputKey.NUM_2
        KeyEvent.VK_3     -> InputKey.NUM_3
        KeyEvent.VK_4     -> InputKey.NUM_4
        KeyEvent.VK_5     -> InputKey.NUM_5
        KeyEvent.VK_6     -> InputKey.NUM_6
        else -> null
    }
}
