package renderer.platform

object JvmModelResources {
    private const val MODELS_DIR = "/models"
    private const val INDEX_PATH = "$MODELS_DIR/index.txt"

    fun registerAll() {
        val indexStream = JvmModelResources::class.java.getResourceAsStream(INDEX_PATH)
        if (indexStream == null) {
            println("Model index not found: $INDEX_PATH")
            return
        }
        val names = indexStream.bufferedReader(Charsets.UTF_8).use { it.readLines() }
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        for (name in names) {
            val path = "$MODELS_DIR/$name"
            val stream = JvmModelResources::class.java.getResourceAsStream(path)
            if (stream == null) {
                println("Model not found: $path")
                continue
            }
            val text = stream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            ModelResources.register(name, text)
        }
    }
}
