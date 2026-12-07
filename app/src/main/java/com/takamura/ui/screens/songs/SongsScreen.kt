package com.takamura.ui.screens.songs

import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.takamura.domain.model.SortOrder
import com.takamura.domain.model.Track
import com.takamura.ui.TakamuraUiState
import com.takamura.ui.components.LiquidGlassSurface
import com.takamura.ui.components.TrackRowItem
import com.takamura.ui.theme.LocalTakamuraColors
import kotlinx.coroutines.launch

@Composable
fun SongsScreen(
    uiState: TakamuraUiState,
    bottomPadding: Dp,
    onSearchChange: (String) -> Unit,
    onSortChange: (SortOrder) -> Unit,
    onPlayTrack: (List<Track>, Int) -> Unit,
    onShuffleTracks: (List<Track>) -> Unit,
    onTrackMore: (Track) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val view = LocalView.current

    val tracks = uiState.filteredTracks
    val showAlphaRail = uiState.prefs.sortOrder == SortOrder.TITLE && tracks.size > 15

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
        // Floating Search Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LiquidGlassSurface(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(24.dp),
                elevated = true
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = "Search",
                        tint = colors.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (uiState.searchQuery.isEmpty()) {
                            Text(
                                text = "Search ${uiState.allTracks.size} local tracks...",
                                color = colors.textSecondary,
                                fontSize = 14.sp
                            )
                        }
                        BasicTextField(
                            value = uiState.searchQuery,
                            onValueChange = onSearchChange,
                            singleLine = true,
                            textStyle = TextStyle(color = colors.textPrimary, fontSize = 14.sp),
                            cursorBrush = SolidColor(colors.accent),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (uiState.searchQuery.isNotEmpty()) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear",
                            tint = colors.textSecondary,
                            modifier = Modifier
                                .size(20.dp)
                                .clickable { onSearchChange("") }
                        )
                    }
                }
            }

            LiquidGlassSurface(
                modifier = Modifier
                    .size(48.dp)
                    .clickable {
                        if (tracks.isNotEmpty()) onShuffleTracks(tracks)
                    },
                shape = CircleShape,
                elevated = true,
                tintColor = colors.accent
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        tint = colors.accent,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }

        // Sort Chips
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(bottom = 8.dp)
        ) {
            items(SortOrder.entries, key = { it.name }) { order ->
                val selected = order == uiState.prefs.sortOrder
                LiquidGlassSurface(
                    modifier = Modifier.clickable { onSortChange(order) },
                    shape = RoundedCornerShape(18.dp),
                    tintColor = if (selected) colors.accent else null
                ) {
                    Text(
                        text = order.label,
                        color = if (selected) colors.textPrimary else colors.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    )
                }
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = if (showAlphaRail) 32.dp else 16.dp,
                    top = 4.dp,
                    bottom = bottomPadding
                ),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(
                    items = tracks,
                    key = { _, t -> t.id },
                    contentType = { _, _ -> "song_row" }
                ) { idx, track ->
                    TrackRowItem(
                        track = track,
                        isCurrent = uiState.playback.currentTrack?.id == track.id,
                        isPlaying = uiState.playback.isPlaying,
                        onClick = { onPlayTrack(tracks, idx) },
                        onMoreClick = { onTrackMore(track) }
                    )
                }
            }

            if (showAlphaRail && letters.isNotEmpty()) {
                var railHeight by remember { mutableIntStateOf(1) }
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight(0.68f)
                        .width(24.dp)
                        .padding(end = 4.dp)
                        .onSizeChanged { railHeight = it.height.coerceAtLeast(1) }
                        .pointerInput(letters) {
                            detectVerticalDragGestures(
                                onDragEnd = { activeBubble = null },
                                onDragCancel = { activeBubble = null },
                                onVerticalDrag = { change, _ ->
                                    val frac = (change.position.y / railHeight).coerceIn(0f, 0.999f)
                                    val idx = (frac * letters.size).toInt().coerceIn(0, letters.lastIndex)
                                    val letter = letters[idx]
                                    if (activeBubble != letter) {
                                        activeBubble = letter
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        letterToIndex[letter]?.let { scrollTarget ->
                                            scope.launch { listState.scrollToItem(scrollTarget) }
                                        }
                                    }
                                }
                            )
                        },
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    letters.forEach { letter ->
                        Text(
                            text = letter,
                            color = if (activeBubble == letter) colors.accent else colors.textSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = activeBubble != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 42.dp)
            ) {
                LiquidGlassSurface(
                    modifier = Modifier.size(58.dp),
                    shape = CircleShape,
                    elevated = true,
                    tintColor = colors.accent
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = activeBubble.orEmpty(),
                            color = colors.textPrimary,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
