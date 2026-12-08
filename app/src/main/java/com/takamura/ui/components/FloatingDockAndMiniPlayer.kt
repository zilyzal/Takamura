package com.takamura.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.takamura.domain.model.ThemePreset
import com.takamura.domain.model.Track
import com.takamura.ui.LibraryUiState
import com.takamura.ui.motion.AnimatedHamburgerIcon
import com.takamura.ui.motion.RollingDigitText
import com.takamura.ui.motion.StaggeredReveal
import com.takamura.ui.motion.concentricInnerRadius
import com.takamura.ui.motion.prismalSpecularRim
import com.takamura.ui.motion.prismalTouchRipple
import com.takamura.ui.theme.LocalReducedMotion
import com.takamura.ui.theme.LocalTakamuraColors
import com.takamura.ui.theme.TakamuraMonoFont
import com.takamura.ui.theme.TakamuraSansFont
import com.takamura.ui.theme.TakamuraTouch
import kotlinx.coroutines.launch

/**
 * Takamura v5.0 "HIBIKI · 響" Spatial Architecture (Replaces old 4-tab bottom bar):
 * - STAGE (舞台): 3D Spotlight Carousel + Japanese Tatami Bento Grid + Smart Mixes
 * - CRATE (盤面): Visual Gallery (Albums, Artists, Playlists) with Parallax Detail
 * - INDEX (目録): High-speed Tracks & Folders Catalogue + Fisheye Alpha Rail
 */
enum class HibikiSpace(
    val label: String,
    val jpLabel: String,
    val icon: ImageVector
) {
    STAGE("Stage", "舞台", Icons.Rounded.AutoAwesome),
    CRATE("Crate", "盤面", Icons.Rounded.Album),
    INDEX("Index", "目録", Icons.Rounded.LibraryMusic)
}

/**
 * Floating Liquid-Glass Top Navigation Chrome:
 * - Animated Hamburger <-> Cross Menu trigger
 * - Sliding Liquid-Glass 3-Space Pill Switcher with Prismal AGSL specular rim
 * - Morphing Inline Search Bar
 */
