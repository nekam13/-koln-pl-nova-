package cz.skolnicek.app

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import cz.skolnicek.app.data.model.Contrast
import cz.skolnicek.app.data.model.SubjectColors
import cz.skolnicek.app.data.prefs.AccentChoice
import cz.skolnicek.app.ui.theme.schemeFromSeed
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeContrastTest {

    private fun argb(color: Color): Int = color.toArgb()

    @Test
    fun `every accent keeps readable text roles in light and dark schemes`() {
        AccentChoice.entries.mapNotNull { it.seed?.toInt() }.forEach { seed ->
            listOf(false, true).forEach { dark ->
                val scheme = schemeFromSeed(seed, dark)
                val label = "${seed}/${if (dark) "dark" else "light"}"
                assertContrast(label, argb(scheme.onBackground), argb(scheme.background))
                assertContrast(label, argb(scheme.onSurface), argb(scheme.surface))
                assertContrast(label, argb(scheme.onSurfaceVariant), argb(scheme.surfaceVariant))
                assertContrast(label, argb(scheme.primary), argb(scheme.background))
                assertContrast(label, argb(scheme.onPrimary), argb(scheme.primary))
                assertContrast(label, argb(scheme.onPrimaryContainer), argb(scheme.primaryContainer))
                assertContrast(label, argb(scheme.onSecondaryContainer), argb(scheme.secondaryContainer))
                assertContrast(label, argb(scheme.onTertiaryContainer), argb(scheme.tertiaryContainer))
            }
        }
    }

    @Test
    fun `subject palette is readable for every hue`() {
        (0 until 360 step 7).forEach { hue ->
            val palette = SubjectColors.paletteForHue(hue)
            assertContrast("hue $hue light", palette.lightContent, palette.lightContainer)
            assertContrast("hue $hue dark", palette.darkContent, palette.darkContainer)
            assertContrast("hue $hue light mark", Contrast.readableOn(palette.lightAccent), palette.lightAccent)
            assertContrast("hue $hue dark mark", Contrast.readableOn(palette.darkAccent), palette.darkAccent)
        }
    }

    private fun assertContrast(label: String, foreground: Int, background: Int) {
        val ratio = Contrast.ratio(foreground, background)
        assertTrue("$label má kontrast $ratio", ratio >= 4.5)
    }
}
