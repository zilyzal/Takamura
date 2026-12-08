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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.takamura.domain.model.PlaybackMetaState
import com.takamura.domain.model.SortOrder
import com.takamura.domain.model.Track
import com.takamura.ui.LibraryUiState
import com.takamura.ui.components.HairlineDivider
import com.takamura.ui.components.SumiCard
import com.takamura.ui.components.TrackRowItem
import com.takamura.ui.components.bouncingClickable
import com.takamura.ui.theme.LocalTakamuraColors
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

    var quickFilter by androidx.compose.runtime.saveable.rememberSaveable { mutableIntStateOf(0) } // 0 All, 1 Lossless, 2 Loved, 3 Most Played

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
        tracks.forEachIndexed { idx, t -> map.putIfAbsent(t.sortLetter, idx) }
        map
    }
    val letters = remember(letterToIndex) { letterToIndex.keys.toList() }
    var activeBubble by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        // Minimal Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Songs",
                    color = colors.textPrimary,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.7).sp
                )
                Text(
                    text = "楽曲",
                    color = colors.textMuted,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            Text(
                text = "${tracks.size}",
                color = colors.textMuted,
                fontFamily = TakamuraMonoFont,
                fontSize = 12.sp,
                modifier = Modifier.padding(bottom = 3.dp)
            )
        }

        // Crisp 48dp Search Bar + Shuffle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SumiCard(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(start = 14.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Search, null, tint = colors.textMuted, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (library.searchQuery.isEmpty()) {
                            Text("Search tracks, artists, albums, FLAC...", color = colors.textMuted, fontSize = 14.sp)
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
                                .size(40.dp)
                                .clip(CircleShape)
                                .bouncingClickable { onSearchChange("") },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Close, "Clear search", tint = colors.textSecondary, modifier = Modifier.size(17.dp))
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.accent)
                    .bouncingClickable {
                        if (tracks.isNotEmpty()) onPlayTrack(tracks, 0, true)
                    },
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Shuffle, "Shuffle songs", tint = colors.onAccent, modifier = Modifier.size(21.dp))
            }
        }

        // Filter & Sort Strip (8dp spacing)
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("All", "Lossless", "Loved", "Most Played").forEachIndexed { idx, label ->
                item(key = "flt_$idx") {
                    val selected = quickFilter == idx
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (selected) colors.primaryButton else colors.surface)
                            .border(0.7.dp, if (selected) colors.primaryButton else colors.hairline, RoundedCornerShape(8.dp))
                            .bouncingClickable { quickFilter = idx }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = label,
                            color = if (selected) colors.onPrimaryButton else colors.textSecondary,
                            fontSize = 12.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }

            item(key = "div") {
                Box(
                    modifier = Modifier
                        .padding(horizontal = 2.dp, vertical = 7.dp)
                        .width(1.dp)
                        .height(18.dp)
                        .background(colors.hairline)
                )
            }

            items(SortOrder.entries, key = { "srt_${it.name}" }) { order ->
                val selected = library.sortOrder == order
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) colors.accent.copy(alpha = 0.14f) else Color.Transparent)
                        .border(
                            0.7.dp,
                            if (selected) colors.accent.copy(alpha = 0.55f) else colors.hairline,
                            RoundedCornerShape(8.dp)
                        )
                        .bouncingClickable { onSortChange(order) }
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = order.label,
                        color = if (selected) colors.accent else colors.textMuted,
                        fontFamily = TakamuraMonoFont,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        HairlineDivider()

        // Tracklist + Minimal A-Z Scrubber Rail
        Box(modifier = Modifier.fillMaxSize()) {
            if (tracks.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(bottom = bottomPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No matching tracks", color = colors.textMuted, fontSize = 14.sp)
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        top = 2.dp,
                        bottom = bottomPadding,
                        end = if (showAlphaRail) 18.dp else 0.dp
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
                            showDivider = idx < tracks.lastIndex,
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
                        .padding(end = 3.dp, bottom = bottomPadding * 0.45f)
                        .width(20.dp)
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
                                        delay(480)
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
                        .padding(vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    letters.forEach { letter ->
                        val isActive = activeBubble == letter
                        Text(
                            text = letter,
                            color = if (isActive) colors.accent else colors.textMuted,
                            fontFamily = TakamuraMonoFont,
                            fontSize = 8.8.sp,
                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = activeBubble != null,
                enter = fadeIn() + scaleIn(initialScale = 0.8f),
                exit = fadeOut() + scaleOut(targetScale = 0.8f),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 36.dp, bottom = bottomPadding * 0.45f)
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(colors.accent),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = activeBubble ?: "",
                        color = colors.onAccent,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
