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
import renderer.mesh.Triangle3D
import renderer.scene.SolarSystemScene
import renderer.scene.TestScene
import renderer.utility.ZBuffer
import java.awt.Dimension
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.RenderingHints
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
        g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF)
        g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_SPEED)
        g2d.background = java.awt.Color(
            Properties.BACKGROUND_COLOR.red,
            Properties.BACKGROUND_COLOR.green,
            Properties.BACKGROUND_COLOR.blue
        )
        g2d.clearRect(0, 0, width, height)
        renderGraphics(g2d)
        g2d.transform = revert
    }

    fun renderGraphics(g2d: Graphics2D) {
        val allTris = mutableListOf<Triangle3D>()
        renderables.forEach { rdr -> allTris.addAll(rdr.trisToRender(pov)) }
        if (RenderMode.current >= RenderMode.LIGHT) {
            allTris.sortBy { it.viewDepth() }
            ZBuffer.clear()
            allTris.forEach { ZBuffer.rasterize(it, lights) }
            ZBuffer.draw(g2d)
        } else {
            allTris.sortByDescending { it.viewDepth() }
            allTris.forEach { it.draw(g2d) }
        }
        drawables.forEach { it.draw(g2d) }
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