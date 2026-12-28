package com.listenlocal.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

val Ink = Color(0xFF080C12)
val NightSurface = Color(0xFF121A25)
val RaisedSurface = Color(0xFF1B2634)
val WarmGold = Color(0xFFF3B562)
val WarmPeach = Color(0xFFFF8A65)
val Mint = Color(0xFF73D9C1)
val Ivory = Color(0xFFF8F4EA)
val MutedText = Color(0xFF9AA8BA)
val GradientTop = Color(0xFF142B36)
val GradientBottom = Color(0xFF080C12)

private val ListenColors = darkColorScheme(
    primary = WarmGold,
    onPrimary = Ink,
    primaryContainer = Color(0xFF4D3415),
    onPrimaryContainer = Color(0xFFFFE1B9),
    secondary = Mint,
    onSecondary = Ink,
    secondaryContainer = Color(0xFF16443C),
    onSecondaryContainer = Color(0xFFB5F5E3),
    tertiary = WarmPeach,
    onTertiary = Ink,
    background = Ink,
    onBackground = Ivory,
    surface = NightSurface,
    onSurface = Ivory,
    surfaceVariant = RaisedSurface,
    onSurfaceVariant = MutedText,
    outline = Color(0xFF3B4758),
    outlineVariant = Color(0xFF263140),
    error = Color(0xFFFF8B82),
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

@Composable
fun ListenTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ListenColors,
        typography = ListenTypography,
        content = content,
    )
}
