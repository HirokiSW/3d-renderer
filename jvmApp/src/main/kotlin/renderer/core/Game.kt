package renderer.core

import renderer.classifications.Buildable
import renderer.classifications.Drawable
import renderer.classifications.Renderable
import renderer.classifications.Updatable
import renderer.constants.Perspective
import renderer.constants.Properties
import renderer.constants.RenderMode
import renderer.constants.Screen
import renderer.graphics.Painter
import renderer.mesh.Triangle3D
import renderer.scene.SolarSystemScene
import renderer.scene.TestScene
import renderer.utility.ZBuffer

class Game {
    val pov = Camera()
    private val controller = Controller(pov)
    private val renderables = mutableListOf<Renderable>()
    private val drawables = mutableListOf<Drawable>()
    private val updatables = mutableListOf<Updatable>()
    private val buildables = mutableListOf<Buildable>()
    private val lights = mutableListOf<Light>()
    private var sceneIndex = 0

    init {
        buildables.add(SolarSystemScene(pov))
        buildables.add(TestScene(pov))
        loadScene()
    }

    fun setViewport(width: Int, height: Int) {
        Screen.WIDTH = width
        Screen.HEIGHT = height
        Perspective.ASPECT_RATIO = Screen.WIDTH.toDouble()/Screen.HEIGHT
    }

    fun press(key: InputKey) {
        controller.press(key)
    }

    fun release(key: InputKey) {
        controller.release(key)
    }

    fun releaseAll() {
        controller.releaseAll()
    }

    fun update(elapsedMs: Int) {
        if (Properties.NEXT_SCENE_REQUESTED) toggleScene()
        updateObjects(elapsedMs)
    }

    private fun updateObjects(elapsedMs: Int) {
        // QUIRK Q1: the original update loop runs twice per frame (Appendix C, Q1).
        // Preserve it for v1; fixing it would halve camera and animation speeds.
        updatables.forEach { it.updateObject(elapsedMs) }
        updatables.forEach { it.updateObject(elapsedMs) }
    }

    fun render(painter: Painter) {
        val allTris = mutableListOf<Triangle3D>()
        renderables.forEach { rdr -> allTris.addAll(rdr.trisToRender(pov)) }
        if (RenderMode.current >= RenderMode.LIGHT) {
            allTris.sortBy { it.viewDepth() }
            ZBuffer.clear()
            allTris.forEach { ZBuffer.rasterize(it, lights) }
            painter.clear(Properties.BACKGROUND_COLOR)
            painter.presentFrame(ZBuffer.pixels, Screen.WIDTH, Screen.HEIGHT)
        } else {
            allTris.sortByDescending { it.viewDepth() }
            painter.clear(Properties.BACKGROUND_COLOR)
            allTris.forEach { it.draw(painter) }
        }
        drawables.forEach { it.draw(painter) }
    }

    private fun loadScene() {
        renderables.clear()
        drawables.clear()
        updatables.clear()
        lights.clear()
        pov.reset()
        updatables.add(pov)
        buildables[sceneIndex].build(renderables, updatables, drawables, lights)
    }

    private fun toggleScene() {
        Properties.NEXT_SCENE_REQUESTED = false
        sceneIndex = (sceneIndex + 1) % buildables.size
        loadScene()
    }
}
