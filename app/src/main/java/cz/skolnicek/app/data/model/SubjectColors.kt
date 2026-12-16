package cz.skolnicek.app.data.model

import kotlin.math.roundToInt

/**
 * Barva předmětu je deterministicky odvozená z celého názvu (DJB2 hash)
 * a převedená na čitelnou Material 3 paletu (kontejner + obsah).
 */
object SubjectColors {

    fun hueFor(name: String): Int {
        var hash = 5381
        for (character in name) {
            hash = (hash * 33) xor character.code
        }
        val unsigned = hash.toLong() and 0xFFFFFFFFL
        return (unsigned % 360L).toInt()
    }

    fun paletteFor(name: String): SubjectPalette {
        val hue = hueFor(name)
        return SubjectPalette(
            hue = hue,
            lightContainer = hsl(hue, 0.55, 0.90),
            lightContent = hsl(hue, 0.50, 0.24),
            darkContainer = hsl(hue, 0.32, 0.24),
            darkContent = hsl(hue, 0.60, 0.86),
            lightAccent = hsl(hue, 0.52, 0.42),
            darkAccent = hsl(hue, 0.58, 0.68),
        )
    }

    fun hsl(hue: Int, saturation: Double, lightness: Double): Int {
        val h = (((hue % 360) + 360) % 360) / 360.0
        val s = saturation.coerceIn(0.0, 1.0)
        val l = lightness.coerceIn(0.0, 1.0)
        val q = if (l < 0.5) l * (1 + s) else l + s - l * s
        val p = 2 * l - q
        val r = channel(p, q, h + 1.0 / 3)
        val g = channel(p, q, h)
        val b = channel(p, q, h - 1.0 / 3)
        return (0xFF shl 24) or (r shl 16) or (g shl 8) or b
    }

    private fun channel(p: Double, q: Double, input: Double): Int {
        var t = input
        if (t < 0) t += 1.0
        if (t > 1) t -= 1.0
        val value = when {
            t < 1.0 / 6 -> p + (q - p) * 6 * t
            t < 1.0 / 2 -> q
            t < 2.0 / 3 -> p + (q - p) * (2.0 / 3 - t) * 6
            else -> p
        }
        return (value * 255).roundToInt().coerceIn(0, 255)
    }
}
