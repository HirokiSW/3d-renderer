package renderer.web

import kotlinx.browser.document
import org.w3c.dom.HTMLElement

internal const val PERF_OVERLAY_INTERVAL_MS = 500.0

/** `?fps` query flag: presence enables the FPS/frame-time overlay on startup. */
internal fun isPerfOverlayRequested(search: String): Boolean {
    val raw = search.removePrefix("?")
    if (raw.isEmpty()) return false
    return raw.split("&").any { part ->
        val key = part.substringBefore('=')
        key == "fps"
    }
}

/**
 * FPS and frame-time overlay (the compact `#fps-overlay` readout). Enabled with `?fps` or the
 * controls-panel toggle. Shows the rolling FPS (from `requestAnimationFrame` timestamps),
 * average/worst frame interval and average JS work time, updated at most every
 * [PERF_OVERLAY_INTERVAL_MS]. When disabled it is hidden and does no per-frame DOM writes; the
 * loop also skips its per-frame clock calls.
 */
internal class PerfOverlay(private val element: HTMLElement, enabled: Boolean = false) {
    var enabled: Boolean = enabled
        private set

    private var previousTimestamp: Double? = null
    private var windowStart = 0.0
    private var lastDisplay = 0.0
    private var frames = 0
    private var frameTimeSum = 0.0
    private var maxFrameTime = 0.0
    private var workTimeSum = 0.0

    init {
        element.hidden = !enabled
        if (!enabled) element.textContent = ""
    }

    fun setEnabled(value: Boolean) {
        if (enabled == value) return
        enabled = value
        element.hidden = !value
        element.textContent = ""
        reset()
    }

    fun reset() {
        previousTimestamp = null
        windowStart = 0.0
        lastDisplay = 0.0
        clearWindow()
    }

    fun recordFrame(timestamp: Double, workMs: Double) {
        if (!enabled) return
        val previous = previousTimestamp
        previousTimestamp = timestamp
        if (previous == null) {
            windowStart = timestamp
            lastDisplay = timestamp
            clearWindow()
            return
        }
        val frameMs = timestamp - previous
        frames++
        frameTimeSum += frameMs
        if (frameMs > maxFrameTime) maxFrameTime = frameMs
        workTimeSum += workMs
        if (timestamp - lastDisplay >= PERF_OVERLAY_INTERVAL_MS) {
            val elapsed = timestamp - windowStart
            if (frames > 0 && elapsed > 0.0) {
                val fps = frames * 1000.0 / elapsed
                val avgFrame = frameTimeSum / frames
                val avgWork = workTimeSum / frames
                element.textContent =
                    "${formatOneDecimal(fps)} fps | frame avg ${formatOneDecimal(avgFrame)} ms, " +
                        "max ${formatOneDecimal(maxFrameTime)} ms | work avg ${formatOneDecimal(avgWork)} ms"
            }
            windowStart = timestamp
            lastDisplay = timestamp
            clearWindow()
        }
    }

    private fun clearWindow() {
        frames = 0
        frameTimeSum = 0.0
        maxFrameTime = 0.0
        workTimeSum = 0.0
    }

    companion object {
        fun create(search: String): PerfOverlay? {
            val element = document.getElementById("fps-overlay") as? HTMLElement ?: return null
            return PerfOverlay(element, isPerfOverlayRequested(search))
        }
    }
}

private fun formatOneDecimal(value: Double): String {
    val scaled = (value * 10.0 + 0.5).toInt()
    return "${scaled / 10}.${scaled % 10}"
}
