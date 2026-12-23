package renderer.platform

object ModelResources {
    private val models = mutableMapOf<String, String>()

    fun register(name: String, objText: String) {
        models[name] = objText
    }

    fun read(name: String): String? = models[name]

    fun clear() {
        models.clear()
    }
}
