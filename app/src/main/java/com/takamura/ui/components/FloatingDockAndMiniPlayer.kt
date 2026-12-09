package com.takamura.ui.components

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.QueuePlayNext
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.takamura.domain.model.ThemePreset
import com.takamura.domain.model.Track
import com.takamura.domain.model.UiFontScale
import com.takamura.ui.LibraryUiState
import com.takamura.ui.motion.AnimatedHamburgerIcon
import com.takamura.ui.motion.ExpressiveMorphPlayButton
import com.takamura.ui.motion.RollingDigitText
import com.takamura.ui.motion.StaggeredReveal
import com.takamura.ui.motion.concentricInnerRadius
import com.takamura.ui.motion.liquidGlassSurface
import com.takamura.ui.motion.miragePulsingRim
import com.takamura.ui.motion.prismalTouchRipple
import com.takamura.ui.theme.LocalTakamuraColors
import com.takamura.ui.theme.TakamuraMonoFont
import com.takamura.ui.theme.TakamuraSansFont
import com.takamura.ui.theme.TakamuraTouch
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Takamura v6.0 "SHIZUKA · 静" Flat Editorial Tabs:
 * - Zero double-nested tabs, single clean English word per tab so text NEVER wraps or clips at any font scale!
 */
enum class ShizukaTab(
    val label: String,
    val jpLabel: String,
    val icon: ImageVector
) {
    LATEST("Latest", "最新", Icons.Rounded.Schedule),
    TRACKS("Tracks", "楽曲", Icons.Rounded.LibraryMusic),
    ALBUMS("Albums", "盤面", Icons.Rounded.Album),
    ARTISTS("Artists", "奏者", Icons.Rounded.Person),
    PLAYLISTS("Playlists", "選曲", Icons.AutoMirrored.Rounded.QueueMusic),
    FOLDERS("Folders", "階層", Icons.Rounded.Folder)
}

/**
 * Calm, Unboxed Japanese Top Chrome + Scrollable Editorial Tab Rail:
 * - Follows impeccable/distill & impeccable/quieter: zero noisy bordered pills in the header.
 * - Adapts fluidly to ANY phone system font scale without clipping.
 */
