package com.takamura.ui.screens.songs

import android.view.HapticFeedbackConstants
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.takamura.domain.model.MusicFolder
import com.takamura.domain.model.PlaybackMetaState
import com.takamura.domain.model.SortOrder
import com.takamura.domain.model.Track
import com.takamura.ui.LibraryUiState
import com.takamura.ui.components.AlbumArtImage
import com.takamura.ui.components.HairlineDivider
import com.takamura.ui.components.SumiCard
import com.takamura.ui.components.TrackRowItem
import com.takamura.ui.components.bouncingClickable
import com.takamura.ui.motion.FisheyeAlphaRail
import com.takamura.ui.motion.RollingDigitText
import com.takamura.ui.motion.StaggeredReveal
import com.takamura.ui.motion.prismalSpecularRim
import com.takamura.ui.theme.LocalTakamuraColors
import com.takamura.ui.theme.TakamuraMonoFont
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

private enum class IndexTab(val label: String, val jp: String) {
    TRACKS("Tracks", "楽曲"),
    FOLDERS("Folders", "階層")
}

private enum class TrackFilter(val label: String) {
    ALL("All"),
    LOVED("Loved"),
    LOSSLESS("Lossless")
}

/**
 * Takamura v5.0 "INDEX · 目録" (High-Speed Catalogue Space):
 * - Unified Tracks & Folders animated switcher
 * - Filter chips (All / Loved / Lossless) + Sort chips + Shuffle All
 * - Fisheye Wave Alphabet Rail (macOS-dock-style magnifying A-Z scrubber)
 * - Dual-swipe track rows (Swipe Right = Play Next, Swipe Left = Toggle Love)
 */
