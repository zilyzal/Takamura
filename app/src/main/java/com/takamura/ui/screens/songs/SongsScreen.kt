package com.takamura.ui.screens.songs

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.takamura.ui.components.TakamuraBottomSheet
import com.takamura.ui.components.TrackRowItem
import com.takamura.ui.components.bouncingClickable
import com.takamura.ui.motion.FisheyeAlphaRail
import com.takamura.ui.motion.RollingDigitText
import com.takamura.ui.motion.ScrollToTopCapsule
import com.takamura.ui.theme.LocalTakamuraColors
import com.takamura.ui.theme.TakamuraMonoFont
import com.takamura.ui.theme.TakamuraTouch
import kotlinx.coroutines.launch
import kotlin.coroutines.cancellation.CancellationException

private fun extractRootDirectory(path: String): String {
    val cleaned = path
        .replace('\\', '/')
        .removePrefix("/storage/emulated/0/")
        .removePrefix("/sdcard/")
        .trim('/')
    if (cleaned.isEmpty()) return "Root"
    return cleaned.substringBefore('/').ifBlank { "Root" }
}

/**
 * Takamura v8.0 "SHINRA · 森羅" Direct Tracks & Folders Views:
 * - Zero nested sub-tabs; directly displays Tracks or Folders based on top editorial rail
 * - Flat / By Root folder tree grouping toggle, Clean Sort Bottom Sheet, 36dp-cleared
 *   Fisheye magnifying A-Z rail, native animateItem(), and long-press multi-select
 */
