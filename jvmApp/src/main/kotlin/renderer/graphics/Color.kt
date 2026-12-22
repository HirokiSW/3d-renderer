package renderer.graphics

data class Color(val red: Int, val green: Int, val blue: Int) {
    init {
        require(red in 0..255) { "Color parameter outside of expected range: Red $red" }
        require(green in 0..255) { "Color parameter outside of expected range: Green $green" }
        require(blue in 0..255) { "Color parameter outside of expected range: Blue $blue" }
    }

    val rgb: Int
        get() = 0xFF000000.toInt() or (red shl 16) or (green shl 8) or blue

    companion object {
        val WHITE = Color(255, 255, 255)
        val BLACK = Color(0, 0, 0)
        val GRAY = Color(128, 128, 128)
        val LIGHT_GRAY = Color(192, 192, 192)
        val DARK_GRAY = Color(64, 64, 64)
        val RED = Color(255, 0, 0)
        val GREEN = Color(0, 255, 0)
        val BLUE = Color(0, 0, 255)
        val PINK = Color(255, 175, 175)
    }
}