@Composable
fun HibikiTopBar(
    selectedSpace: HibikiSpace,
    isDrawerOpen: Boolean,
    isSearchActive: Boolean,
    searchQuery: String,
    onToggleDrawer: () -> Unit,
    onSelectSpace: (HibikiSpace) -> Unit,
    onToggleSearch: (Boolean) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val view = LocalView.current

    val glassFill = if (colors.isLight) {
        colors.surface.copy(alpha = 0.94f)
    } else {
        colors.surfaceElevated.copy(alpha = 0.92f)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    0.0f to colors.background,
                    0.78f to colors.background.copy(alpha = 0.92f),
                    1.0f to Color.Transparent
                )
            )
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        AnimatedContent(
            targetState = isSearchActive,
            transitionSpec = {
                (fadeIn(tween(200)) + scaleIn(initialScale = 0.96f, animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy))) togetherWith
                    (fadeOut(tween(150)) + scaleOut(targetScale = 0.96f, animationSpec = tween(150)))
            },
            label = "topBarSearchMorph"
        ) { searching ->
            if (searching) {
                val focusRequester = remember { FocusRequester() }
                LaunchedEffect(Unit) {
                    runCatching { focusRequester.requestFocus() }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(CircleShape)
                        .background(glassFill)
                        .prismalSpecularRim(cornerRadius = 24.dp, borderWidth = 1.2.dp)
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(20.dp)
                    )
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (searchQuery.isEmpty()) {
                            Text(
                                text = "Search tracks, albums, artists, FLAC…",
                                color = colors.textMuted,
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = onSearchQueryChange,
                            singleLine = true,
                            textStyle = TextStyle(
                                fontFamily = TakamuraSansFont,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = colors.textPrimary
                            ),
                            cursorBrush = SolidColor(colors.accent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .bouncingClickable {
                                if (searchQuery.isNotEmpty()) {
                                    onSearchQueryChange("")
                                } else {
                                    onToggleSearch(false)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close search",
                            tint = colors.textSecondary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Left: Animated Shoji Menu Button
                    Box(
                        modifier = Modifier
                            .size(TakamuraTouch.min)
                            .clip(CircleShape)
                            .background(glassFill)
                            .prismalSpecularRim(cornerRadius = 24.dp, borderWidth = 1.1.dp)
                            .bouncingClickable(scaleDown = 0.92f, onClick = onToggleDrawer),
                        contentAlignment = Alignment.Center
                    ) {
                        AnimatedHamburgerIcon(
                            isOpen = isDrawerOpen,
                            tint = if (isDrawerOpen) colors.accent else colors.textPrimary
                        )
                    }

                    // Center: Liquid-Glass Sliding 3-Space Pill Switcher
                    BoxWithConstraints(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(CircleShape)
                            .background(glassFill)
                            .prismalSpecularRim(cornerRadius = 24.dp, borderWidth = 1.15.dp)
                            .padding(4.dp)
                    ) {
                        val spaces = HibikiSpace.entries
                        val slotW = maxWidth / spaces.size
                        val selectedIdx = spaces.indexOf(selectedSpace).coerceAtLeast(0)
                        val indicatorOffset by animateDpAsState(
                            targetValue = slotW * selectedIdx,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMediumLow
                            ),
                            label = "spacePillSlide"
                        )

                        // Active Sliding Lens
                        Box(
                            modifier = Modifier
                                .offset(x = indicatorOffset)
                                .width(slotW)
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(colors.primaryButton)
                                .prismalSpecularRim(
                                    cornerRadius = 20.dp,
                                    borderWidth = 0.9.dp,
                                    tint = colors.accent.copy(alpha = 0.35f)
                                )
                        )

                        Row(modifier = Modifier.fillMaxSize()) {
                            spaces.forEach { space ->
                                val isSelected = space == selectedSpace
                                val labelColor by animateColorAsState(
                                    targetValue = if (isSelected) colors.onPrimaryButton else colors.textSecondary,
                                    animationSpec = spring(stiffness = Spring.StiffnessMedium),
                                    label = "spaceLabel_${space.name}"
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            role = Role.Tab
                                        ) {
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            onSelectSpace(space)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = space.label,
                                        color = labelColor,
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    // Right: Morph-to-Search Button
                    Box(
                        modifier = Modifier
                            .size(TakamuraTouch.min)
                            .clip(CircleShape)
                            .background(glassFill)
                            .prismalSpecularRim(cornerRadius = 24.dp, borderWidth = 1.1.dp)
                            .bouncingClickable(scaleDown = 0.92f) { onToggleSearch(true) },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search music",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Full-height Japanese Shoji Slide-Out Navigation Drawer:
 * - Architectural Hanko mark, Staggered Space & Studio navigation, live telemetry,
 *   and instant 1-tap Japanese Colorway Orb Switcher!
 */
@Composable
fun ShojiNavigationDrawer(
    visible: Boolean,
    selectedSpace: HibikiSpace,
    library: LibraryUiState,
    currentTheme: ThemePreset,
    eqEnabled: Boolean,
    onDismiss: () -> Unit,
    onSelectSpace: (HibikiSpace) -> Unit,
    onOpenSoundStudio: () -> Unit,
    onOpenSettings: () -> Unit,
    onSelectTheme: (ThemePreset) -> Unit,
    onRescan: () -> Unit
) {
    val colors = LocalTakamuraColors.current
    val view = LocalView.current

    // Dimmed architectural scrim
    androidx.compose.animation.AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(260)),
        exit = fadeOut(tween(200))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (colors.isLight) 0.36f else 0.66f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        )
    }

    // Slide-out Shoji Panel
    androidx.compose.animation.AnimatedVisibility(
        visible = visible,
        enter = slideInHorizontally(
            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
        ) { -it } + fadeIn(tween(200)),
        exit = slideOutHorizontally(
            animationSpec = tween(220)
        ) { -it } + fadeOut(tween(180))
    ) {
        val drawerShape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp)
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.82f)
                .clip(drawerShape)
                .background(colors.sheetBackground)
                .prismalSpecularRim(cornerRadius = 28.dp, angleDeg = 12f, borderWidth = 1.2.dp)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(18.dp)) {
                // Brand Header with Vermilion Hanko Seal
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.accent.copy(alpha = 0.16f))
                                .border(1.2.dp, colors.accent, RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "響",
                                color = colors.accent,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Column {
                            Text(
                                text = "TAKAMURA",
                                color = colors.textPrimary,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.4.sp
                            )
                            Text(
                                text = "HIBIKI · v5.0 HI-FI",
                                color = colors.textMuted,
                                fontFamily = TakamuraMonoFont,
                                fontSize = 10.sp,
                                letterSpacing = 0.8.sp
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(colors.subtleSurface)
                            .bouncingClickable(onClick = onDismiss),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Close, "Close menu", tint = colors.textPrimary, modifier = Modifier.size(19.dp))
                    }
                }

                HairlineDivider()

                // Primary Spaces & Studio Menu
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "SPACES · 空間",
                        color = colors.textMuted,
                        fontFamily = TakamuraMonoFont,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.3.sp,
                        modifier = Modifier.padding(start = 6.dp, bottom = 2.dp)
                    )

                    HibikiSpace.entries.forEachIndexed { idx, space ->
                        val active = space == selectedSpace
                        StaggeredReveal(index = idx, key = visible) {
                            ShojiMenuRow(
                                icon = space.icon,
                                label = space.label,
                                jpLabel = space.jpLabel,
                                active = active,
                                onClick = {
                                    onSelectSpace(space)
                                    onDismiss()
                                }
                            )
                        }
                    }

                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "STUDIO · 調整",
                        color = colors.textMuted,
                        fontFamily = TakamuraMonoFont,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.3.sp,
                        modifier = Modifier.padding(start = 6.dp, bottom = 2.dp)
                    )

                    StaggeredReveal(index = 3, key = visible) {
                        ShojiMenuRow(
                            icon = Icons.Rounded.Equalizer,
                            label = "Sound Studio EQ",
                            jpLabel = if (eqEnabled) "ON" else "音響",
                            active = eqEnabled,
                            onClick = {
                                onDismiss()
                                onOpenSoundStudio()
                            }
                        )
                    }

                    StaggeredReveal(index = 4, key = visible) {
                        ShojiMenuRow(
                            icon = Icons.Rounded.Settings,
                            label = "Settings",
                            jpLabel = "設定",
                            active = false,
                            onClick = {
                                onDismiss()
                                onOpenSettings()
                            }
                        )
                    }
                }

                // Live Library Telemetry Card
                SumiCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    elevated = true
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TelemetryStat("TRACKS", library.allTracks.size.toString(), colors.textPrimary)
                        TelemetryStat("LOSSLESS", library.losslessTracks.size.toString(), colors.emerald)
                        TelemetryStat("ALBUMS", library.albums.size.toString(), colors.accent)
                    }
                }
            }

            // Bottom Quick Japanese Colorway Switcher + Rescan
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "COLORWAY · ${currentTheme.jpLabel}",
                    color = colors.textMuted,
                    fontFamily = TakamuraMonoFont,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.1.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ThemePreset.entries.forEach { preset ->
                        val selected = preset == currentTheme
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(
                                    if (preset == ThemePreset.WASHI_LIGHT) Color(0xFFF7F6F2)
                                    else preset.primaryPreview
                                )
                                .border(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) colors.textPrimary else colors.hairline,
                                    shape = CircleShape
                                )
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    onSelectTheme(preset)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (preset == ThemePreset.WASHI_LIGHT) {
                                Box(
                                    Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(preset.primaryPreview)
                                )
                            }
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.subtleSurface)
                        .border(0.7.dp, colors.hairline, RoundedCornerShape(12.dp))
                        .bouncingClickable {
                            onRescan()
                            onDismiss()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Refresh, null, tint = colors.textPrimary, modifier = Modifier.size(16.dp))
                        Text("Rescan Local Library", color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ShojiMenuRow(
    icon: ImageVector,
    label: String,
    jpLabel: String,
    active: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalTakamuraColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(if (active) colors.accent.copy(alpha = 0.14f) else Color.Transparent)
            .border(
                width = if (active) 0.8.dp else 0.dp,
                color = if (active) colors.accent.copy(alpha = 0.45f) else Color.Transparent,
                shape = RoundedCornerShape(14.dp)
            )
            .bouncingClickable(scaleDown = 0.97f, onClick = onClick)
            .padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (active) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(18.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(colors.accent)
            )
            Spacer(Modifier.width(10.dp))
        }
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active) colors.accent else colors.textSecondary,
            modifier = Modifier.size(20.dp)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            color = if (active) colors.textPrimary else colors.textSecondary,
            fontSize = 15.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = jpLabel,
            color = if (active) colors.accent else colors.textMuted,
            fontFamily = TakamuraMonoFont,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun TelemetryStat(label: String, value: String, valueColor: Color) {
    val colors = LocalTakamuraColors.current
    Column(horizontalAlignment = Alignment.Start, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        RollingDigitText(
            text = value,
            color = valueColor,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = label,
            color = colors.textMuted,
            fontFamily = TakamuraMonoFont,
            fontSize = 9.sp,
            letterSpacing = 0.9.sp
        )
    }
}

