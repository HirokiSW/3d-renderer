package renderer.constants

enum class RenderMode {
    WIREFRAME, SOLID, LIGHT, COLOR, SMOOTH;
    companion object {
        var current = SOLID
        fun switchTo(mode: RenderMode) { current = mode }
    }
}