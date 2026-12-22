package renderer.graphics

interface Painter {
    fun clear(color: Color)
    fun fillTriangle(x1: Double, y1: Double, x2: Double, y2: Double, x3: Double, y3: Double, color: Color)
    fun strokeTriangle(x1: Double, y1: Double, x2: Double, y2: Double, x3: Double, y3: Double, color: Color, width: Float)
    fun presentFrame(pixels: IntArray, width: Int, height: Int)
}