@Composable
fun ShizukaHeader(
    selectedTab: ShizukaTab,
    isDrawerOpen: Boolean,
    isSearchActive: Boolean,
    searchQuery: String,
    eqEnabled: Boolean,
    selectedCount: Int,
    onToggleDrawer: () -> Unit,
    onSelectTab: (ShizukaTab) -> Unit,
    onOpenSoundStudio: () -> Unit,
    onToggleSearch: (Boolean) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onClearSelection: () -> Unit,
    onSelectAllVisible: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val view = LocalView.current
    val tabRowState = rememberLazyListState()

    LaunchedEffect(selectedTab) {
        tabRowState.animateScrollToItem(selectedTab.ordinal)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(colors.background)
            .statusBarsPadding()
    ) {
        // Row 1: Top App Bar (Normal / Search Morph / Multi-Select Header)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            AnimatedContent(
                targetState = when {
                    selectedCount > 0 -> 2
                    isSearchActive -> 1
                    else -> 0
                },
                transitionSpec = {
                    (fadeIn(tween(180)) + scaleIn(initialScale = 0.97f, animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy))) togetherWith
                        (fadeOut(tween(130)) + scaleOut(targetScale = 0.97f, animationSpec = tween(130)))
                },
                label = "shizukaTopBarMode"
            ) { mode ->
                when (mode) {
                    2 -> {
                        // Multi-Select Header
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(TakamuraTouch.min)
                                        .clip(CircleShape)
                                        .bouncingClickable(onClick = onClearSelection),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Close, "Cancel selection", tint = colors.textPrimary, modifier = Modifier.size(22.dp))
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    RollingDigitText(
                                        text = selectedCount.toString(),
                                        color = colors.accent,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "selected",
                                        color = colors.textPrimary,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .size(TakamuraTouch.min)
                                    .clip(CircleShape)
                                    .bouncingClickable(onClick = onSelectAllVisible),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.SelectAll, "Select all", tint = colors.textPrimary, modifier = Modifier.size(22.dp))
                            }
                        }
                    }

                    1 -> {
                        // Clean Morph-to-Search Bar
                        val focusRequester = remember { FocusRequester() }
                        LaunchedEffect(Unit) {
                            runCatching { focusRequester.requestFocus() }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .padding(horizontal = 4.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.surfaceElevated)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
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
                                        text = "Search songs, albums, artists…",
                                        color = colors.textMuted,
                                        fontSize = 14.5.sp,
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
                                        fontSize = 15.sp,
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
                                    .size(44.dp)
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
                    }

                    else -> {
                        // Calm Unboxed Editorial Top Bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(TakamuraTouch.min)
                                        .clip(CircleShape)
                                        .bouncingClickable(scaleDown = 0.92f, onClick = onToggleDrawer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    AnimatedHamburgerIcon(
                                        isOpen = isDrawerOpen,
                                        tint = if (isDrawerOpen) colors.accent else colors.textPrimary
                                    )
                                }

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Text(
                                        text = "Takamura",
                                        color = colors.textPrimary,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = (-0.5).sp,
                                        maxLines = 1
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(colors.accent)
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(TakamuraTouch.min)
                                        .clip(CircleShape)
                                        .background(if (eqEnabled) colors.accent.copy(alpha = 0.14f) else Color.Transparent)
                                        .bouncingClickable(scaleDown = 0.92f, onClick = onOpenSoundStudio),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.GraphicEq,
                                        contentDescription = "Sound Studio EQ",
                                        tint = if (eqEnabled) colors.accent else colors.textSecondary,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .size(TakamuraTouch.min)
                                        .clip(CircleShape)
                                        .bouncingClickable(scaleDown = 0.92f) { onToggleSearch(true) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Search,
                                        contentDescription = "Search library",
                                        tint = colors.textPrimary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Row 2: Zero-Clip Horizontally Scrollable Editorial Tab Rail
        if (selectedCount == 0) {
            LazyRow(
                state = tabRowState,
                contentPadding = PaddingValues(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(22.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                items(ShizukaTab.entries, key = { it.name }) { tab ->
                    val active = tab == selectedTab
                    val labelColor by animateColorAsState(
                        targetValue = if (active) colors.textPrimary else colors.textMuted,
                        animationSpec = spring(stiffness = Spring.StiffnessMedium),
                        label = "tabColor_${tab.name}"
                    )
                    val indicatorWidth by animateDpAsState(
                        targetValue = if (active) 20.dp else 0.dp,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
                        label = "tabBar_${tab.name}"
                    )

                    Column(
                        modifier = Modifier
                            .heightIn(min = 38.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Tab
                            ) {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onSelectTab(tab)
                            }
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = tab.label,
                            color = labelColor,
                            fontSize = 14.5.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false
                        )
                        Spacer(Modifier.height(5.dp))
                        Box(
                            modifier = Modifier
                                .width(indicatorWidth)
                                .height(2.5.dp)
                                .clip(CircleShape)
                                .background(colors.accent)
                        )
                    }
                }
            }
        }

        HairlineDivider()
    }
}

/**
 * Calm Architectural Japanese Shoji Slide-Out Drawer:
 * - Live Listening Insights (Tracks, Hours, Lossless, Spins)
 * - Built-in Text Size quick selector (fixes large phone font comfort instantly!)
 * - 7 Japanese Colorway orbs (including Light Washi Paper)
 * - Quick Space navigation, Sound Studio EQ, Settings & Rescan
 */
@Composable
fun ShojiNavigationDrawer(
    visible: Boolean,
    selectedTab: ShizukaTab,
    library: LibraryUiState,
    currentTheme: ThemePreset,
    currentFontScale: UiFontScale,
    eqEnabled: Boolean,
    onDismiss: () -> Unit,
    onSelectTab: (ShizukaTab) -> Unit,
    onOpenInsights: () -> Unit,
    onOpenSoundStudio: () -> Unit,
    onOpenSettings: () -> Unit,
    onSelectTheme: (ThemePreset) -> Unit,
    onSelectFontScale: (UiFontScale) -> Unit,
    onRescan: () -> Unit
) {
    val colors = LocalTakamuraColors.current
    val view = LocalView.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val drawerDragX = remember { Animatable(0f) }
    val dismissThresholdPx = with(density) { 72.dp.toPx() }

    LaunchedEffect(visible) {
        if (visible) drawerDragX.snapTo(0f)
    }

    val totalHours = library.totalDurationMs / 3_600_000.0
    val totalSpins = library.totalPlayCount

    androidx.compose.animation.AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(220)),
        exit = fadeOut(tween(160))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = if (colors.isLight) 0.34f else 0.64f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        )
    }

    androidx.compose.animation.AnimatedVisibility(
        visible = visible,
        enter = slideInHorizontally(
            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 560f)
        ) { -it } + fadeIn(tween(160)),
        exit = slideOutHorizontally(tween(180)) { -it } + fadeOut(tween(140))
    ) {
        val drawerShape = RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp)
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(0.84f)
                .graphicsLayer { translationX = drawerDragX.value }
                .pointerInput(visible, dismissThresholdPx) {
                    detectHorizontalDragGestures(
                        onHorizontalDrag = { change, dragAmount ->
                            val next = (drawerDragX.value + dragAmount).coerceAtMost(0f)
                            if (next < 0f || drawerDragX.value < 0f) {
                                change.consume()
                                scope.launch { drawerDragX.snapTo(next) }
                            }
                        },
                        onDragEnd = {
                            if (drawerDragX.value < -dismissThresholdPx) {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                onDismiss()
                            } else {
                                scope.launch {
                                    drawerDragX.animateTo(
                                        0f,
                                        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 600f)
                                    )
                                }
                            }
                        },
                        onDragCancel = {
                            scope.launch {
                                drawerDragX.animateTo(
                                    0f,
                                    spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 600f)
                                )
                            }
                        }
                    )
                }
                .clip(drawerShape)
                .background(colors.sheetBackground)
                .border(0.7.dp, colors.hairline, drawerShape)
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Brand Header with Calm Vermilion Hanko Mark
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
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.accent.copy(alpha = 0.14f))
                            .border(1.dp, colors.accent.copy(alpha = 0.7f), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("森", color = colors.accent, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    }
                    Column {
                        Text("Takamura", color = colors.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text("SHINRA · v8.0", color = colors.textMuted, fontFamily = TakamuraMonoFont, fontSize = 10.sp, letterSpacing = 1.sp)
                    }
                }

                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .bouncingClickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Close, "Close menu", tint = colors.textSecondary, modifier = Modifier.size(20.dp))
                }
            }

            // Clickable Listening Insights Telemetry Card (responsive 2x2 grid on compact screens)
            SumiCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .bouncingClickable(scaleDown = 0.97f) {
                        onDismiss()
                        onOpenInsights()
                    },
                shape = RoundedCornerShape(14.dp),
                elevated = true
            ) {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    if (maxWidth < 290.dp) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
                                    InsightMetric("TRACKS", library.allTracks.size.toString(), colors.textPrimary)
                                }
                                Box(modifier = Modifier.weight(1f)) {
                                    InsightMetric("HOURS", "%.1fh".format(totalHours), colors.textPrimary)
                                }
                            }
                            HairlineDivider()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(modifier = Modifier.weight(1f)) {
                                    InsightMetric("LOSSLESS", library.losslessTracks.size.toString(), colors.emerald)
                                }
                                Box(modifier = Modifier.weight(1f)) {
                                    InsightMetric("SPINS", totalSpins.toString(), colors.accent)
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            InsightMetric("TRACKS", library.allTracks.size.toString(), colors.textPrimary)
                            InsightMetric("HOURS", "%.1fh".format(totalHours), colors.textPrimary)
                            InsightMetric("LOSSLESS", library.losslessTracks.size.toString(), colors.emerald)
                            InsightMetric("SPINS", totalSpins.toString(), colors.accent)
                        }
                    }
                }
            }

            // Navigation Destinations
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ShizukaTab.entries.forEachIndexed { idx, tab ->
                    StaggeredReveal(index = idx, key = visible) {
                        ShojiMenuRow(
                            icon = tab.icon,
                            label = tab.label,
                            jpLabel = tab.jpLabel,
                            active = tab == selectedTab,
                            onClick = {
                                onSelectTab(tab)
                                onDismiss()
                            }
                        )
                    }
                }
            }

            HairlineDivider()

            // Insights, Studio & Settings
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ShojiMenuRow(
                    icon = Icons.Rounded.GraphicEq,
                    label = "Listening Insights",
                    jpLabel = "記録",
                    active = false,
                    onClick = {
                        onDismiss()
                        onOpenInsights()
                    }
                )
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

            HairlineDivider()

            // Built-in Text Size Control (directly solves phone font size comfort!)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "TEXT SIZE · 文字",
                    color = colors.textMuted,
                    fontFamily = TakamuraMonoFont,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    UiFontScale.entries.forEach { scale ->
                        val selected = scale == currentFontScale
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) colors.primaryButton else colors.surface)
                                .border(0.7.dp, if (selected) colors.primaryButton else colors.hairline, RoundedCornerShape(10.dp))
                                .bouncingClickable(scaleDown = 0.94f) { onSelectFontScale(scale) }
                                .padding(horizontal = 4.dp, vertical = 7.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = scale.label,
                                color = if (selected) colors.onPrimaryButton else colors.textSecondary,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // 7 Japanese Colorway Orbs (38dp accessible touch area)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "COLORWAY · ${currentTheme.jpLabel}",
                    color = colors.textMuted,
                    fontFamily = TakamuraMonoFont,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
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
                                .weight(1f)
                                .heightIn(min = 38.dp)
                                .clip(CircleShape)
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    onSelectTheme(preset)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (preset == ThemePreset.WASHI_LIGHT) Color(0xFFF7F6F2)
                                        else preset.primaryPreview
                                    )
                                    .border(
                                        width = if (selected) 2.4.dp else 1.dp,
                                        color = if (selected) colors.textPrimary else colors.hairline,
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                if (preset == ThemePreset.WASHI_LIGHT) {
                                    Box(Modifier.size(9.dp).clip(CircleShape).background(preset.primaryPreview))
                                }
                            }
                        }
                    }
                }
            }

            // Rescan Library Action
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.subtleSurface)
                    .bouncingClickable {
                        onRescan()
                        onDismiss()
                    }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Refresh, null, tint = colors.textPrimary, modifier = Modifier.size(16.dp))
                    Text("Rescan Local Library", color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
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
            .heightIn(min = 46.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (active) colors.accent.copy(alpha = 0.12f) else Color.Transparent)
            .bouncingClickable(scaleDown = 0.97f, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active) colors.accent else colors.textSecondary,
            modifier = Modifier.size(19.dp)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = label,
            color = if (active) colors.textPrimary else colors.textSecondary,
            fontSize = 14.5.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = jpLabel,
            color = if (active) colors.accent else colors.textMuted,
            fontFamily = TakamuraMonoFont,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun InsightMetric(label: String, value: String, valueColor: Color) {
    val colors = LocalTakamuraColors.current
    Column(horizontalAlignment = Alignment.Start, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        RollingDigitText(text = value, color = valueColor, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        Text(label, color = colors.textMuted, fontFamily = TakamuraMonoFont, fontSize = 8.5.sp, letterSpacing = 0.7.sp, maxLines = 1)
    }
}

/**
 * Multi-Select Batch Action Floating Bar (appears smoothly on long-press of any track)
 */
@Composable
fun MultiSelectActionBar(
    selectedCount: Int,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onFavoriteAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val barShape = RoundedCornerShape(20.dp)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 62.dp)
                .shadow(14.dp, barShape)
                .clip(barShape)
                .background(colors.surfaceElevated)
                .liquidGlassSurface(cornerRadius = 20.dp)
                .border(0.8.dp, colors.hairline, barShape)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.accent.copy(alpha = 0.16f))
                    .border(0.7.dp, colors.accent.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                    .padding(horizontal = 9.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "$selectedCount",
                    color = colors.accent,
                    fontFamily = TakamuraMonoFont,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    style = TextStyle(fontFeatureSettings = "tnum")
                )
            }
            BatchBarAction(Icons.Rounded.QueuePlayNext, "Next", colors.accent, onPlayNext)
            BatchBarAction(Icons.AutoMirrored.Rounded.QueueMusic, "Queue", colors.textPrimary, onAddToQueue)
            BatchBarAction(Icons.AutoMirrored.Rounded.PlaylistAdd, "Playlist", colors.textPrimary, onAddToPlaylist)
            BatchBarAction(Icons.Rounded.Favorite, "Love", colors.shuRed, onFavoriteAll)
        }
    }
}

