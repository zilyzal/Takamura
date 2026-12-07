package com.takamura.ui.screens.library

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.takamura.domain.model.Track
import com.takamura.ui.TakamuraUiState
import com.takamura.ui.components.AlbumArtImage
import com.takamura.ui.components.LiquidGlassSurface
import com.takamura.ui.components.TrackRowItem
import com.takamura.ui.theme.LocalTakamuraColors

private sealed interface CollectionSelection {
    data class ArtistCollection(val name: String) : CollectionSelection
    data class FolderCollection(val name: String, val path: String) : CollectionSelection
    data class PlaylistCollection(val id: Long, val name: String) : CollectionSelection
}

@Composable
fun LibraryScreen(
    uiState: TakamuraUiState,
    bottomPadding: Dp,
    onPlayTracks: (List<Track>, Int, Boolean) -> Unit,
    onTrackMore: (Track) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    var segment by remember { mutableIntStateOf(0) } // 0=Artists, 1=Folders, 2=Playlists
    var activeCollection by remember { mutableStateOf<CollectionSelection?>(null) }
    var showCreatePlaylist by remember { mutableStateOf(false) }

    BackHandler(enabled = activeCollection != null) {
        activeCollection = null
    }

    activeCollection?.let { sel ->
        val (title, tracks) = when (sel) {
            is CollectionSelection.ArtistCollection -> sel.name to uiState.allTracks.filter { it.artist == sel.name }
            is CollectionSelection.FolderCollection -> sel.name to uiState.allTracks.filter { it.folderPath == sel.path }
            is CollectionSelection.PlaylistCollection -> {
                val pl = uiState.playlists.firstOrNull { it.id == sel.id }
                val idSet = pl?.trackIds.orEmpty()
                val byId = uiState.allTracks.associateBy { it.id }
                sel.name to idSet.mapNotNull { byId[it] }
            }
        }

        CollectionDetailView(
            title = title,
            tracks = tracks,
            currentTrackId = uiState.playback.currentTrack?.id,
            isPlaying = uiState.playback.isPlaying,
            bottomPadding = bottomPadding,
            onBack = { activeCollection = null },
            onPlayAll = { onPlayTracks(tracks, 0, false) },
            onShuffle = { onPlayTracks(tracks.shuffled(), 0, true) },
            onPlayIndex = { idx -> onPlayTracks(tracks, idx, false) },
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
            text = "Library",
            color = colors.textPrimary,
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp)
        )

        // Segmented Liquid Glass Control
        LiquidGlassSurface(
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
                listOf("Artists", "Folders", "Playlists").forEachIndexed { idx, label ->
                    val active = segment == idx
                    LiquidGlassSurface(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .clickable { segment = idx },
                        shape = RoundedCornerShape(19.dp),
                        tintColor = if (active) colors.accent else null
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = label,
                                color = if (active) colors.textPrimary else colors.textSecondary,
                                fontSize = 13.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = bottomPadding),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (segment) {
                0 -> {
                    items(uiState.artists, key = { "art_${it.name}" }) { artist ->
                        LiquidGlassSurface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { activeCollection = CollectionSelection.ArtistCollection(artist.name) },
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AlbumArtImage(
                                    artworkUri = artist.artworkUri,
                                    contentDescription = artist.name,
                                    sizePx = 160,
                                    cornerRadius = 24.dp,
                                    modifier = Modifier.size(48.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = artist.name,
                                        color = colors.textPrimary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${artist.albumCount} albums · ${artist.trackCount} tracks",
                                        color = colors.textSecondary,
                                        fontSize = 12.sp
                                    )
                                }
                                Icon(Icons.Rounded.Person, null, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                1 -> {
                    items(uiState.folders, key = { "fld_${it.path}" }) { folder ->
                        LiquidGlassSurface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    activeCollection = CollectionSelection.FolderCollection(folder.name, folder.path)
                                },
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LiquidGlassSurface(
                                    modifier = Modifier.size(44.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    tintColor = colors.accent
                                ) {
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Folder, null, tint = colors.accent, modifier = Modifier.size(22.dp))
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = folder.name,
                                        color = colors.textPrimary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${folder.path} · ${folder.trackCount} tracks",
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
                else -> {
                    item(key = "create_pl") {
                        LiquidGlassSurface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showCreatePlaylist = true },
                            shape = RoundedCornerShape(20.dp),
                            tintColor = colors.accent
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Add, null, tint = colors.accent, modifier = Modifier.size(22.dp))
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("Create New Playlist", color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    items(uiState.playlists, key = { "pl_${it.id}" }) { pl ->
                        LiquidGlassSurface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    activeCollection = CollectionSelection.PlaylistCollection(pl.id, pl.name)
                                },
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AlbumArtImage(
                                    artworkUri = pl.previewArtUri,
                                    contentDescription = pl.name,
                                    sizePx = 160,
                                    cornerRadius = 14.dp,
                                    modifier = Modifier.size(48.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = pl.name,
                                        color = colors.textPrimary,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = "${pl.trackIds.size} tracks",
                                        color = colors.textSecondary,
                                        fontSize = 12.sp
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.Delete,
                                    contentDescription = "Delete playlist",
                                    tint = colors.rose,
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clickable { onDeletePlaylist(pl.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreatePlaylist) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreatePlaylist = false },
            title = { Text("New Playlist") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Playlist name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank()) onCreatePlaylist(name)
                    showCreatePlaylist = false
                }) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylist = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun CollectionDetailView(
    title: String,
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
        item(key = "col_header") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LiquidGlassSurface(
                    modifier = Modifier
                        .size(44.dp)
                        .clickable(onClick = onBack),
                    shape = CircleShape,
                    elevated = true
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = colors.textPrimary)
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        color = colors.textPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text("${tracks.size} tracks", color = colors.textSecondary, fontSize = 12.sp)
                }
            }
        }

        if (tracks.isNotEmpty()) {
            item(key = "col_actions") {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    LiquidGlassSurface(
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .clickable(onClick = onPlayAll),
                        shape = RoundedCornerShape(23.dp),
                        tintColor = colors.accent
                    ) {
                        Row(
                            Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.PlayArrow, null, tint = colors.accent)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Play All", color = colors.textPrimary, fontWeight = FontWeight.Bold)
                        }
                    }
                    LiquidGlassSurface(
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
                            Text("Shuffle", color = colors.textPrimary, fontWeight = FontWeight.SemiBold)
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
                        .padding(vertical = 48.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Rounded.QueueMusic, null, tint = colors.textSecondary, modifier = Modifier.size(42.dp))
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("No tracks in this collection", color = colors.textSecondary)
                }
            }
        } else {
            itemsIndexed(tracks, key = { _, t -> "col_${t.id}" }) { idx, track ->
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
}
