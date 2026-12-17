package renderer.utility

import renderer.math.Plane
import renderer.math.Vector3
import renderer.mesh.Triangle3D

object Clipper {
    fun depthClip(tri: Triangle3D): MutableList<Triangle3D> {
        return trianglesClippingAgainstPlane(Plane.depth(), tri)
    }

    fun screenClip(tri: Triangle3D): MutableList<Triangle3D> {
        val toClip = ArrayDeque<Triangle3D>()
        val planes = arrayOf(Plane.top(), Plane.bottom(), Plane.left(), Plane.right())
        toClip.addLast(tri)
        for (plane in planes) {
            val currentSize = toClip.size
            repeat(currentSize) {
                val triToClip = toClip.removeFirst()
                toClip.addAll(trianglesClippingAgainstPlane(plane, triToClip))
            }
        }
        return toClip.toMutableList()
    }

    private fun trianglesClippingAgainstPlane(plane: Plane, tri: Triangle3D): MutableList<Triangle3D> {
        val trisClipped = mutableListOf<Triangle3D>()
        val points = listOf(tri.p1, tri.p2, tri.p3)
        val normals = listOf(tri.n1, tri.n2, tri.n3)
        val worlds = listOf(tri.wp1, tri.wp2, tri.wp3)
        val inside = mutableListOf<Int>()
        val outside = mutableListOf<Int>()
        for (i in 0..2) {
            if (distanceToPlane(plane, points[i]) > 0.0) inside.add(i)
            else outside.add(i)
        }
        when (inside.size) {
            0 -> Unit
            1 -> {
                val a = inside[0]
                val b = outside[0]
                val c = outside[1]
                val pointB = vectorsIntersectingPlane(plane, points[a], points[b])
                val pointC = vectorsIntersectingPlane(plane, points[a], points[c])
                val normalB = normalAtIntersection(plane, points[a], points[b], normals[a], normals[b])
                val normalC = normalAtIntersection(plane, points[a], points[c], normals[a], normals[c])
                val worldB = attributeAtIntersection(plane, points[a], points[b], worlds[a], worlds[b])
                val worldC = attributeAtIntersection(plane, points[a], points[c], worlds[a], worlds[c])
                trisClipped.add(Triangle3D(
                    points[a], pointB, pointC,
                    tri.color, tri.worldNormal, tri.worldCentroid, tri.emissive,
                    normals[a], normalB, normalC,
                    worlds[a], worldB, worldC
                ))
            }
            2 -> {
                val a = inside[0]
                val b = inside[1]
                val c = outside[0]
                val sharedPoint = vectorsIntersectingPlane(plane, points[a], points[c])
                val sharedNormal = normalAtIntersection(plane, points[a], points[c], normals[a], normals[c])
                val sharedWorld = attributeAtIntersection(plane, points[a], points[c], worlds[a], worlds[c])
                val otherPoint = vectorsIntersectingPlane(plane, points[b], points[c])
                val otherNormal = normalAtIntersection(plane, points[b], points[c], normals[b], normals[c])
                val otherWorld = attributeAtIntersection(plane, points[b], points[c], worlds[b], worlds[c])
                trisClipped.add(Triangle3D(
                    points[a], points[b], sharedPoint,
                    tri.color, tri.worldNormal, tri.worldCentroid, tri.emissive,
                    normals[a], normals[b], sharedNormal,
                    worlds[a], worlds[b], sharedWorld
                ))
                trisClipped.add(Triangle3D(
                    points[b], sharedPoint, otherPoint,
                    tri.color, tri.worldNormal, tri.worldCentroid, tri.emissive,
                    normals[b], sharedNormal, otherNormal,
                    worlds[b], sharedWorld, otherWorld
                ))
            }
            3 -> trisClipped.add(tri)
        }
        return trisClipped
    }

    private fun attributeAtIntersection(plane: Plane, lineStart: Vector3, lineEnd: Vector3, aStart: Vector3, aEnd: Vector3): Vector3 {
        val t = intersectionT(plane, lineStart, lineEnd)
        val wa = lineStart.w*(1.0 - t)
        val wb = lineEnd.w*t
        return (aStart*wa + aEnd*wb)/(wa + wb)
    }

    private fun normalAtIntersection(plane: Plane, lineStart: Vector3, lineEnd: Vector3, nStart: Vector3, nEnd: Vector3): Vector3 {
        return attributeAtIntersection(plane, lineStart, lineEnd, nStart, nEnd).normalize()
    }

    private fun intersectionT(plane: Plane, lineStart: Vector3, lineEnd: Vector3): Double {
        val ad = plane.normal.dot(lineStart)
        val bd = plane.normal.dot(lineEnd)
        if ((bd - ad) == 0.0) return 0.0
        return (plane.normal.dot(plane.point) - ad)/(bd - ad)
    }

    private fun vectorsIntersectingPlane(plane: Plane, lineStart: Vector3, lineEnd: Vector3): Vector3 {
        val t = intersectionT(plane, lineStart, lineEnd)
        val p = lineStart + (lineEnd - lineStart)*t
        p.w = lineStart.w + (lineEnd.w - lineStart.w)*t
        return p
    }

    private fun distanceToPlane(plane: Plane, point: Vector3): Double {
        return plane.normal.dot(point) - plane.normal.dot(plane.point)
    }
}