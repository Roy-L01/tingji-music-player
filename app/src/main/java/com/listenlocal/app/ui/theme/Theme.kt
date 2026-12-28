package com.listenlocal.app.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.listenlocal.app.data.ThemeMode
import com.listenlocal.app.data.ThemePalette

private data class Accent(
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val onSecondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val tertiary: Color,
    val onTertiary: Color,
    val tertiaryContainer: Color,
    val onTertiaryContainer: Color,
)

private val palettes: Map<ThemePalette, Accent> = mapOf(
    ThemePalette.AMBER to Accent(
        primary = Color(0xFFF3B562),
        onPrimary = Color(0xFF2A1A00),
        primaryContainer = Color(0xFF4D3415),
        onPrimaryContainer = Color(0xFFFFE1B9),
        secondary = Color(0xFF73D9C1),
        onSecondary = Color(0xFF00372E),
        secondaryContainer = Color(0xFF16443C),
        onSecondaryContainer = Color(0xFFB5F5E3),
        tertiary = Color(0xFFFF8A65),
        onTertiary = Color(0xFF3D1408),
        tertiaryContainer = Color(0xFF5C2618),
        onTertiaryContainer = Color(0xFFFFDACE),
    ),
    ThemePalette.MINT to Accent(
        primary = Color(0xFF6FDCC0),
        onPrimary = Color(0xFF00382F),
        primaryContainer = Color(0xFF005045),
        onPrimaryContainer = Color(0xFF9BF8DE),
        secondary = Color(0xFF8FCDF2),
        onSecondary = Color(0xFF00344E),
        secondaryContainer = Color(0xFF004C6E),
        onSecondaryContainer = Color(0xFFC9E6FF),
        tertiary = Color(0xFFF2C14E),
        onTertiary = Color(0xFF3C2F00),
        tertiaryContainer = Color(0xFF574400),
        onTertiaryContainer = Color(0xFFFFE08A),
    ),
    ThemePalette.OCEAN to Accent(
        primary = Color(0xFF8FC7FF),
        onPrimary = Color(0xFF003258),
        primaryContainer = Color(0xFF004A7A),
        onPrimaryContainer = Color(0xFFCEE5FF),
        secondary = Color(0xFF6FD9E8),
        onSecondary = Color(0xFF00363C),
        secondaryContainer = Color(0xFF005058),
        onSecondaryContainer = Color(0xFFA5EFFF),
        tertiary = Color(0xFFA9B8FF),
        onTertiary = Color(0xFF1D2D6E),
        tertiaryContainer = Color(0xFF34458A),
        onTertiaryContainer = Color(0xFFDCE1FF),
    ),
    ThemePalette.SAKURA to Accent(
        primary = Color(0xFFFFB1C8),
        onPrimary = Color(0xFF65122F),
        primaryContainer = Color(0xFF8A2848),
        onPrimaryContainer = Color(0xFFFFD9E3),
        secondary = Color(0xFFE7B8E8),
        onSecondary = Color(0xFF47234A),
        secondaryContainer = Color(0xFF5E3A61),
        onSecondaryContainer = Color(0xFFFFD7FA),
        tertiary = Color(0xFFFFC58C),
        onTertiary = Color(0xFF482800),
        tertiaryContainer = Color(0xFF674200),
        onTertiaryContainer = Color(0xFFFFDEB8),
    ),
    ThemePalette.VIOLET to Accent(
        primary = Color(0xFFCFC2FF),
        onPrimary = Color(0xFF342269),
        primaryContainer = Color(0xFF4C3B8A),
        onPrimaryContainer = Color(0xFFE8DEFF),
        secondary = Color(0xFF7DDCD0),
        onSecondary = Color(0xFF003732),
        secondaryContainer = Color(0xFF0A4F48),
        onSecondaryContainer = Color(0xFF9BF8EF),
        tertiary = Color(0xFFFFB6CE),
        onTertiary = Color(0xFF5D1135),
        tertiaryContainer = Color(0xFF7D294D),
        onTertiaryContainer = Color(0xFFFFD9E4),
    ),
)

private val lightAccents: Map<ThemePalette, Accent> = mapOf(
    ThemePalette.AMBER to Accent(
        primary = Color(0xFF8B5A00),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFFFDFB0),
        onPrimaryContainer = Color(0xFF2B1700),
        secondary = Color(0xFF00695B),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFA8F2E1),
        onSecondaryContainer = Color(0xFF00201B),
        tertiary = Color(0xFF9A4426),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFFFDBCF),
        onTertiaryContainer = Color(0xFF390C00),
    ),
    ThemePalette.MINT to Accent(
        primary = Color(0xFF006B5C),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFF9CF2DD),
        onPrimaryContainer = Color(0xFF00201B),
        secondary = Color(0xFF1D659D),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFCDE5FF),
        onSecondaryContainer = Color(0xFF001D34),
        tertiary = Color(0xFF775A00),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFFFE08A),
        onTertiaryContainer = Color(0xFF261A00),
    ),
    ThemePalette.OCEAN to Accent(
        primary = Color(0xFF0B63A8),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFCFE5FF),
        onPrimaryContainer = Color(0xFF001D34),
        secondary = Color(0xFF006974),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFA1EFFA),
        onSecondaryContainer = Color(0xFF002023),
        tertiary = Color(0xFF425CA8),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFDBE1FF),
        onTertiaryContainer = Color(0xFF00164E),
    ),
    ThemePalette.SAKURA to Accent(
        primary = Color(0xFFA12E50),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFFFD9E2),
        onPrimaryContainer = Color(0xFF3F001A),
        secondary = Color(0xFF7B4A87),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFF9D8FE),
        onSecondaryContainer = Color(0xFF31003C),
        tertiary = Color(0xFF7D4E00),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFFFDEB0),
        onTertiaryContainer = Color(0xFF281800),
    ),
    ThemePalette.VIOLET to Accent(
        primary = Color(0xFF5F4CB0),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFFE7DEFF),
        onPrimaryContainer = Color(0xFF1B0B5C),
        secondary = Color(0xFF006A61),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFFA1F2E7),
        onSecondaryContainer = Color(0xFF00201D),
        tertiary = Color(0xFF9A3F64),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFFFD9E4),
        onTertiaryContainer = Color(0xFF3E001F),
    ),
)

