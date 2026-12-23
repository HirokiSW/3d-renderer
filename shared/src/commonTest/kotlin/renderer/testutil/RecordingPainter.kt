package renderer.testutil

import renderer.graphics.Color
import renderer.graphics.Painter

/**
 * A [Painter] that captures what [presentFrame] receives.
 *
 * The captured frame is a raw copy of the `0xAARRGGBB` pixel array: empty pixels stay
 * `0x00000000` (no background compositing), matching what the z-buffer produced.
 */
class RecordingPainter : Painter {
    var lastFrame: IntArray? = null
        private set
    var frameWidth = 0
        private set
    var frameHeight = 0
        private set
    var presentCount = 0
        private set
    var clearCount = 0
        private set
    var fillCount = 0
        private set
    var strokeCount = 0
        private set

    override fun clear(color: Color) {
        clearCount++
    }

    override fun fillTriangle(
        x1: Double, y1: Double, x2: Double, y2: Double, x3: Double, y3: Double, color: Color
    ) {
        fillCount++
    }

    override fun strokeTriangle(
        x1: Double, y1: Double, x2: Double, y2: Double, x3: Double, y3: Double, color: Color, width: Float
    ) {
        strokeCount++
    }

    override fun presentFrame(pixels: IntArray, width: Int, height: Int) {
        lastFrame = pixels.copyOf()
        frameWidth = width
        frameHeight = height
        presentCount++
    }
}
