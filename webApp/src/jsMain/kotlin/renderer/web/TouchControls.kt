package renderer.web

import kotlinx.browser.document
import kotlinx.browser.window
import org.w3c.dom.HTMLCanvasElement
import org.w3c.dom.HTMLElement
import org.w3c.dom.events.Event
import org.w3c.dom.pointerevents.PointerEvent
import renderer.constants.Properties
import renderer.core.Game
import renderer.core.InputKey

/** Radians of camera rotation per CSS pixel of drag-to-look movement. */
internal const val TOUCH_LOOK_SENSITIVITY = 0.005

/** True when the browser exposes a touch pointer (phone/tablet/emulation). */
internal fun isTouchCapable(): Boolean {
    val navigator = window.navigator.asDynamic()
    val maxTouchPoints = (navigator.maxTouchPoints as? Number)?.toInt() ?: 0
    if (maxTouchPoints > 0) return true
    val matches = window.asDynamic().matchMedia("(pointer: coarse)").matches as? Boolean
    return matches == true
}

/** Switches the page to the touch overlay layout. */
internal fun enableTouchUi() {
    document.body?.asDynamic()?.classList?.add("touch-enabled")
}

/**
 * Touch controls: an on-screen movement pad (forward/back/strafe/elevation buttons) that presses
 * the same [InputKey]s as the keyboard, plus drag-to-look on the canvas using pointer events.
 * Multiple pointers are tracked independently so a finger on the pad can move while another drags
 * the view. Buttons and the canvas use `touch-action: none` so the page does not scroll or zoom.
 */
internal class TouchControls(
    private val game: Game,
    private val canvas: HTMLCanvasElement
) {
    private val buttonResets = mutableListOf<() -> Unit>()
    private var lookPointerId = -1
    private var lastLookX = 0.0
    private var lastLookY = 0.0

    private val buttonBindings: List<Pair<String, InputKey>> = listOf(
        "touch-forward" to InputKey.W,
        "touch-back" to InputKey.S,
        "touch-left" to InputKey.A,
        "touch-right" to InputKey.D,
        "touch-up" to InputKey.SPACE,
        "touch-down" to InputKey.SHIFT,
        "touch-roll-left" to InputKey.Q,
        "touch-roll-right" to InputKey.E
    )

    private val resetAll: () -> Unit = {
        lookPointerId = -1
        for (reset in buttonResets) reset()
    }

    private val onCanvasDown: (Event) -> Unit = { event ->
        val pointer = event as PointerEvent
        if (!(pointer.pointerType == "mouse" && pointer.button.toInt() != 0)) {
            pointer.preventDefault()
            if (lookPointerId == -1) {
                lookPointerId = pointer.pointerId
                lastLookX = pointer.clientX.toDouble()
                lastLookY = pointer.clientY.toDouble()
                try {
                    canvas.asDynamic().setPointerCapture(pointer.pointerId)
                } catch (_: Throwable) {
                }
            }
        }
    }

    private val onCanvasMove: (Event) -> Unit = { event ->
        val pointer = event as PointerEvent
        if (pointer.pointerId == lookPointerId) {
            val x = pointer.clientX.toDouble()
            val y = pointer.clientY.toDouble()
            val dxPixels = x - lastLookX
            val dyPixels = y - lastLookY
            lastLookX = x
            lastLookY = y
            pointer.preventDefault()
            if (dxPixels != 0.0 || dyPixels != 0.0) {
                val yawRadians = dxPixels * TOUCH_LOOK_SENSITIVITY
                // Default INVERTED_PITCH = true: dragging up looks up, like ArrowUp.
                val pitchRadians = (if (Properties.INVERTED_PITCH) -dyPixels else dyPixels) *
                    TOUCH_LOOK_SENSITIVITY
                game.pov.look(yawRadians, pitchRadians)
            }
        }
    }

    private val onCanvasEnd: (Event) -> Unit = { event ->
        val pointer = event as PointerEvent
        if (pointer.pointerId == lookPointerId) {
            lookPointerId = -1
        }
    }

    private val revealOnTouch: (Event) -> Unit = { event ->
        if ((event as PointerEvent).pointerType == "touch") enableTouchUi()
    }

    fun attach() {
        if (isTouchCapable()) enableTouchUi()
        for ((id, key) in buttonBindings) {
            val button = document.getElementById(id) as? HTMLElement ?: continue
            buttonResets.add(bindButton(button, key))
        }
        canvas.asDynamic().addEventListener("pointerdown", onCanvasDown)
        canvas.asDynamic().addEventListener("pointermove", onCanvasMove)
        canvas.asDynamic().addEventListener("pointerup", onCanvasEnd)
        canvas.asDynamic().addEventListener("pointercancel", onCanvasEnd)
        canvas.asDynamic().addEventListener("lostpointercapture", onCanvasEnd)
        window.asDynamic().addEventListener("pointerdown", revealOnTouch)
        window.asDynamic().addEventListener("blur", resetAll)
        document.asDynamic().addEventListener("visibilitychange", {
            if ((document.asDynamic().hidden as? Boolean) == true) resetAll()
        })
    }

    private fun bindButton(button: HTMLElement, key: InputKey): () -> Unit {
        var activePointerId = -1
        fun release() {
            if (activePointerId != -1) {
                activePointerId = -1
                button.asDynamic().classList.remove("pressed")
                game.release(key)
            }
        }

        val onDown: (Event) -> Unit = { event ->
            val pointer = event as PointerEvent
            if (activePointerId == -1 && !(pointer.pointerType == "mouse" && pointer.button.toInt() != 0)) {
                activePointerId = pointer.pointerId
                pointer.preventDefault()
                try {
                    button.asDynamic().setPointerCapture(pointer.pointerId)
                } catch (_: Throwable) {
                }
                button.asDynamic().classList.add("pressed")
                game.press(key)
            }
        }
        val onEnd: (Event) -> Unit = { event ->
            val pointer = event as PointerEvent
            if (pointer.pointerId == activePointerId) {
                release()
                try {
                    button.asDynamic().blur()
                } catch (_: Throwable) {
                }
            }
        }
        button.asDynamic().addEventListener("pointerdown", onDown)
        button.asDynamic().addEventListener("pointerup", onEnd)
        button.asDynamic().addEventListener("pointercancel", onEnd)
        button.asDynamic().addEventListener("lostpointercapture", onEnd)
        button.asDynamic().addEventListener("contextmenu", { event: Event -> event.preventDefault() })
        return { release() }
    }

}
