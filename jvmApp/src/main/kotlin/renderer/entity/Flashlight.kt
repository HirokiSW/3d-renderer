package renderer.entity

import renderer.classifications.Updatable
import renderer.core.Camera
import renderer.core.Light
import java.awt.Color

class Flashlight(
        val pov: Camera,
        lights: MutableList<Light>,
        angRad: Double = 0.2,
        range: Double = 120.0,
        color: Color = Color(255, 245, 220),
        intensity: Double = 0.4
): Updatable {
    var offsetRight = 0.0
    var offsetUp = 0.0
    var offsetForward = 0.0
    private val light = Light.createSpotLight(pov.pos, pov.forward, angRad, range, color, intensity)

    init {
        lights.add(light)
    }

    override fun updateObject(timeElapsedInMillis: Int) {
        light.position = pov.pos + pov.right*offsetRight + pov.up*offsetUp + pov.forward*offsetForward
        light.direction = pov.forward
    }
}