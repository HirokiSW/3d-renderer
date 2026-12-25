package renderer.entity

import renderer.classifications.Updatable
import renderer.mesh.Mesh3D
import kotlin.math.PI

class RotatingCube(val mesh: Mesh3D): Updatable {
    var rotSpeed = 0.0
    private var spinAngle = 0.0

    override fun updateObject(timeElapsedInMillis: Int) {
        val dt = timeElapsedInMillis/1000.0
        spinAngle = (spinAngle + rotSpeed*dt) % (2.0*PI)
        mesh.spin = spinAngle
    }
}
