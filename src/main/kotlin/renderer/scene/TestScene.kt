package renderer.scene

import renderer.classifications.Buildable
import renderer.classifications.Drawable
import renderer.classifications.Renderable
import renderer.classifications.Updatable
import renderer.math.Vector3
import renderer.mesh.Mesh3D
import java.awt.Color

class TestScene: Buildable {
    override fun build(
            renderables: MutableList<Renderable>,
            updatables: MutableList<Updatable>,
            drawable: MutableList<Drawable>
    ) {
        val test = Mesh3D.loadOBJ("teapot.obj", Vector3(0.0, 0.0, 10.0))
        val test2 = Mesh3D.loadOBJ("low_poly_sphere.obj", Vector3(10.0, 0.0, 10.0))
        test.color = Color.RED
        renderables.add(test)
        renderables.add(test2)
    }
}