@Composable
private fun BatchBarAction(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .bouncingClickable(scaleDown = 0.92f, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(20.dp))
        Text(
            text = label,
            color = tint,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            softWrap = false
        )
    }
}

/**
 * Focal Hero Surface #1 — "Shinra Floating Capsule" (Zero Rotating Cover!):
 * - Crisp non-rotating 46dp rounded-square album jacket (concentric radius) with directional slide+fade on skip
 * - Flagship AGSL Liquid Glass refraction + Mirage pulsing specular rim + fingertip light ripple
 * - Unified axis-locked drag gesture (horizontal flick-to-skip & vertical drag-to-expand with VelocityTracker)
 * - Expressive morph Play/Pause button + 44dp Quick Queue & Next controls + 120Hz bottom progress hairline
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
    onOpenQuickQueue: () -> Unit,
    transitionDirection: Int = 1,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val view = LocalView.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    val outerRadius = 18.dp
    val pad = 8.dp
    val innerRadius = concentricInnerRadius(outerRadius, pad)

    val swipeX = remember { Animatable(0f) }
    val axisLockPx = with(density) { 8.dp.toPx() }
    val skipThresholdPx = with(density) { 56.dp.toPx() }
    val maxSwipePx = with(density) { 112.dp.toPx() }

    val capsuleBg = if (colors.isLight) {
        colors.surface.copy(alpha = 0.97f)
    } else {
        colors.surfaceElevated.copy(alpha = 0.96f)
    }
    val ambientWash = remember(colors.glow, colors.isLight) {
        Brush.horizontalGradient(
            0.0f to colors.glow.copy(alpha = if (colors.isLight) 0.10f else 0.22f),
            0.55f to Color.Transparent,
            1.0f to Color.Transparent
        )
    }
    val glassTint = colors.accent.copy(alpha = if (colors.isLight) 0.28f else 0.44f)
    val slideDir = if (transitionDirection >= 0) 1 else -1

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 64.dp)
                .graphicsLayer {
                    rotationZ = (swipeX.value * 0.015f).coerceIn(-2.0f, 2.0f)
                }
                .shadow(
                    elevation = if (colors.isLight) 10.dp else 16.dp,
                    shape = RoundedCornerShape(outerRadius),
                    ambientColor = colors.accent.copy(alpha = 0.22f),
                    spotColor = Color.Black.copy(alpha = 0.45f)
                )
                .clip(RoundedCornerShape(outerRadius))
                .background(capsuleBg)
                .background(ambientWash)
                .liquidGlassSurface(cornerRadius = 18.dp, tint = glassTint)
                .miragePulsingRim(cornerRadius = outerRadius, isPlaying = isPlaying, borderWidth = 1.35.dp)
                .prismalTouchRipple(colors.accent.copy(alpha = 0.50f))
                .pointerInput(track.id, axisLockPx, skipThresholdPx, maxSwipePx) {
                    var lockedAxis = 0 // 0 = undecided, 1 = horizontal, 2 = vertical
                    var accumX = 0f
                    var accumY = 0f
                    val velocityTracker = VelocityTracker()
                    detectDragGestures(
                        onDragStart = {
                            lockedAxis = 0
                            accumX = 0f
                            accumY = 0f
                            velocityTracker.resetTracking()
                        },
                        onDrag = { change, dragAmount ->
                            if (lockedAxis == 0) {
                                accumX += dragAmount.x
                                accumY += dragAmount.y
                                if (abs(accumX) >= axisLockPx || abs(accumY) >= axisLockPx) {
                                    lockedAxis = if (abs(accumX) > abs(accumY)) 1 else 2
                                }
                            }
                            when (lockedAxis) {
                                1 -> {
                                    change.consume()
                                    val next = (swipeX.value + dragAmount.x).coerceIn(-maxSwipePx, maxSwipePx)
                                    scope.launch { swipeX.snapTo(next) }
                                }
                                2 -> {
                                    change.consume()
                                    velocityTracker.addPosition(change.uptimeMillis, change.position)
                                    onVerticalDragDelta(-dragAmount.y)
                                }
                            }
                        },
                        onDragEnd = {
                            when (lockedAxis) {
                                1 -> {
                                    when {
                                        swipeX.value < -skipThresholdPx -> {
                                            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                            onSkipNext()
                                        }
                                        swipeX.value > skipThresholdPx -> {
                                            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                            onSkipPrev()
                                        }
                                    }
                                    scope.launch {
                                        swipeX.animateTo(
                                            0f,
                                            spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 620f)
                                        )
                                    }
                                }
                                2 -> {
                                    val vel = velocityTracker.calculateVelocity().y / 60f
                                    onVerticalDragEnd(vel)
                                }
                            }
                            lockedAxis = 0
                            velocityTracker.resetTracking()
                        },
                        onDragCancel = {
                            if (lockedAxis == 1) {
                                scope.launch {
                                    swipeX.animateTo(0f, spring(dampingRatio = Spring.DampingRatioNoBouncy))
                                }
                            } else if (lockedAxis == 2) {
                                onVerticalDragEnd(0f)
                            }
                            lockedAxis = 0
                            velocityTracker.resetTracking()
                        }
                    )
                }
                .clickable {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                    onExpand()
                }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(pad)
                    .graphicsLayer { translationX = swipeX.value * 0.42f },
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Crisp Non-Rotating Rounded-Square Album Jacket with Directional Slide+Fade Track Switch
                AnimatedContent(
                    targetState = track,
                    transitionSpec = {
                        (slideInHorizontally(tween(200)) { (it / 4) * slideDir } + fadeIn(tween(180)) + scaleIn(initialScale = 0.92f)) togetherWith
                            (slideOutHorizontally(tween(140)) { (-it / 4) * slideDir } + fadeOut(tween(130)))
                    },
                    label = "miniJacketSwitch"
                ) { item ->
                    AlbumArtImage(
                        albumId = item.albumId,
                        trackId = item.id,
                        trackUri = item.contentUri,
                        artworkUri = item.artworkUri,
                        filePath = item.filePath,
                        contentDescription = item.title,
                        cornerRadius = innerRadius,
                        modifier = Modifier.size(46.dp)
                    )
                }

                Spacer(Modifier.width(11.dp))

                AnimatedContent(
                    targetState = track,
                    transitionSpec = {
                        (slideInHorizontally(tween(200)) { (it / 6) * slideDir } + fadeIn(tween(180))) togetherWith
                            (slideOutHorizontally(tween(140)) { (-it / 6) * slideDir } + fadeOut(tween(130)))
                    },
                    label = "miniTitleSwitch",
                    modifier = Modifier.weight(1f)
                ) { item ->
                    Column(modifier = Modifier.fillMaxWidth()) {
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
                                text = item.title,
                                color = colors.textPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                modifier = Modifier.basicMarquee()
                            )
                        }
                        Spacer(Modifier.height(1.5.dp))
                        Text(
                            text = item.artist,
                            color = colors.textSecondary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Spacer(Modifier.width(2.dp))

                // Quick Queue Peek Button (44dp touch target)
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .bouncingClickable(scaleDown = 0.90f, onClick = onOpenQuickQueue),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                        contentDescription = "Up Next Queue",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }

                // Expressive Morph Play/Pause Button (Squircle <-> 12-Scallop Cookie)
                ExpressiveMorphPlayButton(
                    isPlaying = isPlaying,
                    onClick = onTogglePlay,
                    size = 44.dp,
                    iconSize = 21.dp,
                    compact = true
                )

                // Next Track Button (44dp touch target)
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .bouncingClickable(scaleDown = 0.90f, onClick = onSkipNext),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.SkipNext,
                        contentDescription = "Next track",
                        tint = colors.textPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }

            // 120Hz Zero-Recomposition Bottom Hairline Progress Indicator
            Canvas(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(2.5.dp)
            ) {
                drawRect(
                    color = colors.trackRail.copy(alpha = 0.55f),
                    topLeft = Offset.Zero,
                    size = size
                )
                val frac = progressProvider().coerceIn(0f, 1f)
                if (frac > 0.002f) {
                    drawRect(
                        color = colors.accent,
                        topLeft = Offset.Zero,
                        size = Size(size.width * frac, size.height)
                    )
                }
            }
        }
    }
}
