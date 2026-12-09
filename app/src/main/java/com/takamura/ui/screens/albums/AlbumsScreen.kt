package com.takamura.ui.screens.albums

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DriveFileRenameOutline
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.takamura.domain.model.Album
import com.takamura.domain.model.Artist
import com.takamura.domain.model.PlaybackMetaState
import com.takamura.domain.model.Playlist
import com.takamura.domain.model.Track
import com.takamura.domain.model.formatDuration
import com.takamura.ui.LibraryUiState
import com.takamura.ui.components.AlbumArtImage
import com.takamura.ui.components.HairlineDivider
import com.takamura.ui.components.TakamuraBottomSheet
import com.takamura.ui.components.TrackRowItem
import com.takamura.ui.components.bouncingClickable
import com.takamura.ui.theme.LocalReducedMotion
import com.takamura.ui.theme.LocalTakamuraColors
import com.takamura.ui.theme.TakamuraMonoFont
import com.takamura.ui.theme.TakamuraTouch
import kotlin.coroutines.cancellation.CancellationException

enum class CrateMode {
    ALBUMS,
    ARTISTS,
    PLAYLISTS
}

private sealed interface CrateDetail {
    data class AlbumView(val album: Album) : CrateDetail
    data class ArtistView(val artist: Artist) : CrateDetail
    data class PlaylistView(val playlistId: Long) : CrateDetail
}

private data class SmartMixItem(
    val key: String,
    val title: String,
    val jpLabel: String,
    val tracks: List<Track>
)

