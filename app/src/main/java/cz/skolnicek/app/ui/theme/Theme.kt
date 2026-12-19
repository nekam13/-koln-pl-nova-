package cz.skolnicek.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import cz.skolnicek.app.data.model.Contrast
import cz.skolnicek.app.data.model.SubjectColors
import cz.skolnicek.app.data.prefs.AccentChoice
import cz.skolnicek.app.data.prefs.ThemeMode

private val TealSeed = 0xFF00696D.toInt()

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

private val AppTypography = Typography().let { base ->
    base.copy(
        displaySmall = base.displaySmall.copy(
            fontWeight = FontWeight.SemiBold,
            letterSpacing = (-0.5).sp,
        ),
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        labelMedium = base.labelMedium.copy(fontWeight = FontWeight.Medium),
        labelSmall = base.labelSmall.copy(fontSize = 12.sp, lineHeight = 16.sp),
        bodySmall = base.bodySmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SkolnicekTheme(
    mode: ThemeMode,
    accent: AccentChoice,
    dynamicColor: Boolean,
    content: @Composable () -> Unit,
) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val context = LocalContext.current
    val useSystemColors = dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val scheme = when {
        useSystemColors -> runCatching {
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }.getOrElse { schemeFromSeed(TealSeed, dark) }

        accent == AccentChoice.DYNAMIC -> schemeFromSeed(TealSeed, dark)

        else -> schemeFromSeed(accent.seed?.toInt() ?: TealSeed, dark)
    }
    MaterialExpressiveTheme(
        colorScheme = scheme,
        motionScheme = MotionScheme.expressive(),
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}

/**
 * Material 3 paleta odvozená z jedné akcentové barvy. Drží stejné tonální
 * kroky jako výchozí Material schéma, takže text zůstává čitelný.
 */
fun schemeFromSeed(seed: Int, dark: Boolean) = if (dark) darkScheme(seed) else lightScheme(seed)

private fun hueOf(color: Int): Int {
    val r = (color shr 16 and 0xFF) / 255.0
    val g = (color shr 8 and 0xFF) / 255.0
    val b = (color and 0xFF) / 255.0
    val max = maxOf(r, g, b)
    val min = minOf(r, g, b)
    val delta = max - min
    if (delta == 0.0) return 174
    val hue = when (max) {
        r -> 60 * (((g - b) / delta) % 6)
        g -> 60 * (((b - r) / delta) + 2)
        else -> 60 * (((r - g) / delta) + 4)
    }
    return ((hue + 360) % 360).toInt()
}

private fun lightScheme(seed: Int): androidx.compose.material3.ColorScheme {
    val hue = hueOf(seed)
    val background = SubjectColors.hsl(hue, 0.24, 0.985)
    val primary = accentTone(hue, 0.55, background, dark = false)
    val secondary = accentTone(hue + 10, 0.30, background, dark = false)
    val tertiary = accentTone(hue + 55, 0.34, background, dark = false)
    val primaryContainer = SubjectColors.hsl(hue, 0.55, 0.90)
    val secondaryContainer = SubjectColors.hsl(hue + 10, 0.30, 0.92)
    val tertiaryContainer = SubjectColors.hsl(hue + 55, 0.34, 0.92)
    val surface = SubjectColors.hsl(hue, 0.24, 0.985)
    val surfaceVariant = SubjectColors.hsl(hue, 0.18, 0.92)
    return lightColorScheme(
        primary = Color(primary),
        onPrimary = Color(Contrast.readableOn(primary)),
        primaryContainer = Color(primaryContainer),
        onPrimaryContainer = Color(Contrast.readableOn(primaryContainer)),
        inversePrimary = Color(SubjectColors.hsl(hue, 0.45, 0.76)),
        inverseSurface = Color(SubjectColors.hsl(hue, 0.16, 0.20)),
        inverseOnSurface = Color(SubjectColors.hsl(hue, 0.10, 0.95)),
        surfaceTint = Color(primary),
        surfaceDim = Color(SubjectColors.hsl(hue, 0.20, 0.90)),
        surfaceBright = Color(SubjectColors.hsl(hue, 0.20, 0.99)),
        scrim = Color(0xFF000000),
        secondary = Color(secondary),
        onSecondary = Color(Contrast.readableOn(secondary)),
        secondaryContainer = Color(secondaryContainer),
        onSecondaryContainer = Color(Contrast.readableOn(secondaryContainer)),
        tertiary = Color(tertiary),
        onTertiary = Color(Contrast.readableOn(tertiary)),
        tertiaryContainer = Color(tertiaryContainer),
        onTertiaryContainer = Color(Contrast.readableOn(tertiaryContainer)),
        background = Color(background),
        onBackground = Color(Contrast.readableOn(background)),
        surface = Color(surface),
        onSurface = Color(Contrast.readableOn(surface)),
        surfaceVariant = Color(surfaceVariant),
        onSurfaceVariant = Color(Contrast.readableOn(surfaceVariant)),
        outline = Color(SubjectColors.hsl(hue, 0.08, 0.52)),
        outlineVariant = Color(SubjectColors.hsl(hue, 0.10, 0.82)),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(SubjectColors.hsl(hue, 0.20, 0.955)),
        surfaceContainer = Color(SubjectColors.hsl(hue, 0.20, 0.925)),
        surfaceContainerHigh = Color(SubjectColors.hsl(hue, 0.20, 0.89)),
        surfaceContainerHighest = Color(SubjectColors.hsl(hue, 0.20, 0.85)),
        error = Color(0xFFBA1A1A),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF410002),
    )
}

private fun darkScheme(seed: Int): androidx.compose.material3.ColorScheme {
    val hue = hueOf(seed)
    val background = SubjectColors.hsl(hue, 0.12, 0.08)
    val primary = accentTone(hue, 0.55, background, dark = true)
    val secondary = accentTone(hue + 10, 0.35, background, dark = true)
    val tertiary = accentTone(hue + 55, 0.40, background, dark = true)
    val primaryContainer = SubjectColors.hsl(hue, 0.35, 0.28)
    val secondaryContainer = SubjectColors.hsl(hue + 10, 0.25, 0.28)
    val tertiaryContainer = SubjectColors.hsl(hue + 55, 0.25, 0.28)
    val surface = SubjectColors.hsl(hue, 0.12, 0.08)
    val surfaceVariant = SubjectColors.hsl(hue, 0.10, 0.20)
    return darkColorScheme(
        primary = Color(primary),
        onPrimary = Color(Contrast.readableOn(primary)),
        primaryContainer = Color(primaryContainer),
        onPrimaryContainer = Color(Contrast.readableOn(primaryContainer)),
        inversePrimary = Color(SubjectColors.hsl(hue, 0.45, 0.40)),
        inverseSurface = Color(SubjectColors.hsl(hue, 0.10, 0.92)),
        inverseOnSurface = Color(SubjectColors.hsl(hue, 0.12, 0.12)),
        surfaceTint = Color(primary),
        surfaceDim = Color(SubjectColors.hsl(hue, 0.12, 0.08)),
        surfaceBright = Color(SubjectColors.hsl(hue, 0.12, 0.24)),
        scrim = Color(0xFF000000),
        secondary = Color(secondary),
        onSecondary = Color(Contrast.readableOn(secondary)),
        secondaryContainer = Color(secondaryContainer),
        onSecondaryContainer = Color(Contrast.readableOn(secondaryContainer)),
        tertiary = Color(tertiary),
        onTertiary = Color(Contrast.readableOn(tertiary)),
        tertiaryContainer = Color(tertiaryContainer),
        onTertiaryContainer = Color(Contrast.readableOn(tertiaryContainer)),
        background = Color(background),
        onBackground = Color(Contrast.readableOn(background)),
        surface = Color(surface),
        onSurface = Color(Contrast.readableOn(surface)),
        surfaceVariant = Color(surfaceVariant),
        onSurfaceVariant = Color(Contrast.readableOn(surfaceVariant)),
        outline = Color(SubjectColors.hsl(hue, 0.06, 0.55)),
        outlineVariant = Color(SubjectColors.hsl(hue, 0.08, 0.28)),
        surfaceContainerLowest = Color(SubjectColors.hsl(hue, 0.12, 0.05)),
        surfaceContainerLow = Color(SubjectColors.hsl(hue, 0.12, 0.12)),
        surfaceContainer = Color(SubjectColors.hsl(hue, 0.12, 0.15)),
        surfaceContainerHigh = Color(SubjectColors.hsl(hue, 0.12, 0.19)),
        surfaceContainerHighest = Color(SubjectColors.hsl(hue, 0.12, 0.23)),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6),
    )
}

private fun accentTone(hue: Int, saturation: Double, background: Int, dark: Boolean): Int {
    var lightness = if (dark) 0.78 else 0.36
    val ink = if (dark) Contrast.DARK_INK else Contrast.LIGHT_INK
    repeat(80) {
        val color = SubjectColors.hsl(hue, saturation, lightness)
        if (Contrast.ratio(color, background) >= 4.5 && Contrast.ratio(ink, color) >= 4.5) return color
        lightness += if (dark) 0.005 else -0.005
    }
    return SubjectColors.hsl(hue, saturation, lightness.coerceIn(0.0, 1.0))
}

@Composable
fun isDarkSurface(): Boolean = MaterialTheme.colorScheme.surface.luminance() < 0.5f
