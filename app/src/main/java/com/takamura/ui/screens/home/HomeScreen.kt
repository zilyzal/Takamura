package com.takamura.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.takamura.domain.model.PlaybackMetaState
import com.takamura.domain.model.Track
import com.takamura.ui.LibraryUiState
import com.takamura.ui.components.HairlineDivider
import com.takamura.ui.components.TrackRowItem
import com.takamura.ui.components.bouncingClickable
import com.takamura.ui.motion.RollingDigitText
import com.takamura.ui.motion.ScrollToTopCapsule
import com.takamura.ui.theme.LocalTakamuraColors
import com.takamura.ui.theme.TakamuraMonoFont
import kotlinx.coroutines.launch

private enum class LatestFeedFilter(val label: String) {
    LATEST("Latest"),
    RECENT("Recent"),
    LOVED("Loved"),
    LOSSLESS("Lossless")
}

private data class IndexedFeedTrack(
    val track: Track,
    val playIndex: Int
)

private data class DateBucketSection(
    val label: String,
    val tracks: List<IndexedFeedTrack>
)

/**
 * Takamura v8.0 "SHINRA · 森羅" Clean Latest-First Main Page:
 * - Zero top carousel / bento / banner clutter!
 * - Opens immediately to your clean, breathable Latest songs list with 1-line filter pills,
 *   editorial Pinned Tracks section, standalone keyed date headers, smooth animateItem()
 *   transitions, dual elastic swipes, and long-press multi-select.
 */
