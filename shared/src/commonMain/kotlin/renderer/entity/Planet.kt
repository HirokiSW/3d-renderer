package renderer.entity

import renderer.classifications.Updatable
import renderer.math.Vector3
import renderer.mesh.Mesh3D
import renderer.utility.Rng
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

class Planet(val mesh: Mesh3D, val center: Vector3, val radius: Double): Updatable {
    var revSpeed = 0.0
    var rotSpeed = 0.0
    private var orbitAngle = Rng.random.nextDouble()*2.0*PI
    private var spinAngle = 0.0

    init {
        place()
    }

    override fun updateObject(timeElapsedInMillis: Int) {
        val dt = timeElapsedInMillis/1000.0
        orbitAngle = (orbitAngle + revSpeed*dt) % (2.0*PI)
        spinAngle = (spinAngle + rotSpeed*dt) % (2.0*PI)
        place()
        mesh.spin = spinAngle
    }

    private fun place() {
        mesh.pos = Vector3(
            center.x + cos(orbitAngle)*radius,
            center.y,
            center.z + sin(orbitAngle)*radius
        )
    }
}