// S0 baseline capture tool (throwaway; see docs/BASELINE.md).
//
// HISTORICAL ONLY after the S2 scene cleanup (2026-12-22): TestScene lost the
// teapot and flashlight, and MountainsScene/Flashlight/teapot.obj/mountains.obj
// were deleted. This tool still compiles, but it no longer reproduces the S0
// TestScene hashes or the Mountains PNGs (key 6 now wraps back to SolarSystem).
// S8 is expected to move, replace or delete it.
//
// Renders the JVM app offscreen (no visible window) through Canvas.paint,
// writes reference PNGs and SHA-256 hashes of the raw ZBuffer.pixels array.
// S5 adapted it to the Game/InputKey API (Canvas no longer owns game state).
//
// Build and run from the repository root with the Kotlin compiler on PATH:
//   kotlinc tools/BaselineDump.kt -cp "jvmApp/build/classes/kotlin/main;shared/build/classes/kotlin/jvm/main" -include-runtime -d target/baseline-tool.jar
//   java -cp "target/baseline-tool.jar;jvmApp/build/classes/kotlin/main;shared/build/classes/kotlin/jvm/main;jvmApp/build/resources/main" BaselineDumpKt
// (S0 ran against the then-root src/main/kotlin and src/main/resources; S2 moved
// both into the jvmApp Gradle module. Run in a scratch directory so the
// unseeded SolarSystemScene PNGs do not overwrite baseline/.)

import renderer.constants.Perspective
import renderer.constants.RenderMode
import renderer.constants.Screen
import renderer.core.Camera
import renderer.core.Game
import renderer.core.InputKey
import renderer.math.Vector3
import renderer.platform.JvmModelResources
import renderer.utility.ZBuffer
import renderer.window.Canvas
import java.awt.image.BufferedImage
import java.io.File
import java.security.MessageDigest
import javax.imageio.ImageIO

private const val WIDTH = 640
private const val HEIGHT = 360

private class Pose(
        val name: String,
        val pos: Vector3,
        val forward: Vector3,
        val right: Vector3,
        val up: Vector3
)

private fun poseLookingAt(name: String, pos: Vector3, target: Vector3): Pose {
    val forward = (target - pos).normalize()
    val right = Vector3.worldUp().cross(forward).normalize()
    val up = forward.cross(right).normalize()
    return Pose(name, pos, forward, right, up)
}

private val POSES = listOf(
        Pose(
                "default",
                Vector3(0.0, 0.0, 0.0),
                Vector3.worldForward(),
                Vector3.worldRight(),
                Vector3.worldUp()
        ),
        poseLookingAt(
                "left_overview",
                Vector3(-8.0, 4.0, -6.0),
                Vector3(3.0, 0.0, 10.0)
        ),
        poseLookingAt(
                "right_close",
                Vector3(6.0, 1.0, 2.0),
                Vector3(2.0, 0.0, 10.0)
        )
)

private val outDir = File("baseline")
private val hashLines = mutableListOf<String>()

fun main() {
    JvmModelResources.registerAll()
    Screen.WIDTH = WIDTH
    Screen.HEIGHT = HEIGHT
    Perspective.ASPECT_RATIO = WIDTH.toDouble() / HEIGHT
    outDir.mkdirs()

    println("S0 baseline capture: ${WIDTH}x${HEIGHT}, aspect=${Perspective.ASPECT_RATIO}")
    POSES.forEach { pose ->
        println("pose ${pose.name}: pos=${pose.pos} forward=${pose.forward} right=${pose.right} up=${pose.up}")
    }

    captureTestScene()
    captureSolarSystemScene()
    captureMountainsScene()
    captureMotionBaseline()

    val hashesFile = File(outDir, "hashes.txt")
    val header = listOf(
            "# SHA-256 of raw ZBuffer.pixels for TestScene, captured from the untouched JVM app.",
            "# Size: ${WIDTH}x${HEIGHT}; ${WIDTH * HEIGHT} Int values, row-major (idx = y * $WIDTH + x).",
            "# Encoding: each 32-bit Int (0xAARRGGBB) as 4 little-endian bytes (low byte first); ${WIDTH * HEIGHT * 4} bytes total.",
            "# PNGs in this folder are the full composited frame (background + drawables), lossless.",
            "# Format per line: <test_<pose>_<mode>> <lowercase hex sha256>",
    )
    hashesFile.writeText((header + hashLines).joinToString("\n") + "\n")
    println("Wrote ${hashesFile.path} (${hashLines.size} hashes)")
}

