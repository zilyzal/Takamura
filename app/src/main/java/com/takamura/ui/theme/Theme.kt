package com.takamura.ui.theme

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.takamura.R
import com.takamura.data.artwork.ArtworkEngine
import com.takamura.domain.model.ArtworkPalette
import com.takamura.domain.model.ThemePreset
import com.takamura.domain.model.UiFontScale

/**
 * UI/UX Pro Max 3-Layer Design Tokens (Strict 4dp / 8dp Spatial Rhythm)
 */
object TakamuraSpace {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
}

object TakamuraRadius {
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val sheet = 20.dp
}

object TakamuraTouch {
    val min = 48.dp
    val compact = 44.dp
}

object TakamuraIconSize {
    val sm = 18.dp
    val md = 22.dp
    val lg = 28.dp
    val hero = 34.dp
}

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
    val isLight: Boolean,
    val background: Color,
    val backgroundDeep: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val navBar: Color,
    val sheetBackground: Color,
    val subtleSurface: Color,
    val hairline: Color,
    val trackRail: Color,
    val primaryButton: Color,
    val onPrimaryButton: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accent: Color,
    val accentSecondary: Color,
    val glow: Color,
    val onAccent: Color,
    val shuRed: Color = Color(0xFFE63946),
    val emerald: Color = Color(0xFF22C55E),
    val amber: Color = Color(0xFFE5B85C)
)

private val DefaultSumiColors = TakamuraColors(
    isLight = false,
    background = Color(0xFF000000),
    backgroundDeep = Color(0xFF000000),
    surface = Color(0xFF111115),
    surfaceElevated = Color(0xFF18181E),
    navBar = Color(0xFA060608),
    sheetBackground = Color(0xFF101014),
    subtleSurface = Color(0x14FFFFFF),
    hairline = Color(0x1EFFFFFF),
    trackRail = Color(0x26FFFFFF),
    primaryButton = Color(0xFFF9F9FB),
    onPrimaryButton = Color(0xFF09090B),
    textPrimary = Color(0xFFF9F9FB),
    textSecondary = Color(0xFFB6B6C0),
    textMuted = Color(0xFF8E8E98),
    accent = Color(0xFFE63946),
    accentSecondary = Color(0xFFFF6B6B),
    glow = Color(0xFF9E1F2A),
    onAccent = Color(0xFFFAFAFA)
)

val LocalTakamuraColors = staticCompositionLocalOf { DefaultSumiColors }
val LocalArtworkEngine = staticCompositionLocalOf<ArtworkEngine?> { null }
val LocalReducedMotion = staticCompositionLocalOf { false }

private val SumiTypography = Typography(
    displayMedium = TextStyle(
        fontFamily = TakamuraSansFont,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.7).sp
    ),
    displaySmall = TextStyle(
        fontFamily = TakamuraSansFont,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = TakamuraSansFont,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.4).sp
    ),
    titleLarge = TextStyle(
        fontFamily = TakamuraSansFont,
        fontWeight = FontWeight.Bold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontFamily = TakamuraSansFont,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 21.sp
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
        fontSize = 13.5.sp,
        lineHeight = 19.sp
    ),
    labelMedium = TextStyle(
        fontFamily = TakamuraMonoFont,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.5.sp,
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
    ThemePreset.MATCHA -> Triple(Color(0xFF22C55E), Color(0xFF34D399), Color(0xFF15803D))
    ThemePreset.SAKURA -> Triple(Color(0xFFF49BB0), Color(0xFFFBCFE8), Color(0xFF9D174D))
    ThemePreset.KINTSUGI -> Triple(Color(0xFFE5B85C), Color(0xFFF59E0B), Color(0xFF92400E))
    ThemePreset.WASHI_LIGHT -> Triple(Color(0xFFD92D3A), Color(0xFFEF4444), Color(0xFFFEE2E2))
}

