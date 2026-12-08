package com.takamura.ui.screens.library

import android.view.HapticFeedbackConstants
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.takamura.domain.model.Artist
import com.takamura.domain.model.MusicFolder
import com.takamura.domain.model.PlaybackMetaState
import com.takamura.domain.model.Playlist
import com.takamura.domain.model.Track
import com.takamura.ui.LibraryUiState
import com.takamura.ui.components.AlbumArtImage
import com.takamura.ui.components.TactileSurface
import com.takamura.ui.components.TakamuraBottomSheet
import com.takamura.ui.components.TrackRowItem
import com.takamura.ui.components.bouncingClickable
import com.takamura.ui.theme.LocalTakamuraColors
import com.takamura.ui.theme.TakamuraDisplayFont
import com.takamura.ui.theme.TakamuraMonoFont
import kotlin.coroutines.cancellation.CancellationException

private sealed interface VaultDetail {
    data class PlaylistDetail(val playlist: Playlist) : VaultDetail
    data class ArtistDetail(val artist: Artist) : VaultDetail
    data class FolderDetail(val folder: MusicFolder) : VaultDetail
}

@Composable
fun LibraryScreen(
    library: LibraryUiState,
    playback: PlaybackMetaState,
    bottomPadding: Dp,
    onPlayTracks: (List<Track>, Int, Boolean) -> Unit,
    onTrackMore: (Track) -> Unit,
    onPlayNext: (Track) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val view = LocalView.current

    var selectedSegment by remember { mutableIntStateOf(0) } // 0 Playlists, 1 Artists, 2 Folders, 3 Favorites
    var activeDetail by remember { mutableStateOf<VaultDetail?>(null) }
    var showCreatePlaylistSheet by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }
    var backProgress by remember { mutableFloatStateOf(0f) }

    val trackById = remember(library.allTracks) { library.allTracks.associateBy { it.id } }

    PredictiveBackHandler(enabled = activeDetail != null) { progress ->
        try {
            progress.collect { backProgress = it.progress }
            backProgress = 0f
            activeDetail = null
        } catch (_: CancellationException) {
            backProgress = 0f
        }
    }

    AnimatedContent(
        targetState = activeDetail,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        modifier = modifier.fillMaxSize(),
        label = "vaultDetailAnim"
    ) { detail ->
        if (detail != null) {
            val (eyebrow, title, subtitle, detailTracks) = when (detail) {
                is VaultDetail.PlaylistDetail -> {
                    val livePl = library.playlists.firstOrNull { it.id == detail.playlist.id } ?: detail.playlist
                    val list = livePl.trackIds.mapNotNull { trackById[it] }
                    Quad("PLAYLIST", livePl.name, "${list.size} curated tracks", list)
                }
                is VaultDetail.ArtistDetail -> {
                    val list = library.allTracks.filter { it.artist == detail.artist.name }
                    Quad("ARTIST", detail.artist.name, "${detail.artist.albumCount} albums · ${list.size} tracks", list)
                }
                is VaultDetail.FolderDetail -> {
                    val list = library.allTracks.filter { it.folderPath == detail.folder.path }
                    Quad("DIRECTORY", detail.folder.name, detail.folder.path, list)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .graphicsLayer {
                        val s = 1f - backProgress * 0.08f
                        scaleX = s
                        scaleY = s
                        alpha = 1f - backProgress * 0.25f
                    }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TactileSurface(
                        modifier = Modifier
                            .size(42.dp)
                            .bouncingClickable { activeDetail = null },
                        shape = CircleShape,
                        elevated = true
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = colors.textPrimary, modifier = Modifier.size(20.dp))
                        }
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = eyebrow,
                            color = colors.accent,
                            fontFamily = TakamuraMonoFont,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        )
                        Text(
                            text = title,
                            fontFamily = TakamuraDisplayFont,
                            fontSize = 30.sp,
                            lineHeight = 32.sp,
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitle,
                            color = colors.textSecondary,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (detailTracks.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clip(RoundedCornerShape(50))
                                .background(colors.accent)
                                .bouncingClickable(scaleDown = 0.94f) { onPlayTracks(detailTracks, 0, false) },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Icon(Icons.Rounded.PlayArrow, null, tint = colors.onAccent, modifier = Modifier.size(19.dp))
                                Text("Play All", color = colors.onAccent, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        TactileSurface(
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .bouncingClickable(scaleDown = 0.94f) { onPlayTracks(detailTracks, 0, true) },
                            shape = RoundedCornerShape(50),
                            elevated = true
                        ) {
                            Row(
                                Modifier.fillMaxSize(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(Icons.Rounded.Shuffle, null, tint = colors.textPrimary, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Shuffle", color = colors.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 6.dp, bottom = bottomPadding)
                ) {
                    if (detailTracks.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(40.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "This collection is empty.",
                                    fontFamily = TakamuraDisplayFont,
                                    fontStyle = FontStyle.Italic,
                                    fontSize = 24.sp,
                                    color = colors.textSecondary
                                )
                            }
                        }
                    } else {
                        itemsIndexed(detailTracks, key = { idx, t -> "vd_${idx}_${t.id}" }) { idx, track ->
                            TrackRowItem(
                                track = track,
                                isCurrent = playback.currentTrack?.id == track.id,
                                isPlaying = playback.isPlaying && playback.currentTrack?.id == track.id,
                                indexLabel = "%02d".format(idx + 1),
                                onClick = { onPlayTracks(detailTracks, idx, false) },
                                onMoreClick = { onTrackMore(track) },
                                onPlayNext = { onPlayNext(track) },
                                onToggleFavorite = { onToggleFavorite(track) }
                            )
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                // Masthead
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Text(
                            text = "COLLECTIONS",
                            color = colors.accent,
                            fontFamily = TakamuraMonoFont,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.4.sp
                        )
                        Text(
                            text = "Vault",
                            fontFamily = TakamuraDisplayFont,
                            fontStyle = FontStyle.Italic,
                            fontSize = 38.sp,
                            lineHeight = 40.sp,
                            color = colors.textPrimary
                        )
                    }

                    if (selectedSegment == 0) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(colors.accent.copy(alpha = 0.16f))
                                .border(0.7.dp, colors.accent.copy(alpha = 0.4f), RoundedCornerShape(50))
                                .bouncingClickable(scaleDown = 0.92f) { showCreatePlaylistSheet = true }
                                .padding(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                Icon(Icons.Rounded.Add, null, tint = colors.accent, modifier = Modifier.size(16.dp))
                                Text("New Playlist", color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Warm Segmented Selector
                TactileSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 4.dp)
                        .height(44.dp),
                    shape = RoundedCornerShape(22.dp),
                    elevated = true
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(3.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        listOf("Playlists", "Artists", "Folders", "Loved").forEachIndexed { idx, label ->
                            val selected = selectedSegment == idx
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(19.dp))
                                    .background(if (selected) colors.accent else Color.Transparent)
                                    .clickable {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        selectedSegment = idx
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) colors.onAccent else colors.textSecondary,
                                    fontSize = 12.2.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                when (selectedSegment) {
                    0 -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = bottomPadding),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (library.playlists.isEmpty()) {
                                item {
                                    TactileSurface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(24.dp),
                                        elevated = true
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(28.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Icon(Icons.Rounded.QueueMusic, null, tint = colors.accent, modifier = Modifier.size(36.dp))
                                            Spacer(Modifier.height(10.dp))
                                            Text(
                                                text = "Craft Your First Playlist",
                                                fontFamily = TakamuraDisplayFont,
                                                fontSize = 26.sp,
                                                color = colors.textPrimary
                                            )
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                text = "Curate moods, late-night albums, or lossless listening sets.",
                                                color = colors.textSecondary,
                                                fontSize = 13.sp
                                            )
                                        }
                                    }
                                }
                            } else {
                                items(library.playlists, key = { it.id }) { pl ->
                                    val plTracks = remember(pl.trackIds, trackById) {
                                        pl.trackIds.mapNotNull { trackById[it] }
                                    }
                                    TactileSurface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .bouncingClickable(scaleDown = 0.97f) {
                                                activeDetail = VaultDetail.PlaylistDetail(pl)
                                            },
                                        shape = RoundedCornerShape(22.dp),
                                        elevated = false
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            PlaylistMosaicThumb(tracks = plTracks, fallbackTitle = pl.name)
                                            Spacer(Modifier.width(14.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = pl.name,
                                                    color = colors.textPrimary,
                                                    fontSize = 15.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Spacer(Modifier.height(2.dp))
                                                Text(
                                                    text = "${plTracks.size} TRACKS",
                                                    color = colors.accent,
                                                    fontFamily = TakamuraMonoFont,
                                                    fontSize = 10.5.sp
                                                )
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .clip(CircleShape)
                                                    .clickable {
                                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                        onDeletePlaylist(pl.id)
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Delete playlist",
                                                    tint = colors.textMuted,
                                                    modifier = Modifier.size(19.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = bottomPadding),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(library.artists, key = { it.name }) { artist ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(20.dp))
                                        .bouncingClickable(scaleDown = 0.97f) {
                                            activeDetail = VaultDetail.ArtistDetail(artist)
                                        }
                                        .padding(horizontal = 6.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val rep = artist.representativeTrack
                                    if (rep != null) {
                                        AlbumArtImage(
                                            albumId = rep.albumId,
                                            trackId = rep.id,
                                            trackUri = rep.contentUri,
                                            artworkUri = rep.artworkUri,
                                            filePath = rep.filePath,
                                            contentDescription = artist.name,
                                            shape = CircleShape,
                                            modifier = Modifier
                                                .size(54.dp)
                                                .border(0.8.dp, colors.accent.copy(alpha = 0.35f), CircleShape)
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(54.dp)
                                                .clip(CircleShape)
                                                .background(colors.surfaceElevated),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.Person, null, tint = colors.accent)
                                        }
                                    }
                                    Spacer(Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = artist.name,
                                            color = colors.textPrimary,
                                            fontSize = 15.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = "${artist.albumCount} albums · ${artist.trackCount} tracks",
                                            color = colors.textSecondary,
                                            fontFamily = TakamuraMonoFont,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = bottomPadding),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(library.folders, key = { it.path }) { folder ->
                                TactileSurface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .bouncingClickable(scaleDown = 0.97f) {
                                            activeDetail = VaultDetail.FolderDetail(folder)
                                        },
                                    shape = RoundedCornerShape(20.dp),
                                    elevated = false
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(48.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(colors.accent.copy(alpha = 0.14f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.Folder, null, tint = colors.accent, modifier = Modifier.size(24.dp))
                                        }
                                        Spacer(Modifier.width(13.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = folder.name,
                                                color = colors.textPrimary,
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = folder.path,
                                                color = colors.textMuted,
                                                fontFamily = TakamuraMonoFont,
                                                fontSize = 10.5.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = "${folder.trackCount}",
                                            color = colors.accent,
                                            fontFamily = TakamuraMonoFont,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(top = 4.dp, bottom = bottomPadding)
                        ) {
                            if (library.favorites.isEmpty()) {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(44.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Icon(Icons.Rounded.Favorite, null, tint = colors.rose, modifier = Modifier.size(34.dp))
                                            Spacer(Modifier.height(10.dp))
                                            Text(
                                                text = "No Loved Tracks Yet",
                                                fontFamily = TakamuraDisplayFont,
                                                fontStyle = FontStyle.Italic,
                                                fontSize = 26.sp,
                                                color = colors.textPrimary
                                            )
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = "Tap the heart on any song to collect it here.",
                                                color = colors.textSecondary,
                                                fontSize = 13.sp
                                            )
                                        }
                                    }
                                }
                            } else {
                                item(key = "fav_banner") {
                                    TactileSurface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 18.dp, vertical = 6.dp)
                                            .bouncingClickable(scaleDown = 0.96f) {
                                                onPlayTracks(library.favorites, 0, true)
                                            },
                                        shape = RoundedCornerShape(22.dp),
                                        elevated = true,
                                        tintColor = colors.rose
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 16.dp, vertical = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(40.dp)
                                                        .clip(CircleShape)
                                                        .background(colors.rose.copy(alpha = 0.22f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(Icons.Rounded.Favorite, null, tint = colors.rose, modifier = Modifier.size(20.dp))
                                                }
                                                Column {
                                                    Text(
                                                        text = "Shuffle Loved Tracks",
                                                        color = colors.textPrimary,
                                                        fontSize = 15.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Text(
                                                        text = "${library.favorites.size} FAVORITES",
                                                        color = colors.rose,
                                                        fontFamily = TakamuraMonoFont,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                            Icon(Icons.Rounded.Shuffle, null, tint = colors.rose, modifier = Modifier.size(20.dp))
                                        }
                                    }
                                }
                                itemsIndexed(library.favorites, key = { _, t -> "fav_${t.id}" }) { idx, track ->
                                    TrackRowItem(
                                        track = track,
                                        isCurrent = playback.currentTrack?.id == track.id,
                                        isPlaying = playback.isPlaying && playback.currentTrack?.id == track.id,
                                        indexLabel = "%02d".format(idx + 1),
                                        onClick = { onPlayTracks(library.favorites, idx, false) },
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
    }

    if (showCreatePlaylistSheet) {
        TakamuraBottomSheet(onDismiss = { showCreatePlaylistSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 22.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "New Playlist",
                    fontFamily = TakamuraDisplayFont,
                    fontStyle = FontStyle.Italic,
                    fontSize = 30.sp,
                    color = colors.textPrimary
                )
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    placeholder = { Text("Late Night Vinyl, Roadtrip, FLAC...", color = colors.textMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.hairline,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        cursorColor = colors.accent
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(50))
                        .background(colors.accent)
                        .bouncingClickable {
                            if (newPlaylistName.isNotBlank()) {
                                onCreatePlaylist(newPlaylistName.trim())
                                newPlaylistName = ""
                                showCreatePlaylistSheet = false
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text("Create Playlist", color = colors.onAccent, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

/**
 * 2x2 Mosaic Album Cover for Playlists with 4+ tracks, or clean single cover.
 */
@Composable
private fun PlaylistMosaicThumb(
    tracks: List<Track>,
    fallbackTitle: String
) {
    val distinctArts = remember(tracks) {
        tracks.distinctBy { it.albumId }.take(4)
    }
    Box(
        modifier = Modifier
            .size(56.dp)
            .clip(RoundedCornerShape(14.dp))
    ) {
        if (distinctArts.size >= 4) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(modifier = Modifier.weight(1f)) {
                    MosaicCell(distinctArts[0], Modifier.weight(1f))
                    MosaicCell(distinctArts[1], Modifier.weight(1f))
                }
                Row(modifier = Modifier.weight(1f)) {
                    MosaicCell(distinctArts[2], Modifier.weight(1f))
                    MosaicCell(distinctArts[3], Modifier.weight(1f))
                }
            }
        } else {
            val first = distinctArts.firstOrNull()
            AlbumArtImage(
                albumId = first?.albumId ?: 0L,
                trackId = first?.id ?: 0L,
                trackUri = first?.contentUri,
                artworkUri = first?.artworkUri,
                filePath = first?.filePath ?: "",
                contentDescription = fallbackTitle,
                cornerRadius = 14.dp,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
private fun MosaicCell(track: Track, modifier: Modifier) {
    AlbumArtImage(
        albumId = track.albumId,
        trackId = track.id,
        trackUri = track.contentUri,
        artworkUri = track.artworkUri,
        filePath = track.filePath,
        contentDescription = track.title,
        cornerRadius = 0.dp,
        modifier = modifier.fillMaxSize()
    )
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
