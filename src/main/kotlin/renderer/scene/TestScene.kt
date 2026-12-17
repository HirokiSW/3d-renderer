package renderer.scene

import renderer.classifications.Buildable
import renderer.classifications.Drawable
import renderer.classifications.Renderable
import renderer.classifications.Updatable
import renderer.constants.LightType
import renderer.core.Light
import renderer.math.Vector3
import renderer.mesh.Mesh3D
import java.awt.Color

class TestScene: Buildable {
    override fun build(
            renderables: MutableList<Renderable>,
            updatables: MutableList<Updatable>,
            drawables: MutableList<Drawable>,
            lights: MutableList<Light>,
    ) {
        val test = Mesh3D.loadOBJ("teapot.obj", Vector3(0.0, 0.0, 10.0))
        val test2 = Mesh3D.loadOBJ("low_poly_sphere.obj", Vector3(10.0, 0.0, 10.0))
        test.color = Color.pink
        renderables.add(test)
        renderables.add(test2)
        lights.add(Light.createAmbientLight(Color.GREEN, 0.2))
        lights.add(Light.createDirectionalLight(Vector3(-1.0, -1.0, 1.0), Color.LIGHT_GRAY, 0.3))
        lights.add(Light.createPointLight(Vector3(0.0, 5.0, 5.0), 30.0, Color.WHITE, 1.0))
    }
}