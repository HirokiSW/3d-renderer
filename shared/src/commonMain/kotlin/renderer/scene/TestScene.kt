package renderer.scene

import renderer.classifications.Buildable
import renderer.classifications.Drawable
import renderer.classifications.Renderable
import renderer.classifications.Updatable
import renderer.constants.LightType
import renderer.core.Camera
import renderer.core.Light
import renderer.entity.MovingCube
import renderer.entity.RotatingCube
import renderer.math.Vector3
import renderer.mesh.Mesh3D
import renderer.graphics.Color

class TestScene(private val pov: Camera): Buildable {
    override fun build(
            renderables: MutableList<Renderable>,
            updatables: MutableList<Updatable>,
            drawables: MutableList<Drawable>,
            lights: MutableList<Light>,
    ) {
        val sphere = Mesh3D.loadOBJ("low_poly_sphere.obj", Vector3(10.0, 0.0, 10.0))
        renderables.add(sphere)

        val rotatingCubeMesh = Mesh3D.loadOBJ("cube.obj", Vector3(0.0, 0.0, 10.0))
        rotatingCubeMesh.scale = 0.75
        rotatingCubeMesh.color = Color(90, 160, 235)
        rotatingCubeMesh.axis = Vector3(0.4, 1.0, 0.25).normalize()
        val rotatingCube = RotatingCube(rotatingCubeMesh)
        rotatingCube.rotSpeed = 1.2
        renderables.add(rotatingCubeMesh)
        updatables.add(rotatingCube)

        val movingCubeOrigin = Vector3(5.0, 0.0, 10.0)
        val movingCubeMesh = Mesh3D.loadOBJ("cube.obj", movingCubeOrigin)
        movingCubeMesh.scale = 0.75
        movingCubeMesh.color = Color(240, 160, 70)
        val movingCube = MovingCube(movingCubeMesh, movingCubeOrigin, 1.5)
        movingCube.speed = 1.0
        renderables.add(movingCubeMesh)
        updatables.add(movingCube)

        lights.add(Light.createAmbientLight(Color.GREEN, 0.2))
        lights.add(Light.createDirectionalLight(Vector3(-1.0, -1.0, 1.0), Color.LIGHT_GRAY, 0.3))
        lights.add(Light.createPointLight(Vector3(0.0, 5.0, 5.0), 30.0, Color.WHITE, 1.0))
    }
}
