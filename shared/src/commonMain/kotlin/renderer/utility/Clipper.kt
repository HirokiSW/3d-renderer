package renderer.utility

import renderer.constants.Screen
import renderer.math.Plane
import renderer.math.Vector3
import renderer.mesh.Triangle3D

object Clipper {
    private val depthPlane = Plane.depth()
    private var cachedScreenWidth = Double.NaN
    private var cachedScreenHeight = Double.NaN
    private var cachedScreenPlanes = arrayOf(Plane.top(), Plane.bottom(), Plane.left(), Plane.right())

    fun depthClip(tri: Triangle3D): MutableList<Triangle3D> {
        val clipped = mutableListOf<Triangle3D>()
        clipDepth(tri, clipped)
        return clipped
    }

    internal fun clipDepth(tri: Triangle3D, out: MutableList<Triangle3D>) {
        clipAgainstPlane(depthPlane, tri, out)
    }

    fun screenClip(tri: Triangle3D): MutableList<Triangle3D> {
        val clipped = mutableListOf<Triangle3D>()
        val current = mutableListOf<Triangle3D>()
        val next = mutableListOf<Triangle3D>()
        clipScreen(tri, clipped, current, next)
        return clipped
    }

    internal fun clipScreen(
        tri: Triangle3D,
        out: MutableList<Triangle3D>,
        current: MutableList<Triangle3D>,
        next: MutableList<Triangle3D>
    ) {
        current.clear()
        current.add(tri)
        var source = current
        var target = next
        for (plane in screenPlanes()) {
            target.clear()
            for (triToClip in source) {
                clipAgainstPlane(plane, triToClip, target)
            }
            val swap = source
            source = target
            target = swap
        }
        out.addAll(source)
    }

    private fun screenPlanes(): Array<Plane> {
        val width = Screen.WIDTH.toDouble()
        val height = Screen.HEIGHT.toDouble()
        if (width != cachedScreenWidth || height != cachedScreenHeight) {
            cachedScreenWidth = width
            cachedScreenHeight = height
            cachedScreenPlanes = arrayOf(Plane.top(), Plane.bottom(), Plane.left(), Plane.right())
        }
        return cachedScreenPlanes
    }

    private fun clipAgainstPlane(plane: Plane, tri: Triangle3D, out: MutableList<Triangle3D>) {
        val normal = plane.normal
        val planeOffset = normal.dot(plane.point)
        val in1 = normal.dot(tri.p1) - planeOffset > 0.0
        val in2 = normal.dot(tri.p2) - planeOffset > 0.0
        val in3 = normal.dot(tri.p3) - planeOffset > 0.0
        val insideCount = (if (in1) 1 else 0) + (if (in2) 1 else 0) + (if (in3) 1 else 0)
        when (insideCount) {
            0 -> return
            3 -> {
                out.add(tri)
                return
            }
            1 -> {
                val a: Int
                val b: Int
                val c: Int
                if (in1) {
                    a = 0; b = 1; c = 2
                } else if (in2) {
                    a = 1; b = 0; c = 2
                } else {
                    a = 2; b = 0; c = 1
                }
                val pa = pointAt(tri, a)
                val pb = pointAt(tri, b)
                val pc = pointAt(tri, c)
                val na = normalAt(tri, a)
                val nb = normalAt(tri, b)
                val nc = normalAt(tri, c)
                val wa = worldAt(tri, a)
                val wb = worldAt(tri, b)
                val wc = worldAt(tri, c)
                val pointB = vectorsIntersectingPlane(plane, pa, pb)
                val pointC = vectorsIntersectingPlane(plane, pa, pc)
                val normalB = normalAtIntersection(plane, pa, pb, na, nb)
                val normalC = normalAtIntersection(plane, pa, pc, na, nc)
                val worldB = attributeAtIntersection(plane, pa, pb, wa, wb)
                val worldC = attributeAtIntersection(plane, pa, pc, wa, wc)
                out.add(Triangle3D(
                    pa, pointB, pointC,
                    tri.color, tri.worldNormal, tri.worldCentroid, tri.emissive,
                    na, normalB, normalC,
                    wa, worldB, worldC
                ))
            }
            2 -> {
                val a: Int
                val b: Int
                val c: Int
                if (!in1) {
                    a = 1; b = 2; c = 0
                } else if (!in2) {
                    a = 0; b = 2; c = 1
                } else {
                    a = 0; b = 1; c = 2
                }
                val pa = pointAt(tri, a)
                val pb = pointAt(tri, b)
                val pc = pointAt(tri, c)
                val na = normalAt(tri, a)
                val nb = normalAt(tri, b)
                val nc = normalAt(tri, c)
                val wa = worldAt(tri, a)
                val wb = worldAt(tri, b)
                val wc = worldAt(tri, c)
                val sharedPoint = vectorsIntersectingPlane(plane, pa, pc)
                val sharedNormal = normalAtIntersection(plane, pa, pc, na, nc)
                val sharedWorld = attributeAtIntersection(plane, pa, pc, wa, wc)
                val otherPoint = vectorsIntersectingPlane(plane, pb, pc)
                val otherNormal = normalAtIntersection(plane, pb, pc, nb, nc)
                val otherWorld = attributeAtIntersection(plane, pb, pc, wb, wc)
                out.add(Triangle3D(
                    pa, pb, sharedPoint,
                    tri.color, tri.worldNormal, tri.worldCentroid, tri.emissive,
                    na, nb, sharedNormal,
                    wa, wb, sharedWorld
                ))
                out.add(Triangle3D(
                    pb, sharedPoint, otherPoint,
                    tri.color, tri.worldNormal, tri.worldCentroid, tri.emissive,
                    nb, sharedNormal, otherNormal,
                    wb, sharedWorld, otherWorld
                ))
            }
        }
    }

