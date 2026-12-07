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
import androidx.compose.material3.MaterialTheme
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
import com.takamura.ui.components.PrismaticGlassSurface
import com.takamura.ui.components.TrackRowItem
import com.takamura.ui.theme.LocalTakamuraColors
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

    var quickFilter by remember { mutableIntStateOf(0) } // 0 = All, 1 = Lossless, 2 = Favorites

    val tracks = remember(library.filteredTracks, quickFilter) {
        when (quickFilter) {
            1 -> library.filteredTracks.filter { it.isLossless }
            2 -> library.filteredTracks.filter { it.isFavorite }
            else -> library.filteredTracks
        }
    }

    val showAlphaRail = library.sortOrder == SortOrder.TITLE && tracks.size > 12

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
        // Editorial Header + Search Pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Songs",
                style = MaterialTheme.typography.displaySmall,
                color = colors.textPrimary
            )
            Text(
                text = "${tracks.size} tracks",
                color = colors.textSecondary,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PrismaticGlassSurface(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(24.dp),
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
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (library.searchQuery.isEmpty()) {
                            Text(
                                text = "Title, artist, album, FLAC...",
                                color = colors.textMuted,
                                fontSize = 14.sp
                            )
                        }
                        BasicTextField(
                            value = library.searchQuery,
                            onValueChange = onSearchChange,
                            singleLine = true,
                            textStyle = TextStyle(color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium),
                            cursorBrush = SolidColor(colors.accent),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    if (library.searchQuery.isNotEmpty()) {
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

            PrismaticGlassSurface(
                modifier = Modifier
                    .size(48.dp)
                    .clickable {
                        if (tracks.isNotEmpty()) {
                            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                            onPlayTrack(tracks, 0, true)
                        }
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
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
        }

        // Quick Filter + Sort Pills
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(vertical = 8.dp)
        ) {
            val filters = listOf(0 to "All", 1 to "Lossless", 2 to "Loved")
            items(filters, key = { "flt_${it.first}" }) { (id, label) ->
                val active = quickFilter == id
                FilterPill(
                    label = label,
                    selected = active,
                    accent = if (id == 1) colors.emerald else if (id == 2) colors.rose else colors.accent,
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        quickFilter = id
                    }
                )
            }

            item(key = "divider_dot") {
                Box(
                    modifier = Modifier
                        .height(30.dp)
                        .padding(horizontal = 2.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .height(16.dp)
                            .background(colors.hairline)
                    )
                }
            }

            items(SortOrder.entries, key = { it.name }) { order ->
                val selected = order == library.sortOrder
                FilterPill(
                    label = order.label,
                    selected = selected,
                    accent = colors.accentSecondary,
                    onClick = {
                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                        onSortChange(order)
                    }
                )
            }
        }

        Box(modifier = Modifier.weight(1f)) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 10.dp,
                    end = if (showAlphaRail) 34.dp else 10.dp,
                    top = 2.dp,
                    bottom = bottomPadding
                ),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                itemsIndexed(
                    items = tracks,
                    key = { _, t -> t.id },
                    contentType = { _, _ -> "song_row" }
                ) { idx, track ->
                    TrackRowItem(
                        track = track,
                        isCurrent = playback.currentTrack?.id == track.id,
                        isPlaying = playback.isPlaying,
                        onClick = { onPlayTrack(tracks, idx, false) },
                        onMoreClick = { onTrackMore(track) },
                        onSwipePlayNext = { onPlayNext(track) },
                        onSwipeFavorite = { onToggleFavorite(track) }
                    )
                }
            }

            // Frosted Tap-and-Drag A–Z Scroller Rail (uses PointerInputScope.size.height directly!)
            if (showAlphaRail && letters.isNotEmpty()) {
                val jumpToFraction: (Float) -> Unit = { yPx ->
                    // Handled inside pointerInput with live rail height
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 6.dp)
                        .fillMaxHeight(0.70f)
                        .width(22.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(Color.White.copy(alpha = 0.05f))
                        .pointerInput(letters) {
                            detectTapGestures { offset ->
                                val h = size.height.coerceAtLeast(1)
                                val frac = (offset.y / h).coerceIn(0f, 0.999f)
                                val idx = (frac * letters.size).toInt().coerceIn(0, letters.lastIndex)
                                val letter = letters[idx]
                                activeBubble = letter
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                letterToIndex[letter]?.let { target ->
                                    scope.launch {
                                        listState.scrollToItem(target)
                                        delay(420L)
                                        if (activeBubble == letter) activeBubble = null
                                    }
                                }
                            }
                        }
                        .pointerInput(letters) {
                            detectVerticalDragGestures(
                                onDragEnd = { activeBubble = null },
                                onDragCancel = { activeBubble = null },
                                onVerticalDrag = { change, _ ->
                                    change.consume()
                                    val h = size.height.coerceAtLeast(1)
                                    val frac = (change.position.y / h).coerceIn(0f, 0.999f)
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
                        }
                        .padding(vertical = 6.dp),
                    verticalArrangement = Arrangement.SpaceEvenly,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    letters.forEach { letter ->
                        Text(
                            text = letter,
                            color = if (activeBubble == letter) colors.accent else colors.textMuted,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }

            androidx.compose.animation.AnimatedVisibility(
                visible = activeBubble != null,
                enter = fadeIn() + scaleIn(initialScale = 0.7f),
                exit = fadeOut() + scaleOut(targetScale = 0.7f),
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 42.dp)
            ) {
                PrismaticGlassSurface(
                    modifier = Modifier.size(60.dp),
                    shape = CircleShape,
                    elevated = true,
                    tintColor = colors.accent
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = activeBubble.orEmpty(),
                            color = colors.textPrimary,
                            fontSize = 25.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FilterPill(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    val colors = LocalTakamuraColors.current
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(if (selected) accent.copy(alpha = 0.22f) else colors.subtleSurface)
            .border(
                width = 0.8.dp,
                color = if (selected) accent.copy(alpha = 0.55f) else colors.hairline,
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 6.5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) colors.textPrimary else colors.textSecondary,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
        )
    }
}
