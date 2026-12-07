package com.takamura.ui.screens.library

import android.view.HapticFeedbackConstants
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.takamura.domain.model.PlaybackMetaState
import com.takamura.domain.model.Track
import com.takamura.ui.LibraryUiState
import com.takamura.ui.components.AlbumArtImage
import com.takamura.ui.components.PrismaticGlassSurface
import com.takamura.ui.components.TakamuraBottomSheet
import com.takamura.ui.components.TrackRowItem
import com.takamura.ui.theme.LocalTakamuraColors
import kotlin.coroutines.cancellation.CancellationException

private sealed interface CollectionSelection {
    data class ArtistCollection(val name: String) : CollectionSelection
    data class FolderCollection(val name: String, val path: String) : CollectionSelection
    data class PlaylistCollection(val id: Long, val name: String) : CollectionSelection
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
    var segment by remember { mutableIntStateOf(0) } // 0 = Artists, 1 = Folders, 2 = Playlists
    var activeCollection by remember { mutableStateOf<CollectionSelection?>(null) }
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var backProgress by remember { mutableFloatStateOf(0f) }

    PredictiveBackHandler(enabled = activeCollection != null) { progress ->
        try {
            progress.collect { backProgress = it.progress }
            backProgress = 0f
            activeCollection = null
        } catch (_: CancellationException) {
            backProgress = 0f
        }
    }