/**
 * Floating Liquid-Glass Now Playing Island ("Hibiki Floating Island"):
 * - Concentric geometry: outer 26dp capsule, 8dp padding, inner 18dp artwork/ring
 * - Prismal AGSL specular edge rim + touch-origin light ripple
 * - Spinning circular mini artwork, horizontal flick-to-skip, vertical drag-up to expand
 * - Circular live progress ring wrapping the Play/Pause button!
 */
@Composable
fun HibikiFloatingIsland(
    track: Track,
    isPlaying: Boolean,
    progressProvider: () -> Float,
    onExpand: () -> Unit,
    onVerticalDragDelta: (Float) -> Unit,
    onVerticalDragEnd: (Float) -> Unit,
    onTogglePlay: () -> Unit,
    onSkipNext: () -> Unit,
    onSkipPrev: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val reducedMotion = LocalReducedMotion.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()

    val outerRadius = 26.dp
    val pad = 8.dp
    val innerRadius = concentricInnerRadius(outerRadius, pad)

    val swipeX = remember { Animatable(0f) }
    var lastVerticalVel by remember { mutableFloatStateOf(0f) }
    var miniDiscDeg by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying, reducedMotion) {
        if (!isPlaying || reducedMotion) return@LaunchedEffect
        var lastNs = 0L
        while (true) {
            withInfiniteAnimationFrameNanos { frameNs ->
                if (lastNs != 0L) {
                    val dt = (frameNs - lastNs) / 1_000_000_000f
                    miniDiscDeg = (miniDiscDeg + dt * 36f) % 360f
                }
                lastNs = frameNs
            }
        }
    }

    val capsuleBg = if (colors.isLight) {
        colors.surface.copy(alpha = 0.96f)
    } else {
        colors.surfaceElevated.copy(alpha = 0.94f)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(
                    elevation = if (colors.isLight) 12.dp else 18.dp,
                    shape = RoundedCornerShape(outerRadius),
                    ambientColor = colors.accent.copy(alpha = 0.25f),
                    spotColor = Color.Black.copy(alpha = 0.45f)
                )
                .clip(RoundedCornerShape(outerRadius))
                .background(capsuleBg)
                .prismalSpecularRim(cornerRadius = outerRadius, angleDeg = -58f, borderWidth = 1.3.dp)
                .prismalTouchRipple(colors.accent.copy(alpha = 0.55f))
                .pointerInput(track.id) {
                    detectVerticalDragGestures(
                        onVerticalDrag = { change, dragAmount ->
                            if (dragAmount < 0f) {
                                change.consume()
                                lastVerticalVel = dragAmount
                                onVerticalDragDelta(-dragAmount)
                            }
                        },
                        onDragEnd = {
                            onVerticalDragEnd(lastVerticalVel)
                            lastVerticalVel = 0f
                        },
                        onDragCancel = {
                            onVerticalDragEnd(0f)
                            lastVerticalVel = 0f
                        }
                    )
                }
                .pointerInput(track.id) {
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { change, delta ->
                            change.consume()
                            val next = (swipeX.value + delta).coerceIn(-120f, 120f)
                            scope.launch { swipeX.snapTo(next) }
                        },
                        onDragEnd = {
                            when {
                                swipeX.value < -62f -> {
                                    view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                    onSkipNext()
                                }
                                swipeX.value > 62f -> {
                                    view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                    onSkipPrev()
                                }
                            }
                            scope.launch {
                                swipeX.animateTo(0f, spring(dampingRatio = Spring.DampingRatioNoBouncy))
                            }
                        },
                        onDragCancel = {
                            scope.launch { swipeX.animateTo(0f, spring()) }
                        }
                    )
                }
                .clickable {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onExpand()
                }
                .padding(pad)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { translationX = swipeX.value * 0.45f },
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Spinning Concentric Mini Artwork Disc
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .graphicsLayer { rotationZ = miniDiscDeg },
                    contentAlignment = Alignment.Center
                ) {
                    AlbumArtImage(
                        albumId = track.albumId,
                        trackId = track.id,
                        trackUri = track.contentUri,
                        artworkUri = track.artworkUri,
                        filePath = track.filePath,
                        contentDescription = track.title,
                        shape = CircleShape,
                        modifier = Modifier.fillMaxSize()
                    )
                    // Subtle center vinyl pin
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(colors.background)
                            .border(1.dp, colors.accent, CircleShape)
                    )
                }

                Spacer(Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (isPlaying) {
                            AnimatedSpectrumBars(
                                isPlaying = true,
                                color = colors.accent,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Text(
                            text = track.title,
                            color = colors.textPrimary,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            modifier = Modifier.basicMarquee()
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${track.artist} · ${track.codecLabel}",
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.width(6.dp))

                // Play/Pause wrapped in Live Circular Arc Progress Ring
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .bouncingClickable(scaleDown = 0.90f, onClick = onTogglePlay),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 2.4.dp.toPx()
                        val inset = stroke / 2f + 1.dp.toPx()
                        val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                        val tl = Offset(inset, inset)
                        drawArc(
                            color = colors.trackRail,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = tl,
                            size = arcSize,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                        val frac = progressProvider().coerceIn(0f, 1f)
                        if (frac > 0.005f) {
                            drawArc(
                                color = colors.accent,
                                startAngle = -90f,
                                sweepAngle = 360f * frac,
                                useCenter = false,
                                topLeft = tl,
                                size = arcSize,
                                style = Stroke(width = stroke, cap = StrokeCap.Round)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(colors.primaryButton),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (isPlaying) "Pause" else "Play",
                            tint = colors.onPrimaryButton,
                            modifier = Modifier
                                .size(21.dp)
                                .offset(x = if (isPlaying) 0.dp else 1.dp)
                        )
                    }
                }

                Spacer(Modifier.width(2.dp))

                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(innerRadius))
                        .bouncingClickable(scaleDown = 0.90f, onClick = onSkipNext),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next track",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(23.dp)
                    )
                }
            }
        }
    }
}
