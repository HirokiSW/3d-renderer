package renderer.mesh

import renderer.math.Vector3
import renderer.testutil.resetGlobalState
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ObjParserTest {
    @BeforeTest
    fun setUp() = resetGlobalState()

    @AfterTest
    fun tearDown() = resetGlobalState()

    @Test
    fun parsesTriangleAndComputesVertexNormals() {
        val obj = """
            v 0 0 0
            v 1 0 0
            v 0 1 0
            f 1 2 3
        """.trimIndent()
        val mesh = Mesh3D.parseOBJ(obj)
        assertEquals(1, mesh.tris.size)
        val tri = mesh.tris[0]
        assertEquals(Vector3(0.0, 0.0, 0.0), tri.p1)
        assertEquals(Vector3(1.0, 0.0, 0.0), tri.p2)
        assertEquals(Vector3(0.0, 1.0, 0.0), tri.p3)
        assertVectorEquals(Vector3(0.0, 0.0, 1.0), tri.n1)
        assertVectorEquals(Vector3(0.0, 0.0, 1.0), tri.n2)
        assertVectorEquals(Vector3(0.0, 0.0, 1.0), tri.n3)
    }

    @Test
    fun splitsQuadsInFanOrderAndSkipsDegenerateFaces() {
        val obj = """
            v 0 0 0
            v 1 0 0
            v 1 1 0
            v 0 1 0
            v 0 0 1
            f 1 2 3 4
            f 1 2 5
            f 1 1 2
        """.trimIndent()
        val mesh = Mesh3D.parseOBJ(obj)
        // Quad -> 2 triangles, triangle face -> 1, degenerate face -> skipped.
        assertEquals(3, mesh.tris.size)
        // Fan order for quad 1 2 3 4: (1,2,3), then (1,3,4).
        assertEquals(Vector3(0.0, 0.0, 0.0), mesh.tris[0].p1)
        assertEquals(Vector3(1.0, 0.0, 0.0), mesh.tris[0].p2)
        assertEquals(Vector3(1.0, 1.0, 0.0), mesh.tris[0].p3)
        assertEquals(Vector3(0.0, 0.0, 0.0), mesh.tris[1].p1)
        assertEquals(Vector3(1.0, 1.0, 0.0), mesh.tris[1].p2)
        assertEquals(Vector3(0.0, 1.0, 0.0), mesh.tris[1].p3)
        // Third triangle comes from face 1 2 5.
        assertEquals(Vector3(0.0, 0.0, 0.0), mesh.tris[2].p1)
        assertEquals(Vector3(1.0, 0.0, 0.0), mesh.tris[2].p2)
        assertEquals(Vector3(0.0, 0.0, 1.0), mesh.tris[2].p3)
        for (tri in mesh.tris) {
            assertNear(1.0, tri.n1.length())
            assertNear(1.0, tri.n2.length())
            assertNear(1.0, tri.n3.length())
        }
    }

    @Test
    fun parseObjKeepsProvidedPosition() {
        val obj = """
            v 0 0 0
            v 1 0 0
            v 0 1 0
            f 1 2 3
        """.trimIndent()
        val mesh = Mesh3D.parseOBJ(obj, Vector3(3.0, 4.0, 5.0))
        assertEquals(Vector3(3.0, 4.0, 5.0), mesh.pos)
    }

    @Test
    fun missingModelReturnsEmptyMeshAtRequestedPosition() {
        val mesh = Mesh3D.loadOBJ("does_not_exist.obj", Vector3(1.0, 2.0, 3.0))
        assertTrue(mesh.tris.isEmpty())
        assertEquals(Vector3(1.0, 2.0, 3.0), mesh.pos)
    }

    private fun assertVectorEquals(expected: Vector3, actual: Vector3) {
        assertNear(expected.x, actual.x)
        assertNear(expected.y, actual.y)
        assertNear(expected.z, actual.z)
    }

    private fun assertNear(expected: Double, actual: Double) {
        assertTrue(kotlin.math.abs(expected - actual) < 1e-9, "Expected $expected but was $actual")
    }
}
