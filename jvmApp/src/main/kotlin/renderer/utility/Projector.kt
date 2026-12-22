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

object Projector {
    fun transform(tris: MutableList<Triangle3D>, mesh: Mesh3D): MutableList<Triangle3D> {
        val transformed = mutableListOf<Triangle3D>()
        val world = Matrix4.world(mesh)
        for (tri in tris) {
            val triWorld = tri.copy()
            triWorld *= world
            triWorld.color = tinted(mesh.color, tri.tint)
            triWorld.worldNormal = triWorld.normal()
            triWorld.worldCentroid = triWorld.centroid()
            triWorld.emissive = mesh.emissive
            triWorld.n1 = rotateNormal(world, tri.n1)
            triWorld.n2 = rotateNormal(world, tri.n2)
            triWorld.n3 = rotateNormal(world, tri.n3)
            triWorld.wp1 = triWorld.p1
            triWorld.wp2 = triWorld.p2
            triWorld.wp3 = triWorld.p3
            transformed.add(triWorld)
        }
        return transformed
    }

    fun cull(tris: MutableList<Triangle3D>, pov: Camera): MutableList<Triangle3D> {
        val culled = mutableListOf<Triangle3D>()
        for (tri in tris) {
            val isFacingCamera = (tri.centroid() - pov.pos).dot(tri.normal()) < 0.0
            val triView = tri.copy()
            if (isFacingCamera || !Properties.CULLED_MODES.contains(RenderMode.current)) {
                triView *= Matrix4.view(pov)
                culled.addAll(Clipper.depthClip(triView))
            }
        }
        return culled
    }

    fun project(tris: MutableList<Triangle3D>): MutableList<Triangle3D> {
        val projected = mutableListOf<Triangle3D>()
        for (tri in tris) {
            val triProjected = tri.copy()
            triProjected *= Matrix4.projection()
            perspectiveDivide(triProjected)
            scaleToScreen(triProjected)
            projected.addAll(Clipper.screenClip(triProjected))
        }
        return projected
    }

    private fun perspectiveDivide(tri: Triangle3D) {
        val w1 = 1.0 / tri.p1.w
        val w2 = 1.0 / tri.p2.w
        val w3 = 1.0 / tri.p3.w
        tri.p1 = Vector3(tri.p1.x*w1, tri.p1.y*w1, tri.p1.z*w1, w1)
        tri.p2 = Vector3(tri.p2.x*w2, tri.p2.y*w2, tri.p2.z*w2, w2)
        tri.p3 = Vector3(tri.p3.x*w3, tri.p3.y*w3, tri.p3.z*w3, w3)
    }

    private fun scaleToScreen(tri: Triangle3D) {
        tri.p1.x = (tri.p1.x + 1.0)*0.5*Screen.WIDTH
        tri.p2.x = (tri.p2.x + 1.0)*0.5*Screen.WIDTH
        tri.p3.x = (tri.p3.x + 1.0)*0.5*Screen.WIDTH
        tri.p1.y = (1.0 - tri.p1.y)*0.5*Screen.HEIGHT
        tri.p2.y = (1.0 - tri.p2.y)*0.5*Screen.HEIGHT
        tri.p3.y = (1.0 - tri.p3.y)*0.5*Screen.HEIGHT
    }

    private fun tinted(c: Color, tint: Double): Color {
        if (tint == 1.0) return c
        return Color((c.red * tint).toInt(), (c.green * tint).toInt(), (c.blue * tint).toInt())
    }

    private fun rotateNormal(world: Matrix4, n: Vector3): Vector3 {
        return (world*Vector3(n.x, n.y, n.z, 0.0)).normalize()
    }
}