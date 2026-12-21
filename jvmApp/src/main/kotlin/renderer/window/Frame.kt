package renderer.window

import renderer.constants.Screen
import javax.swing.JFrame
import javax.swing.Timer

class Frame: JFrame() {
    private val canvas = Canvas()
    private var lastTime = System.currentTimeMillis()

    fun setUpGUI() {
        title = "3D Renderer"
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
            canvas.updatePositions(elapsed)
            canvas.repaint()
        }.start()
    }
}