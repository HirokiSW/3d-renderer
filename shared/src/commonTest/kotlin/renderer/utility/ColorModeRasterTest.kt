package renderer.utility

import renderer.constants.Perspective
import renderer.constants.Properties
import renderer.constants.RenderMode
import renderer.constants.Screen
import renderer.core.Light
import renderer.graphics.Color
import renderer.math.Vector3
import renderer.mesh.Mesh3D
import renderer.mesh.Triangle3D
import renderer.testutil.resetGlobalState
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

class ColorModeRasterTest {
    @BeforeTest
    fun setUp() = resetGlobalState()

    @AfterTest
    fun tearDown() = resetGlobalState()

    @Test
    fun colorModeUsesTriangleColorWhileLightModeUsesDefaultFill() {
        Screen.WIDTH = 16
        Screen.HEIGHT = 16
        Perspective.ASPECT_RATIO = 1.0
        ZBuffer.clear()

        val meshColor = Color(200, 100, 50)
        val tri = Triangle3D(
            p1 = Vector3(0.0, 0.0, 0.5),
            p2 = Vector3(10.0, 0.0, 0.5),
            p3 = Vector3(0.0, 10.0, 0.5),
            color = meshColor,
            n1 = Vector3(0.0, 0.0, 1.0),
            n2 = Vector3(0.0, 0.0, 1.0),
            n3 = Vector3(0.0, 0.0, 1.0)
        )
        val lights = mutableListOf(Light.createAmbientLight(Color.WHITE, 1.0))
        val pixelIndex = 1 * Screen.WIDTH + 1

        RenderMode.switchTo(RenderMode.LIGHT)
        ZBuffer.clear()
        ZBuffer.rasterize(tri, lights)
        assertEquals(Properties.DEFAULT_FILL_COLOR.rgb, ZBuffer.pixels[pixelIndex])

        RenderMode.switchTo(RenderMode.COLOR)
        ZBuffer.clear()
        ZBuffer.rasterize(tri, lights)
        assertEquals(meshColor.rgb, ZBuffer.pixels[pixelIndex])
    }

    @Test
    fun projectorCarriesMeshColorToTransformedTriangles() {
        val obj = """
            v 0 0 0
            v 1 0 0
            v 0 1 0
            f 1 2 3
        """.trimIndent()
        val meshColor = Color(200, 100, 50)
        val mesh = Mesh3D.parseOBJ(obj)
        mesh.color = meshColor
        val transformed = Projector.transform(mesh.tris, mesh)
        assertEquals(1, transformed.size)
        assertEquals(meshColor, transformed[0].color)
    }
}
