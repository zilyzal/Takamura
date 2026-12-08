package com.takamura.ui.screens.home

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontStyle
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
import com.takamura.ui.components.TactileSurface
import com.takamura.ui.components.TrackRowItem
import com.takamura.ui.components.VinylPeekAlbumArt
import com.takamura.ui.components.bouncingClickable
import com.takamura.ui.theme.LocalTakamuraColors
import com.takamura.ui.theme.TakamuraDisplayFont
import com.takamura.ui.theme.TakamuraMonoFont
import java.util.Calendar

private data class SmartMixCard(
    val id: String,
    val title: String,
    val subtitle: String,
    val badge: String,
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
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    val view = LocalView.current

    val greetingPair = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Morning Acoustics" to "THE LISTENING ROOM"
            in 12..17 -> "Afternoon Session" to "THE LISTENING ROOM"
            in 18..22 -> "Evening Listening" to "NOCTURNE HI-FI"
            else -> "Midnight Sanctuary" to "LATE NIGHT KISSA"
        }
    }

    val totalHours = remember(library.allTracks) {
        val totalMin = library.allTracks.sumOf { it.durationMs } / 60_000L
        if (totalMin >= 60L) "${totalMin / 60L}h ${totalMin % 60L}m" else "${totalMin}m"
    }

    val smartMixes = remember(
        library.mostPlayed,
        library.losslessTracks,
        library.favorites,
        library.forgottenGems,
        library.freshlyAdded,
        colors.accent,
        colors.emerald,
        colors.rose,
        colors.accentSecondary
    ) {
        buildList {
            if (library.mostPlayed.isNotEmpty()) {
                add(
                    SmartMixCard(
                        id = "heavy_rotation",
                        title = "Heavy Rotation",
                        subtitle = "Your most spun records",
                        badge = "TOP PLAYS",
                        accent = colors.accent,
                        tracks = library.mostPlayed
                    )
                )
            }
            if (library.losslessTracks.isNotEmpty()) {
                add(
                    SmartMixCard(
                        id = "lossless_vault",
                        title = "Lossless Vault",
                        subtitle = "Pure FLAC & WAV masters",
                        badge = "HI-RES",
                        accent = colors.emerald,
                        tracks = library.losslessTracks
                    )
                )
            }
            if (library.favorites.isNotEmpty()) {
                add(
                    SmartMixCard(
                        id = "favorites_mix",
                        title = "Loved Cuts",
                        subtitle = "Handpicked favorites",
                        badge = "FAVORITES",
                        accent = colors.rose,
                        tracks = library.favorites
                    )
                )
            }
            if (library.forgottenGems.isNotEmpty()) {
                add(
                    SmartMixCard(
                        id = "forgotten_gems",
                        title = "Unplayed Gems",
                        subtitle = "Waiting in your crates",
                        badge = "REDISCOVER",
                        accent = colors.accentSecondary,
                        tracks = library.forgottenGems
                    )
                )
            }
            if (library.freshlyAdded.isNotEmpty()) {
                add(
                    SmartMixCard(
                        id = "fresh_imports",
                        title = "Fresh Pressings",
                        subtitle = "Newest local arrivals",
                        badge = "RECENT",
                        accent = colors.amber,
                        tracks = library.freshlyAdded
                    )
                )
            }
        }
    }

    val featuredTrack = playback.currentTrack
        ?: library.recentlyPlayed.firstOrNull()
        ?: library.forYouPicks.firstOrNull()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(top = 12.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // 1. Poetic Editorial Masthead
        item(key = "kissa_masthead") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = greetingPair.second,
                        color = colors.accent,
                        fontFamily = TakamuraMonoFont,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.6.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = greetingPair.first,
                        fontFamily = TakamuraDisplayFont,
                        fontStyle = FontStyle.Italic,
                        fontSize = 38.sp,
                        lineHeight = 42.sp,
                        color = colors.textPrimary
                    )
                    if (library.allTracks.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(3.dp))
                        val telemetry = buildString {
                            append("${library.allTracks.size} tracks")
                            append(" · ${library.albums.size} albums")
                            if (library.losslessTracks.isNotEmpty()) {
                                append(" · ${library.losslessTracks.size} lossless")
                            }
                        }
                        Text(
                            text = telemetry,
                            color = colors.textSecondary,
                            fontFamily = TakamuraMonoFont,
                            fontSize = 11.sp
                        )
                    }
                }

                TactileSurface(
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .size(44.dp)
                        .bouncingClickable(onClick = onOpenSettings),
                    shape = CircleShape,
                    elevated = true
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Atelier & Settings",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        if (library.allTracks.isEmpty()) {
            item(key = "empty_sanctuary") {
                TactileSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    shape = RoundedCornerShape(28.dp),
                    elevated = true
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicOff,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(42.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Your Listening Room is Quiet",
                            fontFamily = TakamuraDisplayFont,
                            fontSize = 28.sp,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Add FLAC, WAV, MP3, OPUS, or M4A tracks to your device storage, or adjust the minimum duration filter in Settings.",
                            color = colors.textSecondary,
                            fontSize = 13.5.sp
                        )
                    }
                }
            }
            return@LazyColumn
        }

        // 2. Full-Bleed Editorial Feature Stage Card
        if (featuredTrack != null) {
            item(key = "editorial_hero") {
                EditorialHeroCard(
                    track = featuredTrack,
                    isCurrentlyPlaying = playback.currentTrack?.id == featuredTrack.id,
                    onPlaySession = {
                        val mix = if (library.forYouPicks.isNotEmpty()) library.forYouPicks else library.allTracks
                        val startIdx = mix.indexOfFirst { it.id == featuredTrack.id }.coerceAtLeast(0)
                        onPlayTrackList(mix, startIdx, false)
                    },
                    onShuffleAll = onShuffleAll
                )
            }
        }

        // 3. Curated Smart Mixes Horizontal Gallery
        if (smartMixes.isNotEmpty()) {
            item(key = "smart_mixes_section") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    EditorialSectionHeader(
                        eyebrow = "CURATED FOR YOU",
                        title = "Listening Sessions",
                        trailing = "${smartMixes.size} mixes"
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(smartMixes, key = { it.id }) { mix ->
                            SmartMixTile(
                                mix = mix,
                                onClick = {
                                    onPlayTrackList(mix.tracks, 0, true)
                                }
                            )
                        }
                    }
                }
            }
        }

        // 4. Vinyl Shelf Carousel (Albums with peeking micro-grooved vinyl discs!)
        if (library.albums.isNotEmpty()) {
            item(key = "vinyl_shelf") {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    EditorialSectionHeader(
                        eyebrow = "FROM THE CRATES",
                        title = "Vinyl Shelf",
                        trailing = "${library.albums.size} albums"
                    )
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        items(library.albums.take(12), key = { it.id }) { album ->
                            VinylShelfAlbumCard(
                                album = album,
                                onClick = {
                                    val albumTracks = library.allTracks
                                        .filter { it.albumId == album.id }
                                        .sortedWith(compareBy({ it.trackNumber }, { it.title.lowercase() }))
                                    if (albumTracks.isNotEmpty()) {
                                        onPlayTrackList(albumTracks, 0, false)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        // 5. Listening Pulse Banner (Editorial Summary)
        item(key = "listening_pulse") {
            val totalPlays = remember(library.allTracks) { library.allTracks.sumOf { it.playCount } }
            TactileSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                shape = RoundedCornerShape(24.dp),
                elevated = false,
                tintColor = colors.accent
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "ARCHIVE TELEMETRY",
                            color = colors.accent,
                            fontFamily = TakamuraMonoFont,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "$totalHours of offline music · $totalPlays spins",
                            color = colors.textPrimary,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${library.artists.size} artists · ${library.folders.size} folders indexed",
                            color = colors.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.accent.copy(alpha = 0.16f))
                            .border(0.7.dp, colors.accent.copy(alpha = 0.36f), RoundedCornerShape(16.dp))
                            .bouncingClickable(onClick = onShuffleAll)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(
                                imageVector = Icons.Rounded.Shuffle,
                                contentDescription = "Shuffle all",
                                tint = colors.accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Mix",
                                color = colors.accent,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // 6. Recently Played or Quick Picks Editorial Tracklist
        val feedTracks = if (library.recentlyPlayed.isNotEmpty()) library.recentlyPlayed.take(8) else library.forYouPicks.take(8)
        val feedTitle = if (library.recentlyPlayed.isNotEmpty()) "Recently Spun" else "Fresh Picks"
        val feedEyebrow = if (library.recentlyPlayed.isNotEmpty()) "CONTINUE YOUR SESSION" else "TONIGHT'S SELECTION"

        if (feedTracks.isNotEmpty()) {
            item(key = "feed_header") {
                EditorialSectionHeader(
                    eyebrow = feedEyebrow,
                    title = feedTitle,
                    trailing = "${feedTracks.size} tracks"
                )
            }

            itemsIndexed(
                items = feedTracks,
                key = { _, t -> "home_feed_${t.id}" },
                contentType = { _, _ -> "track_row" }
            ) { idx, track ->
                TrackRowItem(
                    track = track,
                    isCurrent = playback.currentTrack?.id == track.id,
                    isPlaying = playback.isPlaying && playback.currentTrack?.id == track.id,
                    indexLabel = "%02d".format(idx + 1),
                    onClick = { onPlayTrackList(feedTracks, idx, false) },
                    onMoreClick = { onTrackMore(track) },
                    onPlayNext = { onPlayNext(track) },
                    onToggleFavorite = { onToggleFavorite(track) }
                )
            }
        }
    }
}

@Composable
private fun EditorialHeroCard(
    track: Track,
    isCurrentlyPlaying: Boolean,
    onPlaySession: () -> Unit,
    onShuffleAll: () -> Unit
) {
    val colors = LocalTakamuraColors.current
    val shape = RoundedCornerShape(30.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp)
            .height(254.dp)
            .clip(shape)
            .border(0.75.dp, colors.specularTop, shape)
            .bouncingClickable(scaleDown = 0.97f, onClick = onPlaySession)
    ) {
        // Full-bleed cover art background
        AlbumArtImage(
            albumId = track.albumId,
            trackId = track.id,
            trackUri = track.contentUri,
            artworkUri = track.artworkUri,
            filePath = track.filePath,
            contentDescription = track.title,
            heroQuality = true,
            cornerRadius = 30.dp,
            modifier = Modifier.fillMaxSize()
        )

        // Rich atmospheric dark gradient melt from top & bottom so typography radiates warmth
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.25f),
                        0.42f to Color(0xFF0A0908).copy(alpha = 0.45f),
                        0.82f to Color(0xFF0A0908).copy(alpha = 0.88f),
                        1.0f to Color(0xFF070605).copy(alpha = 0.96f)
                    )
                )
        )

        // Top badges
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopStart)
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color.Black.copy(alpha = 0.52f))
                    .border(0.6.dp, Color(0x38F6F1E7), RoundedCornerShape(50))
                    .padding(horizontal = 11.dp, vertical = 5.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    Icon(
                        imageVector = if (isCurrentlyPlaying) Icons.Rounded.GraphicEq else Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = colors.accent,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = if (isCurrentlyPlaying) "NOW SPINNING" else "FEATURED RECORD",
                        color = Color(0xFFF6F1E7),
                        fontFamily = TakamuraMonoFont,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }
            }

            if (track.isLossless) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(colors.emerald.copy(alpha = 0.22f))
                        .border(0.6.dp, colors.emerald.copy(alpha = 0.55f), RoundedCornerShape(50))
                        .padding(horizontal = 9.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = track.codecLabel,
                        color = colors.emerald,
                        fontFamily = TakamuraMonoFont,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Bottom Editorial Title + Tactile CTA Strip
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomStart)
                .padding(18.dp)
        ) {
            Text(
                text = track.title,
                fontFamily = TakamuraDisplayFont,
                fontSize = 31.sp,
                lineHeight = 33.sp,
                color = Color(0xFFF6F1E7),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = "${track.artist} · ${track.album}",
                color = Color(0xFFF6F1E7).copy(alpha = 0.78f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(colors.accent)
                        .bouncingClickable(scaleDown = 0.92f, onClick = onPlaySession)
                        .padding(horizontal = 18.dp, vertical = 10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Play",
                            tint = colors.onAccent,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (isCurrentlyPlaying) "Resume Mix" else "Play Session",
                            color = colors.onAccent,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(0xFFF6F1E7).copy(alpha = 0.14f))
                        .border(0.7.dp, Color(0x36F6F1E7), RoundedCornerShape(50))
                        .bouncingClickable(scaleDown = 0.92f, onClick = onShuffleAll)
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Shuffle,
                            contentDescription = "Shuffle All",
                            tint = Color(0xFFF6F1E7),
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Shuffle All",
                            color = Color(0xFFF6F1E7),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SmartMixTile(
    mix: SmartMixCard,
    onClick: () -> Unit
) {
    val colors = LocalTakamuraColors.current
    val cover = mix.tracks.firstOrNull()
    val shape = RoundedCornerShape(24.dp)

    Box(
        modifier = Modifier
            .width(168.dp)
            .height(186.dp)
            .clip(shape)
            .border(0.7.dp, mix.accent.copy(alpha = 0.28f), shape)
            .bouncingClickable(scaleDown = 0.94f, onClick = onClick)
    ) {
        if (cover != null) {
            AlbumArtImage(
                albumId = cover.albumId,
                trackId = cover.id,
                trackUri = cover.contentUri,
                artworkUri = cover.artworkUri,
                filePath = cover.filePath,
                contentDescription = mix.title,
                cornerRadius = 24.dp,
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to mix.accent.copy(alpha = 0.14f),
                        0.45f to Color(0xFF0E0C0B).copy(alpha = 0.62f),
                        1.0f to Color(0xFF0A0908).copy(alpha = 0.95f)
                    )
                )
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(mix.accent)
                )
                Text(
                    text = mix.badge,
                    color = mix.accent,
                    fontFamily = TakamuraMonoFont,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.9.sp
                )
            }

            Column {
                Text(
                    text = mix.title,
                    fontFamily = TakamuraDisplayFont,
                    fontSize = 24.sp,
                    lineHeight = 25.sp,
                    color = Color(0xFFF6F1E7),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = mix.subtitle,
                    color = colors.textSecondary,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${mix.tracks.size} TRACKS",
                    color = mix.accent.copy(alpha = 0.9f),
                    fontFamily = TakamuraMonoFont,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun VinylShelfAlbumCard(
    album: Album,
    onClick: () -> Unit
) {
    val colors = LocalTakamuraColors.current
    Column(
        modifier = Modifier
            .width(166.dp)
            .bouncingClickable(scaleDown = 0.95f, onClick = onClick)
    ) {
        VinylPeekAlbumArt(
            albumId = album.id,
            trackUri = album.representativeTrackUri,
            artworkUri = album.artworkUri,
            filePath = album.representativeFilePath,
            contentDescription = album.name,
            cornerRadius = 18.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(142.dp)
        )
        Spacer(modifier = Modifier.height(9.dp))
        Text(
            text = album.name,
            color = colors.textPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = album.artist,
            color = colors.textSecondary,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun EditorialSectionHeader(
    eyebrow: String,
    title: String,
    trailing: String
) {
    val colors = LocalTakamuraColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Bottom
    ) {
        Column {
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
                fontSize = 28.sp,
                lineHeight = 31.sp,
                color = colors.textPrimary
            )
        }
        Text(
            text = trailing,
            color = colors.textMuted,
            fontFamily = TakamuraMonoFont,
            fontSize = 11.sp,
            modifier = Modifier.padding(bottom = 4.dp)
        )
    }
}
