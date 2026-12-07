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
import com.takamura.data.artwork.ArtworkEngine
import com.takamura.domain.model.ArtworkPalette

@Immutable
data class TakamuraColors(
    val background: Color,
    val backgroundDeep: Color,
    val chromeGlass: Color,
    val sheetGlass: Color,
    val subtleSurface: Color,
    val hairline: Color,
    val specularTop: Color,
    val specularBottom: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accent: Color,
    val accentSecondary: Color,
    val accentTertiary: Color,
    val glow: Color,
    val onAccent: Color,
    val rose: Color = Color(0xFFFB7185),
    val emerald: Color = Color(0xFF34D399),
    val amber: Color = Color(0xFFFBBF24)
)

private val DefaultTakamuraColors = TakamuraColors(
    background = Color(0xFF000000),
    backgroundDeep = Color(0xFF000000),
    chromeGlass = Color(0xD90E1320),
    sheetGlass = Color(0xF50B0F1A),
    subtleSurface = Color(0x0FFFFFFF),
    hairline = Color(0x18FFFFFF),
    specularTop = Color(0x52FFFFFF),
    specularBottom = Color(0x0DFFFFFF),
    textPrimary = Color(0xFFF8FAFC),
    textSecondary = Color(0xFF9AA6B8),
    textMuted = Color(0xFF64748B),
    accent = Color(0xFF7DD3FC),
    accentSecondary = Color(0xFFC084FC),
    accentTertiary = Color(0xFF38BDF8),
    glow = Color(0xFF2563EB),
    onAccent = Color(0xFF04101C)
)

val LocalTakamuraColors = staticCompositionLocalOf { DefaultTakamuraColors }
val LocalArtworkEngine = staticCompositionLocalOf<ArtworkEngine?> { null }

private val TakamuraTypography = Typography(
    displayMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 34.sp,
        lineHeight = 40.sp,
        letterSpacing = (-0.9).sp
    ),
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.6).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.4).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 23.sp,
        letterSpacing = (-0.2).sp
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
        lineHeight = 21.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        fontFeatureSettings = "tnum"
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.4.sp,
        fontFeatureSettings = "tnum"
    )
)

fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")

@Composable
fun TakamuraTheme(
    palette: ArtworkPalette,
    amoledBlack: Boolean,
    artworkEngine: ArtworkEngine? = null,
    content: @Composable () -> Unit
) {
    val colorSpec = spring<Color>(stiffness = Spring.StiffnessVeryLow)
    val accent by animateColorAsState(palette.primary, colorSpec, label = "accent")
    val secondary by animateColorAsState(palette.secondary, colorSpec, label = "secondary")
    val tertiary by animateColorAsState(palette.tertiary, colorSpec, label = "tertiary")
    val glow by animateColorAsState(palette.glow, colorSpec, label = "glow")
    val onAccent by animateColorAsState(palette.onAccent, colorSpec, label = "onAccent")

    val bg = if (amoledBlack) Color(0xFF000000) else Color(0xFF05070E)
    val bgDeep = if (amoledBlack) Color(0xFF000000) else Color(0xFF03040A)
    val chromeGlass = if (amoledBlack) Color(0xDE0C101B) else Color(0xD9101728)
    val sheetGlass = if (amoledBlack) Color(0xF7090D16) else Color(0xF50D1322)

    val colors = TakamuraColors(
        background = bg,
        backgroundDeep = bgDeep,
        chromeGlass = chromeGlass,
        sheetGlass = sheetGlass,
        subtleSurface = Color(0x11FFFFFF),
        hairline = Color(0x1AFFFFFF),
        specularTop = Color(0x54FFFFFF),
        specularBottom = Color(0x0EFFFFFF),
        textPrimary = Color(0xFFF8FAFC),
        textSecondary = Color(0xFF9AA6B8),
        textMuted = Color(0xFF64748B),
        accent = accent,
        accentSecondary = secondary,
        accentTertiary = tertiary,
        glow = glow,
        onAccent = onAccent
    )

    val m3Scheme = darkColorScheme(
        primary = accent,
        onPrimary = onAccent,
        secondary = secondary,
        tertiary = tertiary,
        background = bg,
        surface = sheetGlass,
        surfaceContainer = chromeGlass,
        surfaceContainerHigh = sheetGlass,
        onBackground = colors.textPrimary,
        onSurface = colors.textPrimary,
        onSurfaceVariant = colors.textSecondary
    )

    CompositionLocalProvider(
        LocalTakamuraColors provides colors,
        LocalArtworkEngine provides artworkEngine
    ) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = TakamuraTypography,
            content = content
        )
    }
}
