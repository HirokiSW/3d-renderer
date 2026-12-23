package renderer.mesh

import renderer.classifications.Renderable
import renderer.constants.Properties
import renderer.core.Camera
import renderer.math.Matrix4
import renderer.math.Vector3
import renderer.platform.ModelResources
import renderer.utility.Projector
import renderer.utility.Rng

class Mesh3D(
        var pos : Vector3 = Vector3(),
        val tris: MutableList<Triangle3D> = mutableListOf<Triangle3D>()
): Renderable {
    var axis = Vector3.worldUp()
    var referenceAxis = Vector3.worldUp()
    var spin = 0.0
    var pitch = 0.0; var yaw = 0.0; var roll = 0.0
    var scale = 1.0
    var color = Properties.DEFAULT_FILL_COLOR
    var emissive = false
    var orientation: Matrix4? = null

    fun varyShading(amount: Double) {
        for (tri in tris) tri.tint = 1.0 - Rng.random.nextDouble()*amount
    }

    override fun trisToRender(pov: Camera): MutableList<Triangle3D> {
        val transformedTris = Projector.transform(tris, this)
        val culledTris = Projector.cull(transformedTris, pov)
        val projectedTris = Projector.project(culledTris)
        return projectedTris
    }

    companion object {
        private val WHITESPACE = Regex("\\s+")

        fun loadOBJ(fileName: String, pos: Vector3 = Vector3()): Mesh3D {
            val text = ModelResources.read(fileName)
            if (text == null) {
                println("Model not found: /models/$fileName")
                return Mesh3D(pos)
            }
            return parseOBJ(text, pos)
        }

        fun parseOBJ(text: String, pos: Vector3 = Vector3()): Mesh3D {
            val mesh = Mesh3D(pos)
            val vectorCache = mutableListOf<Vector3>()
            val normalSums = mutableListOf<Vector3>()
            val triIndices = mutableListOf<List<Int>>()
            val minCross = 1e-9
            text.lineSequence().forEach { line ->
                val data = line.trim().split(WHITESPACE)
                if (data.size >= 4) {
                    when (data[0]) {
                        "v" -> {
                            vectorCache.add(Vector3(
                                data[1].toDouble(),
                                data[2].toDouble(),
                                data[3].toDouble()
                            ))
                            normalSums.add(Vector3())
                        }
                        "f" -> {
                            val ids = data.drop(1).map { it.substringBefore("/").toInt() - 1 }
                            for (i in 1..ids.size - 2) {
                                val a = ids[0]
                                val b = ids[i]
                                val c = ids[i + 1]
                                val tri = Triangle3D(vectorCache[a], vectorCache[b], vectorCache[c])
                                val faceNormal = (tri.p2 - tri.p1).cross(tri.p3 - tri.p1)
                                if (faceNormal.length() > minCross) {
                                    normalSums[a] = normalSums[a] + faceNormal
                                    normalSums[b] = normalSums[b] + faceNormal
                                    normalSums[c] = normalSums[c] + faceNormal
                                    mesh.tris.add(tri)
                                    triIndices.add(listOf(a, b, c))
                                }
                            }
                        }
                    }
                }
            }
            for ((i, tri) in mesh.tris.withIndex()) {
                val ids = triIndices[i]
                tri.n1 = normalSums[ids[0]].normalize()
                tri.n2 = normalSums[ids[1]].normalize()
                tri.n3 = normalSums[ids[2]].normalize()
            }
            return mesh
        }
    }
}