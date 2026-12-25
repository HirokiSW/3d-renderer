package renderer.entity

import renderer.math.Vector3
import renderer.mesh.Mesh3D
import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class CubeEntityTest {
    @Test
    fun rotatingCubeAdvancesSpinBySpeed() {
        val mesh = Mesh3D()
        val cube = RotatingCube(mesh)
        cube.rotSpeed = 1.5
        cube.updateObject(1000)
        assertNear(1.5, mesh.spin)
        cube.updateObject(500)
        assertNear(2.25, mesh.spin)
    }

    @Test
    fun movingCubeOscillatesAlongXAroundOrigin() {
        val mesh = Mesh3D()
        val origin = Vector3(5.0, 0.0, 10.0)
        val cube = MovingCube(mesh, origin, 1.5)
        cube.speed = PI/2.0
        assertEquals(origin, mesh.pos)
        cube.updateObject(1000)
        assertNear(6.5, mesh.pos.x)
        assertNear(0.0, mesh.pos.y)
        assertNear(10.0, mesh.pos.z)
        cube.updateObject(1000)
        assertNear(5.0, mesh.pos.x)
    }

    private fun assertNear(expected: Double, actual: Double) {
        assertTrue(kotlin.math.abs(expected - actual) < 1e-9, "Expected $expected but was $actual")
    }
}
