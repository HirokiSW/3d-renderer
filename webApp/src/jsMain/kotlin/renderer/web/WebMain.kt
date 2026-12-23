package renderer.web

import kotlinx.browser.document
import kotlinx.browser.window
import org.w3c.dom.HTMLElement
import renderer.core.Game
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
            Game()
            setElementHidden("loading", true)
            setElementText("status", "Loaded ${entries.size} models: ${counts.joinToString(", ")}")
            console.log("Game initialized with ${entries.size} models")
        }
        .catch { error ->
            val message = error.message ?: error.toString()
            setElementHidden("loading", true)
            setElementHidden("error", false)
            setElementText("error", "Failed to load models: $message")
            console.error("Failed to load models: $message")
        }
}
