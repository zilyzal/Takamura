package com.takamura.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.takamura.domain.model.ArtworkPalette

@Immutable
data class TakamuraColors(
    val background: Color,
    val backgroundDeep: Color,
    val glassFill: Color,
    val glassElevated: Color,
    val specularStart: Color,
    val specularEnd: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accent: Color,
    val accentSecondary: Color,
    val glow: Color,
    val onAccent: Color,
    val rose: Color = Color(0xFFFB7185),
    val emerald: Color = Color(0xFF34D399)
)

private val DefaultTakamuraColors = TakamuraColors(
    background = Color(0xFF060912),
    backgroundDeep = Color(0xFF020408),
    glassFill = Color(0xB8111827),
    glassElevated = Color(0xD6182236),
    specularStart = Color(0x4DFFFFFF),
    specularEnd = Color(0x12FFFFFF),
    textPrimary = Color(0xFFF8FAFC),
    textSecondary = Color(0xFF94A3B8),
    accent = Color(0xFF38BDF8),
    accentSecondary = Color(0xFF818CF8),
    glow = Color(0xFF0EA5E9),
    onAccent = Color(0xFF041320)
)

val LocalTakamuraColors = staticCompositionLocalOf { DefaultTakamuraColors }

private val TakamuraTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontFeatureSettings = "tnum"
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontFeatureSettings = "tnum"
    )
)

fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")

@Composable
fun TakamuraTheme(
    palette: ArtworkPalette,
    amoledBlack: Boolean,
    content: @Composable () -> Unit
) {
    val colorSpec = spring<Color>(stiffness = Spring.StiffnessVeryLow)
    val accent by animateColorAsState(palette.primary, colorSpec, label = "accent")
    val secondary by animateColorAsState(palette.secondary, colorSpec, label = "secondary")
    val glow by animateColorAsState(palette.glow, colorSpec, label = "glow")
    val onAccent by animateColorAsState(palette.onAccent, colorSpec, label = "onAccent")

    val bg = if (amoledBlack) Color(0xFF000000) else Color(0xFF060912)
    val bgDeep = if (amoledBlack) Color(0xFF000000) else Color(0xFF03050B)
    val glassFill = if (amoledBlack) Color(0xCC0A0D14) else Color(0xB8111827)
    val glassElevated = if (amoledBlack) Color(0xE6111622) else Color(0xD9162033)

    val colors = TakamuraColors(
        background = bg,
        backgroundDeep = bgDeep,
        glassFill = glassFill,
        glassElevated = glassElevated,
        specularStart = Color(0x47FFFFFF),
        specularEnd = Color(0x0EFFFFFF),
        textPrimary = Color(0xFFF8FAFC),
        textSecondary = Color(0xFF94A3B8),
        accent = accent,
        accentSecondary = secondary,
        glow = glow,
        onAccent = onAccent
    )

    val m3Scheme = darkColorScheme(
        primary = accent,
        onPrimary = onAccent,
        secondary = secondary,
        background = bg,
        surface = glassFill,
        onBackground = colors.textPrimary,
        onSurface = colors.textPrimary
    )

    CompositionLocalProvider(LocalTakamuraColors provides colors) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = TakamuraTypography,
            content = content
        )
    }
}
