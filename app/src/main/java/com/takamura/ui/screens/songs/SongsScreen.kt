package com.takamura.ui.screens.songs

import android.view.HapticFeedbackConstants
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.takamura.domain.model.PlaybackMetaState
import com.takamura.domain.model.SortOrder
import com.takamura.domain.model.Track
import com.takamura.ui.LibraryUiState
import com.takamura.ui.components.TactileSurface
import com.takamura.ui.components.TrackRowItem
import com.takamura.ui.components.bouncingClickable
import com.takamura.ui.theme.LocalTakamuraColors
import com.takamura.ui.theme.TakamuraDisplayFont
import com.takamura.ui.theme.TakamuraMonoFont
import com.takamura.ui.theme.TakamuraSansFont
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun SongsScreen(
    library: LibraryUiState,
    playback: PlaybackMetaState,
    bottomPadding: Dp,
    onSearchChange: (String) -> Unit,
    onSortChange: (SortOrder) -> Unit,
    onPlayTrack: (List<Track>, Int, Boolean) -> Unit,
    onTrackMore: (Track) -> Unit,
    onPlayNext: (Track) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val view = LocalView.current

    var quickFilter by remember { mutableIntStateOf(0) } // 0 = All, 1 = Lossless, 2 = Favorites, 3 = Top Played

    val tracks = remember(library.filteredTracks, quickFilter) {
        when (quickFilter) {
            1 -> library.filteredTracks.filter { it.isLossless }
            2 -> library.filteredTracks.filter { it.isFavorite }
            3 -> library.filteredTracks.filter { it.playCount > 0 }.sortedByDescending { it.playCount }
            else -> library.filteredTracks
        }
    }

    val showAlphaRail = library.sortOrder == SortOrder.TITLE && quickFilter != 3 && tracks.size > 14

    val letterToIndex = remember(tracks) {
        val map = LinkedHashMap<String, Int>()
        tracks.forEachIndexed { idx, t ->
            map.putIfAbsent(t.sortLetter, idx)
        }
        map
    }
    val letters = remember(letterToIndex) { letterToIndex.keys.toList() }
    var activeBubble by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        // Editorial Masthead
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column {
                Text(
                    text = "CATALOGUE",
                    color = colors.accent,
                    fontFamily = TakamuraMonoFont,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp
                )
                Text(
                    text = "Songs",
                    fontFamily = TakamuraDisplayFont,
                    fontStyle = FontStyle.Italic,
                    fontSize = 38.sp,
                    lineHeight = 40.sp,
                    color = colors.textPrimary
                )
            }
            Text(
                text = "${tracks.size} TRACKS",
                color = colors.textMuted,
                fontFamily = TakamuraMonoFont,
                fontSize = 11.sp,
                modifier = Modifier.padding(bottom = 6.dp)
            )
        }

        // Sleek Tonal Search Bar + Shuffle Button
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TactileSurface(
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp),
                shape = RoundedCornerShape(23.dp),
                elevated = true
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 15.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search",
                        tint = colors.accent,
                        modifier = Modifier.size(19.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (library.searchQuery.isEmpty()) {
                            Text(
                                text = "Search tracks, artists, FLAC...",
                                color = colors.textMuted,
                                fontSize = 13.5.sp
                            )
                        }
                        BasicTextField(
                            value = library.searchQuery,
                            onValueChange = onSearchChange,
                            singleLine = true,
                            textStyle = TextStyle(
                                fontFamily = TakamuraSansFont,
                                color = colors.textPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            cursorBrush = SolidColor(colors.accent),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (library.searchQuery.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .clickable { onSearchChange("") },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear search",
                                tint = colors.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(colors.accent)
                    .bouncingClickable(scaleDown = 0.90f) {
                        if (tracks.isNotEmpty()) {
                            onPlayTrack(tracks, 0, true)
                        }
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shuffle,
                    contentDescription = "Shuffle Songs",
                    tint = colors.onAccent,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        // Quick Filter & Sort Pills
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val filters = listOf("All", "Lossless", "Favorites", "Top Played")
            itemsIndexed(filters) { idx, label ->
                val selected = quickFilter == idx
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (selected) colors.accent else colors.surface)
                        .border(
                            width = 0.65.dp,
                            color = if (selected) colors.accent else colors.hairline,
                            shape = RoundedCornerShape(50)
                        )
                        .bouncingClickable(scaleDown = 0.94f) { quickFilter = idx }
                        .padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = label,
                        color = if (selected) colors.onAccent else colors.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }

            item(key = "sort_divider") {
                Box(
                    modifier = Modifier
                        .padding(horizontal = 2.dp, vertical = 6.dp)
                        .width(1.dp)
                        .height(18.dp)
                        .background(colors.hairline)
                )
            }

            items(SortOrder.entries, key = { "sort_${it.name}" }) { order ->
                val selected = library.sortOrder == order
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (selected) colors.accent.copy(alpha = 0.16f) else Color.Transparent)
                        .border(
                            width = 0.65.dp,
                            color = if (selected) colors.accent.copy(alpha = 0.45f) else colors.hairline,
                            shape = RoundedCornerShape(50)
                        )
                        .bouncingClickable(scaleDown = 0.94f) { onSortChange(order) }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = order.label,
                        color = if (selected) colors.accent else colors.textMuted,
                        fontFamily = TakamuraMonoFont,
                        fontSize = 10.5.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }

        // Tracklist + Serif A-Z Fast Scrubber Rail
        Box(modifier = Modifier.fillMaxSize()) {
            if (tracks.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = bottomPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No matching tracks found.",
                        fontFamily = TakamuraDisplayFont,
                        fontStyle = FontStyle.Italic,
                        fontSize = 24.sp,
                        color = colors.textSecondary
                    )
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        top = 2.dp,
                        bottom = bottomPadding,
                        end = if (showAlphaRail) 20.dp else 0.dp
                    )
                ) {
                    itemsIndexed(
                        items = tracks,
                        key = { _, t -> t.id },
                        contentType = { _, _ -> "song_row" }
                    ) { idx, track ->
                        TrackRowItem(
                            track = track,
                            isCurrent = playback.currentTrack?.id == track.id,
                            isPlaying = playback.isPlaying && playback.currentTrack?.id == track.id,
                            onClick = { onPlayTrack(tracks, idx, false) },
                            onMoreClick = { onTrackMore(track) },
                            onPlayNext = { onPlayNext(track) },
                            onToggleFavorite = { onToggleFavorite(track) }
                        )
                    }
                }
            }

            if (showAlphaRail && letters.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 3.dp, bottom = bottomPadding * 0.55f)
                        .width(22.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surface.copy(alpha = 0.55f))
                        .pointerInput(letters, letterToIndex) {
                            detectTapGestures { offset ->
                                val idx = ((offset.y / size.height.coerceAtLeast(1)) * letters.size)
                                    .toInt()
                                    .coerceIn(0, letters.lastIndex)
                                val letter = letters[idx]
                                activeBubble = letter
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                letterToIndex[letter]?.let { target ->
                                    scope.launch {
                                        listState.scrollToItem(target)
                                        delay(550)
                                        if (activeBubble == letter) activeBubble = null
                                    }
                                }
                            }
                        }
                        .pointerInput(letters, letterToIndex) {
                            detectVerticalDragGestures(
                                onVerticalDrag = { change, _ ->
                                    change.consume()
                                    val idx = ((change.position.y / size.height.coerceAtLeast(1)) * letters.size)
                                        .toInt()
                                        .coerceIn(0, letters.lastIndex)
                                    val letter = letters[idx]
                                    if (letter != activeBubble) {
                                        activeBubble = letter
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        letterToIndex[letter]?.let { target ->
                                            scope.launch { listState.scrollToItem(target) }
                                        }
                                    }
                                },
                                onDragEnd = { activeBubble = null },
                                onDragCancel = { activeBubble = null }
                            )
                        }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    letters.forEach { letter ->
                        val isActive = activeBubble == letter
                        Text(
                            text = letter,
                            color = if (isActive) colors.accent else colors.textMuted,
                            fontFamily = TakamuraMonoFont,
                            fontSize = 9.sp,
                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }

            // Warm Editorial Serif Magnifier Bubble
            androidx.compose.animation.AnimatedVisibility(
                visible = activeBubble != null,
                enter = fadeIn() + scaleIn(initialScale = 0.78f),
                exit = fadeOut() + scaleOut(targetScale = 0.78f),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 44.dp, bottom = bottomPadding * 0.55f)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(colors.accent)
                        .border(1.dp, Color(0x40F6F1E7), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = activeBubble ?: "",
                        fontFamily = TakamuraDisplayFont,
                        fontStyle = FontStyle.Italic,
                        fontSize = 34.sp,
                        color = colors.onAccent
                    )
                }
            }
        }
    }
}