@Composable
fun SongsScreen(
    library: LibraryUiState,
    playback: PlaybackMetaState,
    topPadding: Dp,
    bottomPadding: Dp,
    onSortChange: (SortOrder) -> Unit,
    onPlayTrack: (List<Track>, Int, Boolean) -> Unit,
    onTrackMore: (Track) -> Unit,
    onPlayNext: (Track) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onHideFolder: (String) -> Unit
) {
    val colors = LocalTakamuraColors.current
    val scope = rememberCoroutineScope()

    var activeTabName by rememberSaveable { mutableStateOf(IndexTab.TRACKS.name) }
    val activeTab = remember(activeTabName) {
        IndexTab.entries.firstOrNull { it.name == activeTabName } ?: IndexTab.TRACKS
    }
    var filterName by rememberSaveable { mutableStateOf(TrackFilter.ALL.name) }
    val activeFilter = remember(filterName) {
        TrackFilter.entries.firstOrNull { it.name == filterName } ?: TrackFilter.ALL
    }
    var openedFolder by remember { mutableStateOf<MusicFolder?>(null) }
    var backProgress by remember { mutableFloatStateOf(0f) }

    PredictiveBackHandler(enabled = openedFolder != null) { progress ->
        try {
            progress.collect { backProgress = it.progress }
            backProgress = 0f
            openedFolder = null
        } catch (_: CancellationException) {
            backProgress = 0f
        }
    }

    val displayedTracks = remember(library.filteredTracks, activeFilter) {
        when (activeFilter) {
            TrackFilter.ALL -> library.filteredTracks
            TrackFilter.LOVED -> library.filteredTracks.filter { it.isFavorite }
            TrackFilter.LOSSLESS -> library.filteredTracks.filter { it.isLossless }
        }
    }

    val listState = rememberLazyListState()
    val letterIndexMap = remember(displayedTracks) {
        val map = LinkedHashMap<String, Int>()
        displayedTracks.forEachIndexed { idx, t ->
            val letter = t.sortLetter
            if (!map.containsKey(letter)) map[letter] = idx
        }
        map
    }
    val railLetters = remember(letterIndexMap) { letterIndexMap.keys.toList() }
    val activeRailLetter by remember(displayedTracks) {
        derivedStateOf {
            val firstIdx = listState.firstVisibleItemIndex.coerceIn(0, displayedTracks.lastIndex.coerceAtLeast(0))
            displayedTracks.getOrNull(firstIdx)?.sortLetter
        }
    }

    if (openedFolder != null) {
        val folder = openedFolder!!
        val folderTracks = remember(folder.path, library.allTracks) {
            library.allTracks.filter { it.folderPath == folder.path }
        }
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val s = 1f - backProgress * 0.08f
                    scaleX = s
                    scaleY = s
                    alpha = 1f - backProgress * 0.25f
                },
            contentPadding = PaddingValues(top = topPadding, bottom = bottomPadding)
        ) {
            item(key = "folder_detail_head") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(colors.surfaceElevated)
                                .prismalSpecularRim(cornerRadius = 22.dp, borderWidth = 1.dp)
                                .bouncingClickable { openedFolder = null },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = colors.textPrimary, modifier = Modifier.size(20.dp))
                        }

                        Row(
                            modifier = Modifier
                                .height(38.dp)
                                .clip(CircleShape)
                                .background(colors.surfaceElevated)
                                .bouncingClickable {
                                    onHideFolder(folder.path)
                                    openedFolder = null
                                }
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.FolderOff, null, tint = colors.shuRed, modifier = Modifier.size(16.dp))
                            Text("Hide Folder", color = colors.shuRed, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Column {
                        Text(folder.name, color = colors.textPrimary, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                        Text(folder.path, color = colors.textMuted, fontFamily = TakamuraMonoFont, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.primaryButton)
                                .bouncingClickable { if (folderTracks.isNotEmpty()) onPlayTrack(folderTracks, 0, false) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Play Folder", color = colors.onPrimaryButton, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.surfaceElevated)
                                .prismalSpecularRim(cornerRadius = 14.dp, borderWidth = 1.dp)
                                .bouncingClickable { if (folderTracks.isNotEmpty()) onPlayTrack(folderTracks, 0, true) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text("Shuffle", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    HairlineDivider()
                }
            }
            itemsIndexed(folderTracks, key = { idx, t -> "fld_t_${idx}_${t.id}" }) { idx, track ->
                TrackRowItem(
                    track = track,
                    isCurrent = playback.currentTrack?.id == track.id,
                    isPlaying = playback.isPlaying,
                    onClick = { onPlayTrack(folderTracks, idx, false) },
                    onMoreClick = { onTrackMore(track) },
                    onPlayNext = { onPlayNext(track) },
                    onToggleFavorite = { onToggleFavorite(track) },
                    showDivider = idx < folderTracks.lastIndex
                )
            }
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = topPadding)
    ) {
        // Header + Count + Shuffle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "INDEX · ${activeTab.jp}",
                        color = colors.accent,
                        fontFamily = TakamuraMonoFont,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.3.sp
                    )
                    RollingDigitText(
                        text = if (activeTab == IndexTab.TRACKS) displayedTracks.size.toString() else library.folders.size.toString(),
                        color = colors.textMuted,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = if (library.searchQuery.isNotBlank()) "“${library.searchQuery}”" else activeTab.label,
                    color = colors.textPrimary,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.7).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (displayedTracks.isNotEmpty() && activeTab == IndexTab.TRACKS) {
                Row(
                    modifier = Modifier
                        .height(38.dp)
                        .clip(CircleShape)
                        .background(colors.primaryButton)
                        .bouncingClickable { onPlayTrack(displayedTracks, 0, true) }
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Rounded.Shuffle, null, tint = colors.onPrimaryButton, modifier = Modifier.size(16.dp))
                    Text("Shuffle", color = colors.onPrimaryButton, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        // Sliding Tracks / Folders Switcher
        IndexSubSwitcher(
            selected = activeTab,
            onSelect = { activeTabName = it.name },
            modifier = Modifier.padding(horizontal = 18.dp)
        )

        Spacer(Modifier.height(10.dp))

        AnimatedContent(
            targetState = activeTab,
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(140)) },
            label = "indexTabSwitch",
            modifier = Modifier.weight(1f)
        ) { tab ->
            if (tab == IndexTab.TRACKS) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Filter + Sort Strip
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(bottom = 8.dp)
                    ) {
                        items(TrackFilter.entries, key = { "flt_${it.name}" }) { filter ->
                            val selected = filter == activeFilter
                            Box(
                                modifier = Modifier
                                    .height(34.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) colors.accent else colors.surface)
                                    .border(0.7.dp, if (selected) colors.accent else colors.hairline, CircleShape)
                                    .bouncingClickable(scaleDown = 0.94f) { filterName = filter.name }
                                    .padding(horizontal = 13.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = filter.label,
                                    color = if (selected) colors.onAccent else colors.textSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        item(key = "sort_sep") {
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 2.dp, vertical = 7.dp)
                                    .width(1.dp)
                                    .height(20.dp)
                                    .background(colors.hairline)
                            )
                        }

                        items(SortOrder.entries, key = { "srt_${it.name}" }) { order ->
                            val selected = library.sortOrder == order
                            Box(
                                modifier = Modifier
                                    .height(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (selected) colors.primaryButton else colors.surface)
                                    .border(0.7.dp, if (selected) colors.primaryButton else colors.hairline, RoundedCornerShape(10.dp))
                                    .bouncingClickable(scaleDown = 0.94f) { onSortChange(order) }
                                    .padding(horizontal = 11.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = order.label,
                                    color = if (selected) colors.onPrimaryButton else colors.textSecondary,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }

                    Box(modifier = Modifier.fillMaxSize()) {
                        if (displayedTracks.isEmpty()) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text("No matching tracks", color = colors.textMuted, fontSize = 14.sp)
                            }
                        } else {
                            val showAlphaRail = library.sortOrder == SortOrder.TITLE && railLetters.size >= 4
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(
                                    end = if (showAlphaRail) 26.dp else 0.dp,
                                    bottom = bottomPadding
                                )
                            ) {
                                itemsIndexed(displayedTracks, key = { _, t -> t.id }) { idx, track ->
                                    TrackRowItem(
                                        track = track,
                                        isCurrent = playback.currentTrack?.id == track.id,
                                        isPlaying = playback.isPlaying,
                                        onClick = { onPlayTrack(displayedTracks, idx, false) },
                                        onMoreClick = { onTrackMore(track) },
                                        onPlayNext = { onPlayNext(track) },
                                        onToggleFavorite = { onToggleFavorite(track) },
                                        showDivider = idx < displayedTracks.lastIndex
                                    )
                                }
                            }

                            if (showAlphaRail) {
                                FisheyeAlphaRail(
                                    letters = railLetters,
                                    activeLetter = activeRailLetter,
                                    onSelectLetter = { letter ->
                                        val idx = letterIndexMap[letter] ?: return@FisheyeAlphaRail
                                        scope.launch { listState.scrollToItem(idx) }
                                    },
                                    modifier = Modifier
                                        .align(Alignment.CenterEnd)
                                        .fillMaxHeight()
                                        .padding(top = 6.dp, bottom = bottomPadding + 8.dp, end = 2.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                // FOLDERS HIERARCHY VIEW
                if (library.folders.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No audio folders found", color = colors.textMuted, fontSize = 14.sp)
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = bottomPadding),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(library.folders, key = { _, f -> f.path }) { idx, folder ->
                            StaggeredReveal(index = idx, key = "folders_list") {
                                SumiCard(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .bouncingClickable(scaleDown = 0.97f) { openedFolder = folder },
                                    shape = RoundedCornerShape(16.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        val rep = folder.representativeTrack
                                        if (rep != null) {
                                            AlbumArtImage(
                                                albumId = rep.albumId,
                                                trackId = rep.id,
                                                trackUri = rep.contentUri,
                                                artworkUri = rep.artworkUri,
                                                filePath = rep.filePath,
                                                contentDescription = folder.name,
                                                cornerRadius = 10.dp,
                                                modifier = Modifier.size(48.dp)
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .background(colors.surfaceElevated),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Rounded.Folder, null, tint = colors.accent, modifier = Modifier.size(22.dp))
                                            }
                                        }

                                        Spacer(Modifier.width(12.dp))

                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = folder.name,
                                                color = colors.textPrimary,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = folder.path,
                                                color = colors.textMuted,
                                                fontFamily = TakamuraMonoFont,
                                                fontSize = 10.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        Spacer(Modifier.width(8.dp))

                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(colors.subtleSurface)
                                                .padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Text(
                                                text = "${folder.trackCount}",
                                                color = colors.textPrimary,
                                                fontFamily = TakamuraMonoFont,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IndexSubSwitcher(
    selected: IndexTab,
    onSelect: (IndexTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val view = LocalView.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(42.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surface)
            .border(0.7.dp, colors.hairline, RoundedCornerShape(14.dp))
            .padding(3.dp)
    ) {
        val tabs = IndexTab.entries
        val slotW = maxWidth / tabs.size
        val idx = tabs.indexOf(selected).coerceAtLeast(0)
        val slideOffset by animateDpAsState(
            targetValue = slotW * idx,
            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
            label = "indexSubSlide"
        )

        Box(
            modifier = Modifier
                .offset(x = slideOffset)
                .width(slotW)
                .fillMaxHeight()
                .clip(RoundedCornerShape(11.dp))
                .background(colors.surfaceElevated)
                .prismalSpecularRim(cornerRadius = 11.dp, borderWidth = 1.dp)
        )

        Row(modifier = Modifier.fillMaxSize()) {
            tabs.forEach { tab ->
                val active = tab == selected
                val textColor by animateColorAsState(
                    targetValue = if (active) colors.textPrimary else colors.textMuted,
                    animationSpec = spring(stiffness = Spring.StiffnessMedium),
                    label = "idxTabCol_${tab.name}"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(11.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Tab
                        ) {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onSelect(tab)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${tab.label} · ${tab.jp}",
                        color = textColor,
                        fontSize = 12.5.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}
