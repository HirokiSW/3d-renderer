package renderer.mesh

import renderer.classifications.Drawable
import renderer.constants.Properties
import renderer.constants.RenderMode
import renderer.math.Matrix4
import renderer.math.Vector3
import renderer.graphics.Color
import renderer.graphics.Painter

data class Triangle3D(
        var p1: Vector3 = Vector3(),
        var p2: Vector3 = Vector3(),
        var p3: Vector3 = Vector3(),
        var color: Color = Properties.DEFAULT_FILL_COLOR,
        var worldNormal: Vector3 = Vector3(),
        var worldCentroid: Vector3 = Vector3(),
        var emissive: Boolean = false,
        var n1: Vector3 = Vector3(),
        var n2: Vector3 = Vector3(),
        var n3: Vector3 = Vector3(),
        var wp1: Vector3 = Vector3(),
        var wp2: Vector3 = Vector3(),
        var wp3: Vector3 = Vector3()
): Drawable {
    var lightR = 0.0
    var lightG = 0.0
    var lightB = 0.0
    var tint = 1.0

    fun addLighting(lightColor: Color, amount: Double) {
        lightR += lightColor.red/255.0*amount
        lightG += lightColor.green/255.0*amount
        lightB += lightColor.blue/255.0*amount
    }

    override fun draw(painter: Painter) {
        val outline = Properties.OUTLINE_COLOR ?: Color.WHITE
        when (RenderMode.current) {
            RenderMode.WIREFRAME -> {
                painter.strokeTriangle(p1.x, p1.y, p2.x, p2.y, p3.x, p3.y, outline, Properties.OUTLINE_WIDTH)
            }
            RenderMode.SOLID -> {
                painter.fillTriangle(p1.x, p1.y, p2.x, p2.y, p3.x, p3.y, Properties.DEFAULT_FILL_COLOR)
                painter.strokeTriangle(p1.x, p1.y, p2.x, p2.y, p3.x, p3.y, outline, Properties.OUTLINE_WIDTH)
            }
            else -> { }
        }
    }

    operator fun timesAssign(m: Matrix4) { p1 = m*p1; p2 = m*p2; p3 = m*p3 }

    fun centroid() = (p1 + p2 + p3)/3.0
    fun normal() = ((p2 - p1).cross(p3 - p1)).normalize()
    fun viewDepth() = (p1.z + p2.z + p3.z)/3.0
}