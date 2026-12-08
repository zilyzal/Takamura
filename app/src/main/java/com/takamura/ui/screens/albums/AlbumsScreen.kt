package com.takamura.ui.screens.albums

import android.view.HapticFeedbackConstants
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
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
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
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
import com.takamura.ui.components.SumiCard
import com.takamura.ui.components.TakamuraBottomSheet
import com.takamura.ui.components.TrackRowItem
import com.takamura.ui.components.bouncingClickable
import com.takamura.ui.motion.StaggeredReveal
import com.takamura.ui.motion.prismalSpecularRim
import com.takamura.ui.motion.prismalTouchRipple
import com.takamura.ui.theme.LocalReducedMotion
import com.takamura.ui.theme.LocalTakamuraColors
import com.takamura.ui.theme.TakamuraMonoFont
import kotlin.coroutines.cancellation.CancellationException

private enum class CrateSection(val label: String, val jp: String) {
    ALBUMS("Albums", "盤面"),
    ARTISTS("Artists", "奏者"),
    PLAYLISTS("Playlists", "選曲")
}

private sealed interface CrateDetail {
    data class AlbumView(val album: Album) : CrateDetail
    data class ArtistView(val artist: Artist) : CrateDetail
    data class PlaylistView(val playlistId: Long) : CrateDetail
}