private fun queryReducedMotion(context: Context): Boolean = runCatching {
    Settings.Global.getFloat(
        context.contentResolver,
        Settings.Global.ANIMATOR_DURATION_SCALE,
        1f
    ) == 0f
}.getOrDefault(false)

@Composable
fun TakamuraTheme(
    palette: ArtworkPalette,
    themePreset: ThemePreset = ThemePreset.SUMI_SHU,
    uiFontScale: UiFontScale = UiFontScale.AUTO,
    amoledBlack: Boolean = true,
    artworkEngine: ArtworkEngine? = null,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val baseDensity = LocalDensity.current
    val effectiveFontScale = uiFontScale.scaleOverride ?: baseDensity.fontScale.coerceIn(0.85f, 1.14f)
    val boundedDensity = remember(baseDensity.density, effectiveFontScale) {
        Density(
            density = baseDensity.density,
            fontScale = effectiveFontScale
        )
    }

    var reducedMotion by remember(context) { mutableStateOf(queryReducedMotion(context)) }
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                reducedMotion = queryReducedMotion(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val isLight = themePreset == ThemePreset.WASHI_LIGHT
    val (targetAccent, targetSecondary, targetGlow) = resolveJapaneseAccent(themePreset, palette)
    val accentSpec = spring<Color>(stiffness = Spring.StiffnessLow)
    val surfaceSpec = tween<Color>(
        durationMillis = if (reducedMotion) 0 else 240,
        easing = FastOutSlowInEasing
    )

    val accent by animateColorAsState(targetAccent, accentSpec, label = "accent")
    val secondary by animateColorAsState(targetSecondary, accentSpec, label = "secondary")
    val glow by animateColorAsState(targetGlow, accentSpec, label = "glow")

    val computedOnAccent = if (targetAccent.luminance() > 0.45f) Color(0xFF09090B) else Color(0xFFFAFAFA)
    val onAccent by animateColorAsState(computedOnAccent, accentSpec, label = "onAccent")

    // Target theme surface & ink tokens (smoothly crossfade between Dark Sumi and Washi Paper Light)
    val targetBackground = if (isLight) {
        Color(0xFFF7F6F2)
    } else if (amoledBlack) {
        Color(0xFF000000)
    } else {
        Color(0xFF08080A)
    }
    val targetBackgroundDeep = if (isLight) {
        Color(0xFFF0EEE8)
    } else if (amoledBlack) {
        Color(0xFF000000)
    } else {
        Color(0xFF050507)
    }
    val targetSurface = if (isLight) {
        Color(0xFFFFFFFF)
    } else if (amoledBlack) {
        Color(0xFF0E0E12)
    } else {
        Color(0xFF131318)
    }
    val targetSurfaceElevated = if (isLight) {
        Color(0xFFECEAE3)
    } else if (amoledBlack) {
        Color(0xFF16161C)
    } else {
        Color(0xFF1B1B22)
    }
    val targetNavBar = if (isLight) {
        Color(0xFAF7F6F2)
    } else if (amoledBlack) {
        Color(0xFA050507)
    } else {
        Color(0xF50B0B0E)
    }
    val targetSheetBackground = if (isLight) {
        Color(0xFFFFFFFF)
    } else if (amoledBlack) {
        Color(0xFF0E0E12)
    } else {
        Color(0xFF131318)
    }
    val targetSubtleSurface = if (isLight) Color(0x10111114) else Color(0x12FFFFFF)
    val targetHairline = if (isLight) Color(0x18111114) else Color(0x18FFFFFF)
    val targetTrackRail = if (isLight) Color(0x22111114) else Color(0x26FFFFFF)
    val targetPrimaryButton = if (isLight) Color(0xFF111114) else Color(0xFFF9F9FB)
    val targetOnPrimaryButton = if (isLight) Color(0xFFFAFAFA) else Color(0xFF09090B)
    val targetTextPrimary = if (isLight) Color(0xFF111114) else Color(0xFFF9F9FB)
    val targetTextSecondary = if (isLight) Color(0xFF4A4A54) else Color(0xFFB2B2BC)
    val targetTextMuted = if (isLight) Color(0xFF666672) else Color(0xFF868692)

    val background by animateColorAsState(targetBackground, surfaceSpec, label = "themeBackground")
    val backgroundDeep by animateColorAsState(targetBackgroundDeep, surfaceSpec, label = "themeBackgroundDeep")
    val surface by animateColorAsState(targetSurface, surfaceSpec, label = "themeSurface")
    val surfaceElevated by animateColorAsState(targetSurfaceElevated, surfaceSpec, label = "themeSurfaceElevated")
    val navBar by animateColorAsState(targetNavBar, surfaceSpec, label = "themeNavBar")
    val sheetBackground by animateColorAsState(targetSheetBackground, surfaceSpec, label = "themeSheetBackground")
    val subtleSurface by animateColorAsState(targetSubtleSurface, surfaceSpec, label = "themeSubtleSurface")
    val hairline by animateColorAsState(targetHairline, surfaceSpec, label = "themeHairline")
    val trackRail by animateColorAsState(targetTrackRail, surfaceSpec, label = "themeTrackRail")
    val primaryButton by animateColorAsState(targetPrimaryButton, surfaceSpec, label = "themePrimaryButton")
    val onPrimaryButton by animateColorAsState(targetOnPrimaryButton, surfaceSpec, label = "themeOnPrimaryButton")
    val textPrimary by animateColorAsState(targetTextPrimary, surfaceSpec, label = "themeTextPrimary")
    val textSecondary by animateColorAsState(targetTextSecondary, surfaceSpec, label = "themeTextSecondary")
    val textMuted by animateColorAsState(targetTextMuted, surfaceSpec, label = "themeTextMuted")

    val colors = TakamuraColors(
        isLight = isLight,
        background = background,
        backgroundDeep = backgroundDeep,
        surface = surface,
        surfaceElevated = surfaceElevated,
        navBar = navBar,
        sheetBackground = sheetBackground,
        subtleSurface = subtleSurface,
        hairline = hairline,
        trackRail = trackRail,
        primaryButton = primaryButton,
        onPrimaryButton = onPrimaryButton,
        textPrimary = textPrimary,
        textSecondary = textSecondary,
        textMuted = textMuted,
        accent = accent,
        accentSecondary = secondary,
        glow = glow,
        onAccent = onAccent,
        shuRed = if (isLight) Color(0xFFD92D3A) else Color(0xFFE63946),
        emerald = if (isLight) Color(0xFF15803D) else Color(0xFF22C55E),
        amber = if (isLight) Color(0xFFB45309) else Color(0xFFE5B85C)
    )

    val m3Scheme = if (isLight) {
        lightColorScheme(
            primary = accent,
            onPrimary = onAccent,
            secondary = secondary,
            background = colors.background,
            surface = colors.sheetBackground,
            surfaceContainer = colors.surface,
            surfaceContainerHigh = colors.surfaceElevated,
            onBackground = colors.textPrimary,
            onSurface = colors.textPrimary,
            onSurfaceVariant = colors.textSecondary
        )
    } else {
        darkColorScheme(
            primary = accent,
            onPrimary = onAccent,
            secondary = secondary,
            background = colors.background,
            surface = colors.sheetBackground,
            surfaceContainer = colors.surface,
            surfaceContainerHigh = colors.surfaceElevated,
            onBackground = colors.textPrimary,
            onSurface = colors.textPrimary,
            onSurfaceVariant = colors.textSecondary
        )
    }

    CompositionLocalProvider(
        LocalDensity provides boundedDensity,
        LocalTakamuraColors provides colors,
        LocalArtworkEngine provides artworkEngine,
        LocalReducedMotion provides reducedMotion
    ) {
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = SumiTypography,
            content = content
        )
    }
}
