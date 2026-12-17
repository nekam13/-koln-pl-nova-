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

private fun lightScheme(seed: Int) = lightColorScheme(
    primary = Color(SubjectColors.hsl(hueOf(seed), 0.55, 0.36)),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(SubjectColors.hsl(hueOf(seed), 0.55, 0.90)),
    onPrimaryContainer = Color(SubjectColors.hsl(hueOf(seed), 0.55, 0.18)),
    inversePrimary = Color(SubjectColors.hsl(hueOf(seed), 0.45, 0.76)),
    secondary = Color(SubjectColors.hsl(hueOf(seed) + 10, 0.30, 0.42)),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(SubjectColors.hsl(hueOf(seed) + 10, 0.30, 0.92)),
    onSecondaryContainer = Color(SubjectColors.hsl(hueOf(seed) + 10, 0.35, 0.20)),
    tertiary = Color(SubjectColors.hsl(hueOf(seed) + 55, 0.34, 0.42)),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(SubjectColors.hsl(hueOf(seed) + 55, 0.34, 0.92)),
    onTertiaryContainer = Color(SubjectColors.hsl(hueOf(seed) + 55, 0.35, 0.20)),
    background = Color(SubjectColors.hsl(hueOf(seed), 0.24, 0.985)),
    onBackground = Color(SubjectColors.hsl(hueOf(seed), 0.16, 0.11)),
    surface = Color(SubjectColors.hsl(hueOf(seed), 0.24, 0.985)),
    onSurface = Color(SubjectColors.hsl(hueOf(seed), 0.16, 0.11)),
    surfaceVariant = Color(SubjectColors.hsl(hueOf(seed), 0.18, 0.92)),
    onSurfaceVariant = Color(SubjectColors.hsl(hueOf(seed), 0.12, 0.32)),
    outline = Color(SubjectColors.hsl(hueOf(seed), 0.08, 0.52)),
    outlineVariant = Color(SubjectColors.hsl(hueOf(seed), 0.10, 0.82)),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(SubjectColors.hsl(hueOf(seed), 0.20, 0.97)),
    surfaceContainer = Color(SubjectColors.hsl(hueOf(seed), 0.20, 0.95)),
    surfaceContainerHigh = Color(SubjectColors.hsl(hueOf(seed), 0.20, 0.93)),
    surfaceContainerHighest = Color(SubjectColors.hsl(hueOf(seed), 0.20, 0.90)),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
)

private fun darkScheme(seed: Int) = darkColorScheme(
    primary = Color(SubjectColors.hsl(hueOf(seed), 0.55, 0.78)),
    onPrimary = Color(SubjectColors.hsl(hueOf(seed), 0.55, 0.16)),
    primaryContainer = Color(SubjectColors.hsl(hueOf(seed), 0.35, 0.28)),
    onPrimaryContainer = Color(SubjectColors.hsl(hueOf(seed), 0.60, 0.90)),
    inversePrimary = Color(SubjectColors.hsl(hueOf(seed), 0.45, 0.40)),
    secondary = Color(SubjectColors.hsl(hueOf(seed) + 10, 0.35, 0.80)),
    onSecondary = Color(SubjectColors.hsl(hueOf(seed) + 10, 0.40, 0.18)),
    secondaryContainer = Color(SubjectColors.hsl(hueOf(seed) + 10, 0.25, 0.28)),
    onSecondaryContainer = Color(SubjectColors.hsl(hueOf(seed) + 10, 0.35, 0.90)),
    tertiary = Color(SubjectColors.hsl(hueOf(seed) + 55, 0.40, 0.78)),
    onTertiary = Color(SubjectColors.hsl(hueOf(seed) + 55, 0.40, 0.18)),
    tertiaryContainer = Color(SubjectColors.hsl(hueOf(seed) + 55, 0.25, 0.28)),
    onTertiaryContainer = Color(SubjectColors.hsl(hueOf(seed) + 55, 0.35, 0.90)),
    background = Color(SubjectColors.hsl(hueOf(seed), 0.12, 0.08)),
    onBackground = Color(SubjectColors.hsl(hueOf(seed), 0.08, 0.92)),
    surface = Color(SubjectColors.hsl(hueOf(seed), 0.12, 0.08)),
    onSurface = Color(SubjectColors.hsl(hueOf(seed), 0.08, 0.92)),
    surfaceVariant = Color(SubjectColors.hsl(hueOf(seed), 0.10, 0.20)),
    onSurfaceVariant = Color(SubjectColors.hsl(hueOf(seed), 0.08, 0.80)),
    outline = Color(SubjectColors.hsl(hueOf(seed), 0.06, 0.55)),
    outlineVariant = Color(SubjectColors.hsl(hueOf(seed), 0.08, 0.28)),
    surfaceContainerLowest = Color(SubjectColors.hsl(hueOf(seed), 0.12, 0.05)),
    surfaceContainerLow = Color(SubjectColors.hsl(hueOf(seed), 0.12, 0.09)),
    surfaceContainer = Color(SubjectColors.hsl(hueOf(seed), 0.12, 0.12)),
    surfaceContainerHigh = Color(SubjectColors.hsl(hueOf(seed), 0.12, 0.16)),
    surfaceContainerHighest = Color(SubjectColors.hsl(hueOf(seed), 0.12, 0.20)),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
)

@Composable
fun isDarkSurface(): Boolean = MaterialTheme.colorScheme.surface.luminance() < 0.5f