/**
 * Takamura v5.0 "CRATE · 盤面" (Visual Collections Space):
 * - Unified Albums / Artists / Playlists gallery with sliding sub-pill
 * - Shared-Element Album Fly-Out into Parallax Collapsing Hero Detail
 * - 3-Column Artist Portrait Wall & 2x2 Mosaic Playlists with M3U8 Export & Rename
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun AlbumsScreen(
    library: LibraryUiState,
    playback: PlaybackMetaState,
    topPadding: Dp,
    bottomPadding: Dp,
    onPlayTracks: (List<Track>, Int, Boolean) -> Unit,
    onTrackMore: (Track, Long?) -> Unit,
    onPlayNext: (Track) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onRenamePlaylist: (Long, String) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onExportPlaylistM3u: (String, List<Track>) -> Unit
) {
    val colors = LocalTakamuraColors.current
    var activeSectionName by rememberSaveable { mutableStateOf(CrateSection.ALBUMS.name) }
    val activeSection = remember(activeSectionName) {
        CrateSection.entries.firstOrNull { it.name == activeSectionName } ?: CrateSection.ALBUMS
    }
    var detail by remember { mutableStateOf<CrateDetail?>(null) }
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
            transitionSpec = {
                fadeIn(tween(220)) togetherWith fadeOut(tween(180))
            },
            label = "crateDetailTransition"
        ) { activeDetail ->
            val detailVisibilityScope = this
            when (activeDetail) {
                null -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = topPadding)
                    ) {
                        // Crate Header + Animated Sub-Pill Switcher
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "CRATE · ${activeSection.jp}",
                                    color = colors.accent,
                                    fontFamily = TakamuraMonoFont,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.3.sp
                                )
                                Text(
                                    text = activeSection.label,
                                    color = colors.textPrimary,
                                    fontSize = 25.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.7).sp
                                )
                            }

                            if (activeSection == CrateSection.PLAYLISTS) {
                                Row(
                                    modifier = Modifier
                                        .height(38.dp)
                                        .clip(CircleShape)
                                        .background(colors.primaryButton)
                                        .bouncingClickable { showCreatePlaylistSheet = true }
                                        .padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(Icons.Rounded.Add, null, tint = colors.onPrimaryButton, modifier = Modifier.size(17.dp))
                                    Text("New", color = colors.onPrimaryButton, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Spacer(Modifier.height(6.dp))

                        CrateSubPillSwitcher(
                            selected = activeSection,
                            onSelect = { activeSectionName = it.name },
                            modifier = Modifier.padding(horizontal = 18.dp)
                        )

                        Spacer(Modifier.height(10.dp))

                        AnimatedContent(
                            targetState = activeSection,
                            transitionSpec = { fadeIn(tween(190)) togetherWith fadeOut(tween(140)) },
                            label = "crateSubTab"
                        ) { section ->
                            when (section) {
                                CrateSection.ALBUMS -> {
                                    if (library.albums.isEmpty()) {
                                        EmptyCrateState("No Albums Found", "Local albums appear here automatically.")
                                    } else {
                                        LazyVerticalGrid(
                                            columns = GridCells.Fixed(2),
                                            modifier = Modifier.fillMaxSize(),
                                            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = bottomPadding),
                                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(18.dp)
                                        ) {
                                            itemsIndexed(library.albums, key = { _, a -> a.id }) { idx, album ->
                                                StaggeredReveal(index = idx, key = "album_grid") {
                                                    Column(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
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
                                                                .clip(RoundedCornerShape(16.dp))
                                                                .prismalTouchRipple(colors.accent.copy(alpha = 0.5f))
                                                        ) {
                                                            AlbumArtImage(
                                                                albumId = album.id,
                                                                trackUri = album.representativeTrackUri,
                                                                artworkUri = album.artworkUri,
                                                                filePath = album.representativeFilePath,
                                                                contentDescription = album.name,
                                                                heroQuality = true,
                                                                cornerRadius = 16.dp,
                                                                modifier = Modifier.fillMaxSize()
                                                            )
                                                            // Track count badge
                                                            Box(
                                                                modifier = Modifier
                                                                    .align(Alignment.BottomEnd)
                                                                    .padding(8.dp)
                                                                    .clip(RoundedCornerShape(8.dp))
                                                                    .background(Color.Black.copy(alpha = 0.68f))
                                                                    .padding(horizontal = 7.dp, vertical = 3.dp)
                                                            ) {
                                                                Text(
                                                                    text = "${album.trackCount} TRK",
                                                                    color = Color.White,
                                                                    fontFamily = TakamuraMonoFont,
                                                                    fontSize = 9.sp,
                                                                    fontWeight = FontWeight.Bold
                                                                )
                                                            }
                                                        }
                                                        Spacer(Modifier.height(8.dp))
                                                        Text(
                                                            text = album.name,
                                                            color = colors.textPrimary,
                                                            fontSize = 14.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = if (album.year > 0) "${album.artist} · ${album.year}" else album.artist,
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

                                CrateSection.ARTISTS -> {
                                    if (library.artists.isEmpty()) {
                                        EmptyCrateState("No Artists Found", "Artists are indexed from your track tags.")
                                    } else {
                                        LazyVerticalGrid(
                                            columns = GridCells.Fixed(3),
                                            modifier = Modifier.fillMaxSize(),
                                            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 6.dp, bottom = bottomPadding),
                                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(18.dp)
                                        ) {
                                            itemsIndexed(library.artists, key = { _, a -> a.name }) { idx, artist ->
                                                StaggeredReveal(index = idx, key = "artist_grid") {
                                                    Column(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .bouncingClickable(scaleDown = 0.95f) {
                                                                detail = CrateDetail.ArtistView(artist)
                                                            },
                                                        horizontalAlignment = Alignment.CenterHorizontally
                                                    ) {
                                                        val rep = artist.representativeTrack
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxWidth()
                                                                .aspectRatio(1f)
                                                                .clip(CircleShape)
                                                                .border(1.1.dp, colors.hairline, CircleShape)
                                                                .padding(3.dp)
                                                        ) {
                                                            AlbumArtImage(
                                                                albumId = rep?.albumId ?: 0L,
                                                                trackId = rep?.id ?: 0L,
                                                                trackUri = rep?.contentUri,
                                                                artworkUri = artist.artworkUri,
                                                                filePath = rep?.filePath ?: "",
                                                                contentDescription = artist.name,
                                                                shape = CircleShape,
                                                                modifier = Modifier.fillMaxSize()
                                                            )
                                                        }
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
                                                            fontSize = 10.sp
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                CrateSection.PLAYLISTS -> {
                                    if (library.playlists.isEmpty()) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(28.dp),
                                            verticalArrangement = Arrangement.Center,
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Text("選曲", color = colors.accent, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                                            Spacer(Modifier.height(8.dp))
                                            Text("No Playlists Yet", color = colors.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                                            Spacer(Modifier.height(4.dp))
                                            Text("Build custom crates and export them as .m3u8 files.", color = colors.textSecondary, fontSize = 13.sp, textAlign = TextAlign.Center)
                                            Spacer(Modifier.height(16.dp))
                                            Box(
                                                modifier = Modifier
                                                    .height(44.dp)
                                                    .clip(CircleShape)
                                                    .background(colors.primaryButton)
                                                    .bouncingClickable { showCreatePlaylistSheet = true }
                                                    .padding(horizontal = 20.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text("Create First Playlist", color = colors.onPrimaryButton, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    } else {
                                        val trackById = remember(library.allTracks) { library.allTracks.associateBy { it.id } }
                                        LazyVerticalGrid(
                                            columns = GridCells.Fixed(2),
                                            modifier = Modifier.fillMaxSize(),
                                            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 4.dp, bottom = bottomPadding),
                                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                                            verticalArrangement = Arrangement.spacedBy(18.dp)
                                        ) {
                                            itemsIndexed(library.playlists, key = { _, p -> p.id }) { idx, pl ->
                                                val mosaicTracks = remember(pl.trackIds, trackById) {
                                                    pl.trackIds.mapNotNull { trackById[it] }.distinctBy { it.albumId }.take(4)
                                                }
                                                StaggeredReveal(index = idx, key = "playlist_grid") {
                                                    Column(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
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
                                                            fontWeight = FontWeight.Bold,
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
                                            }
                                            item(span = { GridItemSpan(2) }) { Spacer(Modifier.height(6.dp)) }
                                        }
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
                        topPadding = topPadding,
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
                        topPadding = topPadding,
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
                        androidx.compose.runtime.LaunchedEffect(activeDetail.playlistId) {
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
                            topPadding = topPadding,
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
private fun CrateSubPillSwitcher(
    selected: CrateSection,
    onSelect: (CrateSection) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val view = LocalView.current

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(42.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(colors.surface)
            .border(0.7.dp, colors.hairline, RoundedCornerShape(14.dp))
            .padding(3.dp)
    ) {
        val sections = CrateSection.entries
        val slotW = maxWidth / sections.size
        val idx = sections.indexOf(selected).coerceAtLeast(0)
        val slideOffset by animateDpAsState(
            targetValue = slotW * idx,
            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMedium),
            label = "crateSubSlide"
        )

        Box(
            modifier = Modifier
                .offset(x = slideOffset)
                .width(slotW)
                .fillMaxHeight()
                .clip(RoundedCornerShape(11.dp))
                .background(colors.surfaceElevated)
                .prismalSpecularRim(cornerRadius = 11.dp, borderWidth = 1.dp)
        )

        Row(modifier = Modifier.fillMaxSize()) {
            sections.forEach { sec ->
                val active = sec == selected
                val textColor by animateColorAsState(
                    targetValue = if (active) colors.textPrimary else colors.textMuted,
                    animationSpec = spring(stiffness = Spring.StiffnessMedium),
                    label = "crateTabCol_${sec.name}"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(11.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Tab
                        ) {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onSelect(sec)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "${sec.label} · ${sec.jp}",
                        color = textColor,
                        fontSize = 12.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun ParallaxAlbumDetailView(
    album: Album,
    tracks: List<Track>,
    playback: PlaybackMetaState,
    topPadding: Dp,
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
        contentPadding = PaddingValues(top = topPadding, bottom = bottomPadding)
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
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceElevated)
                            .prismalSpecularRim(cornerRadius = 22.dp, borderWidth = 1.dp)
                            .bouncingClickable(onClick = onBack),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = colors.textPrimary, modifier = Modifier.size(20.dp))
                    }
                    Text(
                        text = "${album.trackCount} TRACKS · ${formatDuration(album.totalDurationMs)}",
                        color = colors.textMuted,
                        fontFamily = TakamuraMonoFont,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(Modifier.height(14.dp))

                // Parallax Collapsing Jacket
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.72f)
                        .aspectRatio(1f)
                        .graphicsLayer {
                            if (!reducedMotion) {
                                val s = 1f - scrollParallax * 0.14f
                                scaleX = s
                                scaleY = s
                                translationY = scrollParallax * 54f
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
                        cornerRadius = 20.dp,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Spacer(Modifier.height(16.dp))

                Text(
                    text = album.name,
                    color = colors.textPrimary,
                    fontSize = 23.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (album.year > 0) "${album.artist} · ${album.year}" else album.artist,
                    color = colors.textSecondary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center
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
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.primaryButton)
                            .bouncingClickable { if (tracks.isNotEmpty()) onPlayTracks(tracks, 0, false) },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.PlayArrow, null, tint = colors.onPrimaryButton, modifier = Modifier.size(21.dp))
                            Text("Play Album", color = colors.onPrimaryButton, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.surfaceElevated)
                            .prismalSpecularRim(cornerRadius = 14.dp, borderWidth = 1.dp)
                            .bouncingClickable { if (tracks.isNotEmpty()) onPlayTracks(tracks, 0, true) },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Shuffle, null, tint = colors.textPrimary, modifier = Modifier.size(18.dp))
                            Text("Shuffle", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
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
                showDivider = idx < tracks.lastIndex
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
    topPadding: Dp,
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
        contentPadding = PaddingValues(top = topPadding, bottom = bottomPadding)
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
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceElevated)
                            .prismalSpecularRim(cornerRadius = 22.dp, borderWidth = 1.dp)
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
                    modifier = Modifier.size(124.dp)
                )
                Spacer(Modifier.height(12.dp))
                Text(artist.name, color = colors.textPrimary, fontSize = 23.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
                Text("${artist.albumCount} albums · ${tracks.size} tracks", color = colors.textMuted, fontFamily = TakamuraMonoFont, fontSize = 11.sp)
                Spacer(Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.primaryButton)
                        .bouncingClickable { if (tracks.isNotEmpty()) onPlayTracks(tracks, 0, true) },
                    contentAlignment = Alignment.Center
                ) {
                    Text("Shuffle Artist", color = colors.onPrimaryButton, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (albums.isNotEmpty()) {
            item(key = "artist_albums") {
                Spacer(Modifier.height(14.dp))
                Text(
                    text = "DISCOGRAPHY · 盤面",
                    color = colors.textMuted,
                    fontFamily = TakamuraMonoFont,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.1.sp,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(albums, key = { it.id }) { alb ->
                        Column(
                            modifier = Modifier
                                .width(126.dp)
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
                showDivider = idx < tracks.lastIndex
            )
        }
    }
}

@Composable
private fun PlaylistDetailView(
    playlist: Playlist,
    tracks: List<Track>,
    playback: PlaybackMetaState,
    topPadding: Dp,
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

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                val s = 1f - backProgress * 0.08f
                scaleX = s
                scaleY = s
                alpha = 1f - backProgress * 0.25f
            },
        contentPadding = PaddingValues(top = topPadding, bottom = bottomPadding)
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
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(colors.surfaceElevated)
                            .prismalSpecularRim(cornerRadius = 22.dp, borderWidth = 1.dp)
                            .bouncingClickable(onClick = onBack),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = colors.textPrimary, modifier = Modifier.size(20.dp))
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(colors.surfaceElevated)
                                .bouncingClickable { showRenameSheet = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.DriveFileRenameOutline, "Rename", tint = colors.textPrimary, modifier = Modifier.size(19.dp))
                        }
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(colors.surfaceElevated)
                                .bouncingClickable(onClick = onExportM3u),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.FileDownload, "Export M3U8", tint = colors.accent, modifier = Modifier.size(19.dp))
                        }
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(colors.surfaceElevated)
                                .bouncingClickable(onClick = onDelete),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, "Delete", tint = colors.shuRed, modifier = Modifier.size(19.dp))
                        }
                    }
                }

                Column {
                    Text(playlist.name, color = colors.textPrimary, fontSize = 25.sp, fontWeight = FontWeight.ExtraBold)
                    Text("${tracks.size} tracks · M3U8 export ready", color = colors.textMuted, fontFamily = TakamuraMonoFont, fontSize = 11.sp)
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.primaryButton)
                            .bouncingClickable { if (tracks.isNotEmpty()) onPlayTracks(tracks, 0, false) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Play All", color = colors.onPrimaryButton, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(colors.surfaceElevated)
                            .prismalSpecularRim(cornerRadius = 14.dp, borderWidth = 1.dp)
                            .bouncingClickable { if (tracks.isNotEmpty()) onPlayTracks(tracks, 0, true) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Shuffle", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                HairlineDivider()
            }
        }

        if (tracks.isEmpty()) {
            item(key = "pl_empty") {
                EmptyCrateState("Playlist is Empty", "Tap ••• on any track to add it here.")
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
                    showDivider = idx < tracks.lastIndex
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
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surfaceElevated)
            .border(0.7.dp, colors.hairline, RoundedCornerShape(16.dp))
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
            tracks.isNotEmpty() -> {
                val first = tracks.first()
                AlbumArtImage(
                    albumId = first.albumId,
                    trackId = first.id,
                    trackUri = first.contentUri,
                    artworkUri = first.artworkUri,
                    filePath = first.filePath,
                    contentDescription = fallbackTitle,
                    cornerRadius = 16.dp,
                    modifier = Modifier.fillMaxSize()
                )
            }
            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                listOf(colors.accent.copy(alpha = 0.22f), colors.surfaceElevated)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text("選", color = colors.accent, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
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
                shape = RoundedCornerShape(14.dp),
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
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.primaryButton)
                    .bouncingClickable {
                        if (text.isNotBlank()) onConfirm(text.trim())
                    },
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
            .padding(vertical = 48.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(title, color = colors.textPrimary, fontSize = 16.5.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(subtitle, color = colors.textSecondary, fontSize = 13.sp, textAlign = TextAlign.Center)
    }
}
