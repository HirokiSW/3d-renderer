package renderer.core

import renderer.constants.LightType
import renderer.math.Vector3
import renderer.mesh.Triangle3D
import java.awt.Color
import kotlin.math.cos

class Light private constructor(
        val type: LightType,
        val color: Color,
        val intensity: Double
) {
    var direction = Vector3(0.0, -1.0, 0.0)
    var position = Vector3()
    var range = 0.0
    var cutoff = 0.0

    fun lightUp(tri: Triangle3D) {
        when (type) {
            LightType.AMBIENT -> {
                tri.addLighting(color, intensity)
            }
            LightType.POINT -> {
                val toTri = tri.worldCentroid - position
                val dist = toTri.length()
                if (dist < range) {
                    val dir = toTri.normalize()
                    val attenuation = 1.0 - dist/range
                    val factor = maxOf(0.0, tri.worldNormal.dot(-dir))
                    tri.addLighting(color, factor*attenuation*intensity)
                }
            }
            LightType.DIRECTIONAL -> {
                val factor = maxOf(0.0, tri.worldNormal.dot(-direction.normalize()))
                tri.addLighting(color, factor*intensity)
            }
            LightType.SPOT -> {
                val toTri = tri.worldCentroid - position
                val dist = toTri.length()
                if (dist < range) {
                    val dir = toTri.normalize()
                    if (dir.dot(direction.normalize()) > cutoff) {
                        val attenuation = 1.0 - dist/range
                        val factor = maxOf(0.0, tri.worldNormal.dot(-dir))
                        tri.addLighting(color, factor*attenuation*intensity)
                    }
                }
            }
        }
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