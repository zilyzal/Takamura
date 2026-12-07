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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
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
import com.takamura.ui.components.PrismaticGlassSurface
import com.takamura.ui.components.TrackRowItem
import com.takamura.ui.theme.LocalTakamuraColors
import com.takamura.ui.theme.tabular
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

    // Android 17 Predictive Back with live spatial shrink preview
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
                            .padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Albums",
                            style = MaterialTheme.typography.displaySmall,
                            color = colors.textPrimary
                        )
                        Text(
                            text = "${library.albums.size} releases",
                            color = colors.textSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 156.dp),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = bottomPadding),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        items(
                            items = library.albums,
                            key = { it.id },
                            contentType = { "album_grid_item" }
                        ) { item ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(22.dp))
                                    .clickable {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        selectedAlbum = item
                                    }
                            ) {
                                AlbumArtImage(
                                    albumId = item.id,
                                    trackUri = item.representativeTrackUri,
                                    artworkUri = item.artworkUri,
                                    filePath = item.representativeFilePath,
                                    contentDescription = item.name,
                                    cornerRadius = 22.dp,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                        .sharedElement(
                                            rememberSharedContentState(key = "album_art_${item.id}"),
                                            this@AnimatedContent
                                        )
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = item.name,
                                    color = colors.textPrimary,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 2.dp)
                                )
                                Text(
                                    text = "${item.artist} · ${item.trackCount} songs",
                                    color = colors.textSecondary,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 2.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                val albumTracks = remember(library.allTracks, targetAlbum.id) {
                    library.allTracks
                        .filter {
                            val key = if (it.albumId > 0L) it.albumId else it.album.lowercase().hashCode().toLong()
                            key == targetAlbum.id
                        }
                        .sortedWith(compareBy({ it.trackNumber.takeIf { n -> n > 0 } ?: 999 }, { it.title.lowercase() }))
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
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomPadding),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    item(key = "album_back") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            PrismaticGlassSurface(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clickable { selectedAlbum = null },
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
                        }
                    }

                    item(key = "album_hero_stage") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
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
                                    .size(228.dp)
                                    .sharedElement(
                                        rememberSharedContentState(key = "album_art_${targetAlbum.id}"),
                                        this@AnimatedContent
                                    )
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = targetAlbum.name,
                                style = MaterialTheme.typography.headlineMedium,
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
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            val meta = buildString {
                                if (targetAlbum.year > 0) append("${targetAlbum.year} · ")
                                append("${albumTracks.size} tracks · ${formatDuration(targetAlbum.totalDurationMs)}")
                            }
                            Text(
                                text = meta,
                                color = colors.textSecondary,
                                fontSize = 12.sp,
                                style = MaterialTheme.typography.bodyMedium.tabular()
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(colors.accent, colors.accentSecondary)
                                            )
                                        )
                                        .clickable {
                                            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                            onPlayTracks(albumTracks, 0, false)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Rounded.PlayArrow, null, tint = colors.onAccent)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Play Album", color = colors.onAccent, fontWeight = FontWeight.ExtraBold)
                                    }
                                }

                                PrismaticGlassSurface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .clickable {
                                            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                            onPlayTracks(albumTracks, 0, true)
                                        },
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
                                        Text("Shuffle", color = colors.textPrimary, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        }
                    }

                    itemsIndexed(
                        items = albumTracks,
                        key = { _, t -> "alb_tr_${t.id}" },
                        contentType = { _, _ -> "album_track_row" }
                    ) { idx, track ->
                        TrackRowItem(
                            track = track,
                            isCurrent = playback.currentTrack?.id == track.id,
                            isPlaying = playback.isPlaying,
                            indexNumber = track.trackNumber.takeIf { it > 0 } ?: (idx + 1),
                            onClick = { onPlayTracks(albumTracks, idx, false) },
                            onMoreClick = { onTrackMore(track) },
                            onSwipePlayNext = { onPlayNext(track) },
                            onSwipeFavorite = { onToggleFavorite(track) }
                        )
                    }
                }
            }
        }
    }
}