    private fun pointAt(tri: Triangle3D, index: Int): Vector3 = when (index) {
        0 -> tri.p1
        1 -> tri.p2
        else -> tri.p3
    }

    private fun normalAt(tri: Triangle3D, index: Int): Vector3 = when (index) {
        0 -> tri.n1
        1 -> tri.n2
        else -> tri.n3
    }

    private fun worldAt(tri: Triangle3D, index: Int): Vector3 = when (index) {
        0 -> tri.wp1
        1 -> tri.wp2
        else -> tri.wp3
    }

    private fun attributeAtIntersection(plane: Plane, lineStart: Vector3, lineEnd: Vector3, aStart: Vector3, aEnd: Vector3): Vector3 {
        val t = intersectionT(plane, lineStart, lineEnd)
        val wa = lineStart.w*(1.0 - t)
        val wb = lineEnd.w*t
        val denominator = wa + wb
        if (denominator == 0.0) return Vector3()
        return Vector3(
            (aStart.x*wa + aEnd.x*wb)/denominator,
            (aStart.y*wa + aEnd.y*wb)/denominator,
            (aStart.z*wa + aEnd.z*wb)/denominator,
            aStart.w
        )
    }

    private fun normalAtIntersection(plane: Plane, lineStart: Vector3, lineEnd: Vector3, nStart: Vector3, nEnd: Vector3): Vector3 {
        val t = intersectionT(plane, lineStart, lineEnd)
        val wa = lineStart.w*(1.0 - t)
        val wb = lineEnd.w*t
        val denominator = wa + wb
        if (denominator == 0.0) return Vector3()
        val x = (nStart.x*wa + nEnd.x*wb)/denominator
        val y = (nStart.y*wa + nEnd.y*wb)/denominator
        val z = (nStart.z*wa + nEnd.z*wb)/denominator
        val length = kotlin.math.sqrt(x*x + y*y + z*z)
        return if (length == 0.0) Vector3() else Vector3(x/length, y/length, z/length, nStart.w)
    }

    private fun intersectionT(plane: Plane, lineStart: Vector3, lineEnd: Vector3): Double {
        val ad = plane.normal.dot(lineStart)
        val bd = plane.normal.dot(lineEnd)
        if ((bd - ad) == 0.0) return 0.0
        return (plane.normal.dot(plane.point) - ad)/(bd - ad)
    }

    private fun vectorsIntersectingPlane(plane: Plane, lineStart: Vector3, lineEnd: Vector3): Vector3 {
        val t = intersectionT(plane, lineStart, lineEnd)
        return Vector3(
            lineStart.x + (lineEnd.x - lineStart.x)*t,
            lineStart.y + (lineEnd.y - lineStart.y)*t,
            lineStart.z + (lineEnd.z - lineStart.z)*t,
            lineStart.w + (lineEnd.w - lineStart.w)*t
        )
    }
}