@Composable
fun SongsScreen(
    showFolders: Boolean,
    library: LibraryUiState,
    playback: PlaybackMetaState,
    selectedTrackIds: Set<Long>,
    bottomPadding: Dp,
    onSortChange: (SortOrder) -> Unit,
    onPlayTrack: (List<Track>, Int, Boolean) -> Unit,
    onTrackMore: (Track) -> Unit,
    onPlayNext: (Track) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onToggleSelectTrack: (Long) -> Unit,
    onVisibleTracksChanged: (List<Track>) -> Unit,
    onHideFolder: (String) -> Unit
) {
    val colors = LocalTakamuraColors.current
    val scope = rememberCoroutineScope()

    var showSortSheet by remember { mutableStateOf(false) }
    var openedFolder by remember { mutableStateOf<MusicFolder?>(null) }
    var groupByRoot by rememberSaveable { mutableStateOf(false) }
    var backProgress by remember { mutableFloatStateOf(0f) }

    PredictiveBackHandler(enabled = showFolders && openedFolder != null) { progress ->
        try {
            progress.collect { backProgress = it.progress }
            backProgress = 0f
            openedFolder = null
        } catch (_: CancellationException) {
            backProgress = 0f
        }
    }

    val isSelectionMode = selectedTrackIds.isNotEmpty()

    if (showFolders) {
        if (openedFolder != null) {
            val folder = openedFolder!!
            val folderTracks = remember(folder.path, library.allTracks) {
                library.allTracks.filter { it.folderPath == folder.path }
            }
            LaunchedEffect(folderTracks) {
                onVisibleTracksChanged(folderTracks)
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
                contentPadding = PaddingValues(top = 8.dp, bottom = bottomPadding)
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
                                    .size(TakamuraTouch.min)
                                    .clip(CircleShape)
                                    .background(colors.surfaceElevated)
                                    .bouncingClickable { openedFolder = null },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = colors.textPrimary, modifier = Modifier.size(20.dp))
                            }

                            Row(
                                modifier = Modifier
                                    .heightIn(min = 38.dp)
                                    .clip(CircleShape)
                                    .background(colors.surfaceElevated)
                                    .bouncingClickable {
                                        onHideFolder(folder.path)
                                        openedFolder = null
                                    }
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.FolderOff, null, tint = colors.shuRed, modifier = Modifier.size(16.dp))
                                Text("Hide Folder", color = colors.shuRed, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                            }
                        }

                        Column {
                            Text(folder.name, color = colors.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            Text(folder.path, color = colors.textMuted, fontFamily = TakamuraMonoFont, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 46.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.primaryButton)
                                    .bouncingClickable { if (folderTracks.isNotEmpty()) onPlayTrack(folderTracks, 0, false) }
                                    .padding(vertical = 11.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Play Folder", color = colors.onPrimaryButton, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 46.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(colors.surfaceElevated)
                                    .bouncingClickable { if (folderTracks.isNotEmpty()) onPlayTrack(folderTracks, 0, true) }
                                    .padding(vertical = 11.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Shuffle", color = colors.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                            }
                        }
                        HairlineDivider()
                    }
                }
                itemsIndexed(folderTracks, key = { _, t -> t.id }) { idx, track ->
                    TrackRowItem(
                        track = track,
                        isCurrent = playback.currentTrack?.id == track.id,
                        isPlaying = playback.isPlaying,
                        isSelectionMode = isSelectionMode,
                        isSelected = track.id in selectedTrackIds,
                        onClick = {
                            if (isSelectionMode) onToggleSelectTrack(track.id)
                            else onPlayTrack(folderTracks, idx, false)
                        },
                        onLongClick = { onToggleSelectTrack(track.id) },
                        onMoreClick = { onTrackMore(track) },
                        onPlayNext = { onPlayNext(track) },
                        onToggleFavorite = { onToggleFavorite(track) },
                        showDivider = idx < folderTracks.lastIndex,
                        modifier = Modifier.animateItem()
                    )
                }
            }
            return
        }

        // Folders List
        if (library.folders.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No audio folders found", color = colors.textMuted, fontSize = 14.sp)
            }
        } else {
            val groupedFolders = remember(library.folders) {
                library.folders
                    .groupBy { extractRootDirectory(it.path) }
                    .entries
                    .sortedBy { it.key.lowercase() }
                    .map { (root, list) -> root to list.sortedBy { it.path.lowercase() } }
            }

            Column(modifier = Modifier.fillMaxSize()) {
                // Compact Folder Utility Bar: Count + Flat / By Root Segmented Pill
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        RollingDigitText(
                            text = library.folders.size.toString(),
                            color = colors.textPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (library.folders.size == 1) "folder" else "folders",
                            color = colors.textMuted,
                            fontFamily = TakamuraMonoFont,
                            fontSize = 11.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Row(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(colors.surface)
                            .border(0.7.dp, colors.hairline, CircleShape)
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FolderModeSegment(
                            label = "Flat",
                            selected = !groupByRoot,
                            onClick = { groupByRoot = false }
                        )
                        FolderModeSegment(
                            label = "By Root",
                            selected = groupByRoot,
                            onClick = { groupByRoot = true }
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 2.dp, bottom = bottomPadding),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (groupByRoot) {
                        groupedFolders.forEachIndexed { groupIdx, (rootDir, subFolders) ->
                            item(key = "root_hdr_$rootDir") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateItem()
                                        .padding(top = if (groupIdx == 0) 2.dp else 10.dp, bottom = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(colors.accent)
                                    )
                                    Text(
                                        text = "${rootDir.uppercase()} · ${subFolders.size}",
                                        color = colors.textSecondary,
                                        fontFamily = TakamuraMonoFont,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            items(subFolders, key = { "grp_${it.path}" }) { folder ->
                                FolderRowCard(
                                    folder = folder,
                                    onClick = { openedFolder = folder },
                                    modifier = Modifier.animateItem()
                                )
                            }
                        }
                    } else {
                        items(library.folders, key = { it.path }) { folder ->
                            FolderRowCard(
                                folder = folder,
                                onClick = { openedFolder = folder },
                                modifier = Modifier.animateItem()
                            )
                        }
                    }
                }
            }
        }
        return
    }

    // TRACKS VIEW
    val displayedTracks = library.filteredTracks
    LaunchedEffect(displayedTracks) {
        onVisibleTracksChanged(displayedTracks)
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

    Column(modifier = Modifier.fillMaxSize()) {
        // Slim Single-Line Utility Bar: Track Count + Sort Button + Shuffle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                RollingDigitText(
                    text = displayedTracks.size.toString(),
                    color = colors.textPrimary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (library.searchQuery.isNotBlank()) "matches" else "tracks",
                    color = colors.textMuted,
                    fontFamily = TakamuraMonoFont,
                    fontSize = 11.sp,
                    maxLines = 1
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier
                        .heightIn(min = 36.dp)
                        .clip(CircleShape)
                        .background(colors.surface)
                        .border(0.7.dp, colors.hairline, CircleShape)
                        .bouncingClickable(scaleDown = 0.94f) { showSortSheet = true }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Sort, "Sort", tint = colors.textSecondary, modifier = Modifier.size(15.dp))
                    Text(
                        text = library.sortOrder.label,
                        color = colors.textPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                if (displayedTracks.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .heightIn(min = 36.dp)
                            .clip(CircleShape)
                            .background(colors.accent.copy(alpha = 0.14f))
                            .bouncingClickable(scaleDown = 0.94f) { onPlayTrack(displayedTracks, 0, true) }
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Rounded.Shuffle, "Shuffle", tint = colors.accent, modifier = Modifier.size(15.dp))
                        Text("Shuffle", color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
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
                        end = if (showAlphaRail) 36.dp else 0.dp,
                        bottom = bottomPadding
                    )
                ) {
                    itemsIndexed(displayedTracks, key = { _, t -> t.id }) { idx, track ->
                        TrackRowItem(
                            track = track,
                            isCurrent = playback.currentTrack?.id == track.id,
                            isPlaying = playback.isPlaying,
                            isSelectionMode = isSelectionMode,
                            isSelected = track.id in selectedTrackIds,
                            onClick = {
                                if (isSelectionMode) onToggleSelectTrack(track.id)
                                else onPlayTrack(displayedTracks, idx, false)
                            },
                            onLongClick = { onToggleSelectTrack(track.id) },
                            onMoreClick = { onTrackMore(track) },
                            onPlayNext = { onPlayNext(track) },
                            onToggleFavorite = { onToggleFavorite(track) },
                            showDivider = idx < displayedTracks.lastIndex,
                            modifier = Modifier.animateItem()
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

                val showScrollTop by remember { derivedStateOf { listState.firstVisibleItemIndex > 8 } }
                ScrollToTopCapsule(
                    visible = showScrollTop,
                    onClick = { scope.launch { listState.animateScrollToItem(0) } },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = if (showAlphaRail) 42.dp else 18.dp, bottom = bottomPadding + 10.dp)
                )
            }
        }
    }

    if (showSortSheet) {
        TakamuraBottomSheet(onDismiss = { showSortSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text("Sort Tracks By", color = colors.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                SortOrder.entries.forEach { order ->
                    val selected = library.sortOrder == order
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (selected) colors.accent.copy(alpha = 0.12f) else colors.sheetBackground)
                            .clickable {
                                onSortChange(order)
                                showSortSheet = false
                            }
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = order.label,
                            color = if (selected) colors.accent else colors.textPrimary,
                            fontSize = 15.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                        if (selected) {
                            Icon(Icons.Rounded.Check, null, tint = colors.accent, modifier = Modifier.size(20.dp))
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun FolderModeSegment(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colors = LocalTakamuraColors.current
    Box(
        modifier = Modifier
            .heightIn(min = 30.dp)
            .clip(CircleShape)
            .background(if (selected) colors.primaryButton else colors.surface)
            .bouncingClickable(scaleDown = 0.94f, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) colors.onPrimaryButton else colors.textSecondary,
            fontSize = 11.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun FolderRowCard(
    folder: MusicFolder,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    SumiCard(
        modifier = modifier
            .fillMaxWidth()
            .bouncingClickable(scaleDown = 0.97f, onClick = onClick),
        shape = RoundedCornerShape(14.dp)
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
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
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
            Text(
                text = "${folder.trackCount}",
                color = colors.textSecondary,
                fontFamily = TakamuraMonoFont,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