/**
 * Takamura v8.0 "SHINRA · 森羅" Direct Visual Collections (Albums / Artists / Playlists):
 * - Zero double-nested tab bars; fluid heights everywhere; shared-element Album fly-out into Parallax Hero
 * - 8 dynamic offline Smart Mixes (incl. Decade Mixes), .m3u8 import, responsive Artist grid, 2/3/4 collage art
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun AlbumsScreen(
    mode: CrateMode,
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
    onImportPlaylistM3u: (() -> Unit)? = null
) {
    val colors = LocalTakamuraColors.current
    var detail by remember(mode) { mutableStateOf<CrateDetail?>(null) }
    var showCreatePlaylistSheet by remember { mutableStateOf(false) }
    var backProgress by remember { mutableFloatStateOf(0f) }

    PredictiveBackHandler(enabled = detail != null) { progress ->
        try {
            progress.collect { backProgress = it.progress }
            backProgress = 0f
            detail = null
        } catch (_: CancellationException) {
            backProgress = 0f
        }
    }

    SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
        AnimatedContent(
            targetState = detail,
            transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
            label = "crateDetailTransition"
        ) { activeDetail ->
            val detailVisibilityScope = this
            when (activeDetail) {
                null -> {
                    when (mode) {
                        CrateMode.ALBUMS -> {
                            if (library.albums.isEmpty()) {
                                EmptyCrateState("No Albums Found", "Local albums appear here automatically.")
                            } else {
                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(2),
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = bottomPadding),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(18.dp)
                                ) {
                                    items(library.albums, key = { it.id }) { album ->
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .animateItem()
                                                .bouncingClickable(scaleDown = 0.96f) {
                                                    detail = CrateDetail.AlbumView(album)
                                                }
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .aspectRatio(1f)
                                                    .sharedElement(
                                                        sharedContentState = rememberSharedContentState(key = "album_art_${album.id}"),
                                                        animatedVisibilityScope = detailVisibilityScope
                                                    )
                                            ) {
                                                AlbumArtImage(
                                                    albumId = album.id,
                                                    trackUri = album.representativeTrackUri,
                                                    artworkUri = album.artworkUri,
                                                    filePath = album.representativeFilePath,
                                                    contentDescription = album.name,
                                                    heroQuality = true,
                                                    cornerRadius = 14.dp,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                            Spacer(Modifier.height(8.dp))
                                            Text(
                                                text = album.name,
                                                color = colors.textPrimary,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = album.artist,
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

                        CrateMode.ARTISTS -> {
                            if (library.artists.isEmpty()) {
                                EmptyCrateState("No Artists Found", "Artists are indexed from your track tags.")
                            } else {
                                LazyVerticalGrid(
                                    columns = GridCells.Adaptive(minSize = 108.dp),
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = bottomPadding),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(18.dp)
                                ) {
                                    items(library.artists, key = { it.name }) { artist ->
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .animateItem()
                                                .bouncingClickable(scaleDown = 0.95f) {
                                                    detail = CrateDetail.ArtistView(artist)
                                                },
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            val rep = artist.representativeTrack
                                            AlbumArtImage(
                                                albumId = rep?.albumId ?: 0L,
                                                trackId = rep?.id ?: 0L,
                                                trackUri = rep?.contentUri,
                                                artworkUri = artist.artworkUri,
                                                filePath = rep?.filePath ?: "",
                                                contentDescription = artist.name,
                                                shape = CircleShape,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .aspectRatio(1f)
                                            )
                                            Spacer(Modifier.height(7.dp))
                                            Text(
                                                text = artist.name,
                                                color = colors.textPrimary,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                textAlign = TextAlign.Center
                                            )
                                            Text(
                                                text = "${artist.trackCount} tracks",
                                                color = colors.textMuted,
                                                fontFamily = TakamuraMonoFont,
                                                fontSize = 10.sp,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        CrateMode.PLAYLISTS -> {
                            val smartCrates = remember(
                                library.mostPlayed,
                                library.forgottenGems,
                                library.recentlyPlayed,
                                library.losslessTracks,
                                library.hiResVault,
                                library.shortBursts,
                                library.longJourneys,
                                library.decadeMixes
                            ) {
                                buildList {
                                    if (library.mostPlayed.isNotEmpty()) {
                                        add(SmartMixItem("most_played", "Most Played", "最多", library.mostPlayed))
                                    }
                                    if (library.forgottenGems.isNotEmpty()) {
                                        add(SmartMixItem("forgotten_gems", "Forgotten Gems", "未聴", library.forgottenGems))
                                    }
                                    if (library.recentlyPlayed.isNotEmpty()) {
                                        add(SmartMixItem("recently_played", "Recently Played", "履歴", library.recentlyPlayed))
                                    }
                                    if (library.losslessTracks.isNotEmpty()) {
                                        add(SmartMixItem("lossless_hires", "Lossless Hi-Res", "高音質", library.losslessTracks))
                                    }
                                    if (library.hiResVault.isNotEmpty()) {
                                        add(SmartMixItem("hires_vault", "Hi-Res Vault", "精選", library.hiResVault))
                                    }
                                    if (library.shortBursts.isNotEmpty()) {
                                        add(SmartMixItem("short_bursts", "Short Bursts", "短編", library.shortBursts))
                                    }
                                    if (library.longJourneys.isNotEmpty()) {
                                        add(SmartMixItem("long_journeys", "Long Journeys", "長編", library.longJourneys))
                                    }
                                    library.decadeMixes.forEach { (decade, tracks) ->
                                        if (tracks.isNotEmpty()) {
                                            add(SmartMixItem("decade_$decade", "$decade Mix", "年代", tracks))
                                        }
                                    }
                                }
                            }

                            Column(modifier = Modifier.fillMaxSize()) {
                                if (smartCrates.isNotEmpty()) {
                                    LazyRow(
                                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        items(smartCrates, key = { it.key }) { mix ->
                                            Row(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(14.dp))
                                                    .background(colors.surface)
                                                    .border(0.7.dp, colors.hairline, RoundedCornerShape(14.dp))
                                                    .bouncingClickable(scaleDown = 0.95f) {
                                                        onPlayTracks(mix.tracks, 0, false)
                                                    }
                                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(30.dp)
                                                        .clip(CircleShape)
                                                        .background(colors.accent.copy(alpha = 0.14f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(Icons.Rounded.PlayArrow, null, tint = colors.accent, modifier = Modifier.size(18.dp))
                                                }
                                                Column {
                                                    Text(
                                                        text = mix.title,
                                                        color = colors.textPrimary,
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                    Text(
                                                        text = "${mix.jpLabel} · ${mix.tracks.size} tracks",
                                                        color = colors.textMuted,
                                                        fontFamily = TakamuraMonoFont,
                                                        fontSize = 10.sp,
                                                        maxLines = 1,
                                                        softWrap = false
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 18.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${library.playlists.size} playlists",
                                        color = colors.textMuted,
                                        fontFamily = TakamuraMonoFont,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )

                                    if (onImportPlaylistM3u != null) {
                                        Row(
                                            modifier = Modifier
                                                .heightIn(min = 42.dp)
                                                .clip(CircleShape)
                                                .background(colors.surface)
                                                .border(0.7.dp, colors.hairline, CircleShape)
                                                .bouncingClickable(scaleDown = 0.94f, onClick = onImportPlaylistM3u)
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(Icons.Rounded.FileOpen, "Import M3U", tint = colors.accent, modifier = Modifier.size(15.dp))
                                            Text(
                                                text = "Import .m3u",
                                                color = colors.textPrimary,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier
                                            .heightIn(min = 42.dp)
                                            .clip(CircleShape)
                                            .background(colors.primaryButton)
                                            .bouncingClickable(scaleDown = 0.94f) { showCreatePlaylistSheet = true }
                                            .padding(horizontal = 13.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(Icons.Rounded.Add, null, tint = colors.onPrimaryButton, modifier = Modifier.size(16.dp))
                                        Text(
                                            text = "New Playlist",
                                            color = colors.onPrimaryButton,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }

                                if (library.playlists.isEmpty()) {
                                    EmptyCrateState("No Playlists Yet", "Tap New Playlist above or long-press tracks to build a playlist.")
                                } else {
                                    val trackById = remember(library.allTracks) { library.allTracks.associateBy { it.id } }
                                    LazyVerticalGrid(
                                        columns = GridCells.Fixed(2),
                                        modifier = Modifier.fillMaxSize(),
                                        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = bottomPadding),
                                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(18.dp)
                                    ) {
                                        items(library.playlists, key = { it.id }) { pl ->
                                            val mosaicTracks = remember(pl.trackIds, trackById) {
                                                pl.trackIds.mapNotNull { trackById[it] }.distinctBy { it.albumId }.take(4)
                                            }
                                            Column(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .animateItem()
                                                    .bouncingClickable(scaleDown = 0.96f) {
                                                        detail = CrateDetail.PlaylistView(pl.id)
                                                    }
                                            ) {
                                                PlaylistMosaicArt(
                                                    tracks = mosaicTracks,
                                                    fallbackTitle = pl.name,
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .aspectRatio(1f)
                                                )
                                                Spacer(Modifier.height(8.dp))
                                                Text(
                                                    text = pl.name,
                                                    color = colors.textPrimary,
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = "${pl.trackIds.size} tracks",
                                                    color = colors.textMuted,
                                                    fontFamily = TakamuraMonoFont,
                                                    fontSize = 11.sp
                                                )
                                            }
                                        }
                                        item(span = { GridItemSpan(2) }) { Spacer(Modifier.height(6.dp)) }
                                    }
                                }
                            }
                        }
                    }
                }

                is CrateDetail.AlbumView -> {
                    val album = activeDetail.album
                    val tracks = remember(album.id, library.allTracks) {
                        library.allTracks
                            .filter { it.albumId == album.id }
                            .sortedWith(compareBy({ it.trackNumber }, { it.title.lowercase() }))
                    }
                    ParallaxAlbumDetailView(
                        album = album,
                        tracks = tracks,
                        playback = playback,
                        bottomPadding = bottomPadding,
                        backProgress = backProgress,
                        sharedArtModifier = Modifier.sharedElement(
                            sharedContentState = rememberSharedContentState(key = "album_art_${album.id}"),
                            animatedVisibilityScope = detailVisibilityScope
                        ),
                        onBack = { detail = null },
                        onPlayTracks = onPlayTracks,
                        onTrackMore = { onTrackMore(it, null) },
                        onPlayNext = onPlayNext,
                        onToggleFavorite = onToggleFavorite
                    )
                }

                is CrateDetail.ArtistView -> {
                    val artist = activeDetail.artist
                    val artistTracks = remember(artist.name, library.allTracks) {
                        library.allTracks.filter { it.artist.equals(artist.name, ignoreCase = true) }
                    }
                    val artistAlbums = remember(artist.name, library.albums) {
                        library.albums.filter { it.artist.equals(artist.name, ignoreCase = true) }
                    }
                    ArtistDetailView(
                        artist = artist,
                        albums = artistAlbums,
                        tracks = artistTracks,
                        playback = playback,
                        bottomPadding = bottomPadding,
                        backProgress = backProgress,
                        onBack = { detail = null },
                        onOpenAlbum = { detail = CrateDetail.AlbumView(it) },
                        onPlayTracks = onPlayTracks,
                        onTrackMore = { onTrackMore(it, null) },
                        onPlayNext = onPlayNext,
                        onToggleFavorite = onToggleFavorite
                    )
                }

                is CrateDetail.PlaylistView -> {
                    val playlist = library.playlists.firstOrNull { it.id == activeDetail.playlistId }
                    if (playlist == null) {
                        LaunchedEffect(activeDetail.playlistId) {
                            detail = null
                        }
                    } else {
                        val trackById = remember(library.allTracks) { library.allTracks.associateBy { it.id } }
                        val playlistTracks = remember(playlist.trackIds, trackById) {
                            playlist.trackIds.mapNotNull { trackById[it] }
                        }
                        PlaylistDetailView(
                            playlist = playlist,
                            tracks = playlistTracks,
                            playback = playback,
                            bottomPadding = bottomPadding,
                            backProgress = backProgress,
                            onBack = { detail = null },
                            onPlayTracks = onPlayTracks,
                            onTrackMore = { onTrackMore(it, playlist.id) },
                            onPlayNext = onPlayNext,
                            onToggleFavorite = onToggleFavorite,
                            onRename = { newName -> onRenamePlaylist(playlist.id, newName) },
                            onDelete = {
                                onDeletePlaylist(playlist.id)
                                detail = null
                            },
                            onExportM3u = { onExportPlaylistM3u(playlist.name, playlistTracks) }
                        )
                    }
                }
            }
        }
    }

    if (showCreatePlaylistSheet) {
        PlaylistNameSheet(
            title = "New Playlist",
            initialName = "",
            confirmLabel = "Create",
            onDismiss = { showCreatePlaylistSheet = false },
            onConfirm = { name ->
                onCreatePlaylist(name)
                showCreatePlaylistSheet = false
            }
        )
    }
}

@Composable
private fun ParallaxAlbumDetailView(
    album: Album,
    tracks: List<Track>,
    playback: PlaybackMetaState,
    bottomPadding: Dp,
    backProgress: Float,
    sharedArtModifier: Modifier,
    onBack: () -> Unit,
    onPlayTracks: (List<Track>, Int, Boolean) -> Unit,
    onTrackMore: (Track) -> Unit,
    onPlayNext: (Track) -> Unit,
    onToggleFavorite: (Track) -> Unit
) {
    val colors = LocalTakamuraColors.current
    val reducedMotion = LocalReducedMotion.current
    val listState = rememberLazyListState()

    val scrollParallax by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex == 0) {
                (listState.firstVisibleItemScrollOffset / 520f).coerceIn(0f, 1f)
            } else {
                1f
            }
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val s = 1f - backProgress * 0.08f
                scaleX = s
                scaleY = s
                alpha = 1f - backProgress * 0.25f
            },
        contentPadding = PaddingValues(top = 8.dp, bottom = bottomPadding)
    ) {
        item(key = "album_parallax_hero") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(TakamuraTouch.min)
                            .clip(CircleShape)
                            .background(colors.surfaceElevated)
                            .bouncingClickable(onClick = onBack),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = colors.textPrimary, modifier = Modifier.size(20.dp))
                    }
                    Text(
                        text = "${album.trackCount} tracks · ${formatDuration(album.totalDurationMs)}",
                        color = colors.textMuted,
                        fontFamily = TakamuraMonoFont,
                        fontSize = 11.sp
                    )
                }

                Spacer(Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.68f)
                        .aspectRatio(1f)
                        .graphicsLayer {
                            if (!reducedMotion) {
                                val s = 1f - scrollParallax * 0.14f
                                scaleX = s
                                scaleY = s
                                translationY = scrollParallax * 50f
                                alpha = 1f - scrollParallax * 0.45f
                            }
                        }
                        .then(sharedArtModifier)
                ) {
                    AlbumArtImage(
                        albumId = album.id,
                        trackUri = album.representativeTrackUri,
                        artworkUri = album.artworkUri,
                        filePath = album.representativeFilePath,
                        contentDescription = album.name,
                        heroQuality = true,
                        cornerRadius = 18.dp,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    text = album.name,
                    color = colors.textPrimary,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = if (album.year > 0) "${album.artist} · ${album.year}" else album.artist,
                    color = colors.textSecondary,
                    fontSize = 13.5.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.primaryButton)
                            .bouncingClickable { if (tracks.isNotEmpty()) onPlayTracks(tracks, 0, false) }
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.PlayArrow, null, tint = colors.onPrimaryButton, modifier = Modifier.size(20.dp))
                            Text("Play", color = colors.onPrimaryButton, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surfaceElevated)
                            .bouncingClickable { if (tracks.isNotEmpty()) onPlayTracks(tracks, 0, true) }
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Shuffle, null, tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                            Text("Shuffle", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                HairlineDivider()
            }
        }

        itemsIndexed(tracks, key = { idx, t -> "alb_t_${idx}_${t.id}" }) { idx, track ->
            val trackNum = if (track.trackNumber > 0) "%02d".format(track.trackNumber % 1000) else "%02d".format(idx + 1)
            TrackRowItem(
                track = track,
                isCurrent = playback.currentTrack?.id == track.id,
                isPlaying = playback.isPlaying,
                indexLabel = trackNum,
                showArtwork = false,
                onClick = { onPlayTracks(tracks, idx, false) },
                onMoreClick = { onTrackMore(track) },
                onPlayNext = { onPlayNext(track) },
                onToggleFavorite = { onToggleFavorite(track) },
                showDivider = idx < tracks.lastIndex,
                modifier = Modifier.animateItem()
            )
        }
    }
}

@Composable
private fun ArtistDetailView(
    artist: Artist,
    albums: List<Album>,
    tracks: List<Track>,
    playback: PlaybackMetaState,
    bottomPadding: Dp,
    backProgress: Float,
    onBack: () -> Unit,
    onOpenAlbum: (Album) -> Unit,
    onPlayTracks: (List<Track>, Int, Boolean) -> Unit,
    onTrackMore: (Track) -> Unit,
    onPlayNext: (Track) -> Unit,
    onToggleFavorite: (Track) -> Unit
) {
    val colors = LocalTakamuraColors.current
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val s = 1f - backProgress * 0.08f
                scaleX = s
                scaleY = s
                alpha = 1f - backProgress * 0.25f
            },
        contentPadding = PaddingValues(top = 8.dp, bottom = bottomPadding)
    ) {
        item(key = "artist_header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(TakamuraTouch.min)
                            .clip(CircleShape)
                            .background(colors.surfaceElevated)
                            .bouncingClickable(onClick = onBack),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = colors.textPrimary, modifier = Modifier.size(20.dp))
                    }
                }
                val rep = artist.representativeTrack
                AlbumArtImage(
                    albumId = rep?.albumId ?: 0L,
                    trackId = rep?.id ?: 0L,
                    trackUri = rep?.contentUri,
                    artworkUri = artist.artworkUri,
                    filePath = rep?.filePath ?: "",
                    contentDescription = artist.name,
                    heroQuality = true,
                    shape = CircleShape,
                    modifier = Modifier.size(116.dp)
                )
                Spacer(Modifier.height(12.dp))
                Text(artist.name, color = colors.textPrimary, fontSize = 21.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Text("${artist.albumCount} albums · ${tracks.size} tracks", color = colors.textMuted, fontFamily = TakamuraMonoFont, fontSize = 11.sp)
                Spacer(Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.primaryButton)
                        .bouncingClickable { if (tracks.isNotEmpty()) onPlayTracks(tracks, 0, true) }
                        .padding(vertical = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Shuffle Artist", color = colors.onPrimaryButton, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                }
            }
        }

        if (albums.isNotEmpty()) {
            item(key = "artist_albums") {
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "ALBUMS",
                    color = colors.textMuted,
                    fontFamily = TakamuraMonoFont,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(albums, key = { it.id }) { alb ->
                        Column(
                            modifier = Modifier
                                .width(120.dp)
                                .bouncingClickable(scaleDown = 0.96f) { onOpenAlbum(alb) }
                        ) {
                            AlbumArtImage(
                                albumId = alb.id,
                                trackUri = alb.representativeTrackUri,
                                artworkUri = alb.artworkUri,
                                filePath = alb.representativeFilePath,
                                contentDescription = alb.name,
                                cornerRadius = 12.dp,
                                modifier = Modifier.fillMaxWidth().aspectRatio(1f)
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(alb.name, color = colors.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }

        itemsIndexed(tracks, key = { idx, t -> "art_t_${idx}_${t.id}" }) { idx, track ->
            TrackRowItem(
                track = track,
                isCurrent = playback.currentTrack?.id == track.id,
                isPlaying = playback.isPlaying,
                onClick = { onPlayTracks(tracks, idx, false) },
                onMoreClick = { onTrackMore(track) },
                onPlayNext = { onPlayNext(track) },
                onToggleFavorite = { onToggleFavorite(track) },
                showDivider = idx < tracks.lastIndex,
                modifier = Modifier.animateItem()
            )
        }
    }
}

@Composable
private fun PlaylistDetailView(
    playlist: Playlist,
    tracks: List<Track>,
    playback: PlaybackMetaState,
    bottomPadding: Dp,
    backProgress: Float,
    onBack: () -> Unit,
    onPlayTracks: (List<Track>, Int, Boolean) -> Unit,
    onTrackMore: (Track) -> Unit,
    onPlayNext: (Track) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onRename: (String) -> Unit,
    onDelete: () -> Unit,
    onExportM3u: () -> Unit
) {
    val colors = LocalTakamuraColors.current
    var showRenameSheet by remember { mutableStateOf(false) }
    var showDeleteConfirmSheet by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val s = 1f - backProgress * 0.08f
                scaleX = s
                scaleY = s
                alpha = 1f - backProgress * 0.25f
            },
        contentPadding = PaddingValues(top = 8.dp, bottom = bottomPadding)
    ) {
        item(key = "pl_header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(TakamuraTouch.min)
                            .clip(CircleShape)
                            .background(colors.surfaceElevated)
                            .bouncingClickable(onClick = onBack),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = colors.textPrimary, modifier = Modifier.size(20.dp))
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(colors.surfaceElevated)
                                .bouncingClickable { showRenameSheet = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.DriveFileRenameOutline, "Rename", tint = colors.textPrimary, modifier = Modifier.size(19.dp))
                        }
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(colors.surfaceElevated)
                                .bouncingClickable(onClick = onExportM3u),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.FileDownload, "Export M3U8", tint = colors.accent, modifier = Modifier.size(19.dp))
                        }
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(colors.surfaceElevated)
                                .bouncingClickable { showDeleteConfirmSheet = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, "Delete", tint = colors.shuRed, modifier = Modifier.size(19.dp))
                        }
                    }
                }

                Column {
                    Text(playlist.name, color = colors.textPrimary, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                    Text("${tracks.size} tracks", color = colors.textMuted, fontFamily = TakamuraMonoFont, fontSize = 11.sp)
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.primaryButton)
                            .bouncingClickable { if (tracks.isNotEmpty()) onPlayTracks(tracks, 0, false) }
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Play All", color = colors.onPrimaryButton, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surfaceElevated)
                            .bouncingClickable { if (tracks.isNotEmpty()) onPlayTracks(tracks, 0, true) }
                            .padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Shuffle", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                    }
                }
                HairlineDivider()
            }
        }

        if (tracks.isEmpty()) {
            item(key = "pl_empty") {
                EmptyCrateState("Playlist is Empty", "Tap ••• on any track or long-press tracks to add them here.")
            }
        } else {
            itemsIndexed(tracks, key = { idx, t -> "pl_t_${idx}_${t.id}" }) { idx, track ->
                TrackRowItem(
                    track = track,
                    isCurrent = playback.currentTrack?.id == track.id,
                    isPlaying = playback.isPlaying,
                    onClick = { onPlayTracks(tracks, idx, false) },
                    onMoreClick = { onTrackMore(track) },
                    onPlayNext = { onPlayNext(track) },
                    onToggleFavorite = { onToggleFavorite(track) },
                    showDivider = idx < tracks.lastIndex,
                    modifier = Modifier.animateItem()
                )
            }
        }
    }

    if (showRenameSheet) {
        PlaylistNameSheet(
            title = "Rename Playlist",
            initialName = playlist.name,
            confirmLabel = "Save",
            onDismiss = { showRenameSheet = false },
            onConfirm = { newName ->
                onRename(newName)
                showRenameSheet = false
            }
        )
    }

    if (showDeleteConfirmSheet) {
        TakamuraBottomSheet(onDismiss = { showDeleteConfirmSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Delete Playlist?",
                        color = colors.textPrimary,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "\"${playlist.name}\" will be removed from your playlists. Your local audio files will remain untouched.",
                        color = colors.textSecondary,
                        fontSize = 13.5.sp
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surfaceElevated)
                            .bouncingClickable { showDeleteConfirmSheet = false }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Cancel",
                            color = colors.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.shuRed)
                            .bouncingClickable {
                                showDeleteConfirmSheet = false
                                onDelete()
                            }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Delete",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
        }
    }
}

@Composable
private fun PlaylistMosaicArt(
    tracks: List<Track>,
    fallbackTitle: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surfaceElevated)
            .border(0.7.dp, colors.hairline, RoundedCornerShape(14.dp))
    ) {
        when {
            tracks.size >= 4 -> {
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        MosaicCell(tracks[0], Modifier.weight(1f).fillMaxHeight())
                        MosaicCell(tracks[1], Modifier.weight(1f).fillMaxHeight())
                    }
                    Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        MosaicCell(tracks[2], Modifier.weight(1f).fillMaxHeight())
                        MosaicCell(tracks[3], Modifier.weight(1f).fillMaxHeight())
                    }
                }
            }
            tracks.size == 3 -> {
                Row(modifier = Modifier.fillMaxSize()) {
                    MosaicCell(tracks[0], Modifier.weight(1f).fillMaxHeight())
                    Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        MosaicCell(tracks[1], Modifier.weight(1f).fillMaxWidth())
                        MosaicCell(tracks[2], Modifier.weight(1f).fillMaxWidth())
                    }
                }
            }
            tracks.size == 2 -> {
                Row(modifier = Modifier.fillMaxSize()) {
                    MosaicCell(tracks[0], Modifier.weight(1f).fillMaxHeight())
                    MosaicCell(tracks[1], Modifier.weight(1f).fillMaxHeight())
                }
            }
            tracks.isNotEmpty() -> {
                val first = tracks.first()
                AlbumArtImage(
                    albumId = first.albumId,
                    trackId = first.id,
                    trackUri = first.contentUri,
                    artworkUri = first.artworkUri,
                    filePath = first.filePath,
                    contentDescription = fallbackTitle,
                    cornerRadius = 14.dp,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.linearGradient(listOf(colors.accent.copy(alpha = 0.16f), colors.surfaceElevated))),
                    contentAlignment = Alignment.Center
                ) {
                    Text("選", color = colors.accent, fontSize = 28.sp, fontWeight = FontWeight.Bold)
                }
            }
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
        shape = RoundedCornerShape(0.dp),
        modifier = modifier
    )
}

@Composable
private fun PlaylistNameSheet(
    title: String,
    initialName: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    val colors = LocalTakamuraColors.current
    var text by remember(initialName) { mutableStateOf(initialName) }

    TakamuraBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(title, color = colors.textPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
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
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.primaryButton)
                    .bouncingClickable {
                        if (text.isNotBlank()) onConfirm(text.trim())
                    }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(confirmLabel, color = colors.onPrimaryButton, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun EmptyCrateState(title: String, subtitle: String) {
    val colors = LocalTakamuraColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 56.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, color = colors.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        Text(subtitle, color = colors.textSecondary, fontSize = 13.sp, textAlign = TextAlign.Center)
    }
}
