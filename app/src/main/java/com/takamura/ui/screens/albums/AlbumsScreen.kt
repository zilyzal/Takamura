package com.takamura.ui.screens.albums

import android.view.HapticFeedbackConstants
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontStyle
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
import com.takamura.ui.components.TactileSurface
import com.takamura.ui.components.TrackRowItem
import com.takamura.ui.components.bouncingClickable
import com.takamura.ui.theme.LocalTakamuraColors
import com.takamura.ui.theme.TakamuraDisplayFont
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
    val view = LocalView.current
    var selectedAlbum by remember { mutableStateOf<Album?>(null) }
    var backProgress by remember { mutableFloatStateOf(0f) }

    PredictiveBackHandler(enabled = selectedAlbum != null) { progress ->
        try {
            progress.collect { event ->
                backProgress = event.progress
            }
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
                            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Bottom
                    ) {
                        Column {
                            Text(
                                text = "DISCOGRAPHY",
                                color = colors.accent,
                                fontFamily = TakamuraMonoFont,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 1.4.sp
                            )
                            Text(
                                text = "Albums",
                                fontFamily = TakamuraDisplayFont,
                                fontStyle = FontStyle.Italic,
                                fontSize = 38.sp,
                                lineHeight = 40.sp,
                                color = colors.textPrimary
                            )
                        }
                        Text(
                            text = "${library.albums.size} RELEASES",
                            color = colors.textMuted,
                            fontFamily = TakamuraMonoFont,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }

                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 156.dp),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 18.dp,
                            end = 18.dp,
                            top = 4.dp,
                            bottom = bottomPadding
                        ),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        items(
                            items = library.albums,
                            key = { it.id },
                            contentType = { "album_grid_item" }
                        ) { item ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .bouncingClickable(scaleDown = 0.95f) {
                                        selectedAlbum = item
                                    }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                ) {
                                    AlbumArtImage(
                                        albumId = item.id,
                                        trackUri = item.representativeTrackUri,
                                        artworkUri = item.artworkUri,
                                        filePath = item.representativeFilePath,
                                        contentDescription = item.name,
                                        cornerRadius = 22.dp,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .border(0.65.dp, colors.specularTop, RoundedCornerShape(22.dp))
                                            .sharedElement(
                                                rememberSharedContentState(key = "album_art_${item.id}"),
                                                this@AnimatedContent
                                            )
                                    )
                                    // Subtle mono track count pill tucked in top-right
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(9.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(Color.Black.copy(alpha = 0.58f))
                                            .padding(horizontal = 7.dp, vertical = 2.5.dp)
                                    ) {
                                        Text(
                                            text = if (item.year > 0) "${item.year}" else "${item.trackCount}T",
                                            color = Color(0xFFF6F1E7),
                                            fontFamily = TakamuraMonoFont,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(9.dp))
                                Text(
                                    text = item.name,
                                    color = colors.textPrimary,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "${item.artist} · ${item.trackCount} tracks",
                                    color = colors.textSecondary,
                                    fontSize = 12.sp,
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

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val s = 1f - backProgress * 0.08f
                            scaleX = s
                            scaleY = s
                            alpha = 1f - backProgress * 0.25f
                        }
                ) {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .statusBarsPadding(),
                        contentPadding = PaddingValues(top = 10.dp, bottom = bottomPadding)
                    ) {
                        item(key = "album_detail_hero") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    TactileSurface(
                                        modifier = Modifier
                                            .size(42.dp)
                                            .bouncingClickable { selectedAlbum = null },
                                        shape = CircleShape,
                                        elevated = true
                                    ) {
                                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                                contentDescription = "Back",
                                                tint = colors.textPrimary,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }

                                    Text(
                                        text = if (targetAlbum.year > 0) "LP · ${targetAlbum.year}" else "ALBUM RELEASE",
                                        color = colors.accent,
                                        fontFamily = TakamuraMonoFont,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.4.sp
                                    )

                                    Spacer(modifier = Modifier.width(42.dp))
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                Box(
                                    modifier = Modifier
                                        .size(234.dp)
                                        .background(
                                            Brush.radialGradient(
                                                listOf(colors.accent.copy(alpha = 0.26f), Color.Transparent)
                                            ),
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    AlbumArtImage(
                                        albumId = targetAlbum.id,
                                        trackUri = targetAlbum.representativeTrackUri,
                                        artworkUri = targetAlbum.artworkUri,
                                        filePath = targetAlbum.representativeFilePath,
                                        contentDescription = targetAlbum.name,
                                        heroQuality = true,
                                        cornerRadius = 28.dp,
                                        modifier = Modifier
                                            .size(220.dp)
                                            .border(0.8.dp, colors.specularTop, RoundedCornerShape(28.dp))
                                            .sharedElement(
                                                rememberSharedContentState(key = "album_art_${targetAlbum.id}"),
                                                this@AnimatedContent
                                            )
                                    )
                                }

                                Spacer(modifier = Modifier.height(18.dp))

                                Text(
                                    text = targetAlbum.name,
                                    fontFamily = TakamuraDisplayFont,
                                    fontSize = 33.sp,
                                    lineHeight = 36.sp,
                                    color = colors.textPrimary,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = targetAlbum.artist,
                                    color = colors.accent,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "${albumTracks.size} TRACKS · ${formatDuration(targetAlbum.totalDurationMs)}",
                                    color = colors.textMuted,
                                    fontFamily = TakamuraMonoFont,
                                    fontSize = 11.sp,
                                    letterSpacing = 0.8.sp
                                )

                                Spacer(modifier = Modifier.height(18.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(colors.accent)
                                            .bouncingClickable(scaleDown = 0.94f) {
                                                if (albumTracks.isNotEmpty()) onPlayTracks(albumTracks, 0, false)
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(Icons.Rounded.PlayArrow, null, tint = colors.onAccent, modifier = Modifier.size(20.dp))
                                            Text("Play Album", color = colors.onAccent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    TactileSurface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .bouncingClickable(scaleDown = 0.94f) {
                                                if (albumTracks.isNotEmpty()) onPlayTracks(albumTracks, 0, true)
                                            },
                                        shape = RoundedCornerShape(50),
                                        elevated = true
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxSize(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.Center
                                        ) {
                                            Icon(Icons.Rounded.Shuffle, null, tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Shuffle", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(18.dp))
                            }
                        }

                        itemsIndexed(
                            items = albumTracks,
                            key = { _, t -> "alb_${targetAlbum.id}_${t.id}" }
                        ) { idx, track ->
                            val trackNum = if (track.trackNumber in 1..99) track.trackNumber else idx + 1
                            TrackRowItem(
                                track = track,
                                isCurrent = playback.currentTrack?.id == track.id,
                                isPlaying = playback.isPlaying && playback.currentTrack?.id == track.id,
                                indexLabel = "%02d".format(trackNum),
                                showArtwork = false,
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
}
