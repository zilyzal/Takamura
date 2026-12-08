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
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.VisibilityOff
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
import com.takamura.ui.components.HairlineDivider
import com.takamura.ui.components.SumiCard
import com.takamura.ui.components.TakamuraBottomSheet
import com.takamura.ui.components.TrackRowItem
import com.takamura.ui.components.bouncingClickable
import com.takamura.ui.theme.LocalTakamuraColors
import com.takamura.ui.theme.TakamuraMonoFont
import kotlin.coroutines.cancellation.CancellationException

private sealed interface LibraryDetail {
    data class PlaylistDetail(val playlist: Playlist) : LibraryDetail
    data class ArtistDetail(val artist: Artist) : LibraryDetail
    data class FolderDetail(val folder: MusicFolder) : LibraryDetail
}

@Composable
fun LibraryScreen(
    library: LibraryUiState,
    playback: PlaybackMetaState,
    bottomPadding: Dp,
    onPlayTracks: (List<Track>, Int, Boolean) -> Unit,
    onTrackMore: (Track, Long?) -> Unit,
    onPlayNext: (Track) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onRenamePlaylist: (Long, String) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onExportPlaylistM3u: (String, List<Track>) -> Unit,
    onHideFolder: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val view = LocalView.current

    var selectedSegment by androidx.compose.runtime.saveable.rememberSaveable { mutableIntStateOf(0) } // 0 Playlists, 1 Artists, 2 Folders, 3 Loved
    var activeDetail by remember { mutableStateOf<LibraryDetail?>(null) }
    var showCreateSheet by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<Playlist?>(null) }
    var textFieldValue by remember { mutableStateOf("") }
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
        label = "libraryDetailAnim"
    ) { detail ->
        if (detail != null) {
            val playlistObj = (detail as? LibraryDetail.PlaylistDetail)?.let { d ->
                library.playlists.firstOrNull { it.id == d.playlist.id } ?: d.playlist
            }
            val (tag, title, subtitle, detailTracks) = when (detail) {
                is LibraryDetail.PlaylistDetail -> {
                    val pl = playlistObj ?: detail.playlist
                    val list = pl.trackIds.mapNotNull { trackById[it] }
                    DetailMeta("PLAYLIST", pl.name, "${list.size} tracks", list)
                }
                is LibraryDetail.ArtistDetail -> {
                    val list = library.allTracks.filter { it.artist == detail.artist.name }
                    DetailMeta("ARTIST", detail.artist.name, "${detail.artist.albumCount} albums · ${list.size} tracks", list)
                }
                is LibraryDetail.FolderDetail -> {
                    val list = library.allTracks.filter { it.folderPath == detail.folder.path }
                    DetailMeta("FOLDER", detail.folder.name, detail.folder.path, list)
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
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SumiCard(
                        modifier = Modifier
                            .size(48.dp)
                            .bouncingClickable { activeDetail = null },
                        shape = CircleShape
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back to library", tint = colors.textPrimary, modifier = Modifier.size(21.dp))
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(tag, color = colors.textMuted, fontFamily = TakamuraMonoFont, fontSize = 10.sp, letterSpacing = 1.sp)
                        Text(
                            text = title,
                            color = colors.textPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(subtitle, color = colors.textSecondary, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    if (playlistObj != null) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SumiCard(
                                modifier = Modifier
                                    .size(44.dp)
                                    .bouncingClickable {
                                        textFieldValue = playlistObj.name
                                        renameTarget = playlistObj
                                    },
                                shape = CircleShape
                            ) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Rounded.Edit, "Rename playlist", tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                                }
                            }
                            if (detailTracks.isNotEmpty()) {
                                SumiCard(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .bouncingClickable { onExportPlaylistM3u(playlistObj.name, detailTracks) },
                                    shape = CircleShape
                                ) {
                                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Download, "Export M3U8", tint = colors.textSecondary, modifier = Modifier.size(19.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                if (detailTracks.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.primaryButton)
                                .bouncingClickable { onPlayTracks(detailTracks, 0, false) },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.PlayArrow, null, tint = colors.onPrimaryButton, modifier = Modifier.size(20.dp))
                                Text("Play All", color = colors.onPrimaryButton, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        SumiCard(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .bouncingClickable { onPlayTracks(detailTracks, 0, true) },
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
                }

                HairlineDivider(modifier = Modifier.padding(top = 6.dp))

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 4.dp, bottom = bottomPadding)
                ) {
                    if (detailTracks.isEmpty()) {
                        item {
                            Box(Modifier.fillMaxWidth().padding(40.dp), contentAlignment = Alignment.Center) {
                                Text("No tracks in this collection", color = colors.textMuted, fontSize = 14.sp)
                            }
                        }
                    } else {
                        itemsIndexed(detailTracks, key = { idx, t -> "ld_${idx}_${t.id}" }) { idx, track ->
                            TrackRowItem(
                                track = track,
                                isCurrent = playback.currentTrack?.id == track.id,
                                isPlaying = playback.isPlaying && playback.currentTrack?.id == track.id,
                                indexLabel = "%02d".format(idx + 1),
                                showDivider = idx < detailTracks.lastIndex,
                                onClick = { onPlayTracks(detailTracks, idx, false) },
                                onMoreClick = { onTrackMore(track, playlistObj?.id) },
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
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Library",
                            color = colors.textPrimary,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.7).sp
                        )
                        Text(
                            text = "書庫",
                            color = colors.textMuted,
                            fontSize = 12.sp,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }

                    if (selectedSegment == 0) {
                        SumiCard(
                            modifier = Modifier
                                .bouncingClickable {
                                    textFieldValue = ""
                                    showCreateSheet = true
                                },
                            shape = RoundedCornerShape(9.dp),
                            elevated = true
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Add, null, tint = colors.accent, modifier = Modifier.size(16.dp))
                                Text("New", color = colors.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                // Clean Japanese Minimalist Underline Tab Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    listOf("Playlists", "Artists", "Folders", "Loved").forEachIndexed { idx, label ->
                        val selected = selectedSegment == idx
                        Column(
                            modifier = Modifier
                                .clickable {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    selectedSegment = idx
                                }
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = label,
                                color = if (selected) colors.textPrimary else colors.textMuted,
                                fontSize = 14.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                            Spacer(Modifier.height(6.dp))
                            Box(
                                modifier = Modifier
                                    .width(24.dp)
                                    .height(2.dp)
                                    .background(if (selected) colors.accent else Color.Transparent)
                            )
                        }
                    }
                }
                HairlineDivider()

                when (selectedSegment) {
                    0 -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = bottomPadding),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (library.playlists.isEmpty()) {
                                item {
                                    SumiCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                                        Column(
                                            modifier = Modifier.fillMaxWidth().padding(28.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Icon(Icons.Rounded.QueueMusic, null, tint = colors.textMuted, modifier = Modifier.size(32.dp))
                                            Spacer(Modifier.height(10.dp))
                                            Text("No Playlists Yet", color = colors.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                            Spacer(Modifier.height(4.dp))
                                            Text("Tap \"New\" above or add songs from any track menu.", color = colors.textSecondary, fontSize = 12.5.sp)
                                        }
                                    }
                                }
                            } else {
                                items(library.playlists, key = { it.id }) { pl ->
                                    val plTracks = remember(pl.trackIds, trackById) {
                                        pl.trackIds.mapNotNull { trackById[it] }
                                    }
                                    SumiCard(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .bouncingClickable { activeDetail = LibraryDetail.PlaylistDetail(pl) },
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            PlaylistMosaicThumb(tracks = plTracks, fallbackTitle = pl.name)
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(pl.name, color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text("${plTracks.size} tracks", color = colors.textMuted, fontFamily = TakamuraMonoFont, fontSize = 11.sp)
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .size(34.dp)
                                                    .clip(CircleShape)
                                                    .clickable {
                                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                        onDeletePlaylist(pl.id)
                                                    },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Rounded.DeleteOutline, "Delete", tint = colors.textMuted, modifier = Modifier.size(18.dp))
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
                            contentPadding = PaddingValues(top = 6.dp, bottom = bottomPadding)
                        ) {
                            itemsIndexed(library.artists, key = { _, a -> a.name }) { idx, artist ->
                                Column {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                activeDetail = LibraryDetail.ArtistDetail(artist)
                                            }
                                            .padding(horizontal = 18.dp, vertical = 10.dp),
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
                                                    .size(48.dp)
                                                    .border(0.5.dp, colors.hairline, CircleShape)
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier.size(48.dp).clip(CircleShape).background(colors.surfaceElevated),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Rounded.Person, null, tint = colors.textMuted)
                                            }
                                        }
                                        Spacer(Modifier.width(13.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(artist.name, color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("${artist.albumCount} albums · ${artist.trackCount} tracks", color = colors.textMuted, fontFamily = TakamuraMonoFont, fontSize = 11.sp)
                                        }
                                    }
                                    if (idx < library.artists.lastIndex) {
                                        HairlineDivider(modifier = Modifier.padding(start = 79.dp, end = 18.dp))
                                    }
                                }
                            }
                        }
                    }

                    2 -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(top = 6.dp, bottom = bottomPadding)
                        ) {
                            itemsIndexed(library.folders, key = { _, f -> f.path }) { idx, folder ->
                                Column {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                activeDetail = LibraryDetail.FolderDetail(folder)
                                            }
                                            .padding(horizontal = 18.dp, vertical = 11.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(colors.surfaceElevated)
                                                .border(0.5.dp, colors.hairline, RoundedCornerShape(10.dp)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.Folder, null, tint = colors.accent, modifier = Modifier.size(21.dp))
                                        }
                                        Spacer(Modifier.width(13.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(folder.name, color = colors.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("${folder.trackCount} tracks · ${folder.path}", color = colors.textMuted, fontFamily = TakamuraMonoFont, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .clickable {
                                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                                    onHideFolder(folder.path)
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Rounded.VisibilityOff, "Hide folder", tint = colors.textMuted, modifier = Modifier.size(17.dp))
                                        }
                                    }
                                    if (idx < library.folders.lastIndex) {
                                        HairlineDivider(modifier = Modifier.padding(start = 75.dp, end = 18.dp))
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(top = 10.dp, bottom = bottomPadding)
                        ) {
                            if (library.favorites.isEmpty()) {
                                item {
                                    Box(Modifier.fillMaxWidth().padding(44.dp), contentAlignment = Alignment.Center) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Icon(Icons.Rounded.Favorite, null, tint = colors.shuRed, modifier = Modifier.size(28.dp))
                                            Spacer(Modifier.height(10.dp))
                                            Text("No Loved Tracks", color = colors.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                            Spacer(Modifier.height(4.dp))
                                            Text("Tap the heart icon on any track to save it here.", color = colors.textSecondary, fontSize = 12.5.sp)
                                        }
                                    }
                                }
                            } else {
                                item(key = "fav_shuffle_bar") {
                                    SumiCard(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 18.dp, vertical = 4.dp)
                                            .bouncingClickable { onPlayTracks(library.favorites, 0, true) },
                                        shape = RoundedCornerShape(12.dp),
                                        elevated = true
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                Icon(Icons.Rounded.Favorite, null, tint = colors.shuRed, modifier = Modifier.size(18.dp))
                                                Text("Shuffle Loved (${library.favorites.size})", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                            }
                                            Icon(Icons.Rounded.Shuffle, null, tint = colors.accent, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                                itemsIndexed(library.favorites, key = { _, t -> "fav_${t.id}" }) { idx, track ->
                                    TrackRowItem(
                                        track = track,
                                        isCurrent = playback.currentTrack?.id == track.id,
                                        isPlaying = playback.isPlaying && playback.currentTrack?.id == track.id,
                                        indexLabel = "%02d".format(idx + 1),
                                        showDivider = idx < library.favorites.lastIndex,
                                        onClick = { onPlayTracks(library.favorites, idx, false) },
                                        onMoreClick = { onTrackMore(track, null) },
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

    if (showCreateSheet || renameTarget != null) {
        val editing = renameTarget
        TakamuraBottomSheet(onDismiss = { showCreateSheet = false; renameTarget = null }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (editing != null) "Rename Playlist" else "New Playlist",
                    color = colors.textPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                OutlinedTextField(
                    value = textFieldValue,
                    onValueChange = { textFieldValue = it },
                    placeholder = { Text("Playlist name", color = colors.textMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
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
                        .height(46.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(colors.accent)
                        .bouncingClickable {
                            val trimmed = textFieldValue.trim()
                            if (trimmed.isNotEmpty()) {
                                if (editing != null) {
                                    onRenamePlaylist(editing.id, trimmed)
                                } else {
                                    onCreatePlaylist(trimmed)
                                }
                                showCreateSheet = false
                                renameTarget = null
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (editing != null) "Save Name" else "Create",
                        color = colors.onAccent,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

@Composable
private fun PlaylistMosaicThumb(tracks: List<Track>, fallbackTitle: String) {
    val distinctArts = remember(tracks) { tracks.distinctBy { it.albumId }.take(4) }
    Box(modifier = Modifier.size(52.dp).clip(RoundedCornerShape(9.dp))) {
        if (distinctArts.size >= 4) {
            Column(Modifier.fillMaxSize()) {
                Row(Modifier.weight(1f)) {
                    MosaicCell(distinctArts[0], Modifier.weight(1f))
                    MosaicCell(distinctArts[1], Modifier.weight(1f))
                }
                Row(Modifier.weight(1f)) {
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
                cornerRadius = 9.dp,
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

private data class DetailMeta(val tag: String, val title: String, val subtitle: String, val tracks: List<Track>)
