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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.takamura.R
import com.takamura.data.artwork.ArtworkEngine
import com.takamura.domain.model.ArtworkPalette
import com.takamura.domain.model.ThemePreset

@OptIn(ExperimentalTextApi::class)
val TakamuraDisplayFont: FontFamily = FontFamily(
    Font(resId = R.font.instrument_serif_regular, weight = FontWeight.Normal, style = FontStyle.Normal),
    Font(resId = R.font.instrument_serif_italic, weight = FontWeight.Normal, style = FontStyle.Italic)
)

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
    val rose: Color = Color(0xFFF4728A),
    val emerald: Color = Color(0xFF5EEAD4),
    val amber: Color = Color(0xFFF2B866)
)

private val DefaultTakamuraColors = TakamuraColors(
    background = Color(0xFF0A0908),
    backgroundDeep = Color(0xFF050404),
    surface = Color(0xCC161412),
    surfaceElevated = Color(0xE81E1A17),
    chromeGlass = Color(0xEB151210),
    sheetGlass = Color(0xFA12100E),
    subtleSurface = Color(0x12F6F1E7),
    hairline = Color(0x16F6F1E7),
    specularTop = Color(0x36F6F1E7),
    specularBottom = Color(0x0AF6F1E7),
    textPrimary = Color(0xFFF6F1E7),
    textSecondary = Color(0xFFB3AAA0),
    textMuted = Color(0xFF777068),
    accent = Color(0xFFF2B866),
    accentSecondary = Color(0xFFE87A64),
    accentTertiary = Color(0xFFD4A373),
    glow = Color(0xFF9C5B2D),
    onAccent = Color(0xFF140D06)
)

val LocalTakamuraColors = staticCompositionLocalOf { DefaultTakamuraColors }
val LocalArtworkEngine = staticCompositionLocalOf<ArtworkEngine?> { null }

