package com.takamura.ui.screens.albums

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.takamura.domain.model.Album
import com.takamura.domain.model.Track
import com.takamura.domain.model.formatDuration
import com.takamura.ui.TakamuraUiState
import com.takamura.ui.components.AlbumArtImage
import com.takamura.ui.components.LiquidGlassSurface
import com.takamura.ui.components.TrackRowItem
import com.takamura.ui.theme.LocalTakamuraColors
import com.takamura.ui.theme.tabular

@Composable
fun AlbumsScreen(
    uiState: TakamuraUiState,
    bottomPadding: Dp,
    onPlayTracks: (List<Track>, Int, Boolean) -> Unit,
    onTrackMore: (Track) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    var selectedAlbum by remember { mutableStateOf<Album?>(null) }

    BackHandler(enabled = selectedAlbum != null) {
        selectedAlbum = null
    }

    val album = selectedAlbum
    if (album != null) {
        val albumTracks = remember(uiState.allTracks, album.id) {
            uiState.allTracks
                .filter { it.albumId == album.id }
                .sortedWith(compareBy({ it.trackNumber }, { it.title.lowercase() }))
        }
        AlbumDetailView(
            album = album,
            tracks = albumTracks,
            currentTrackId = uiState.playback.currentTrack?.id,
            isPlaying = uiState.playback.isPlaying,
            bottomPadding = bottomPadding,
            onBack = { selectedAlbum = null },
            onPlayAll = { onPlayTracks(albumTracks, 0, false) },
            onShuffle = { onPlayTracks(albumTracks.shuffled(), 0, true) },
            onPlayIndex = { idx -> onPlayTracks(albumTracks, idx, false) },
            onTrackMore = onTrackMore,
            modifier = modifier
        )
        return
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        Text(
            text = "Albums",
            color = colors.textPrimary,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
        )

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = bottomPadding),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(
                items = uiState.albums,
                key = { it.id },
                contentType = { "album_card" }
            ) { item ->
                LiquidGlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { selectedAlbum = item },
                    shape = RoundedCornerShape(24.dp)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        AlbumArtImage(
                            artworkUri = item.artworkUri,
                            contentDescription = item.name,
                            sizePx = 420,
                            cornerRadius = 16.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = item.name,
                            color = colors.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${item.artist} · ${item.trackCount} tracks",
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

@Composable
private fun AlbumDetailView(
    album: Album,
    tracks: List<Track>,
    currentTrackId: Long?,
    isPlaying: Boolean,
    bottomPadding: Dp,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffle: () -> Unit,
    onPlayIndex: (Int) -> Unit,
    onTrackMore: (Track) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item(key = "back_row") {
            LiquidGlassSurface(
                modifier = Modifier
                    .size(44.dp)
                    .clickable(onClick = onBack),
                shape = CircleShape,
                elevated = true
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        tint = colors.textPrimary
                    )
                }
            }
        }

        item(key = "album_hero") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AlbumArtImage(
                    artworkUri = album.artworkUri,
                    contentDescription = album.name,
                    sizePx = 640,
                    cornerRadius = 26.dp,
                    modifier = Modifier.size(210.dp)
                )
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = album.name,
                    color = colors.textPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                val meta = buildString {
                    append(album.artist)
                    if (album.year > 0) append(" · ${album.year}")
                    append(" · ${tracks.size} tracks · ${formatDuration(album.totalDurationMs)}")
                }
                Text(
                    text = meta,
                    color = colors.textSecondary,
                    fontSize = 12.sp,
                    style = MaterialTheme.typography.bodyMedium.tabular()
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    LiquidGlassSurface(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clickable(onClick = onPlayAll),
                        shape = RoundedCornerShape(24.dp),
                        tintColor = colors.accent
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, tint = colors.accent)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Play", color = colors.textPrimary, fontWeight = FontWeight.Bold)
                        }
                    }

                    LiquidGlassSurface(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clickable(onClick = onShuffle),
                        shape = RoundedCornerShape(24.dp),
                        elevated = true
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Shuffle, null, tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Shuffle", color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        itemsIndexed(
            items = tracks,
            key = { _, t -> "alb_${t.id}" },
            contentType = { _, _ -> "album_track" }
        ) { idx, track ->
            TrackRowItem(
                track = track,
                isCurrent = currentTrackId == track.id,
                isPlaying = isPlaying,
                onClick = { onPlayIndex(idx) },
                onMoreClick = { onTrackMore(track) }
            )
        }
    }
}
