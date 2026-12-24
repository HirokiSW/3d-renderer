package renderer.utility

import renderer.constants.Properties
import renderer.constants.RenderMode
import renderer.constants.Screen
import renderer.core.Camera
import renderer.math.Matrix4
import renderer.math.Vector3
import renderer.mesh.Mesh3D
import renderer.mesh.Triangle3D
import renderer.graphics.Color
import kotlin.math.sqrt

object Projector {
    fun transform(tris: MutableList<Triangle3D>, mesh: Mesh3D): MutableList<Triangle3D> {
        val transformed = ArrayList<Triangle3D>(tris.size)
        val world = Matrix4.world(mesh)
        for (tri in tris) {
            val p1 = world * tri.p1
            val p2 = world * tri.p2
            val p3 = world * tri.p3
            val color = tinted(mesh.color, tri.tint)
            val worldNormal = normalOf(p1, p2, p3)
            val worldCentroid = centroidOf(p1, p2, p3)
            val n1 = rotateNormal(world, tri.n1)
            val n2 = rotateNormal(world, tri.n2)
            val n3 = rotateNormal(world, tri.n3)
            transformed.add(Triangle3D(
                p1, p2, p3,
                color, worldNormal, worldCentroid, mesh.emissive,
                n1, n2, n3,
                p1, p2, p3
            ))
        }
        return transformed
    }

    fun cull(tris: MutableList<Triangle3D>, pov: Camera): MutableList<Triangle3D> {
        val culled = ArrayList<Triangle3D>(tris.size)
        val view = Matrix4.view(pov)
        val cullEnabled = Properties.CULLED_MODES.contains(RenderMode.current)
        for (tri in tris) {
            if (cullEnabled) {
                val isFacingCamera = (tri.centroid() - pov.pos).dot(tri.normal()) < 0.0
                if (!isFacingCamera) continue
            }
            val p1 = view * tri.p1
            val p2 = view * tri.p2
            val p3 = view * tri.p3
            val triView = Triangle3D(
                p1, p2, p3,
                tri.color, tri.worldNormal, tri.worldCentroid, tri.emissive,
                tri.n1, tri.n2, tri.n3,
                tri.wp1, tri.wp2, tri.wp3
            )
            Clipper.clipDepth(triView, culled)
        }
        return culled
    }

    fun project(tris: MutableList<Triangle3D>): MutableList<Triangle3D> {
        val projected = ArrayList<Triangle3D>(tris.size)
        val projection = Matrix4.projection()
        val current = mutableListOf<Triangle3D>()
        val next = mutableListOf<Triangle3D>()
        for (tri in tris) {
            val p1 = projectPoint(projection, tri.p1)
            val p2 = projectPoint(projection, tri.p2)
            val p3 = projectPoint(projection, tri.p3)
            val triProjected = Triangle3D(
                p1, p2, p3,
                tri.color, tri.worldNormal, tri.worldCentroid, tri.emissive,
                tri.n1, tri.n2, tri.n3,
                tri.wp1, tri.wp2, tri.wp3
            )
            Clipper.clipScreen(triProjected, projected, current, next)
        }
        return projected
    }

    private fun projectPoint(projection: Matrix4, v: Vector3): Vector3 {
        val x = v.x*projection[0, 0] + v.y*projection[1, 0] + v.z*projection[2, 0] + v.w*projection[3, 0]
        val y = v.x*projection[0, 1] + v.y*projection[1, 1] + v.z*projection[2, 1] + v.w*projection[3, 1]
        val z = v.x*projection[0, 2] + v.y*projection[1, 2] + v.z*projection[2, 2] + v.w*projection[3, 2]
        val w = v.x*projection[0, 3] + v.y*projection[1, 3] + v.z*projection[2, 3] + v.w*projection[3, 3]
        val w1 = 1.0/w
        val screenX = (x*w1 + 1.0)*0.5*Screen.WIDTH
        val screenY = (1.0 - y*w1)*0.5*Screen.HEIGHT
        return Vector3(screenX, screenY, z*w1, w1)
    }

    private fun tinted(c: Color, tint: Double): Color {
        if (tint == 1.0) return c
        return Color((c.red * tint).toInt(), (c.green * tint).toInt(), (c.blue * tint).toInt())
    }

    private fun rotateNormal(world: Matrix4, n: Vector3): Vector3 {
        val x = n.x*world[0, 0] + n.y*world[1, 0] + n.z*world[2, 0] + 0.0*world[3, 0]
        val y = n.x*world[0, 1] + n.y*world[1, 1] + n.z*world[2, 1] + 0.0*world[3, 1]
        val z = n.x*world[0, 2] + n.y*world[1, 2] + n.z*world[2, 2] + 0.0*world[3, 2]
        val w = n.x*world[0, 3] + n.y*world[1, 3] + n.z*world[2, 3] + 0.0*world[3, 3]
        val length = sqrt(x*x + y*y + z*z)
        return if (length == 0.0) Vector3() else Vector3(x/length, y/length, z/length, w)
    }

    private fun normalOf(p1: Vector3, p2: Vector3, p3: Vector3): Vector3 {
        val ax = p2.x - p1.x
        val ay = p2.y - p1.y
        val az = p2.z - p1.z
        val bx = p3.x - p1.x
        val by = p3.y - p1.y
        val bz = p3.z - p1.z
        val cx = ay*bz - az*by
        val cy = az*bx - ax*bz
        val cz = ax*by - ay*bx
        val length = sqrt(cx*cx + cy*cy + cz*cz)
        return if (length == 0.0) Vector3() else Vector3(cx/length, cy/length, cz/length, p2.w)
    }

    private fun centroidOf(p1: Vector3, p2: Vector3, p3: Vector3): Vector3 {
        return Vector3(
            (p1.x + p2.x + p3.x)/3.0,
            (p1.y + p2.y + p3.y)/3.0,
            (p1.z + p2.z + p3.z)/3.0,
            p1.w
        )
    }
}
