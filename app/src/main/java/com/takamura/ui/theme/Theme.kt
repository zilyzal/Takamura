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
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.takamura.R
import com.takamura.data.artwork.ArtworkEngine
import com.takamura.domain.model.ArtworkPalette
import com.takamura.domain.model.ThemePreset

@OptIn(ExperimentalTextApi::class)
val TakamuraSansFont: FontFamily = FontFamily(
    Font(
        resId = R.font.plus_jakarta_sans,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400))
    ),
    Font(
        resId = R.font.plus_jakarta_sans,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500))
    ),
    Font(
        resId = R.font.plus_jakarta_sans,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600))
    ),
    Font(
        resId = R.font.plus_jakarta_sans,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700))
    ),
    Font(
        resId = R.font.plus_jakarta_sans,
        weight = FontWeight.ExtraBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(800))
    )
)

@OptIn(ExperimentalTextApi::class)
val TakamuraMonoFont: FontFamily = FontFamily(
    Font(
        resId = R.font.jetbrains_mono,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400))
    ),
    Font(
        resId = R.font.jetbrains_mono,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500))
    ),
    Font(
        resId = R.font.jetbrains_mono,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700))
    )
)

@Immutable
data class TakamuraColors(
    val background: Color,
    val backgroundDeep: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val navBar: Color,
    val sheetBackground: Color,
    val subtleSurface: Color,
    val hairline: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accent: Color,
    val accentSecondary: Color,
    val glow: Color,
    val onAccent: Color,
    val shuRed: Color = Color(0xFFE63946),
    val emerald: Color = Color(0xFF4ADE80),
    val amber: Color = Color(0xFFE5B85C)
)

private val DefaultSumiColors = TakamuraColors(
    background = Color(0xFF000000),
    backgroundDeep = Color(0xFF000000),
    surface = Color(0xFF111114),
    surfaceElevated = Color(0xFF17171B),
    navBar = Color(0xF509090B),
    sheetBackground = Color(0xFF0E0E11),
    subtleSurface = Color(0x12FFFFFF),
    hairline = Color(0x1AFFFFFF),
    textPrimary = Color(0xFFF8F8FA),
    textSecondary = Color(0xFF9A9AA4),
    textMuted = Color(0xFF63636E),
    accent = Color(0xFFE63946),
    accentSecondary = Color(0xFFFF6B6B),
    glow = Color(0xFF9E1F2A),
    onAccent = Color(0xFFFAFAFA)
)

val LocalTakamuraColors = staticCompositionLocalOf { DefaultSumiColors }
val LocalArtworkEngine = staticCompositionLocalOf<ArtworkEngine?> { null }

private val SumiTypography = Typography(
    displayMedium = TextStyle(
        fontFamily = TakamuraSansFont,
        fontWeight = FontWeight.Bold,
        fontSize = 30.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.8).sp
    ),
    displaySmall = TextStyle(
        fontFamily = TakamuraSansFont,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.6).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = TakamuraSansFont,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.5).sp
    ),
    titleLarge = TextStyle(
        fontFamily = TakamuraSansFont,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 23.sp,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontFamily = TakamuraSansFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = TakamuraSansFont,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = TakamuraSansFont,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp
    ),
    labelMedium = TextStyle(
        fontFamily = TakamuraMonoFont,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.6.sp,
        fontFeatureSettings = "tnum"
    )
)

private fun resolveJapaneseAccent(
    preset: ThemePreset,
    artworkPalette: ArtworkPalette
): Triple<Color, Color, Color> = when (preset) {
    ThemePreset.SUMI_SHU -> Triple(Color(0xFFE63946), Color(0xFFFF6B6B), Color(0xFF9E1F2A))
    ThemePreset.ADAPTIVE_OBI -> Triple(artworkPalette.primary, artworkPalette.secondary, artworkPalette.glow)
    ThemePreset.AI_IRO -> Triple(Color(0xFF5B8DEF), Color(0xFF818CF8), Color(0xFF1D4ED8))
    ThemePreset.MATCHA -> Triple(Color(0xFF4ADE80), Color(0xFF34D399), Color(0xFF15803D))
    ThemePreset.SAKURA -> Triple(Color(0xFFF49BB0), Color(0xFFFBCFE8), Color(0xFF9D174D))
    ThemePreset.KINTSUGI -> Triple(Color(0xFFE5B85C), Color(0xFFF59E0B), Color(0xFF92400E))
}

@Composable
fun TakamuraTheme(
    palette: ArtworkPalette,
    themePreset: ThemePreset = ThemePreset.SUMI_SHU,
    amoledBlack: Boolean = true,
    artworkEngine: ArtworkEngine? = null,
    content: @Composable () -> Unit
) {
    val (targetAccent, targetSecondary, targetGlow) = resolveJapaneseAccent(themePreset, palette)
    val colorSpec = spring<Color>(stiffness = Spring.StiffnessLow)

    val accent by animateColorAsState(targetAccent, colorSpec, label = "accent")
    val secondary by animateColorAsState(targetSecondary, colorSpec, label = "secondary")
    val glow by animateColorAsState(targetGlow, colorSpec, label = "glow")

    val computedOnAccent = if (targetAccent.luminance() > 0.45f) Color(0xFF0A0A0D) else Color(0xFFFAFAFA)
    val onAccent by animateColorAsState(computedOnAccent, colorSpec, label = "onAccent")

    // Pure neutral Japanese Sumi Ink — zero muddy brown/navy cast
    val bg = if (amoledBlack) Color(0xFF000000) else Color(0xFF08080A)
    val bgDeep = if (amoledBlack) Color(0xFF000000) else Color(0xFF050507)
    val surface = if (amoledBlack) Color(0xFF0E0E11) else Color(0xFF121216)
    val surfaceElevated = if (amoledBlack) Color(0xFF151519) else Color(0xFF19191F)
    val navBar = if (amoledBlack) Color(0xFA050507) else Color(0xF50B0B0E)
    val sheetBg = if (amoledBlack) Color(0xFF0D0D10) else Color(0xFF121216)

    val colors = TakamuraColors(
        background = bg,
        backgroundDeep = bgDeep,
        surface = surface,
        surfaceElevated = surfaceElevated,
        navBar = navBar,
        sheetBackground = sheetBg,
        subtleSurface = Color(0x10FFFFFF),
        hairline = Color(0x18FFFFFF),
        textPrimary = Color(0xFFF8F8FA),
        textSecondary = Color(0xFF9A9AA4),
        textMuted = Color(0xFF63636E),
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
        surface = sheetBg,
        surfaceContainer = surface,
        surfaceContainerHigh = surfaceElevated,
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
            typography = SumiTypography,
            content = content
        )
    }
}
