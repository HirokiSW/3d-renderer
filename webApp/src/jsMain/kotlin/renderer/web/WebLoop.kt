package renderer.web

import kotlinx.browser.document
import kotlinx.browser.window
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sqrt
import org.w3c.dom.HTMLCanvasElement
import renderer.core.Game

internal const val MAX_ELAPSED_MS = 100
internal const val PIXEL_BUDGET = 500_000

internal data class ViewportSize(val width: Int, val height: Int)

/**
 * Internal viewport size for a CSS-sized canvas. The backing store follows the CSS size scaled
 * by `devicePixelRatio`, but is uniformly reduced to stay within [pixelBudget] pixels.
 */
internal fun computeViewportSize(
    cssWidth: Double,
    cssHeight: Double,
    devicePixelRatio: Double,
    pixelBudget: Int = PIXEL_BUDGET
): ViewportSize {
    val ratio = if (devicePixelRatio > 0.0 && devicePixelRatio.isFinite()) devicePixelRatio else 1.0
    val budget = pixelBudget.coerceAtLeast(1).toDouble()
    val desiredWidth = (cssWidth * ratio).roundToInt().coerceAtLeast(1)
    val desiredHeight = (cssHeight * ratio).roundToInt().coerceAtLeast(1)
    val desiredPixels = desiredWidth.toDouble() * desiredHeight.toDouble()
    if (desiredPixels <= budget) {
        return ViewportSize(desiredWidth, desiredHeight)
    }
    val scale = sqrt(budget / desiredPixels)
    return ViewportSize(
        floor(desiredWidth * scale).toInt().coerceAtLeast(1),
        floor(desiredHeight * scale).toInt().coerceAtLeast(1)
    )
}

private fun isDocumentHidden(): Boolean = (document.asDynamic().hidden as? Boolean) ?: false

/**
 * Browser frame loop. Uses the `requestAnimationFrame` timestamp (a [Double]) for elapsed time,
 * clamps it to [MAX_ELAPSED_MS], runs `update` then `render`, updates the internal viewport only
 * when the CSS layout size changes, pauses while the tab is hidden, and clears held keys on
 * visibility loss.
 */
internal class WebLoop(
    private val game: Game,
    private val canvas: HTMLCanvasElement,
    private val painter: CanvasPainter,
    private val perfOverlay: PerfOverlay? = null,
    private val fixedViewport: ViewportSize? = null,
    private val onAfterUpdate: (() -> Unit)? = null
) {
    private var lastTimestamp: Double? = null
    private var frameRequest: Int? = null
    private var viewportWidth = 0
    private var viewportHeight = 0
    private var devicePixelRatio = 0.0

    fun start() {
        updateViewport()
        window.asDynamic().addEventListener("resize", { updateViewport() })
        document.asDynamic().addEventListener("visibilitychange", { onVisibilityChanged() })

        // Draw one frame immediately so the canvas is not blank while the first rAF is pending.
        game.update(0)
        onAfterUpdate?.invoke()
        game.render(painter)
        scheduleFrame()
    }

    private fun scheduleFrame() {
        if (isDocumentHidden() || frameRequest != null) return
        frameRequest = window.requestAnimationFrame { timestamp ->
            frameRequest = null
            onFrame(timestamp)
        }
    }

    private fun onFrame(timestamp: Double) {
        if (isDocumentHidden()) {
            lastTimestamp = null
            resetPerfOverlay()
            return
        }
        // A browser zoom or monitor change can alter devicePixelRatio without a resize event.
        if (window.devicePixelRatio != devicePixelRatio) {
            updateViewport()
        }
        val previous = lastTimestamp
        val elapsed = if (previous == null) {
            0
        } else {
            ((timestamp - previous).toInt()).coerceIn(0, MAX_ELAPSED_MS)
        }
        lastTimestamp = timestamp
        // When the overlay is disabled, skip its per-frame clock/work measurements entirely.
        val overlay = perfOverlay?.takeIf { it.enabled }
        val workStart = if (overlay != null) nowMs() else 0.0
        game.update(elapsed)
        onAfterUpdate?.invoke()
        game.render(painter)
        if (overlay != null) overlay.recordFrame(timestamp, nowMs() - workStart)
        scheduleFrame()
    }

    private fun onVisibilityChanged() {
        resetPerfOverlay()
        if (isDocumentHidden()) {
            frameRequest?.let { window.asDynamic().cancelAnimationFrame(it) }
            frameRequest = null
            lastTimestamp = null
            game.releaseAll()
        } else {
            // First frame after resuming uses elapsed 0 (well within the 100 ms clamp).
            lastTimestamp = null
            scheduleFrame()
        }
    }

    private fun resetPerfOverlay() {
        val overlay = perfOverlay
        if (overlay != null && overlay.enabled) overlay.reset()
    }

    private fun nowMs(): Double = window.asDynamic().performance.now() as Double

    private fun updateViewport() {
        val ratio = window.devicePixelRatio
        val fixed = fixedViewport
        val size = if (fixed != null) {
            fixed
        } else {
            val rect = canvas.getBoundingClientRect()
            val cssWidth = if (rect.width > 0.0) rect.width else canvas.width.toDouble().coerceAtLeast(1.0)
            val cssHeight = if (rect.height > 0.0) rect.height else canvas.height.toDouble().coerceAtLeast(1.0)
            computeViewportSize(cssWidth, cssHeight, ratio)
        }
        devicePixelRatio = ratio
        if (size.width == viewportWidth && size.height == viewportHeight) return
        viewportWidth = size.width
        viewportHeight = size.height
        canvas.width = size.width
        canvas.height = size.height
        game.setViewport(size.width, size.height)
    }
}
