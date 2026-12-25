package renderer.math

import kotlin.math.PI
import kotlin.math.abs
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class MathTest {
    @Test
    fun vector3Basics() {
        val a = Vector3(1.0, 2.0, 3.0)
        val b = Vector3(-2.0, 0.5, 4.0)
        assertNear(1.0 * -2.0 + 2.0 * 0.5 + 3.0 * 4.0, a.dot(b))
        val cross = a.cross(b)
        assertNear(0.0, cross.dot(a))
        assertNear(0.0, cross.dot(b))
        assertNear(kotlin.math.sqrt(14.0), a.length())
        assertNear(1.0, a.normalize().length())
        val half = a.lerp(b, 0.5)
        assertNear(-0.5, half.x)
        assertNear(1.25, half.y)
        assertNear(3.5, half.z)
        val v = Vector3(1.0, -2.0, 0.5)
        assertNear(v.length(), v.rotate(Vector3(0.3, 1.0, -0.7), 1.234).length())
    }

    @Test
    fun matrix4IdentityLeavesVectorUnchanged() {
        val v = Vector3(1.5, -2.5, 3.5)
        val result = Matrix4.identity() * v
        assertNear(v.x, result.x)
        assertNear(v.y, result.y)
        assertNear(v.z, result.z)
        assertNear(v.w, result.w)
    }

    @Test
    fun matrix4RotationsKeepVectorLength() {
        val v = Vector3(0.3, -1.2, 2.4)
        val length = v.length()
        val angle = 0.7
        val rotations = listOf(
            Matrix4.rotationX(angle),
            Matrix4.rotationY(angle),
            Matrix4.rotationZ(angle),
            Matrix4.rotationSpin(Vector3(1.0, 2.0, 3.0).normalize(), angle),
            Matrix4.rotationTilt(Vector3(0.2, 0.9, -0.2).normalize(), Vector3.worldUp())
        )
        for (rotation in rotations) {
            assertNear(length, (rotation * v).length())
        }
    }

    @Test
    fun matrix4TranslationAndMultiplication() {
        val translation = Matrix4.translation(Vector3(2.0, -3.0, 4.0))
        val translated = translation * Vector3(1.0, 1.0, 1.0)
        assertNear(3.5, translated.x)
        assertNear(-2.0, translated.y)
        assertNear(5.0, translated.z)

        val identity = Matrix4.identity()
        val rotation = Matrix4.rotationY(PI / 3.0)
        assertEquals(rotation, identity * rotation)
        assertEquals(rotation, rotation * identity)
        assertEquals(rotation, identity * rotation * identity)
    }

    private fun assertNear(expected: Double, actual: Double) {
        assertTrue(abs(expected - actual) < 1e-9, "Expected $expected but was $actual")
    }
}
