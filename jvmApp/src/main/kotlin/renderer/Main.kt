package renderer

import renderer.platform.JvmModelResources
import renderer.window.Frame

fun main() {
    JvmModelResources.registerAll()
    val frame = Frame()
    frame.setUpGUI()
}