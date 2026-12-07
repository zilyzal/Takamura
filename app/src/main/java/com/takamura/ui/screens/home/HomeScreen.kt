package com.takamura.ui.screens.home

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.takamura.domain.model.Track
import com.takamura.ui.TakamuraUiState
import com.takamura.ui.components.AlbumArtImage
import com.takamura.ui.components.LiquidGlassSurface
import com.takamura.ui.components.TrackRowItem
import com.takamura.ui.theme.LocalTakamuraColors
import java.util.Calendar

@Composable
fun HomeScreen(
    uiState: TakamuraUiState,
    bottomPadding: androidx.compose.ui.unit.Dp,
    onShuffleAll: () -> Unit,
    onPlayTrackList: (List<Track>, Int) -> Unit,
    onTrackMore: (Track) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good Morning"
            in 12..17 -> "Good Afternoon"
            in 18..22 -> "Good Evening"
            else -> "Late Night"
        }
    }
    val quickPicks = remember(uiState.allTracks) {
        uiState.allTracks.shuffled().take(10)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(top = 12.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item(key = "header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = greeting,
                        color = colors.textSecondary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = "Takamura",
                        color = colors.textPrimary,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                LiquidGlassSurface(
                    modifier = Modifier
                        .size(46.dp)
                        .clickable(onClick = onOpenSettings),
                    shape = CircleShape,
                    elevated = true
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Settings",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        if (uiState.allTracks.isEmpty()) {
            item(key = "empty_home") {
                LiquidGlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    shape = RoundedCornerShape(28.dp),
                    elevated = true
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicOff,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(44.dp)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "No Local Audio Found",
                            color = colors.textPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Place MP3, FLAC, or M4A tracks in your Music folder or lower the minimum track duration in Settings.",
                            color = colors.textSecondary,
                            fontSize = 13.sp
                        )
                    }
                }
            }
            return@LazyColumn
        }

        // Quick Action Pills
        item(key = "quick_actions") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                LiquidGlassSurface(
                    modifier = Modifier
                        .weight(1f)
                        .height(64.dp)
                        .clickable(onClick = onShuffleAll),
                    shape = RoundedCornerShape(22.dp),
                    elevated = true,
                    tintColor = colors.accent
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = "Shuffle All",
                            tint = colors.accent,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Shuffle All", color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text("${uiState.allTracks.size} tracks", color = colors.textSecondary, fontSize = 11.sp)
                        }
                    }
                }

                LiquidGlassSurface(
                    modifier = Modifier
                        .weight(1f)
                        .height(64.dp)
                        .clickable {
                            if (uiState.favorites.isNotEmpty()) {
                                onPlayTrackList(uiState.favorites, 0)
                            }
                        },
                    shape = RoundedCornerShape(22.dp),
                    elevated = true,
                    tintColor = colors.rose
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Favorite,
                            contentDescription = "Favorites",
                            tint = colors.rose,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Favorites", color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            Text("${uiState.favorites.size} loved", color = colors.textSecondary, fontSize = 11.sp)
                        }
                    }
                }
            }
        }

        // Quick Picks Carousel
        if (quickPicks.isNotEmpty()) {
            item(key = "quick_picks_title") {
                SectionTitle("Quick Picks")
            }
            item(key = "quick_picks_row") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(quickPicks, key = { _, t -> "qp_${t.id}" }) { idx, track ->
                        LiquidGlassSurface(
                            modifier = Modifier
                                .width(152.dp)
                                .clickable { onPlayTrackList(quickPicks, idx) },
                            shape = RoundedCornerShape(24.dp)
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                AlbumArtImage(
                                    artworkUri = track.artworkUri,
                                    contentDescription = track.title,
                                    sizePx = 320,
                                    cornerRadius = 16.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(132.dp)
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = track.title,
                                    color = colors.textPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = track.artist,
                                    color = colors.textSecondary,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Recently Played
        if (uiState.recentlyPlayed.isNotEmpty()) {
            item(key = "recent_title") {
                SectionTitle("Recently Played")
            }
            item(key = "recent_row") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(uiState.recentlyPlayed, key = { _, t -> "rec_${t.id}" }) { idx, track ->
                        LiquidGlassSurface(
                            modifier = Modifier
                                .width(136.dp)
                                .clickable { onPlayTrackList(uiState.recentlyPlayed, idx) },
                            shape = RoundedCornerShape(22.dp)
                        ) {
                            Column(modifier = Modifier.padding(9.dp)) {
                                AlbumArtImage(
                                    artworkUri = track.artworkUri,
                                    contentDescription = track.title,
                                    sizePx = 280,
                                    cornerRadius = 14.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(116.dp)
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = track.title,
                                    color = colors.textPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = track.artist,
                                    color = colors.textSecondary,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Most Played List
        val topList = uiState.mostPlayed.ifEmpty { uiState.allTracks.take(8) }
        item(key = "top_title") {
            SectionTitle(if (uiState.mostPlayed.isNotEmpty()) "Most Played" else "Fresh In Library")
        }
        itemsIndexed(
            items = topList,
            key = { _, t -> "top_${t.id}" },
            contentType = { _, _ -> "track_row" }
        ) { idx, track ->
            TrackRowItem(
                track = track,
                isCurrent = uiState.playback.currentTrack?.id == track.id,
                isPlaying = uiState.playback.isPlaying,
                onClick = { onPlayTrackList(topList, idx) },
                onMoreClick = { onTrackMore(track) },
                modifier = Modifier.padding(horizontal = 18.dp)
            )
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    val colors = LocalTakamuraColors.current
    Text(
        text = title,
        color = colors.textPrimary,
        fontSize = 19.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 20.dp)
    )
}
