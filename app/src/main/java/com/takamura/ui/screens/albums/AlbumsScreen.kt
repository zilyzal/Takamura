package com.takamura.ui.screens.albums

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.takamura.domain.model.Album
import com.takamura.domain.model.PlaybackMetaState
import com.takamura.domain.model.Track
import com.takamura.domain.model.formatDuration
import com.takamura.ui.LibraryUiState
import com.takamura.ui.components.AlbumArtImage
import com.takamura.ui.components.HairlineDivider
import com.takamura.ui.components.SumiCard
import com.takamura.ui.components.TrackRowItem
import com.takamura.ui.components.bouncingClickable
import com.takamura.ui.theme.LocalTakamuraColors
import com.takamura.ui.theme.TakamuraMonoFont
import kotlin.coroutines.cancellation.CancellationException

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun AlbumsScreen(
    library: LibraryUiState,
    playback: PlaybackMetaState,
    bottomPadding: Dp,
    onPlayTracks: (List<Track>, Int, Boolean) -> Unit,
    onTrackMore: (Track) -> Unit,
    onPlayNext: (Track) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    var selectedAlbum by remember { mutableStateOf<Album?>(null) }
    var backProgress by remember { mutableFloatStateOf(0f) }

    PredictiveBackHandler(enabled = selectedAlbum != null) { progress ->
        try {
            progress.collect { backProgress = it.progress }
            backProgress = 0f
            selectedAlbum = null
        } catch (_: CancellationException) {
            backProgress = 0f
        }
    }

    SharedTransitionLayout(modifier = modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = selectedAlbum,
            transitionSpec = {
                fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) togetherWith
                    fadeOut(spring(stiffness = Spring.StiffnessMedium))
            },
            label = "albumSharedTransition"
        ) { targetAlbum ->
            if (targetAlbum == null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "Albums",
                                color = colors.textPrimary,
                                fontSize = 26.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.7).sp
                            )
                            Text(
                                text = "盤面",
                                color = colors.textMuted,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        Text(
                            text = "${library.albums.size}",
                            color = colors.textMuted,
                            fontFamily = TakamuraMonoFont,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(bottom = 3.dp)
                        )
                    }

                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 156.dp),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 2.dp, bottom = bottomPadding),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        items(library.albums, key = { it.id }, contentType = { "album_grid_item" }) { item ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bouncingClickable(scaleDown = 0.96f) { selectedAlbum = item }
                            ) {
                                AlbumArtImage(
                                    albumId = item.id,
                                    trackUri = item.representativeTrackUri,
                                    artworkUri = item.artworkUri,
                                    filePath = item.representativeFilePath,
                                    contentDescription = item.name,
                                    cornerRadius = 10.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                        .border(0.5.dp, colors.hairline, RoundedCornerShape(10.dp))
                                        .sharedElement(
                                            rememberSharedContentState(key = "album_art_${item.id}"),
                                            this@AnimatedContent
                                        )
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = item.name,
                                    color = colors.textPrimary,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(1.dp))
                                Text(
                                    text = if (item.year > 0) "${item.artist} · ${item.year}" else "${item.artist} · ${item.trackCount}T",
                                    color = colors.textSecondary,
                                    fontSize = 11.8.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            } else {
                val albumTracks = remember(library.allTracks, targetAlbum.id) {
                    library.allTracks
                        .filter { it.albumId == targetAlbum.id }
                        .sortedWith(compareBy({ it.trackNumber }, { it.title.lowercase() }))
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .graphicsLayer {
                            val s = 1f - backProgress * 0.08f
                            scaleX = s
                            scaleY = s
                            alpha = 1f - backProgress * 0.25f
                        },
                    contentPadding = PaddingValues(top = 8.dp, bottom = bottomPadding)
                ) {
                    item(key = "album_detail_hero") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SumiCard(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .bouncingClickable { selectedAlbum = null },
                                    shape = CircleShape
                                ) {
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back to albums", tint = colors.textPrimary, modifier = Modifier.size(21.dp))
                                    }
                                }
                                Text(
                                    text = if (targetAlbum.year > 0) "ALBUM · ${targetAlbum.year}" else "ALBUM",
                                    color = colors.textMuted,
                                    fontFamily = TakamuraMonoFont,
                                    fontSize = 11.sp,
                                    letterSpacing = 1.2.sp
                                )
                                Spacer(Modifier.width(48.dp))
                            }

                            Spacer(Modifier.height(18.dp))

                            AlbumArtImage(
                                albumId = targetAlbum.id,
                                trackUri = targetAlbum.representativeTrackUri,
                                artworkUri = targetAlbum.artworkUri,
                                filePath = targetAlbum.representativeFilePath,
                                contentDescription = targetAlbum.name,
                                heroQuality = true,
                                cornerRadius = 12.dp,
                                modifier = Modifier
                                    .size(226.dp)
                                    .border(0.7.dp, colors.hairline, RoundedCornerShape(12.dp))
                                    .sharedElement(
                                        rememberSharedContentState(key = "album_art_${targetAlbum.id}"),
                                        this@AnimatedContent
                                    )
                            )

                            Spacer(Modifier.height(18.dp))

                            Text(
                                text = targetAlbum.name,
                                color = colors.textPrimary,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = (-0.5).sp,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = targetAlbum.artist,
                                color = colors.accent,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "${albumTracks.size} TRACKS · ${formatDuration(targetAlbum.totalDurationMs)}",
                                color = colors.textMuted,
                                fontFamily = TakamuraMonoFont,
                                fontSize = 11.sp
                            )

                            Spacer(Modifier.height(18.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(colors.primaryButton)
                                        .bouncingClickable {
                                            if (albumTracks.isNotEmpty()) onPlayTracks(albumTracks, 0, false)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Rounded.PlayArrow, null, tint = colors.onPrimaryButton, modifier = Modifier.size(20.dp))
                                        Text("Play", color = colors.onPrimaryButton, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                SumiCard(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .bouncingClickable {
                                            if (albumTracks.isNotEmpty()) onPlayTracks(albumTracks, 0, true)
                                        },
                                    shape = RoundedCornerShape(12.dp),
                                    elevated = true
                                ) {
                                    Row(
                                        Modifier.fillMaxSize(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(Icons.Rounded.Shuffle, null, tint = colors.accent, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Shuffle", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }

                            Spacer(Modifier.height(16.dp))
                            HairlineDivider()
                        }
                    }

                    itemsIndexed(albumTracks, key = { _, t -> "alb_${targetAlbum.id}_${t.id}" }) { idx, track ->
                        val trackNum = if (track.trackNumber in 1..99) track.trackNumber else idx + 1
                        TrackRowItem(
                            track = track,
                            isCurrent = playback.currentTrack?.id == track.id,
                            isPlaying = playback.isPlaying && playback.currentTrack?.id == track.id,
                            indexLabel = "%02d".format(trackNum),
                            showArtwork = false,
                            showDivider = idx < albumTracks.lastIndex,
                            onClick = { onPlayTracks(albumTracks, idx, false) },
                            onMoreClick = { onTrackMore(track) },
                            onPlayNext = { onPlayNext(track) },
                            onToggleFavorite = { onToggleFavorite(track) }
                        )
                    }
                }
            }
        }
    }
}
