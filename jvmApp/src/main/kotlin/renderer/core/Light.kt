package renderer.core

import renderer.constants.LightType
import renderer.math.Vector3
import renderer.mesh.Triangle3D
import renderer.graphics.Color
import kotlin.math.cos
import kotlin.math.sqrt

class Light private constructor(
        val type: LightType,
        val color: Color,
        val intensity: Double
) {
    val colorR = color.red/255.0
    val colorG = color.green/255.0
    val colorB = color.blue/255.0
    var direction = Vector3(0.0, -1.0, 0.0)
    var position = Vector3()
    var range = 0.0
    var cutoff = 0.0

    fun lightUp(tri: Triangle3D) {
        val n = tri.worldNormal
        val c = tri.worldCentroid
        tri.addLighting(color, amountAt(n.x, n.y, n.z, c.x, c.y, c.z))
    }

    fun amountAt(nx: Double, ny: Double, nz: Double, px: Double, py: Double, pz: Double): Double {
        if (type == LightType.AMBIENT) return intensity

        val dirLength = sqrt(direction.x*direction.x + direction.y*direction.y + direction.z*direction.z)
        if (type == LightType.DIRECTIONAL) {
            if (dirLength == 0.0) return 0.0
            val facing = -(nx*direction.x + ny*direction.y + nz*direction.z)/dirLength
            return maxOf(0.0, facing)*intensity
        }

        val dx = px - position.x
        val dy = py - position.y
        val dz = pz - position.z
        val dist = sqrt(dx*dx + dy*dy + dz*dz)
        if (dist == 0.0 || dist >= range) return 0.0
        val facing = -(nx*dx + ny*dy + nz*dz)/dist
        if (facing <= 0.0) return 0.0
        val falloff = 1.0 - dist/range
        var amount = facing*falloff*falloff*intensity
        if (type == LightType.SPOT) {
            if (dirLength == 0.0) return 0.0
            val along = (dx*direction.x + dy*direction.y + dz*direction.z)/(dist*dirLength)
            if (along <= cutoff) return 0.0
            amount *= (along - cutoff)/(1.0 - cutoff)
        }
        return amount
    }

    companion object {
        fun createAmbientLight(color: Color, intensity: Double): Light {
            return Light(LightType.AMBIENT, color, intensity)
        }
        fun createPointLight(position: Vector3, range: Double, color: Color, intensity: Double): Light {
            val l = Light(LightType.POINT, color, intensity)
            l.position = position
            l.range = range
            return l
        }
        fun createDirectionalLight(direction: Vector3, color: Color, intensity: Double): Light {
            val l = Light(LightType.DIRECTIONAL, color, intensity)
            l.direction = direction
            return l
        }
        fun createSpotLight(position: Vector3, direction: Vector3, angRad: Double, range: Double, color: Color, intensity: Double): Light {
            val l = Light(LightType.SPOT, color, intensity)
            l.position = position
            l.direction = direction
            l.range = range
            l.cutoff = cos(angRad)
            return l
        }
    }
}