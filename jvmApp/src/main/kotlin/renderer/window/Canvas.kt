package renderer.window

import renderer.classifications.Buildable
import renderer.classifications.Drawable
import renderer.classifications.Renderable
import renderer.classifications.Updatable
import renderer.constants.Perspective
import renderer.constants.Properties
import renderer.constants.RenderMode
import renderer.constants.Screen
import renderer.core.Camera
import renderer.core.Controller
import renderer.core.Light
import renderer.graphics.Painter
import renderer.mesh.Triangle3D
import renderer.scene.SolarSystemScene
import renderer.scene.TestScene
import renderer.utility.ZBuffer
import java.awt.Dimension
import java.awt.Graphics
import java.awt.Graphics2D
import javax.swing.JComponent
import kotlin.math.abs

class Canvas: JComponent() {
    val pov = Camera()
    val player = Controller(pov)
    val renderables = mutableListOf<Renderable>()
    val drawables = mutableListOf<Drawable>()
    val updatables = mutableListOf<Updatable>()
    val buildables = mutableListOf<Buildable>()
    val lights = mutableListOf<Light>()
    private val painter = SwingPainter()
    private var sceneIndex = 0

    init {
        preferredSize = Dimension(Screen.WIDTH, Screen.HEIGHT)
        isFocusable = true
        requestFocusInWindow()
        addKeyListener(player)
        buildables.add(SolarSystemScene(pov))
        buildables.add(TestScene(pov))
        loadScene()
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

    override fun paintComponent(g: Graphics) {
        Screen.WIDTH = width
        Screen.HEIGHT = height
        Perspective.ASPECT_RATIO = Screen.WIDTH.toDouble()/Screen.HEIGHT
        val g2d = g as Graphics2D
        val revert = g2d.transform
        painter.begin(g2d, width, height)
        try {
            painter.clear(Properties.BACKGROUND_COLOR)
            renderGraphics(painter)
        } finally {
            painter.end()
            g2d.transform = revert
        }
    }

    fun renderGraphics(painter: Painter) {
        val allTris = mutableListOf<Triangle3D>()
        renderables.forEach { rdr -> allTris.addAll(rdr.trisToRender(pov)) }
        if (RenderMode.current >= RenderMode.LIGHT) {
            allTris.sortBy { it.viewDepth() }
            ZBuffer.clear()
            allTris.forEach { ZBuffer.rasterize(it, lights) }
            painter.presentFrame(ZBuffer.pixels, Screen.WIDTH, Screen.HEIGHT)
        } else {
            allTris.sortByDescending { it.viewDepth() }
            allTris.forEach { it.draw(painter) }
        }
        drawables.forEach { it.draw(painter) }
    }

    fun updatePositions(timeElapsedInMillis: Int) {
        if (Properties.NEXT_SCENE_REQUESTED) { toggleScene() }
        updatables.forEach { it.updateObject(timeElapsedInMillis) }
        updatables.forEach { it.updateObject(timeElapsedInMillis) }
    }

    private fun toggleScene() {
        Properties.NEXT_SCENE_REQUESTED = false
        sceneIndex = (sceneIndex + 1) % buildables.size
        loadScene()
    }
}