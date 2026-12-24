package renderer.web

import kotlinx.browser.document
import org.khronos.webgl.Uint8ClampedArray
import org.khronos.webgl.get
import org.w3c.dom.CanvasRenderingContext2D
import org.w3c.dom.HTMLCanvasElement
import org.w3c.dom.HTMLImageElement
import renderer.constants.RenderMode
import renderer.core.Camera
import renderer.math.Vector3
import kotlin.math.abs

/** A named S0 TestScene pose (same poses used by the JVM golden test and baseline PNGs). */
data class WebPose(
    val name: String,
    val pos: Vector3,
    val forward: Vector3,
    val right: Vector3,
    val up: Vector3
)

private fun poseLookingAt(name: String, pos: Vector3, target: Vector3): WebPose {
    val forward = (target - pos).normalize()
    val right = Vector3.worldUp().cross(forward).normalize()
    val up = forward.cross(right).normalize()
    return WebPose(name, pos, forward, right, up)
}

val WEB_POSES = listOf(
    WebPose(
        "default",
        Vector3(0.0, 0.0, 0.0),
        Vector3.worldForward(),
        Vector3.worldRight(),
        Vector3.worldUp()
    ),
    poseLookingAt("left_overview", Vector3(-8.0, 4.0, -6.0), Vector3(3.0, 0.0, 10.0)),
    poseLookingAt("right_close", Vector3(6.0, 1.0, 2.0), Vector3(2.0, 0.0, 10.0))
)

fun applyWebPose(camera: Camera, pose: WebPose) {
    camera.reset()
    camera.pos = pose.pos
    camera.forward = pose.forward
    camera.right = pose.right
    camera.up = pose.up
}

/**
 * Dev-only URL hash options. Example: `#mode=3&pose=1` selects LIGHT (keys 1-5 map to
 * WIREFRAME, SOLID, LIGHT, COLOR, SMOOTH) and the `left_overview` pose (0-based; names also
 * accepted) on the placeholder TestScene. `#compare=1` (or `#compare=<url>`) also selects
 * TestScene and runs the baseline PNG comparison after rendering. Without `pose`/`compare`, the
 * game starts on SolarSystemScene with the loop running; `mode` alone only sets the render mode.
 */
data class DevHashOptions(
    val mode: RenderMode? = null,
    val poseIndex: Int = 0,
    val poseSpecified: Boolean = false,
    val compareValue: String? = null
)

fun parseDevHash(hash: String): DevHashOptions {
    val params = mutableMapOf<String, String>()
    val raw = hash.removePrefix("#")
    if (raw.isNotEmpty()) {
        for (part in raw.split("&")) {
            if (part.isEmpty()) continue
            val separator = part.indexOf('=')
            if (separator < 0) {
                params[part] = ""
            } else {
                params[part.substring(0, separator)] = part.substring(separator + 1)
            }
        }
    }
    val mode = params["mode"]?.let { parseMode(it) }
    val poseValue = params["pose"]
    val poseIndex = poseValue?.let { parsePose(it) } ?: 0
    val compareValue = params["compare"]?.let { value -> value.ifEmpty { "1" } }
    return DevHashOptions(mode, poseIndex, poseValue != null, compareValue)
}

private fun parseMode(value: String): RenderMode? {
    val normalized = value.trim().lowercase()
    val modes = RenderMode.values()
    modes.firstOrNull { it.name.lowercase() == normalized }?.let { return it }
    val number = normalized.toIntOrNull() ?: return null
    if (number in 1..modes.size) return modes[number - 1]
    return null
}

private fun parsePose(value: String): Int? {
    val normalized = value.trim().lowercase()
    val byName = WEB_POSES.indexOfFirst { it.name == normalized }
    if (byName >= 0) return byName
    val number = normalized.toIntOrNull() ?: return null
    return if (number in WEB_POSES.indices) number else null
}

/** Pixel-level difference between two RGBA frames. */
data class PixelDiff(
    val differingPixels: Int,
    val totalPixels: Int,
    val maxChannelDifference: Int
) {
    fun summary(label: String): String {
        val percent = differingPixels * 100.0 / totalPixels
        val percentText = (percent * 1000.0).toInt() / 1000.0
        return "Comparison $label: $differingPixels / $totalPixels pixels differ " +
            "($percentText%), max channel difference $maxChannelDifference"
    }
}

fun compareRgbaPixels(rendered: Uint8ClampedArray, baseline: Uint8ClampedArray, pixelCount: Int): PixelDiff {
    var differingPixels = 0
    var maxChannelDifference = 0
    val totalBytes = pixelCount * 4
    var index = 0
    while (index < totalBytes) {
        val red = abs((rendered[index].toInt() and 0xFF) - (baseline[index].toInt() and 0xFF))
        val green = abs((rendered[index + 1].toInt() and 0xFF) - (baseline[index + 1].toInt() and 0xFF))
        val blue = abs((rendered[index + 2].toInt() and 0xFF) - (baseline[index + 2].toInt() and 0xFF))
        val alpha = abs((rendered[index + 3].toInt() and 0xFF) - (baseline[index + 3].toInt() and 0xFF))
        val channelMax = maxOf(red, green, blue, alpha)
        if (channelMax > 0) differingPixels++
        if (channelMax > maxChannelDifference) maxChannelDifference = channelMax
        index += 4
    }
    return PixelDiff(differingPixels, pixelCount, maxChannelDifference)
}

/**
 * Dev-only helper: loads [baselineUrl] as an image, decodes it into a canvas, reads back the
 * rendered [canvas] pixels and the baseline pixels, and reports the differing pixel count and
 * largest channel difference.
 */
fun compareCanvasWithBaseline(
    canvas: HTMLCanvasElement,
    baselineUrl: String,
    label: String,
    onResult: (String) -> Unit,
    onError: (String) -> Unit
) {
    val context = canvas.getContext("2d") as? CanvasRenderingContext2D
    if (context == null) {
        onError("Canvas 2D context unavailable for comparison")
        return
    }
    val width = canvas.width
    val height = canvas.height
    val rendered = context.getImageData(0.0, 0.0, width.toDouble(), height.toDouble()).data

    val image = document.createElement("img") as HTMLImageElement
    image.addEventListener("load", {
        val baseline = readImagePixels(image, width, height)
        if (baseline == null) {
            onError("Baseline PNG could not be decoded at ${width}x${height}: $baselineUrl")
        } else {
            onResult(compareRgbaPixels(rendered, baseline, width * height).summary(label))
        }
    })
    image.addEventListener("error", {
        onError("Failed to load baseline PNG: $baselineUrl")
    })
    image.src = baselineUrl
}

private fun readImagePixels(image: HTMLImageElement, width: Int, height: Int): Uint8ClampedArray? {
    if (image.width != width || image.height != height) return null
    val offscreen = document.createElement("canvas") as HTMLCanvasElement
    offscreen.width = width
    offscreen.height = height
    val context = offscreen.getContext("2d") as? CanvasRenderingContext2D ?: return null
    context.drawImage(image, 0.0, 0.0)
    return context.getImageData(0.0, 0.0, width.toDouble(), height.toDouble()).data
}
