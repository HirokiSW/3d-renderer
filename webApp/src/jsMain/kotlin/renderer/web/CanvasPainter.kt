package renderer.web

import org.khronos.webgl.Uint8ClampedArray
import org.khronos.webgl.Uint32Array
import org.khronos.webgl.get
import org.khronos.webgl.set
import org.w3c.dom.CanvasLineCap
import org.w3c.dom.CanvasLineJoin
import org.w3c.dom.CanvasRenderingContext2D
import org.w3c.dom.HTMLCanvasElement
import org.w3c.dom.ImageData
import org.w3c.dom.ROUND
import renderer.graphics.Color
import renderer.graphics.Painter

/**
 * Canvas 2D backend.
 *
 * [presentFrame] writes the software z-buffer's `0xAARRGGBB` pixels into a preallocated
 * [ImageData]. Empty pixels (alpha 0) are written as the opaque background color passed to
 * [clear], because `putImageData` replaces pixels instead of blending them.
 *
 * The fast path creates a [Uint32Array] view over the ImageData bytes and writes little-endian
 * `ABGR` words (byte order R, G, B, A). The [useWordFastPath] flag exists so the per-byte
 * fallback can be exercised in development.
 */
class CanvasPainter(
    private val canvas: HTMLCanvasElement,
    private val context: CanvasRenderingContext2D =
        requireNotNull(canvas.getContext("2d") as? CanvasRenderingContext2D) {
            "Canvas 2D context unavailable"
        },
    private val useWordFastPath: Boolean = true
) : Painter {
    private var frame: ImageData? = null
    private var frameWidth = 0
    private var frameHeight = 0
    private var wordView: Uint32Array? = null
    private var backgroundWord = 0xFF000000.toInt()

    init {
        context.imageSmoothingEnabled = false
    }

    override fun clear(color: Color) {
        backgroundWord = opaqueAbgr(color.red, color.green, color.blue)
        context.fillStyle = cssColor(color)
        context.fillRect(0.0, 0.0, canvas.width.toDouble(), canvas.height.toDouble())
    }

    override fun fillTriangle(
        x1: Double, y1: Double, x2: Double, y2: Double, x3: Double, y3: Double, color: Color
    ) {
        context.fillStyle = cssColor(color)
        traceTriangle(x1, y1, x2, y2, x3, y3)
        context.fill()
    }

    override fun strokeTriangle(
        x1: Double, y1: Double, x2: Double, y2: Double, x3: Double, y3: Double, color: Color, width: Float
    ) {
        context.strokeStyle = cssColor(color)
        context.lineWidth = width.toDouble()
        context.lineCap = CanvasLineCap.ROUND
        context.lineJoin = CanvasLineJoin.ROUND
        traceTriangle(x1, y1, x2, y2, x3, y3)
        context.stroke()
    }

    override fun presentFrame(pixels: IntArray, width: Int, height: Int) {
        require(width > 0 && height > 0) { "Invalid frame size ${width}x$height" }
        val total = width * height
        require(pixels.size >= total) { "pixels shorter than ${width}x$height" }

        var target = frame
        if (target == null || frameWidth != width || frameHeight != height) {
            target = context.createImageData(width.toDouble(), height.toDouble())
            frame = target
            frameWidth = width
            frameHeight = height
            wordView = if (useWordFastPath) Uint32Array(target.data.buffer) else null
        }

        val background = backgroundWord
        val words = wordView
        if (words != null) {
            for (i in 0 until total) {
                val pixel = pixels[i]
                words[i] = if ((pixel ushr 24) == 0) background else argbToAbgr(pixel)
            }
        } else {
            writeBytes(target.data, pixels, total, background)
        }
        context.putImageData(target, 0.0, 0.0)
    }

    private fun writeBytes(bytes: Uint8ClampedArray, pixels: IntArray, total: Int, background: Int) {
        // Kotlin's Uint8ClampedArray.set takes a signed Byte; assigning through a dynamic
        // reference writes the 0..255 Int directly (the DOM clamps values to the byte range).
        val bytesDynamic: dynamic = bytes
        val backgroundRed = background and 0xFF
        val backgroundGreen = (background ushr 8) and 0xFF
        val backgroundBlue = (background ushr 16) and 0xFF
        var index = 0
        for (i in 0 until total) {
            val pixel = pixels[i]
            if ((pixel ushr 24) == 0) {
                bytesDynamic[index] = backgroundRed
                bytesDynamic[index + 1] = backgroundGreen
                bytesDynamic[index + 2] = backgroundBlue
                bytesDynamic[index + 3] = 255
            } else {
                bytesDynamic[index] = (pixel ushr 16) and 0xFF
                bytesDynamic[index + 1] = (pixel ushr 8) and 0xFF
                bytesDynamic[index + 2] = pixel and 0xFF
                bytesDynamic[index + 3] = (pixel ushr 24) and 0xFF
            }
            index += 4
        }
    }

    private fun traceTriangle(
        x1: Double, y1: Double, x2: Double, y2: Double, x3: Double, y3: Double
    ) {
        context.beginPath()
        context.moveTo(x1, y1)
        context.lineTo(x2, y2)
        context.lineTo(x3, y3)
        context.closePath()
    }

    private fun cssColor(color: Color): String = "rgb(${color.red}, ${color.green}, ${color.blue})"

    private fun opaqueAbgr(red: Int, green: Int, blue: Int): Int =
        0xFF000000.toInt() or (blue shl 16) or (green shl 8) or red

    private fun argbToAbgr(pixel: Int): Int =
        (((pixel ushr 24) and 0xFF) shl 24) or
            ((pixel and 0xFF) shl 16) or
            (((pixel ushr 8) and 0xFF) shl 8) or
            ((pixel ushr 16) and 0xFF)
}