private fun buildDarkScheme(accent: Accent): ColorScheme = darkColorScheme(
    primary = accent.primary,
    onPrimary = accent.onPrimary,
    primaryContainer = accent.primaryContainer,
    onPrimaryContainer = accent.onPrimaryContainer,
    inversePrimary = accent.primary,
    secondary = accent.secondary,
    onSecondary = accent.onSecondary,
    secondaryContainer = accent.secondaryContainer,
    onSecondaryContainer = accent.onSecondaryContainer,
    tertiary = accent.tertiary,
    onTertiary = accent.onTertiary,
    tertiaryContainer = accent.tertiaryContainer,
    onTertiaryContainer = accent.onTertiaryContainer,
    background = Color(0xFF090D13),
    onBackground = Color(0xFFF6F1E8),
    surface = Color(0xFF0F1823),
    onSurface = Color(0xFFF6F1E8),
    surfaceVariant = Color(0xFF1B2634),
    onSurfaceVariant = Color(0xFFADB9C8),
    surfaceTint = accent.primary,
    inverseSurface = Color(0xFFF3EDE6),
    inverseOnSurface = Color(0xFF1F1B18),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    outline = Color(0xFF475568),
    outlineVariant = Color(0xFF2A3645),
    scrim = Color.Black,
    surfaceBright = Color(0xFF283545),
    surfaceContainer = Color(0xFF131D29),
    surfaceContainerHigh = Color(0xFF1A2533),
    surfaceContainerHighest = Color(0xFF213041),
    surfaceContainerLow = Color(0xFF0D151E),
    surfaceContainerLowest = Color(0xFF06090D),
    surfaceDim = Color(0xFF090D13),
)

private fun buildLightScheme(accent: Accent): ColorScheme = lightColorScheme(
    primary = accent.primary,
    onPrimary = accent.onPrimary,
    primaryContainer = accent.primaryContainer,
    onPrimaryContainer = accent.onPrimaryContainer,
    inversePrimary = accent.primary,
    secondary = accent.secondary,
    onSecondary = accent.onSecondary,
    secondaryContainer = accent.secondaryContainer,
    onSecondaryContainer = accent.onSecondaryContainer,
    tertiary = accent.tertiary,
    onTertiary = accent.onTertiary,
    tertiaryContainer = accent.tertiaryContainer,
    onTertiaryContainer = accent.onTertiaryContainer,
    background = Color(0xFFFFF8F1),
    onBackground = Color(0xFF211A15),
    surface = Color(0xFFFFFCF8),
    onSurface = Color(0xFF211A15),
    surfaceVariant = Color(0xFFEFE3D7),
    onSurfaceVariant = Color(0xFF53463B),
    surfaceTint = accent.primary,
    inverseSurface = Color(0xFF362F2A),
    inverseOnSurface = Color(0xFFFAF0E7),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    outline = Color(0xFF7B6E62),
    outlineVariant = Color(0xFFD8C8BA),
    scrim = Color.Black,
    surfaceBright = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFFFF5EA),
    surfaceContainerHigh = Color(0xFFFAEDE1),
    surfaceContainerHighest = Color(0xFFF1E4D8),
    surfaceContainerLow = Color(0xFFFFF9F3),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFE6DAD0),
)

private val ListenTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Black,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.8).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.4).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.3.sp,
    ),
)

/** Colors used for the tappable palette previews in Settings. */
fun previewColors(palette: ThemePalette): List<Color> = when (palette) {
    ThemePalette.SYSTEM -> listOf(
        Color(0xFFE6A545),
        Color(0xFF3FB8A0),
        Color(0xFF4C93D8),
        Color(0xFFD75B82),
    )
    ThemePalette.AMBER -> listOf(Color(0xFFE3A33C), Color(0xFF4FC7AA))
    ThemePalette.MINT -> listOf(Color(0xFF2FAE93), Color(0xFF5DB8E8))
    ThemePalette.OCEAN -> listOf(Color(0xFF3D8FD8), Color(0xFF3BBFD0))
    ThemePalette.SAKURA -> listOf(Color(0xFFD75B82), Color(0xFFC06ACB))
    ThemePalette.VIOLET -> listOf(Color(0xFF8167D8), Color(0xFF3BB8AA))
}

@Composable
fun shouldUseDarkTheme(mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

@Composable
fun appBackgroundBrush(): Brush {
    val scheme = MaterialTheme.colorScheme
    return remember(scheme.surfaceContainerLow, scheme.background) {
        Brush.verticalGradient(listOf(scheme.surfaceContainerLow, scheme.background))
    }
}

@Composable
fun ListenTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    palette: ThemePalette = ThemePalette.SYSTEM,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val darkTheme = shouldUseDarkTheme(themeMode)
    val colorScheme = remember(darkTheme, palette) {
        if (palette == ThemePalette.SYSTEM && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        } else {
            val base = if (palette == ThemePalette.SYSTEM) ThemePalette.AMBER else palette
            if (darkTheme) {
                buildDarkScheme(palettes.getValue(base))
            } else {
                buildLightScheme(lightAccents.getValue(base))
            }
        }
    }
    MaterialTheme(
        colorScheme = colorScheme,
        typography = ListenTypography,
        content = content,
    )
}
