package renderer.core

import renderer.constants.RenderMode
import renderer.testutil.RecordingPainter
import renderer.testutil.registerInlineModels
import renderer.testutil.resetGlobalState
import renderer.utility.Rng
import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class RenderDeterminismTest {
    @BeforeTest
    fun setUp() = resetGlobalState()

    @AfterTest
    fun tearDown() = resetGlobalState()

    @Test
    fun renderingSameViewTwiceProducesSamePixels() {
        Rng.random = Random(1234)
        registerInlineModels()
        val game = Game()
        game.setViewport(320, 180)
        game.press(InputKey.NUM_6)
        game.update(0)
        game.release(InputKey.NUM_6)
        RenderMode.switchTo(RenderMode.SMOOTH)

        val firstPainter = RecordingPainter()
        game.render(firstPainter)
        val first = requireNotNull(firstPainter.lastFrame)
        assertEquals(320 * 180, first.size)
        assertEquals(320, firstPainter.frameWidth)
        assertEquals(180, firstPainter.frameHeight)
        assertTrue(first.any { it != 0 }, "Expected a non-empty rendered frame")

        val secondPainter = RecordingPainter()
        game.render(secondPainter)
        val second = requireNotNull(secondPainter.lastFrame)

        assertEquals(hashPixels(first), hashPixels(second))
        assertTrue(first.contentEquals(second))
    }

    @Test
    fun seededRandomMakesSolarSystemRenderingDeterministic() {
        fun renderSolarSystem(): IntArray {
            resetGlobalState()
            Rng.random = Random(2026)
            registerInlineModels()
            val game = Game()
            game.setViewport(160, 90)
            RenderMode.switchTo(RenderMode.LIGHT)
            val painter = RecordingPainter()
            game.render(painter)
            val frame = requireNotNull(painter.lastFrame)
            assertTrue(frame.any { it != 0 }, "Expected a non-empty SolarSystem frame")
            return frame
        }

        val first = renderSolarSystem()
        val second = renderSolarSystem()
        assertEquals(hashPixels(first), hashPixels(second))
        assertTrue(first.contentEquals(second))
    }

    private fun hashPixels(pixels: IntArray): Long {
        var hash = 1125899906842597L
        for (pixel in pixels) {
            hash = 31L * hash + pixel
        }
        return hash
    }
}
