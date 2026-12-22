package renderer.window

import renderer.graphics.Color
import renderer.graphics.Painter
import java.awt.BasicStroke
import java.awt.Graphics2D
import java.awt.RenderingHints
import java.awt.geom.Path2D
import java.awt.image.BufferedImage
import java.awt.image.DataBufferInt

class SwingPainter : Painter {
    private var g2d: Graphics2D? = null
    private var width = 0
    private var height = 0
    private var image: BufferedImage? = null
    private var imagePixels: IntArray? = null

    // Must be called before any Painter method for the current paint pass.
    fun begin(g: Graphics2D, width: Int, height: Int) {
        g2d = g
        this.width = width
        this.height = height
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF)
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_SPEED)
    }

    fun end() {
        g2d = null
    }

    override fun clear(color: Color) {
        val g = g2d!!
        g.background = java.awt.Color(color.red, color.green, color.blue)
        g.clearRect(0, 0, width, height)
    }

    override fun fillTriangle(x1: Double, y1: Double, x2: Double, y2: Double, x3: Double, y3: Double, color: Color) {
        val g = g2d!!
        g.color = java.awt.Color(color.red, color.green, color.blue)
        g.fill(trianglePath(x1, y1, x2, y2, x3, y3))
    }

    override fun strokeTriangle(x1: Double, y1: Double, x2: Double, y2: Double, x3: Double, y3: Double, color: Color, width: Float) {
        val g = g2d!!
        g.stroke = BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND)
        g.color = java.awt.Color(color.red, color.green, color.blue)
        g.draw(trianglePath(x1, y1, x2, y2, x3, y3))
    }

    override fun presentFrame(pixels: IntArray, width: Int, height: Int) {
        val g = g2d!!
        require(pixels.size >= width * height) { "pixels shorter than ${width}x$height" }
        var target = image
        if (target == null || target.width != width || target.height != height) {
            target = BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB)
            image = target
            imagePixels = (target.raster.dataBuffer as DataBufferInt).data
        }
        pixels.copyInto(imagePixels!!, endIndex = width * height)
        g.drawImage(target, 0, 0, null)
    }

    private fun trianglePath(x1: Double, y1: Double, x2: Double, y2: Double, x3: Double, y3: Double): Path2D {
        val path = Path2D.Double()
        path.moveTo(x1, y1)
        path.lineTo(x2, y2)
        path.lineTo(x3, y3)
        path.closePath()
        return path
    }
}
