package renderer.window

import renderer.constants.Screen
import renderer.core.Game
import java.awt.Dimension
import java.awt.Graphics
import java.awt.Graphics2D
import javax.swing.JComponent

class Canvas(private val game: Game): JComponent() {
    private val painter = SwingPainter()

    init {
        preferredSize = Dimension(Screen.WIDTH, Screen.HEIGHT)
        isFocusable = true
        requestFocusInWindow()
    }

    override fun paintComponent(g: Graphics) {
        val g2d = g as Graphics2D
        val revert = g2d.transform
        painter.begin(g2d, width, height)
        try {
            game.setViewport(width, height)
            game.render(painter)
        } finally {
            painter.end()
            g2d.transform = revert
        }
    }
}
