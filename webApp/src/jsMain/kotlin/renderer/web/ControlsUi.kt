package renderer.web

import kotlinx.browser.document
import kotlinx.browser.window
import org.w3c.dom.HTMLButtonElement
import org.w3c.dom.HTMLElement
import org.w3c.dom.HTMLOptionElement
import org.w3c.dom.HTMLSelectElement
import renderer.constants.RenderMode
import renderer.core.Game

/**
 * Controls overlay below the canvas (desktop) or over the game shell (touch). Mode buttons, scene
 * selector, FPS toggle and fullscreen button call the same [Game] API as keyboard shortcuts; [sync]
 * mirrors keyboard-driven changes back to the controls. On touch, the mode/scene row lives behind a
 * collapsible menu button and starts closed. Buttons blur themselves after activation so keyboard
 * input keeps reaching the game (key handling stays on `window`).
 */
internal class ControlsUi(
    private val game: Game,
    private val perfOverlay: PerfOverlay?
) {
    private val sceneSelect = document.getElementById("scene-select") as? HTMLSelectElement
    private val fpsToggle = document.getElementById("fps-toggle") as? HTMLButtonElement
    private val menuToggle = document.getElementById("menu-toggle") as? HTMLButtonElement
    private val fullscreenToggle = document.getElementById("fullscreen-toggle") as? HTMLButtonElement
    private val gameShell = document.getElementById("game-shell") as? HTMLElement
    private val modeButtons: List<Pair<HTMLButtonElement, RenderMode>> = RenderMode.values().mapNotNull { mode ->
        val id = "mode-${mode.name.lowercase()}"
        val button = document.getElementById(id) as? HTMLButtonElement ?: return@mapNotNull null
        button to mode
    }
    private var lastMode: RenderMode? = null
    private var lastScene = -1
    private var lastFps: Boolean? = null
    private var menuOpen = false
    private var fullscreenActive = false

    fun attach() {
        for ((button, mode) in modeButtons) {
            button.addEventListener("click", {
                game.setRenderMode(mode)
                button.blur()
                closeMenu()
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
                closeMenu()
                sync()
            })
        }
        val toggle = fpsToggle
        if (toggle != null) {
            toggle.addEventListener("click", {
                val overlay = perfOverlay
                if (overlay != null) overlay.setEnabled(!overlay.enabled)
                toggle.blur()
                closeMenu()
                sync()
            })
        }
        val menuButton = menuToggle
        if (menuButton != null) {
            menuButton.addEventListener("click", {
                setMenuOpen(!menuOpen)
                menuButton.blur()
            })
        }
        val fullscreenButton = fullscreenToggle
        val shell = gameShell
        if (fullscreenButton != null && shell != null && isFullscreenSupported()) {
            fullscreenButton.addEventListener("click", {
                toggleFullscreen(shell)
                fullscreenButton.blur()
                closeMenu()
            })
        } else if (fullscreenButton != null) {
            fullscreenButton.hidden = true
        }
        document.asDynamic().addEventListener("fullscreenchange", {
            val active = isFullscreenActive()
            syncFullscreen()
            if (active) {
                closeMenu()
                lockLandscape()
            } else {
                unlockOrientation()
            }
        })
        setMenuOpen(false)
        syncFullscreen()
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

    private fun setMenuOpen(open: Boolean) {
        menuOpen = open
        val classList = document.body?.asDynamic()?.classList
        if (classList != null) {
            if (open) classList.add("menu-open") else classList.remove("menu-open")
        }
        menuToggle?.setAttribute("aria-expanded", open.toString())
    }

    private fun closeMenu() {
        if (menuOpen) setMenuOpen(false)
    }

    private fun isFullscreenSupported(): Boolean {
        return (document.asDynamic().fullscreenEnabled as? Boolean) == true
    }

    private fun isFullscreenActive(): Boolean {
        return document.asDynamic().fullscreenElement != null
    }

    private fun syncFullscreen() {
        val active = isFullscreenActive()
        if (active != fullscreenActive) {
            fullscreenActive = active
            val button = fullscreenToggle
            if (button != null) {
                button.setAttribute("aria-pressed", active.toString())
                button.textContent = if (active) "Exit fullscreen" else "Fullscreen"
            }
        }
    }

    private fun toggleFullscreen(shell: HTMLElement) {
        if (isFullscreenActive()) {
            try {
                val result: dynamic = document.asDynamic().exitFullscreen()
                ignorePromiseRejection(result, "Exit fullscreen failed")
            } catch (error: Throwable) {
                logWarning("Exit fullscreen failed: $error")
            }
        } else {
            try {
                val result: dynamic = shell.asDynamic().requestFullscreen()
                ignorePromiseRejection(result, "Fullscreen request failed")
            } catch (error: Throwable) {
                logWarning("Fullscreen request failed: $error")
            }
        }
    }

    private fun lockLandscape() {
        val orientation = window.asDynamic().screen?.orientation
        if (orientation == null) return
        try {
            val result: dynamic = orientation.lock("landscape")
            ignorePromiseRejection(result, "")
        } catch (_: Throwable) {
            // Orientation lock is not supported (for example on iPhone Safari); the rotate hint covers it.
        }
    }

    private fun unlockOrientation() {
        val orientation = window.asDynamic().screen?.orientation
        if (orientation == null) return
        try {
            orientation.unlock()
        } catch (_: Throwable) {
        }
    }

    private fun ignorePromiseRejection(result: dynamic, message: String) {
        if (result == null) return
        try {
            result.catch({ error: dynamic ->
                if (message.isNotEmpty()) logWarning("$message: $error")
                null
            })
        } catch (_: Throwable) {
        }
    }

    private fun logWarning(message: String) {
        try {
            window.asDynamic().console?.warn(message)
        } catch (_: Throwable) {
        }
    }
}
