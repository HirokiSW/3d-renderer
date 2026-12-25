package renderer.entity

import renderer.classifications.Updatable
import renderer.math.Vector3
import renderer.mesh.Mesh3D
import kotlin.math.PI
import kotlin.math.sin

class MovingCube(val mesh: Mesh3D, val origin: Vector3, val amplitude: Double): Updatable {
    var speed = 0.0
    private var phase = 0.0

    init {
        place()
    }

    override fun updateObject(timeElapsedInMillis: Int) {
        val dt = timeElapsedInMillis/1000.0
        phase = (phase + speed*dt) % (2.0*PI)
        place()
    }

    private fun place() {
        mesh.pos = Vector3(origin.x + sin(phase)*amplitude, origin.y, origin.z)
    }
}
