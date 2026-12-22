package renderer.window

import renderer.constants.Screen
import renderer.core.Game
import java.awt.event.WindowAdapter
import java.awt.event.WindowEvent
import javax.swing.JFrame
import javax.swing.Timer

class Frame: JFrame() {
    private val game = Game()
    private val canvas = Canvas(game)
    private val input = AwtInput(game)
    private var lastTime = System.currentTimeMillis()

    fun setUpGUI() {
        title = "3D Renderer"
        canvas.addKeyListener(input)
        addWindowFocusListener(object : WindowAdapter() {
            override fun windowLostFocus(e: WindowEvent?) {
                game.releaseAll()
            }
        })
        add(canvas)
        pack()
        defaultCloseOperation = JFrame.EXIT_ON_CLOSE
        isVisible = true
        isResizable = true
        startAnimation()
    }

    private fun startAnimation() {
        lastTime = System.currentTimeMillis()
        Timer(Screen.MILLISECONDS_PER_FRAME) {
            val now = System.currentTimeMillis()
            val elapsed = minOf((now - lastTime).toInt(), 100)
            lastTime = now
            game.update(elapsed)
            canvas.repaint()
        }.start()
    }
}
