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
    internal val updatables = mutableListOf<Updatable>()
    private val buildables = mutableListOf<Buildable>()
    val sceneNames: List<String> = listOf("SolarSystemScene", "TestScene")
    private val lights = mutableListOf<Light>()
    private var sceneIndex = 0
    private val allTris = mutableListOf<Triangle3D>()

    val currentSceneIndex: Int
        get() = sceneIndex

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
        when (key) {
            InputKey.NUM_1 -> setRenderMode(RenderMode.WIREFRAME)
            InputKey.NUM_2 -> setRenderMode(RenderMode.SOLID)
            InputKey.NUM_3 -> setRenderMode(RenderMode.LIGHT)
            InputKey.NUM_4 -> setRenderMode(RenderMode.COLOR)
            InputKey.NUM_5 -> setRenderMode(RenderMode.SMOOTH)
            InputKey.NUM_6 -> Properties.NEXT_SCENE_REQUESTED = true
            else -> controller.press(key)
        }
    }

    fun release(key: InputKey) {
        when (key) {
            InputKey.NUM_1, InputKey.NUM_2, InputKey.NUM_3,
            InputKey.NUM_4, InputKey.NUM_5, InputKey.NUM_6 -> { }
            else -> controller.release(key)
        }
    }

    fun releaseAll() {
        controller.releaseAll()
    }

    /** Selects a render mode. The keyboard mode keys (1-5) call the same function. */
    fun setRenderMode(mode: RenderMode) {
        RenderMode.switchTo(mode)
    }

    /** Loads the scene at [index] (resets the camera and rebuilds the scene). Out-of-range indexes are ignored. */
    fun selectScene(index: Int) {
        if (index !in buildables.indices) return
        sceneIndex = index
        loadScene()
    }

    fun update(elapsedMs: Int) {
        if (Properties.NEXT_SCENE_REQUESTED) toggleScene()
        updatables.forEach { it.updateObject(elapsedMs) }
    }

    fun render(painter: Painter) {
        allTris.clear()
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
        selectScene((sceneIndex + 1) % buildables.size)
    }
}
