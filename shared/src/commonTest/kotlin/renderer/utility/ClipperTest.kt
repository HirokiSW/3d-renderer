package renderer.utility

import renderer.constants.Screen
import renderer.math.Vector3
import renderer.mesh.Triangle3D
import renderer.testutil.resetGlobalState
import kotlin.math.abs
import kotlin.math.sqrt
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ClipperTest {
    @BeforeTest
    fun setUp() = resetGlobalState()

    @AfterTest
    fun tearDown() = resetGlobalState()

    private fun triangle(
        p1: Vector3,
        p2: Vector3,
        p3: Vector3,
        n1: Vector3 = Vector3(0.0, 0.0, 1.0),
        n2: Vector3 = Vector3(0.0, 0.0, 1.0),
        n3: Vector3 = Vector3(0.0, 0.0, 1.0),
        wp1: Vector3 = Vector3(),
        wp2: Vector3 = Vector3(),
        wp3: Vector3 = Vector3()
    ) = Triangle3D(
        p1 = p1, p2 = p2, p3 = p3,
        n1 = n1, n2 = n2, n3 = n3,
        wp1 = wp1, wp2 = wp2, wp3 = wp3
    )

    @Test
    fun depthClipKeepsFullyInsideTriangle() {
        val tri = triangle(
            Vector3(0.0, 0.0, 2.0),
            Vector3(1.0, 0.0, 2.0),
            Vector3(0.0, 1.0, 2.0)
        )
        val clipped = Clipper.depthClip(tri)
        assertEquals(1, clipped.size)
        assertEquals(tri, clipped[0])
    }

    @Test
    fun depthClipDropsFullyOutsideTriangle() {
        val tri = triangle(
            Vector3(0.0, 0.0, 0.5),
            Vector3(1.0, 0.0, 0.5),
            Vector3(0.0, 1.0, 0.5)
        )
        assertTrue(Clipper.depthClip(tri).isEmpty())
    }

    @Test
    fun depthClipPartlyInsideInterpolatesAttributes() {
        val tri = triangle(
            p1 = Vector3(0.0, 0.0, 3.0),
            p2 = Vector3(3.0, 0.0, 0.0),
            p3 = Vector3(0.0, 3.0, 0.0),
            n1 = Vector3(1.0, 0.0, 0.0),
            n2 = Vector3(0.0, 1.0, 0.0),
            n3 = Vector3(0.0, 0.0, 1.0),
            wp1 = Vector3(4.0, 0.0, 0.0),
            wp2 = Vector3(10.0, 0.0, 0.0),
            wp3 = Vector3(0.0, 0.0, 10.0)
        )
        val clipped = Clipper.depthClip(tri)
        assertEquals(1, clipped.size)
        val cut = clipped[0]
        // Inside vertex is kept.
        assertNear(0.0, cut.p1.x)
        assertNear(0.0, cut.p1.y)
        assertNear(3.0, cut.p1.z)
        // p1->p2 reaches z=1 at t=2/3: point (2, 0, 1).
        assertNear(2.0, cut.p2.x)
        assertNear(0.0, cut.p2.y)
        assertNear(1.0, cut.p2.z)
        // p1->p3 reaches z=1 at t=2/3: point (0, 2, 1).
        assertNear(0.0, cut.p3.x)
        assertNear(2.0, cut.p3.y)
        assertNear(1.0, cut.p3.z)
        // Normal interpolation: wa=1/3, wb=2/3 -> (1/3, 2/3, 0), normalized.
        val cutNormal = cut.n2
        assertNear(1.0 / sqrt(5.0), cutNormal.x)
        assertNear(2.0 / sqrt(5.0), cutNormal.y)
        assertNear(0.0, cutNormal.z)
        // World attribute interpolation: wp1*(1/3) + wp2*(2/3) -> x=8.
        assertNear(4.0, cut.wp1.x)
        assertNear(8.0, cut.wp2.x)
        assertNear(0.0, cut.wp2.z)
        assertNear(4.0 / 3.0, cut.wp3.x)
        assertNear(20.0 / 3.0, cut.wp3.z)
    }

    @Test
    fun depthClipPartlyInsideProducesTwoTriangles() {
        val tri = triangle(
            Vector3(0.0, 0.0, 3.0),
            Vector3(3.0, 0.0, 2.0),
            Vector3(0.0, 3.0, 0.0)
        )
        val clipped = Clipper.depthClip(tri)
        assertEquals(2, clipped.size)
        for (cut in clipped) {
            for (p in listOf(cut.p1, cut.p2, cut.p3)) {
                assertTrue(p.z >= 1.0 - 1e-9, "Clipped point must stay inside depth plane, z=${p.z}")
            }
        }
    }

    @Test
    fun screenClipKeepsFullyInsideTriangle() {
        val tri = triangle(
            Vector3(100.0, 100.0, 0.5),
            Vector3(200.0, 100.0, 0.5),
            Vector3(150.0, 200.0, 0.5)
        )
        val clipped = Clipper.screenClip(tri)
        assertEquals(1, clipped.size)
        assertEquals(tri, clipped[0])
    }

    @Test
    fun screenClipDropsFullyOutsideTriangle() {
        val tri = triangle(
            Vector3(-10.0, 100.0, 0.5),
            Vector3(-20.0, 100.0, 0.5),
            Vector3(-15.0, 200.0, 0.5)
        )
        assertTrue(Clipper.screenClip(tri).isEmpty())
    }

    @Test
    fun screenClipPartlyInsideInterpolatesAttributes() {
        Screen.WIDTH = 101
        Screen.HEIGHT = 400
        val tri = triangle(
            p1 = Vector3(50.0, 100.0, 0.5, 1.0),
            p2 = Vector3(150.0, 100.0, 0.5, 3.0),
            p3 = Vector3(50.0, 300.0, 0.5, 1.0),
            n1 = Vector3(1.0, 0.0, 0.0),
            n2 = Vector3(0.0, 1.0, 0.0),
            n3 = Vector3(0.0, 0.0, 1.0),
            wp1 = Vector3(2.0, 0.0, 0.0),
            wp2 = Vector3(10.0, 20.0, 30.0),
            wp3 = Vector3(0.0, 4.0, 8.0)
        )
        val clipped = Clipper.screenClip(tri)
        assertEquals(2, clipped.size)
        for (cut in clipped) {
            for (p in listOf(cut.p1, cut.p2, cut.p3)) {
                assertTrue(p.x >= -1e-9, "x must stay >= 0, was ${p.x}")
                assertTrue(p.x <= 100.0 + 1e-9, "x must stay <= 100, was ${p.x}")
            }
        }
        // Right clip plane is x = Screen.WIDTH - 1 = 100.
        // sharedPoint = p1->p2 at t=0.5 = (100,100), otherPoint = p3->p2 at t=0.5 = (100,200).
        val first = clipped[0]
        val second = clipped[1]
        assertNear(100.0, first.p3.x)
        assertNear(100.0, first.p3.y)
        assertNear(2.0, first.p3.w)
        assertNear(100.0, second.p2.x)
        assertNear(100.0, second.p2.y)
        assertNear(2.0, second.p2.w)
        assertNear(100.0, second.p3.x)
        assertNear(200.0, second.p3.y)
        assertNear(2.0, second.p3.w)

        // wa = 1.0*0.5, wb = 3.0*0.5 -> (start*0.5 + end*1.5) / 2.
        val root10 = sqrt(10.0)
        val sharedNormal = first.n3
        assertNear(1.0 / root10, sharedNormal.x)
        assertNear(3.0 / root10, sharedNormal.y)
        assertNear(0.0, sharedNormal.z)
        assertNear(second.n2.x, sharedNormal.x)
        assertNear(second.n2.y, sharedNormal.y)
        assertNear(second.n2.z, sharedNormal.z)
        val otherNormal = second.n3
        assertNear(0.0, otherNormal.x)
        assertNear(3.0 / root10, otherNormal.y)
        assertNear(1.0 / root10, otherNormal.z)

        // sharedWorld = (wp1*0.5 + wp2*1.5)/2 = (8, 15, 22.5).
        assertNear(8.0, first.wp3.x)
        assertNear(15.0, first.wp3.y)
        assertNear(22.5, first.wp3.z)
        assertNear(8.0, second.wp2.x)
        assertNear(15.0, second.wp2.y)
        assertNear(22.5, second.wp2.z)
        // otherWorld = (wp3*0.5 + wp2*1.5)/2 = (7.5, 16, 24.5).
        assertNear(7.5, second.wp3.x)
        assertNear(16.0, second.wp3.y)
        assertNear(24.5, second.wp3.z)
    }

    private fun assertNear(expected: Double, actual: Double) {
        assertTrue(abs(expected - actual) < 1e-9, "Expected $expected but was $actual")
    }
}
