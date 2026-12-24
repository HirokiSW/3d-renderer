package renderer.web

import kotlinx.browser.document
import org.w3c.dom.HTMLButtonElement
import org.w3c.dom.HTMLOptionElement
import org.w3c.dom.HTMLSelectElement
import renderer.constants.RenderMode
import renderer.core.Game

/**
 * Controls panel below the canvas. Mode buttons, scene selector and FPS toggle call the same
 * [Game] API as the keyboard shortcuts; [sync] mirrors keyboard-driven changes back to the
 * controls. Buttons blur themselves after activation so keyboard input keeps reaching the game
 * (key handling stays on `window`).
 */
internal class ControlsUi(
    private val game: Game,
    private val perfOverlay: PerfOverlay?
) {
    private val sceneSelect = document.getElementById("scene-select") as? HTMLSelectElement
    private val fpsToggle = document.getElementById("fps-toggle") as? HTMLButtonElement
    private val modeButtons: List<Pair<HTMLButtonElement, RenderMode>> = RenderMode.values().mapNotNull { mode ->
        val id = "mode-${mode.name.lowercase()}"
        val button = document.getElementById(id) as? HTMLButtonElement ?: return@mapNotNull null
        button to mode
    }
    private var lastMode: RenderMode? = null
    private var lastScene = -1
    private var lastFps: Boolean? = null

    fun attach() {
        for ((button, mode) in modeButtons) {
            button.addEventListener("click", {
                game.setRenderMode(mode)
                button.blur()
                sync()
            })
        }
        val select = sceneSelect
        if (select != null) {
            for ((index, name) in game.sceneNames.withIndex()) {
                val option = document.createElement("option") as HTMLOptionElement
                option.value = index.toString()
                option.textContent = name
                select.appendChild(option)
            }
            select.addEventListener("change", {
                select.value.toIntOrNull()?.let { index -> game.selectScene(index) }
                select.blur()
                sync()
            })
        }
        val toggle = fpsToggle
        if (toggle != null) {
            toggle.addEventListener("click", {
                val overlay = perfOverlay
                if (overlay != null) overlay.setEnabled(!overlay.enabled)
                toggle.blur()
                sync()
            })
        }
        sync()
    }

    /** Updates the active mode/scene/FPS state; only writes to the DOM when a value changed. */
    fun sync() {
        val mode = RenderMode.current
        if (mode != lastMode) {
            lastMode = mode
            for ((button, buttonMode) in modeButtons) {
                button.setAttribute("aria-pressed", (buttonMode == mode).toString())
            }
        }
        val sceneIndex = game.currentSceneIndex
        if (sceneIndex != lastScene) {
            lastScene = sceneIndex
            val select = sceneSelect
            if (select != null && sceneIndex in 0 until select.options.length) {
                select.value = sceneIndex.toString()
            }
        }
        val fpsEnabled = perfOverlay?.enabled == true
        if (fpsEnabled != lastFps) {
            lastFps = fpsEnabled
            fpsToggle?.setAttribute("aria-pressed", fpsEnabled.toString())
        }
    }
}
