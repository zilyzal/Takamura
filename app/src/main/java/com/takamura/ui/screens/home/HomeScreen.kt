package com.takamura.ui.screens.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.takamura.domain.model.Album
import com.takamura.domain.model.PlaybackMetaState
import com.takamura.domain.model.Track
import com.takamura.ui.LibraryUiState
import com.takamura.ui.components.AlbumArtImage
import com.takamura.ui.components.HairlineDivider
import com.takamura.ui.components.SumiCard
import com.takamura.ui.components.TrackRowItem
import com.takamura.ui.components.bouncingClickable
import com.takamura.ui.theme.LocalTakamuraColors
import com.takamura.ui.theme.TakamuraMonoFont

private data class ObiSmartMix(
    val id: String,
    val title: String,
    val jpLabel: String,
    val accent: Color,
    val tracks: List<Track>
)

@Composable
fun HomeScreen(
    library: LibraryUiState,
    playback: PlaybackMetaState,
    bottomPadding: Dp,
    onShuffleAll: () -> Unit,
    onPlayTrackList: (List<Track>, Int, Boolean) -> Unit,
    onTrackMore: (Track) -> Unit,
    onPlayNext: (Track) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current

    val smartMixes = remember(
        library.mostPlayed,
        library.losslessTracks,
        library.favorites,
        library.forgottenGems,
        library.freshlyAdded,
        colors.accent,
        colors.emerald,
        colors.shuRed,
        colors.amber
    ) {
        buildList {
            if (library.mostPlayed.isNotEmpty()) {
                add(ObiSmartMix("top", "Heavy Rotation", "頻聴", colors.accent, library.mostPlayed))
            }
            if (library.losslessTracks.isNotEmpty()) {
                add(ObiSmartMix("lossless", "Lossless Vault", "無損失", colors.emerald, library.losslessTracks))
            }
            if (library.favorites.isNotEmpty()) {
                add(ObiSmartMix("loved", "Loved Tracks", "喜愛", colors.shuRed, library.favorites))
            }
            if (library.forgottenGems.isNotEmpty()) {
                add(ObiSmartMix("unplayed", "Unplayed Gems", "未聴", colors.amber, library.forgottenGems))
            }
            if (library.freshlyAdded.isNotEmpty()) {
                add(ObiSmartMix("fresh", "Recently Added", "新着", colors.textPrimary, library.freshlyAdded))
            }
        }
    }

    val quickTiles = remember(library.recentlyPlayed, library.forYouPicks) {
        (library.recentlyPlayed + library.forYouPicks).distinctBy { it.id }.take(4)
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(top = 12.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // 1. Minimalist Japanese Architectural Header
        item(key = "sumi_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Text(
                            text = "Takamura",
                            color = colors.textPrimary,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-0.7).sp
                        )
                        // Iconic Japanese Vermilion / Accent Hanko Dot
                        Box(
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(7.dp)
                                .clip(CircleShape)
                                .background(colors.accent)
                        )
                    }
                    val sub = if (library.allTracks.isNotEmpty()) {
                        "音楽 · ${library.allTracks.size} tracks · ${library.albums.size} albums"
                    } else {
                        "音楽 · OFFLINE AUDIO"
                    }
                    Text(
                        text = sub,
                        color = colors.textMuted,
                        fontFamily = TakamuraMonoFont,
                        fontSize = 10.5.sp
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SumiCard(
                        modifier = Modifier
                            .size(48.dp)
                            .bouncingClickable(onClick = onOpenSearch),
                        shape = CircleShape
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = "Search library",
                                tint = colors.textPrimary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                    SumiCard(
                        modifier = Modifier
                            .size(48.dp)
                            .bouncingClickable(onClick = onOpenSettings),
                        shape = CircleShape
                    ) {
                        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = "Open settings",
                                tint = colors.textPrimary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                    }
                }
            }
        }

        if (library.allTracks.isEmpty()) {
            item(key = "empty_home") {
                SumiCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Rounded.MusicOff, null, tint = colors.textMuted, modifier = Modifier.size(34.dp))
                        Spacer(Modifier.height(12.dp))
                        Text("No Local Audio Found", color = colors.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Add FLAC, WAV, MP3, OPUS, or M4A audio files to storage, or check Folder Filters in Settings.",
                            color = colors.textSecondary,
                            fontSize = 13.5.sp
                        )
                    }
                }
            }
            return@LazyColumn
        }

        // 2. Crisp 2-Button Quick Play / Shuffle Action Bar (48dp height)
        item(key = "quick_actions") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.primaryButton)
                        .bouncingClickable {
                            val list = library.recentlyPlayed.ifEmpty { library.allTracks }
                            onPlayTrackList(list, 0, false)
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.PlayArrow, null, tint = colors.onPrimaryButton, modifier = Modifier.size(20.dp))
                        Text(
                            text = if (library.recentlyPlayed.isNotEmpty()) "Resume Recent" else "Play Library",
                            color = colors.onPrimaryButton,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                SumiCard(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .bouncingClickable(onClick = onShuffleAll),
                    shape = RoundedCornerShape(12.dp),
                    elevated = true
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Rounded.Shuffle, null, tint = colors.accent, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Shuffle All", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // 3. Clean 2x2 Quick Resume Tiles
        if (quickTiles.isNotEmpty()) {
            item(key = "quick_grid") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    quickTiles.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { t ->
                                SumiCard(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(58.dp)
                                        .bouncingClickable {
                                            val idx = library.allTracks.indexOfFirst { it.id == t.id }.coerceAtLeast(0)
                                            onPlayTrackList(library.allTracks, idx, false)
                                        },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AlbumArtImage(
                                            albumId = t.albumId,
                                            trackId = t.id,
                                            trackUri = t.contentUri,
                                            artworkUri = t.artworkUri,
                                            filePath = t.filePath,
                                            contentDescription = t.title,
                                            cornerRadius = 0.dp,
                                            modifier = Modifier.size(58.dp)
                                        )
                                        Column(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(horizontal = 10.dp)
                                        ) {
                                            Text(
                                                text = t.title,
                                                color = if (playback.currentTrack?.id == t.id) colors.accent else colors.textPrimary,
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = t.artist,
                                                color = colors.textMuted,
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // 4. Clean Albums Row (盤面)
        if (library.albums.isNotEmpty()) {
            item(key = "home_albums") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SumiSectionHeader(title = "Albums", jpLabel = "盤面", trailing = "${library.albums.size}")
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(library.albums.take(12), key = { it.id }) { album ->
                            CleanAlbumTile(
                                album = album,
                                onClick = {
                                    val tracks = library.allTracks
                                        .filter { it.albumId == album.id }
                                        .sortedWith(compareBy({ it.trackNumber }, { it.title.lowercase() }))
                                    if (tracks.isNotEmpty()) onPlayTrackList(tracks, 0, false)
                                }
                            )
                        }
                    }
                }
            }
        }

        // 5. Japanese Obi-Strip Smart Mixes (選曲)
        if (smartMixes.isNotEmpty()) {
            item(key = "obi_mixes") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SumiSectionHeader(title = "Collections", jpLabel = "選曲", trailing = "${smartMixes.size} mixes")
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(smartMixes, key = { it.id }) { mix ->
                            SumiCard(
                                modifier = Modifier
                                    .width(156.dp)
                                    .height(82.dp)
                                    .bouncingClickable { onPlayTrackList(mix.tracks, 0, true) },
                                shape = RoundedCornerShape(12.dp),
                                elevated = true
                            ) {
                                Row(modifier = Modifier.fillMaxSize()) {
                                    // Crisp 3.5dp vertical Japanese Obi accent stripe
                                    Box(
                                        modifier = Modifier
                                            .width(3.5.dp)
                                            .fillMaxHeight()
                                            .background(mix.accent)
                                    )
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = mix.jpLabel,
                                                color = mix.accent,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "${mix.tracks.size}",
                                                color = colors.textMuted,
                                                fontFamily = TakamuraMonoFont,
                                                fontSize = 10.5.sp
                                            )
                                        }
                                        Text(
                                            text = mix.title,
                                            color = colors.textPrimary,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6. Recently Played / Selected Tracks
        val feed = if (library.recentlyPlayed.isNotEmpty()) library.recentlyPlayed.take(8) else library.forYouPicks.take(8)
        if (feed.isNotEmpty()) {
            item(key = "home_feed_header") {
                SumiSectionHeader(
                    title = if (library.recentlyPlayed.isNotEmpty()) "Recently Played" else "Suggested",
                    jpLabel = if (library.recentlyPlayed.isNotEmpty()) "履歴" else "推薦",
                    trailing = "${feed.size} tracks"
                )
            }
            itemsIndexed(feed, key = { _, t -> "hf_${t.id}" }) { idx, track ->
                TrackRowItem(
                    track = track,
                    isCurrent = playback.currentTrack?.id == track.id,
                    isPlaying = playback.isPlaying && playback.currentTrack?.id == track.id,
                    indexLabel = "%02d".format(idx + 1),
                    showDivider = idx < feed.lastIndex,
                    onClick = { onPlayTrackList(feed, idx, false) },
                    onMoreClick = { onTrackMore(track) },
                    onPlayNext = { onPlayNext(track) },
                    onToggleFavorite = { onToggleFavorite(track) }
                )
            }
        }
    }
}

@Composable
private fun CleanAlbumTile(
    album: Album,
    onClick: () -> Unit
) {
    val colors = LocalTakamuraColors.current
    Column(
        modifier = Modifier
            .width(142.dp)
            .bouncingClickable(scaleDown = 0.96f, onClick = onClick)
    ) {
        AlbumArtImage(
            albumId = album.id,
            trackUri = album.representativeTrackUri,
            artworkUri = album.artworkUri,
            filePath = album.representativeFilePath,
            contentDescription = album.name,
            cornerRadius = 10.dp,
            modifier = Modifier
                .size(142.dp)
                .border(0.5.dp, colors.hairline, RoundedCornerShape(10.dp))
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = album.name,
            color = colors.textPrimary,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(1.dp))
        Text(
            text = album.artist,
            color = colors.textSecondary,
            fontSize = 11.8.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun SumiSectionHeader(
    title: String,
    jpLabel: String,
    trailing: String
) {
    val colors = LocalTakamuraColors.current
    Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = title,
                    color = colors.textPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp
                )
                Text(
                    text = jpLabel,
                    color = colors.textMuted,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium
                )
            }
            Text(
                text = trailing,
                color = colors.textMuted,
                fontFamily = TakamuraMonoFont,
                fontSize = 11.sp
            )
        }
        Spacer(Modifier.height(6.dp))
        HairlineDivider()
    }
}