    AnimatedContent(
        targetState = activeCollection,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "libraryCollectionAnim",
        modifier = modifier.fillMaxSize()
    ) { sel ->
        if (sel != null) {
            val (title, subtitle, tracks) = when (sel) {
                is CollectionSelection.ArtistCollection -> {
                    val list = library.allTracks.filter { it.artist == sel.name }
                    Triple(sel.name, "Artist · ${list.size} tracks", list)
                }
                is CollectionSelection.FolderCollection -> {
                    val list = library.allTracks.filter { it.folderPath == sel.path }
                    Triple(sel.name, sel.path, list)
                }
                is CollectionSelection.PlaylistCollection -> {
                    val pl = library.playlists.firstOrNull { it.id == sel.id }
                    val idList = pl?.trackIds.orEmpty()
                    val byId = library.allTracks.associateBy { it.id }
                    val list = idList.mapNotNull { byId[it] }
                    Triple(sel.name, "Custom Playlist · ${list.size} tracks", list)
                }
            }

            CollectionDetailView(
                title = title,
                subtitle = subtitle,
                tracks = tracks,
                playback = playback,
                bottomPadding = bottomPadding,
                backProgress = backProgress,
                onBack = { activeCollection = null },
                onPlayAll = { onPlayTracks(tracks, 0, false) },
                onShuffle = { onPlayTracks(tracks, 0, true) },
                onPlayIndex = { idx -> onPlayTracks(tracks, idx, false) },
                onTrackMore = onTrackMore,
                onPlayNext = onPlayNext,
                onToggleFavorite = onToggleFavorite
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                Text(
                    text = "Library",
                    style = MaterialTheme.typography.displaySmall,
                    color = colors.textPrimary,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
                )

                // Prismatic Segmented Pill Control
                PrismaticGlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .height(46.dp),
                    shape = RoundedCornerShape(23.dp),
                    elevated = true
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val labels = listOf(
                            "Artists (${library.artists.size})",
                            "Folders (${library.folders.size})",
                            "Playlists (${library.playlists.size})"
                        )
                        labels.forEachIndexed { idx, label ->
                            val active = segment == idx
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(19.dp))
                                    .background(
                                        if (active) colors.accent.copy(alpha = 0.24f) else Color.Transparent
                                    )
                                    .clickable {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        segment = idx
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    color = if (active) colors.textPrimary else colors.textSecondary,
                                    fontSize = 12.sp,
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 10.dp, bottom = bottomPadding),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    when (segment) {
                        0 -> {
                            items(library.artists, key = { "art_${it.name}" }) { artist ->
                                val rep = artist.representativeTrack
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable {
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            activeCollection = CollectionSelection.ArtistCollection(artist.name)
                                        }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AlbumArtImage(
                                        albumId = rep?.albumId ?: 0L,
                                        trackId = rep?.id ?: 0L,
                                        trackUri = rep?.contentUri,
                                        artworkUri = artist.artworkUri,
                                        filePath = rep?.filePath.orEmpty(),
                                        contentDescription = artist.name,
                                        shape = CircleShape,
                                        modifier = Modifier.size(52.dp)
                                    )
                                    Spacer(modifier = Modifier.width(13.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = artist.name,
                                            color = colors.textPrimary,
                                            fontSize = 15.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${artist.albumCount} albums · ${artist.trackCount} songs",
                                            color = colors.textSecondary,
                                            fontSize = 12.5.sp
                                        )
                                    }
                                    Icon(Icons.Rounded.ChevronRight, null, tint = colors.textMuted, modifier = Modifier.size(20.dp))
                                }
                            }
                        }

                        1 -> {
                            items(library.folders, key = { "fld_${it.path}" }) { folder ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable {
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            activeCollection = CollectionSelection.FolderCollection(folder.name, folder.path)
                                        }
                                        .padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    PrismaticGlassSurface(
                                        modifier = Modifier.size(48.dp),
                                        shape = RoundedCornerShape(15.dp),
                                        tintColor = colors.accent
                                    ) {
                                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.Folder, null, tint = colors.accent, modifier = Modifier.size(22.dp))
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(13.dp))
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
                                            text = "${folder.path} · ${folder.trackCount} tracks",
                                            color = colors.textSecondary,
                                            fontSize = 11.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(Icons.Rounded.ChevronRight, null, tint = colors.textMuted, modifier = Modifier.size(20.dp))
                                }
                            }
                        }

                        else -> {
                            item(key = "create_playlist_cta") {
                                PrismaticGlassSurface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp, vertical = 4.dp)
                                        .clickable {
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            showCreatePlaylist = true
                                        },
                                    shape = RoundedCornerShape(22.dp),
                                    tintColor = colors.accent
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(colors.accent.copy(alpha = 0.22f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.Add, null, tint = colors.accent, modifier = Modifier.size(22.dp))
                                        }
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text("Create New Playlist", color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                            Text("Build custom offline mixes", color = colors.textSecondary, fontSize = 12.sp)
                                        }
                                    }
                                }
                            }

                            items(library.playlists, key = { "pl_${it.id}" }) { pl ->
                                val rep = pl.representativeTrack
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(18.dp))
                                        .clickable {
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            activeCollection = CollectionSelection.PlaylistCollection(pl.id, pl.name)
                                        }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    AlbumArtImage(
                                        albumId = rep?.albumId ?: 0L,
                                        trackId = rep?.id ?: 0L,
                                        trackUri = rep?.contentUri,
                                        artworkUri = rep?.artworkUri,
                                        filePath = rep?.filePath.orEmpty(),
                                        contentDescription = pl.name,
                                        cornerRadius = 15.dp,
                                        modifier = Modifier.size(50.dp)
                                    )
                                    Spacer(modifier = Modifier.width(13.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = pl.name,
                                            color = colors.textPrimary,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${pl.trackIds.size} tracks",
                                            color = colors.textSecondary,
                                            fontSize = 12.sp
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .clickable {
                                                view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                                onDeletePlaylist(pl.id)
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete playlist",
                                            tint = colors.rose,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Bespoke Frosted Glass Create-Playlist Bottom Sheet (zero stock AlertDialogs!)
    if (showCreatePlaylist) {
        var name by remember { mutableStateOf("") }
        TakamuraBottomSheet(onDismissRequest = { showCreatePlaylist = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 22.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text("Create Custom Playlist", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)

                PrismaticGlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(18.dp),
                    elevated = true
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (name.isEmpty()) {
                            Text("e.g. Midnight Drive, Gym FLAC...", color = colors.textMuted, fontSize = 15.sp)
                        }
                        BasicTextField(
                            value = name,
                            onValueChange = { name = it },
                            singleLine = true,
                            textStyle = TextStyle(color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                            cursorBrush = SolidColor(colors.accent),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .clip(RoundedCornerShape(25.dp))
                        .background(
                            Brush.horizontalGradient(listOf(colors.accent, colors.accentSecondary))
                        )
                        .clickable {
                            if (name.isNotBlank()) {
                                view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                onCreatePlaylist(name.trim())
                                showCreatePlaylist = false
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text("Create Playlist", color = colors.onAccent, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                }
                Spacer(modifier = Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun CollectionDetailView(
    title: String,
    subtitle: String,
    tracks: List<Track>,
    playback: PlaybackMetaState,
    bottomPadding: Dp,
    backProgress: Float,
    onBack: () -> Unit,
    onPlayAll: () -> Unit,
    onShuffle: () -> Unit,
    onPlayIndex: (Int) -> Unit,
    onTrackMore: (Track) -> Unit,
    onPlayNext: (Track) -> Unit,
    onToggleFavorite: (Track) -> Unit
) {
    val colors = LocalTakamuraColors.current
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
        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        item(key = "col_header") {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
            ) {
                PrismaticGlassSurface(
                    modifier = Modifier
                        .size(42.dp)
                        .clickable(onClick = onBack),
                    shape = CircleShape,
                    elevated = true
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = colors.textPrimary, modifier = Modifier.size(20.dp))
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = colors.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(subtitle, color = colors.textSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        if (tracks.isNotEmpty()) {
            item(key = "col_actions") {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .clip(RoundedCornerShape(23.dp))
                            .background(Brush.horizontalGradient(listOf(colors.accent, colors.accentSecondary)))
                            .clickable(onClick = onPlayAll),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.PlayArrow, null, tint = colors.onAccent)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Play All", color = colors.onAccent, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                    PrismaticGlassSurface(
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .clickable(onClick = onShuffle),
                        shape = RoundedCornerShape(23.dp),
                        elevated = true
                    ) {
                        Row(
                            Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Shuffle, null, tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Shuffle", color = colors.textPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (tracks.isEmpty()) {
            item(key = "col_empty") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 56.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Rounded.QueueMusic, null, tint = colors.textMuted, modifier = Modifier.size(44.dp))
                    Spacer(modifier = Modifier.height(10.dp))
                    Text("No tracks in this collection yet", color = colors.textSecondary)
                }
            }
        } else {
            itemsIndexed(tracks, key = { _, t -> "col_${t.id}" }) { idx, track ->
                TrackRowItem(
                    track = track,
                    isCurrent = playback.currentTrack?.id == track.id,
                    isPlaying = playback.isPlaying,
                    onClick = { onPlayIndex(idx) },
                    onMoreClick = { onTrackMore(track) },
                    onSwipePlayNext = { onPlayNext(track) },
                    onSwipeFavorite = { onToggleFavorite(track) }
                )
            }
        }
    }
}
