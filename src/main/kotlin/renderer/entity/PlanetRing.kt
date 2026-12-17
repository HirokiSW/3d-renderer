package renderer.entity

import renderer.classifications.Updatable
import renderer.mesh.Mesh3D

class PlanetRing(val mesh: Mesh3D, val planet: Planet): Updatable {
    init {
        mesh.axis = planet.mesh.axis
        mesh.scale = planet.mesh.scale
    }

    override fun updateObject(timeElapsedInMillis: Int) {
        mesh.pos = planet.mesh.pos
        mesh.spin = planet.mesh.spin
    }
}