private fun captureTestScene() {
    // A fresh Game starts on SolarSystemScene (index 0); key 6 path advances to TestScene (index 1).
    val game = Game()
    val canvas = Canvas(game)
    switchToNextScene(game)
    for (pose in POSES) {
        applyPose(game.pov, pose)
        // Same update path as the app uses (dt = 0 so nothing moves).
        game.update(0)
        for (mode in RenderMode.values()) {
            RenderMode.switchTo(mode)
            val frame = renderOffscreen(canvas)
            val baseName = "test_${pose.name}_${mode.name.lowercase()}"
            writePng("$baseName.png", frame)
            if (mode == RenderMode.LIGHT || mode == RenderMode.COLOR || mode == RenderMode.SMOOTH) {
                val hash = sha256OfLittleEndianInts(zBufferPixels())
                hashLines.add("$baseName $hash")
            }
        }
    }
    println("TestScene done: ${POSES.size} poses x ${RenderMode.values().size} modes")
}

private fun captureSolarSystemScene() {
    // Fresh Game => startup scene SolarSystemScene at its build-time start pose.
    // Do not call update first: the ship's initial orientation differs from its
    // first update(0) orientation, and the start pose is what the app shows on launch.
    val canvas = Canvas(Game())
    for (mode in RenderMode.values()) {
        RenderMode.switchTo(mode)
        val frame = renderOffscreen(canvas)
        writePng("solar_start_${mode.name.lowercase()}.png", frame)
    }
    println("SolarSystemScene done (visual references only; unseeded randomness)")
}

private fun captureMountainsScene() {
    // Historical: only 2 scenes remain, so the second switch wraps back to SolarSystemScene.
    val game = Game()
    val canvas = Canvas(game)
    switchToNextScene(game) // index 0 -> 1 (TestScene)
    switchToNextScene(game) // index 1 -> 0 (SolarSystemScene)
    for (mode in RenderMode.values()) {
        RenderMode.switchTo(mode)
        val frame = renderOffscreen(canvas)
        writePng("mountains_start_${mode.name.lowercase()}.png", frame)
    }
    println("MountainsScene done (visual references only)")
}

private fun captureMotionBaseline() {
    // Fresh Game = app startup state (SolarSystemScene). Hold W through the same
    // Game press/update path the app uses, 40 times with 25 ms.
    val game = Game()
    val startPos = game.pov.pos
    val speed = game.pov.speed
    game.press(InputKey.W)
    repeat(40) { game.update(25) }
    game.release(InputKey.W)
    val finalPos = game.pov.pos
    println("motion baseline: scene=SolarSystemScene start=$startPos speed=$speed updates=40 elapsedMs=25 final=$finalPos")

    val motionFile = File(outDir, "motion.txt")
    // Header text is kept historical so the file stays byte-identical to baseline/motion.txt.
    motionFile.writeText(
            listOf(
                    "# Motion baseline from a fresh Canvas (startup scene SolarSystemScene).",
                    "# Hold W: Camera.isMoving[Direction.FORWARD] = true; call Canvas.updatePositions(25) 40 times.",
                    "scene SolarSystemScene",
                    "start_pos ${startPos.x} ${startPos.y} ${startPos.z}",
                    "speed $speed",
                    "updates 40",
                    "elapsed_ms 25",
                    "final_pos ${finalPos.x} ${finalPos.y} ${finalPos.z}"
            ).joinToString("\n") + "\n"
    )
}

private fun switchToNextScene(game: Game) {
    game.press(InputKey.NUM_6)
    game.update(0)
    game.release(InputKey.NUM_6)
}

private fun applyPose(pov: Camera, pose: Pose) {
    // Camera.reset() then public Camera vectors, so every pose starts from the same state.
    pov.reset()
    pov.pos = pose.pos
    pov.forward = pose.forward
    pov.right = pose.right
    pov.up = pose.up
}

private fun renderOffscreen(canvas: Canvas): BufferedImage {
    // Full composited frame, exactly as Canvas.paintComponent draws it (hints, background clear,
    // Game render dispatch), but into an offscreen BufferedImage instead of a visible window.
    canvas.setSize(WIDTH, HEIGHT)
    val image = BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_ARGB)
    val g2d = image.createGraphics()
    try {
        canvas.paint(g2d)
    } finally {
        g2d.dispose()
    }
    return image
}

private fun writePng(fileName: String, image: BufferedImage) {
    val file = File(outDir, fileName)
    if (!ImageIO.write(image, "png", file)) {
        error("No PNG writer available for ${file.path}")
    }
}

private fun zBufferPixels(): IntArray {
    // ZBuffer.pixels is private in the untouched app; read the actual buffer that
    // LIGHT/COLOR/SMOOTH rasterize into.
    val field = ZBuffer::class.java.getDeclaredField("pixels")
    field.isAccessible = true
    return field.get(ZBuffer) as IntArray
}

private fun sha256OfLittleEndianInts(values: IntArray): String {
    val digest = MessageDigest.getInstance("SHA-256")
    val buffer = ByteArray(4)
    for (value in values) {
        buffer[0] = value.toByte()
        buffer[1] = (value ushr 8).toByte()
        buffer[2] = (value ushr 16).toByte()
        buffer[3] = (value ushr 24).toByte()
        digest.update(buffer)
    }
    return digest.digest().joinToString("") { byte -> "%02x".format(byte) }
}
