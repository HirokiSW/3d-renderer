package renderer.web

import kotlinx.browser.document
import renderer.hello

fun main() {
    document.getElementById("hello")?.textContent = hello()
}