private val TakamuraTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = TakamuraDisplayFont,
        fontWeight = FontWeight.Normal,
        fontSize = 46.sp,
        lineHeight = 50.sp,
        letterSpacing = (-0.5).sp
    ),
    displayMedium = TextStyle(
        fontFamily = TakamuraDisplayFont,
        fontWeight = FontWeight.Normal,
        fontSize = 38.sp,
        lineHeight = 42.sp,
        letterSpacing = (-0.3).sp
    ),
    displaySmall = TextStyle(
        fontFamily = TakamuraDisplayFont,
        fontWeight = FontWeight.Normal,
        fontSize = 31.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.2).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = TakamuraSansFont,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.4).sp
    ),
    titleLarge = TextStyle(
        fontFamily = TakamuraSansFont,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 23.sp,
        letterSpacing = (-0.25).sp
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

fun TextStyle.tabular(): TextStyle = copy(fontFeatureSettings = "tnum")

fun TextStyle.mono(): TextStyle = copy(
    fontFamily = TakamuraMonoFont,
    fontFeatureSettings = "tnum"
)

fun TextStyle.editorialItalic(): TextStyle = copy(
    fontFamily = TakamuraDisplayFont,
    fontStyle = FontStyle.Italic,
    fontWeight = FontWeight.Normal
)

private fun resolveTargetPalette(
    preset: ThemePreset,
    artworkPalette: ArtworkPalette
): ArtworkPalette = when (preset) {
    ThemePreset.ADAPTIVE -> artworkPalette
    ThemePreset.AMBER_KISSA -> ArtworkPalette(
        primary = Color(0xFFF2B866),
        secondary = Color(0xFFE07A5F),
        tertiary = Color(0xFFD4A373),
        glow = Color(0xFF9C5B2D),
        surfaceTint = Color(0xFF17120D),
        onAccent = Color(0xFF160E07)
    )
    ThemePreset.SAKURA_DUSK -> ArtworkPalette(
        primary = Color(0xFFF5A3B7),
        secondary = Color(0xFFD8B4FE),
        tertiary = Color(0xFFE879F9),
        glow = Color(0xFF83385A),
        surfaceTint = Color(0xFF160F14),
        onAccent = Color(0xFF1C0A12)
    )
    ThemePreset.JADE_STUDIO -> ArtworkPalette(
        primary = Color(0xFF6EE7B7),
        secondary = Color(0xFF5EEAD4),
        tertiary = Color(0xFF34D399),
        glow = Color(0xFF115E59),
        surfaceTint = Color(0xFF0D1613),
        onAccent = Color(0xFF051A13)
    )
    ThemePreset.CRIMSON_VELVET -> ArtworkPalette(
        primary = Color(0xFFFB7185),
        secondary = Color(0xFFFBBF24),
        tertiary = Color(0xFFF43F5E),
        glow = Color(0xFF881337),
        surfaceTint = Color(0xFF180E11),
        onAccent = Color(0xFF1F070C)
    )
    ThemePreset.MONOCHROME -> ArtworkPalette(
        primary = Color(0xFFF6F1E7),
        secondary = Color(0xFFC2B9AC),
        tertiary = Color(0xFF968E84),
        glow = Color(0xFF47423D),
        surfaceTint = Color(0xFF141312),
        onAccent = Color(0xFF11100F)
    )
}

@Composable
fun TakamuraTheme(
    palette: ArtworkPalette,
    themePreset: ThemePreset = ThemePreset.ADAPTIVE,
    amoledBlack: Boolean = false,
    artworkEngine: ArtworkEngine? = null,
    content: @Composable () -> Unit
) {
    val resolved = resolveTargetPalette(themePreset, palette)
    val colorSpec = spring<Color>(stiffness = Spring.StiffnessVeryLow)

    val accent by animateColorAsState(resolved.primary, colorSpec, label = "accent")
    val secondary by animateColorAsState(resolved.secondary, colorSpec, label = "secondary")
    val tertiary by animateColorAsState(resolved.tertiary, colorSpec, label = "tertiary")
    val glow by animateColorAsState(resolved.glow, colorSpec, label = "glow")
    val surfaceTint by animateColorAsState(resolved.surfaceTint, colorSpec, label = "surfaceTint")
    val computedOnAccent = if (resolved.primary.luminance() > 0.42f) Color(0xFF130E0A) else Color(0xFFF6F1E7)
    val onAccent by animateColorAsState(computedOnAccent, colorSpec, label = "onAccent")

    val bgTarget = if (amoledBlack) Color(0xFF000000) else themePreset.baseBg
    val bg by animateColorAsState(bgTarget, colorSpec, label = "bg")
    val bgDeep = if (amoledBlack) Color(0xFF000000) else Color(
        red = (bg.red * 0.65f),
        green = (bg.green * 0.65f),
        blue = (bg.blue * 0.65f),
        alpha = 1f
    )

    val surface = Color(
        red = (surfaceTint.red * 0.75f + 0.045f).coerceIn(0.05f, 0.16f),
        green = (surfaceTint.green * 0.75f + 0.042f).coerceIn(0.045f, 0.15f),
        blue = (surfaceTint.blue * 0.75f + 0.038f).coerceIn(0.04f, 0.15f),
        alpha = if (amoledBlack) 0.88f else 0.82f
    )
    val surfaceElevated = Color(
        red = (surfaceTint.red * 0.95f + 0.07f).coerceIn(0.07f, 0.20f),
        green = (surfaceTint.green * 0.95f + 0.065f).coerceIn(0.065f, 0.19f),
        blue = (surfaceTint.blue * 0.95f + 0.06f).coerceIn(0.06f, 0.18f),
        alpha = 0.94f
    )
    val chromeGlass = Color(
        red = (surfaceTint.red * 0.85f + 0.045f).coerceIn(0.04f, 0.15f),
        green = (surfaceTint.green * 0.85f + 0.042f).coerceIn(0.04f, 0.14f),
        blue = (surfaceTint.blue * 0.85f + 0.038f).coerceIn(0.035f, 0.14f),
        alpha = 0.93f
    )
    val sheetGlass = Color(
        red = (surfaceTint.red * 0.7f + 0.04f).coerceIn(0.035f, 0.13f),
        green = (surfaceTint.green * 0.7f + 0.038f).coerceIn(0.032f, 0.12f),
        blue = (surfaceTint.blue * 0.7f + 0.035f).coerceIn(0.03f, 0.12f),
        alpha = 0.98f
    )

    val colors = TakamuraColors(
        background = bg,
        backgroundDeep = bgDeep,
        surface = surface,
        surfaceElevated = surfaceElevated,
        chromeGlass = chromeGlass,
        sheetGlass = sheetGlass,
        subtleSurface = Color(0x12F6F1E7),
        hairline = Color(0x16F6F1E7),
        specularTop = Color(0x32F6F1E7),
        specularBottom = Color(0x08F6F1E7),
        textPrimary = Color(0xFFF6F1E7),
        textSecondary = Color(0xFFB5ADA3),
        textMuted = Color(0xFF7B746C),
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
            typography = TakamuraTypography,
            content = content
        )
    }
}
