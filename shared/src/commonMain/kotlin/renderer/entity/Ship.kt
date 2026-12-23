package renderer.entity

import renderer.classifications.Updatable
import renderer.constants.Direction
import renderer.core.Camera
import renderer.math.Matrix4
import renderer.math.Vector3
import renderer.mesh.Mesh3D

class Ship(val mesh: Mesh3D, val pov: Camera): Updatable {
    var offsetForward = 3.0
    var offsetUp = -0.8
    // Per-second follow rates (single update pass per frame; Q1 resolved in S8).
    var posFollow = 8.0
    var rotFollow = 12.0
    var effectFollow = 6.0
    var pushAmount = 0.4
    var bankAmount = 0.35
    var yawAmount = 0.15
    var pitchAmount = 0.15
    private var push = 0.0
    private var bank = 0.0
    private var yawTilt = 0.0
    private var pitchTilt = 0.0
    private var offset = targetOffset()
    private var right = pov.right
    private var up = pov.up
    private var forward = pov.forward

    init {
        mesh.pos = pov.pos + offset
        mesh.orientation = Matrix4.orientation(-right, up, -forward)
    }

    override fun updateObject(timeElapsedInMillis: Int) {
        val dt = timeElapsedInMillis/1000.0

        val e = minOf(1.0, effectFollow*dt)
        val move = held(pov.isMoving, Direction.FORWARD) - held(pov.isMoving, Direction.BACKWARD)
        val turnX = held(pov.isRotating, Direction.RIGHT) - held(pov.isRotating, Direction.LEFT)
        val turnY = held(pov.isRotating, Direction.UP) - held(pov.isRotating, Direction.DOWN)
        push += (move - push)*e
        bank += (turnX - bank)*e
        yawTilt += (turnX - yawTilt)*e
        pitchTilt += (turnY - pitchTilt)*e

        offset = offset.lerp(targetOffset(), minOf(1.0, posFollow*dt))
        mesh.pos = pov.pos + offset

        val f = minOf(1.0, rotFollow*dt)
        forward = forward.lerp(pov.forward, f).normalize()
        up = up.lerp(pov.up, f)
        right = up.cross(forward).normalize()
        up = forward.cross(right).normalize()

        var sr = right
        var su = up
        var sf = forward
        sr = sr.rotate(sf, bank*bankAmount)
        su = su.rotate(sf, bank*bankAmount)
        sf = sf.rotate(sr, pitchTilt*pitchAmount)
        su = su.rotate(sr, pitchTilt*pitchAmount)
        sf = sf.rotate(su, yawTilt*yawAmount)
        sr = sr.rotate(su, yawTilt*yawAmount)
        mesh.orientation = Matrix4.orientation(sr, su, sf)
    }

    private fun held(keys: Map<Direction, Boolean>, d: Direction): Double {
        return if (keys[d] == true) 1.0 else 0.0
    }

    private fun targetOffset(): Vector3 {
        return pov.forward*(offsetForward - push*pushAmount) + pov.up*offsetUp
    }
}