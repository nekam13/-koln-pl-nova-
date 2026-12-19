package cz.skolnicek.app.data.model

import kotlin.math.pow

/** WCAG 2.1 kontrast pro ARGB barvy bez závislosti na Compose. */
object Contrast {
    const val DARK_INK = 0xFF161616.toInt()
    const val LIGHT_INK = 0xFFFFFFFF.toInt()

    fun relativeLuminance(argb: Int): Double {
        fun channel(shift: Int): Double {
            val value = ((argb shr shift) and 0xFF) / 255.0
            return if (value <= 0.04045) value / 12.92 else ((value + 0.055) / 1.055).pow(2.4)
        }
        return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
    }

    fun ratio(first: Int, second: Int): Double {
        val a = relativeLuminance(first)
        val b = relativeLuminance(second)
        return (maxOf(a, b) + 0.05) / (minOf(a, b) + 0.05)
    }

    fun readableOn(background: Int, minimum: Double = 4.5): Int {
        val dark = ratio(DARK_INK, background)
        val light = ratio(LIGHT_INK, background)
        return when {
            dark >= minimum && dark >= light -> DARK_INK
            light >= minimum -> LIGHT_INK
            dark >= light -> DARK_INK
            else -> LIGHT_INK
        }
    }
}
