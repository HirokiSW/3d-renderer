package renderer.classifications

import renderer.core.Light

interface Buildable {
    fun build(
        renderables: MutableList<Renderable>,
        updatables: MutableList<Updatable>,
        drawables: MutableList<Drawable>,
        lights: MutableList<Light>,
    )
}