@Composable
fun HomeScreen(
    library: LibraryUiState,
    playback: PlaybackMetaState,
    selectedTrackIds: Set<Long>,
    dateHeadersEnabled: Boolean,
    bottomPadding: Dp,
    onPlayTrackList: (List<Track>, Int, Boolean) -> Unit,
    onTrackMore: (Track) -> Unit,
    onPlayNext: (Track) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onToggleSelectTrack: (Long) -> Unit,
    onVisibleTracksChanged: (List<Track>) -> Unit
) {
    val colors = LocalTakamuraColors.current
    var filterName by rememberSaveable { mutableStateOf(LatestFeedFilter.LATEST.name) }
    val activeFilter = remember(filterName) {
        LatestFeedFilter.entries.firstOrNull { it.name == filterName } ?: LatestFeedFilter.LATEST
    }

    val displayedTracks = remember(activeFilter, library.latestTracks, library.recentlyPlayed, library.favorites, library.losslessTracks) {
        when (activeFilter) {
            LatestFeedFilter.LATEST -> library.latestTracks
            LatestFeedFilter.RECENT -> library.recentlyPlayed
            LatestFeedFilter.LOVED -> library.favorites
            LatestFeedFilter.LOSSLESS -> library.losslessTracks
        }
    }

    val pinnedTracks = remember(activeFilter, library.pinnedTracks) {
        if (activeFilter == LatestFeedFilter.LATEST) library.pinnedTracks else emptyList()
    }

    val feedTracks = remember(displayedTracks, pinnedTracks) {
        if (pinnedTracks.isEmpty()) {
            displayedTracks
        } else {
            val pinnedIds = pinnedTracks.map { it.id }.toSet()
            displayedTracks.filterNot { it.id in pinnedIds }
        }
    }

    val fullOrderedTracks = remember(pinnedTracks, feedTracks) {
        if (pinnedTracks.isEmpty()) feedTracks else pinnedTracks + feedTracks
    }

    // Group Latest feed tracks into standalone keyed date sections when enabled
    val dateSections = remember(feedTracks, pinnedTracks.size, activeFilter, dateHeadersEnabled) {
        if (!dateHeadersEnabled || activeFilter != LatestFeedFilter.LATEST || feedTracks.isEmpty()) {
            emptyList()
        } else {
            val nowSec = System.currentTimeMillis() / 1000L
            val daySec = 86_400L
            val orderedBuckets = LinkedHashMap<String, MutableList<IndexedFeedTrack>>()
            val baseOffset = pinnedTracks.size
            feedTracks.forEachIndexed { idx, t ->
                val ageSec = (nowSec - t.dateAddedSec).coerceAtLeast(0L)
                val bucket = when {
                    t.dateAddedSec <= 0L -> "ARCHIVE · 書庫"
                    ageSec < daySec -> "TODAY · 今日"
                    ageSec < daySec * 7 -> "THIS WEEK · 今週"
                    ageSec < daySec * 30 -> "THIS MONTH · 今月"
                    else -> "EARLIER · 以前"
                }
                orderedBuckets.getOrPut(bucket) { ArrayList() }
                    .add(IndexedFeedTrack(track = t, playIndex = baseOffset + idx))
            }
            orderedBuckets.map { (label, items) -> DateBucketSection(label = label, tracks = items) }
        }
    }

    LaunchedEffect(fullOrderedTracks) {
        onVisibleTracksChanged(fullOrderedTracks)
    }
    val isSelectionMode = selectedTrackIds.isNotEmpty()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val showScrollTop by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 8 }
    }

    if (library.allTracks.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 28.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("雅", color = colors.accent, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                Text("No Local Music Found", color = colors.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Add FLAC, WAV, MP3, or OPUS tracks to device storage, then rescan from the menu.",
                    color = colors.textSecondary,
                    fontSize = 13.5.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Slim, Single-Line Filter Strip + Shuffle Button (Fluid Height — Never Clips at Any Font Size!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LazyRow(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(start = 18.dp, end = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items(LatestFeedFilter.entries, key = { it.name }) { filter ->
                    val selected = filter == activeFilter
                    Box(
                        modifier = Modifier
                            .heightIn(min = 34.dp)
                            .clip(CircleShape)
                            .background(if (selected) colors.primaryButton else colors.surface)
                            .border(
                                width = 0.7.dp,
                                color = if (selected) colors.primaryButton else colors.hairline,
                                shape = CircleShape
                            )
                            .bouncingClickable(scaleDown = 0.94f) { filterName = filter.name }
                            .padding(horizontal = 14.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = filter.label,
                            color = if (selected) colors.onPrimaryButton else colors.textSecondary,
                            fontSize = 12.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            if (fullOrderedTracks.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .padding(end = 16.dp)
                        .heightIn(min = 36.dp)
                        .clip(CircleShape)
                        .background(colors.accent.copy(alpha = 0.14f))
                        .bouncingClickable(scaleDown = 0.94f) {
                            onPlayTrackList(fullOrderedTracks, 0, true)
                        }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(Icons.Rounded.Shuffle, "Shuffle", tint = colors.accent, modifier = Modifier.size(15.dp))
                    Text(
                        text = "Shuffle",
                        color = colors.accent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        // Subtle Count Line
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            RollingDigitText(
                text = fullOrderedTracks.size.toString(),
                color = colors.textMuted,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = if (fullOrderedTracks.size == 1) "track" else "tracks",
                color = colors.textMuted,
                fontFamily = TakamuraMonoFont,
                fontSize = 10.5.sp
            )
        }

        if (fullOrderedTracks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(28.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = when (activeFilter) {
                            LatestFeedFilter.RECENT -> "No Recently Played Tracks"
                            LatestFeedFilter.LOVED -> "No Loved Tracks Yet"
                            LatestFeedFilter.LOSSLESS -> "No Lossless Files Found"
                            LatestFeedFilter.LATEST -> "Library Is Empty"
                        },
                        color = colors.textPrimary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = when (activeFilter) {
                            LatestFeedFilter.LOVED -> "Swipe left on any track to love it."
                            LatestFeedFilter.RECENT -> "Play a song and your listening history will appear here."
                            else -> "Switch filters above to browse your collection."
                        },
                        color = colors.textSecondary,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = bottomPadding)
                ) {
                    // Editorial Pinned Tracks Section (Latest filter only, zero bulky card wrapper)
                    if (activeFilter == LatestFeedFilter.LATEST && pinnedTracks.isNotEmpty()) {
                        item(key = "hdr_pinned") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateItem()
                                    .padding(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 4.dp),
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
                                    text = "PINNED · 固定 · ${pinnedTracks.size}",
                                    color = colors.accent,
                                    fontFamily = TakamuraMonoFont,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.1.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        itemsIndexed(pinnedTracks, key = { _, t -> "pin_${t.id}" }) { idx, track ->
                            TrackRowItem(
                                track = track,
                                isCurrent = playback.currentTrack?.id == track.id,
                                isPlaying = playback.isPlaying,
                                isSelectionMode = isSelectionMode,
                                isSelected = track.id in selectedTrackIds,
                                onClick = {
                                    if (isSelectionMode) {
                                        onToggleSelectTrack(track.id)
                                    } else {
                                        onPlayTrackList(fullOrderedTracks, idx, false)
                                    }
                                },
                                onLongClick = { onToggleSelectTrack(track.id) },
                                onMoreClick = { onTrackMore(track) },
                                onPlayNext = { onPlayNext(track) },
                                onToggleFavorite = { onToggleFavorite(track) },
                                showDivider = idx < pinnedTracks.lastIndex,
                                modifier = Modifier.animateItem()
                            )
                        }

                        if (feedTracks.isNotEmpty()) {
                            item(key = "div_pinned") {
                                HairlineDivider(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateItem()
                                        .padding(horizontal = 18.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }

                    // Main Feed: Standalone Keyed Date Headers or Flat List
                    if (dateSections.isNotEmpty()) {
                        dateSections.forEachIndexed { sectionIdx, section ->
                            item(key = "hdr_${section.label}") {
                                Text(
                                    text = section.label,
                                    color = colors.textMuted,
                                    fontFamily = TakamuraMonoFont,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.1.sp,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateItem()
                                        .padding(
                                            start = 18.dp,
                                            end = 18.dp,
                                            top = if (sectionIdx == 0 && pinnedTracks.isEmpty()) 6.dp else 14.dp,
                                            bottom = 4.dp
                                        )
                                )
                            }

                            itemsIndexed(section.tracks, key = { _, entry -> entry.track.id }) { localIdx, entry ->
                                val track = entry.track
                                TrackRowItem(
                                    track = track,
                                    isCurrent = playback.currentTrack?.id == track.id,
                                    isPlaying = playback.isPlaying,
                                    isSelectionMode = isSelectionMode,
                                    isSelected = track.id in selectedTrackIds,
                                    onClick = {
                                        if (isSelectionMode) {
                                            onToggleSelectTrack(track.id)
                                        } else {
                                            onPlayTrackList(fullOrderedTracks, entry.playIndex, false)
                                        }
                                    },
                                    onLongClick = { onToggleSelectTrack(track.id) },
                                    onMoreClick = { onTrackMore(track) },
                                    onPlayNext = { onPlayNext(track) },
                                    onToggleFavorite = { onToggleFavorite(track) },
                                    showDivider = localIdx < section.tracks.lastIndex,
                                    modifier = Modifier.animateItem()
                                )
                            }
                        }
                    } else {
                        val baseOffset = pinnedTracks.size
                        itemsIndexed(feedTracks, key = { _, t -> t.id }) { idx, track ->
                            TrackRowItem(
                                track = track,
                                isCurrent = playback.currentTrack?.id == track.id,
                                isPlaying = playback.isPlaying,
                                isSelectionMode = isSelectionMode,
                                isSelected = track.id in selectedTrackIds,
                                onClick = {
                                    if (isSelectionMode) {
                                        onToggleSelectTrack(track.id)
                                    } else {
                                        onPlayTrackList(fullOrderedTracks, baseOffset + idx, false)
                                    }
                                },
                                onLongClick = { onToggleSelectTrack(track.id) },
                                onMoreClick = { onTrackMore(track) },
                                onPlayNext = { onPlayNext(track) },
                                onToggleFavorite = { onToggleFavorite(track) },
                                showDivider = idx < feedTracks.lastIndex,
                                modifier = Modifier.animateItem()
                            )
                        }
                    }
                }

                ScrollToTopCapsule(
                    visible = showScrollTop,
                    onClick = { scope.launch { listState.animateScrollToItem(0) } },
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 18.dp, bottom = bottomPadding + 10.dp)
                )
            }
        }
    }
}
