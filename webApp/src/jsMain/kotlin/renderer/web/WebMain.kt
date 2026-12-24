package renderer.web

import kotlinx.browser.document
import kotlinx.browser.window
import org.w3c.dom.HTMLCanvasElement
import org.w3c.dom.HTMLElement
import renderer.constants.RenderMode
import renderer.core.Game
import renderer.core.InputKey
import renderer.mesh.Mesh3D
import renderer.platform.ModelResources
import kotlin.js.Promise

private external val console: dynamic

private fun fetchText(url: String): Promise<String> =
    window.fetch(url)
        .then { response ->
            if (!response.ok) {
                throw IllegalStateException("Failed to fetch $url (HTTP ${response.status})")
            }
            response
        }
        .then { response -> response.text() }
        .then { text -> text }

private fun setElementText(id: String, text: String) {
    document.getElementById(id)?.textContent = text
}

private fun setElementHidden(id: String, hidden: Boolean) {
    (document.getElementById(id) as? HTMLElement)?.hidden = hidden
}

fun main() {
    setElementHidden("error", true)
    setElementHidden("controls", true)
    setElementHidden("loading", false)
    setElementText("loading", "Loading models...")
    setElementText("status", "")

    fetchText("models/index.txt")
        .then { indexText ->
            val names = indexText.lineSequence()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .toList()
            if (names.isEmpty()) {
                throw IllegalStateException("Model index is empty")
            }
            val requests: Array<Promise<Pair<String, String>>> = names.map { name ->
                fetchText("models/$name").then { text -> Pair(name, text) }
            }.toTypedArray()
            Promise.all(requests)
        }
        .then { entries ->
            val counts = mutableListOf<String>()
            for (entry in entries) {
                val name = entry.first
                val text = entry.second
                val mesh = Mesh3D.parseOBJ(text)
                println("Model $name: ${mesh.tris.size} triangles")
                counts.add("$name (${mesh.tris.size} triangles)")
                ModelResources.register(name, text)
            }
            val game = Game()
            val canvas = (document.getElementById("canvas") as? HTMLCanvasElement)
                ?: throw IllegalStateException("Missing #canvas element")

            val options = parseDevHash(window.location.hash)
            val mode = options.mode ?: RenderMode.current
            RenderMode.switchTo(mode)

            // Default startup is SolarSystemScene like the desktop app. The dev pose/compare
            // harness selects the placeholder TestScene and applies the requested pose.
            val harnessActive = options.compareValue != null || options.poseSpecified
            val pose = WEB_POSES[options.poseIndex]
            if (harnessActive) {
                game.press(InputKey.NUM_6)
                game.update(0)
                game.release(InputKey.NUM_6)
                applyWebPose(game.pov, pose)
                document.body?.asDynamic()?.classList?.add("harness")
            }

            val painter = CanvasPainter(canvas)
            val input = WebInput(game)
            input.attach()
            val perfOverlay = PerfOverlay.create(window.location.search)
            val controls = ControlsUi(game, perfOverlay)
            controls.attach()
            val fixedViewport = if (harnessActive) ViewportSize(640, 360) else null
            val loop = WebLoop(
                game,
                canvas,
                painter,
                perfOverlay,
                fixedViewport = fixedViewport,
                onAfterUpdate = { controls.sync() }
            )
            loop.start()

            setElementHidden("loading", true)
            setElementHidden("controls", false)
            val sceneName = if (harnessActive) "TestScene" else "SolarSystemScene"
            val renderedText = if (harnessActive) {
                "Rendered $sceneName with ${mode.name} (pose: ${pose.name})"
            } else {
                "Running $sceneName with ${mode.name}"
            }
            setElementText(
                "status",
                "Loaded ${entries.size} models: ${counts.joinToString(", ")} | $renderedText"
            )
            console.log("Game initialized with ${entries.size} models")
            console.log(renderedText)

            val compareValue = options.compareValue
            if (compareValue != null) {
                val baselineUrl = if (compareValue == "1") {
                    "baseline/test_${pose.name}_${mode.name.lowercase()}.png"
                } else {
                    compareValue
                }
                val label = "test_${pose.name}_${mode.name.lowercase()}"
                compareCanvasWithBaseline(
                    canvas,
                    baselineUrl,
                    label,
                    onResult = { line ->
                        console.log(line)
                        setElementText("status", line)
                    },
                    onError = { message ->
                        console.error(message)
                        setElementText("error", message)
                        setElementHidden("error", false)
                    }
                )
            }
        }
        .catch { error ->
            val message = error.message ?: error.toString()
            setElementHidden("loading", true)
            setElementHidden("error", false)
            setElementText("error", "Failed to load models: $message")
            console.error("Failed to load models: $message")
        }
}
