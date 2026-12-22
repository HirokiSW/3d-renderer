package renderer.utility

import renderer.classifications.Drawable
import renderer.constants.Properties
import renderer.constants.RenderMode
import renderer.constants.Screen
import renderer.core.Light
import renderer.math.Vector3
import renderer.mesh.Triangle3D
import renderer.graphics.Color
import java.awt.Graphics2D
import java.awt.image.BufferedImage
import java.awt.image.DataBufferInt
import kotlin.math.sqrt

object ZBuffer: Drawable {
    private var depth = DoubleArray(Screen.WIDTH*Screen.HEIGHT)
    var image = BufferedImage(Screen.WIDTH, Screen.HEIGHT, BufferedImage.TYPE_INT_ARGB)
    private var pixels = (image.raster.dataBuffer as DataBufferInt).data

    override fun draw(g2d: Graphics2D) {
        g2d.drawImage(image, 0, 0, null)
    }

    fun clear() {
        if (Screen.WIDTH <= 0 || Screen.HEIGHT <= 0) return
        if (image.width != Screen.WIDTH || image.height != Screen.HEIGHT) resize()
        depth.fill(Double.MAX_VALUE)
        pixels.fill(0x00000000)
    }

    fun rasterize(tri: Triangle3D, lights: MutableList<Light>) {
        val p1 = tri.p1; val p2 = tri.p2; val p3 = tri.p3
        val minX = maxOf(0, minOf(p1.x, p2.x, p3.x).toInt())
        val maxX = minOf(Screen.WIDTH - 1, maxOf(p1.x, p2.x, p3.x).toInt())
        val minY = maxOf(0, minOf(p1.y, p2.y, p3.y).toInt())
        val maxY = minOf(Screen.HEIGHT - 1, maxOf(p1.y, p2.y, p3.y).toInt())

        val area = edgeFunction(p1, p2, p3.x, p3.y)
        if (area == 0.0) return
        val n1 = tri.n1; val n2 = tri.n2; val n3 = tri.n3
        val q1 = tri.wp1; val q2 = tri.wp2; val q3 = tri.wp3

        val base = if (RenderMode.current >= RenderMode.COLOR) tri.color else Properties.DEFAULT_FILL_COLOR
        val smooth = (RenderMode.current == RenderMode.SMOOTH) && !tri.emissive
        var flatColor = base.rgb
        if (!tri.emissive && !smooth) {
            for (light in lights) light.lightUp(tri)
            flatColor = shade(base, tri.lightR, tri.lightG, tri.lightB)
        }

        for (y in minY..maxY) {
            for (x in minX..maxX) {
                val px = x + 0.5
                val py = y + 0.5

                val w1 = edgeFunction(p2, p3, px, py)/area
                val w2 = edgeFunction(p3, p1, px, py)/area
                val w3 = 1.0 - w1 - w2
                if (w1 < 0.0 || w2 < 0.0 || w3 < 0.0) continue

                val zOverW = w1*p1.z + w2*p2.z + w3*p3.z
                val oneOverW = w1*p1.w + w2*p2.w + w3*p3.w
                val z = zOverW/oneOverW

                val idx = y*Screen.WIDTH + x
                if (z < depth[idx]) {
                    depth[idx] = z
                    if (smooth) {
                        val a1 = w1*p1.w
                        val a2 = w2*p2.w
                        val a3 = w3*p3.w
                        val nx = n1.x*a1 + n2.x*a2 + n3.x*a3
                        val ny = n1.y*a1 + n2.y*a2 + n3.y*a3
                        val nz = n1.z*a1 + n2.z*a2 + n3.z*a3
                        val nLength = sqrt(nx*nx + ny*ny + nz*nz)
                        val inv = if (nLength == 0.0) 0.0 else 1.0/nLength
                        val wx = (q1.x*a1 + q2.x*a2 + q3.x*a3)/oneOverW
                        val wy = (q1.y*a1 + q2.y*a2 + q3.y*a3)/oneOverW
                        val wz = (q1.z*a1 + q2.z*a2 + q3.z*a3)/oneOverW
                        var r = 0.0
                        var g = 0.0
                        var b = 0.0
                        for (light in lights) {
                            val amount = light.amountAt(nx*inv, ny*inv, nz*inv, wx, wy, wz)
                            r += light.colorR*amount
                            g += light.colorG*amount
                            b += light.colorB*amount
                        }
                        pixels[idx] = shade(base, r, g, b)
                    } else {
                        pixels[idx] = flatColor
                    }
                }
            }
        }
    }

    private fun shade(base: Color, r: Double, g: Double, b: Double): Int {
        return Color(
            (base.red*minOf(1.0, r)).toInt(),
            (base.green*minOf(1.0, g)).toInt(),
            (base.blue*minOf(1.0, b)).toInt()
        ).rgb
    }

    private fun edgeFunction(a: Vector3, b: Vector3, px: Double, py: Double): Double {
        return (b.x - a.x)*(py - a.y) - (b.y - a.y)*(px - a.x)
    }

    private fun resize() {
        depth = DoubleArray(Screen.WIDTH*Screen.HEIGHT)
        image = BufferedImage(Screen.WIDTH, Screen.HEIGHT, BufferedImage.TYPE_INT_ARGB)
        pixels = (image.raster.dataBuffer as DataBufferInt).data
    }
}