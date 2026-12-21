package renderer.scene

import renderer.classifications.Buildable
import renderer.classifications.Drawable
import renderer.classifications.Renderable
import renderer.classifications.Updatable
import renderer.constants.LightType
import renderer.core.Camera
import renderer.core.Light
import renderer.entity.Flashlight
import renderer.math.Vector3
import renderer.mesh.Mesh3D
import java.awt.Color

class MountainsScene(private val pov: Camera): Buildable {
    override fun build(
        renderables: MutableList<Renderable>,
        updatables: MutableList<Updatable>,
        drawables: MutableList<Drawable>,
        lights: MutableList<Light>,
    ) {
        val test = Mesh3D.loadOBJ("mountains.obj", Vector3(0.0, -10.0, 0.0))
        test.color = Color.green
        renderables.add(test)
        lights.add(Light.createAmbientLight(Color(255, 255, 240), 0.2))
        lights.add(Light.createDirectionalLight(Vector3(-1.0, -1.0, 1.0), Color(255, 255, 240), 0.3))
        updatables.add(Flashlight(pov, lights))
    }
}