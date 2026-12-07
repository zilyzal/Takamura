package com.takamura.ui.screens.home

import android.view.HapticFeedbackConstants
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalView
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
import com.takamura.ui.components.TrackRowItem
import com.takamura.ui.theme.LocalTakamuraColors
import com.takamura.ui.theme.tabular
import java.util.Calendar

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

    val sessionTag = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "MORNING ACOUSTICS"
            in 12..17 -> "AFTERNOON FLOW"
            in 18..22 -> "EVENING SESSION"
            else -> "LATE NIGHT HI-FI"
        }
    }

    val losslessCount = remember(library.allTracks) {
        library.allTracks.count { it.isLossless }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(top = 14.dp, bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        // Spatial Editorial Header
        item(key = "discover_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = sessionTag,
                        color = colors.accent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.4.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Takamura",
                        style = MaterialTheme.typography.displayMedium,
                        color = colors.textPrimary
                    )
                    if (library.allTracks.isNotEmpty()) {
                        val sub = if (losslessCount > 0) {
                            "${library.allTracks.size} tracks · $losslessCount lossless"
                        } else {
                            "${library.allTracks.size} tracks · ${library.albums.size} albums"
                        }
                        Text(
                            text = sub,
                            color = colors.textSecondary,
                            fontSize = 12.5.sp,
                            style = MaterialTheme.typography.bodyMedium.tabular()
                        )
                    }
                }

                PrismaticGlassSurface(
                    modifier = Modifier
                        .size(46.dp)
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onOpenSettings()
                        },
                    shape = CircleShape,
                    elevated = true
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Settings",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }
        }

        if (library.allTracks.isEmpty()) {
            item(key = "empty_library") {
                PrismaticGlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp),
                    shape = RoundedCornerShape(30.dp),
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
                            modifier = Modifier.size(46.dp)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Your Offline Stage Is Empty",
                            color = colors.textPrimary,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Add FLAC, WAV, MP3, OPUS, or M4A audio files to your device storage, or adjust the minimum clip length in Settings.",
                            color = colors.textSecondary,
                            fontSize = 13.sp
                        )
                    }
                }
            }
            return@LazyColumn
        }

        // Featured Spatial Hero Mix Card
        val heroTrack = library.recentlyPlayed.firstOrNull() ?: library.forYouPicks.firstOrNull()
        if (heroTrack != null) {
            item(key = "featured_hero_card") {
                PrismaticGlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                            val mix = library.forYouPicks.ifEmpty { library.allTracks }
                            onPlayTrackList(mix, 0, false)
                        },
                    shape = RoundedCornerShape(30.dp),
                    elevated = true,
                    tintColor = colors.accent
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AlbumArtImage(
                            albumId = heroTrack.albumId,
                            trackId = heroTrack.id,
                            trackUri = heroTrack.contentUri,
                            artworkUri = heroTrack.artworkUri,
                            filePath = heroTrack.filePath,
                            contentDescription = heroTrack.title,
                            cornerRadius = 22.dp,
                            modifier = Modifier.size(96.dp)
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = colors.accent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "CURATED OFFLINE MIX",
                                    color = colors.accent,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.1.sp
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = heroTrack.title,
                                color = colors.textPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Featuring ${heroTrack.artist} & more",
                                color = colors.textSecondary,
                                fontSize = 12.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(colors.accent, colors.accentSecondary)
                                            )
                                        )
                                        .padding(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayArrow,
                                            contentDescription = null,
                                            tint = colors.onAccent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "Play Mix",
                                            color = colors.onAccent,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Bento Action Capsules
        item(key = "bento_actions") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PrismaticGlassSurface(
                    modifier = Modifier
                        .weight(1f)
                        .height(64.dp)
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                            onShuffleAll()
                        },
                    shape = RoundedCornerShape(22.dp),
                    tintColor = colors.accentSecondary
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(colors.accentSecondary.copy(alpha = 0.20f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Shuffle, null, tint = colors.accentSecondary, modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Shuffle All", color = colors.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                            Text("${library.allTracks.size} songs", color = colors.textSecondary, fontSize = 11.5.sp)
                        }
                    }
                }

                PrismaticGlassSurface(
                    modifier = Modifier
                        .weight(1f)
                        .height(64.dp)
                        .clickable {
                            if (library.favorites.isNotEmpty()) {
                                view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                onPlayTrackList(library.favorites, 0, false)
                            }
                        },
                    shape = RoundedCornerShape(22.dp),
                    tintColor = colors.rose
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(colors.rose.copy(alpha = 0.20f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Favorite, null, tint = colors.rose, modifier = Modifier.size(20.dp))
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Loved", color = colors.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                            Text("${library.favorites.size} saved", color = colors.textSecondary, fontSize = 11.5.sp)
                        }
                    }
                }
            }
        }

        // Frameless Editorial Cover Carousel: For You
        if (library.forYouPicks.isNotEmpty()) {
            item(key = "for_you_header") {
                EditorialSectionHeader(title = "Made For Your Session", subtitle = "Tap any cover to start queue")
            }
            item(key = "for_you_carousel") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    itemsIndexed(library.forYouPicks, key = { _, t -> "fy_${t.id}" }) { idx, track ->
                        EditorialCoverCard(
                            track = track,
                            sizeDp = 152.dp,
                            onClick = { onPlayTrackList(library.forYouPicks, idx, false) }
                        )
                    }
                }
            }
        }

        // Recently Played Carousel
        if (library.recentlyPlayed.isNotEmpty()) {
            item(key = "recent_header") {
                EditorialSectionHeader(title = "Jump Back In", subtitle = "Recently played offline")
            }
            item(key = "recent_carousel") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 20.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    itemsIndexed(library.recentlyPlayed, key = { _, t -> "rec_${t.id}" }) { idx, track ->
                        EditorialCoverCard(
                            track = track,
                            sizeDp = 134.dp,
                            onClick = { onPlayTrackList(library.recentlyPlayed, idx, false) }
                        )
                    }
                }
            }
        }

        // Heavy Rotation / Fresh Tracks Editorial List (Frameless + Swipeable!)
        val showcaseTracks = library.mostPlayed.ifEmpty { library.allTracks.take(10) }
        item(key = "top_header") {
            EditorialSectionHeader(
                title = if (library.mostPlayed.isNotEmpty()) "Heavy Rotation" else "In Your Library",
                subtitle = "Swipe right to play next · Swipe left to love"
            )
        }
        itemsIndexed(
            items = showcaseTracks,
            key = { _, t -> "top_${t.id}" },
            contentType = { _, _ -> "editorial_track" }
        ) { idx, track ->
            TrackRowItem(
                track = track,
                isCurrent = playback.currentTrack?.id == track.id,
                isPlaying = playback.isPlaying,
                onClick = { onPlayTrackList(showcaseTracks, idx, false) },
                onMoreClick = { onTrackMore(track) },
                onSwipePlayNext = { onPlayNext(track) },
                onSwipeFavorite = { onToggleFavorite(track) },
                modifier = Modifier.padding(horizontal = 14.dp)
            )
        }
    }
}

@Composable
private fun EditorialCoverCard(
    track: Track,
    sizeDp: Dp,
    onClick: () -> Unit
) {
    val colors = LocalTakamuraColors.current
    Column(
        modifier = Modifier
            .width(sizeDp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick)
    ) {
        Box {
            AlbumArtImage(
                albumId = track.albumId,
                trackId = track.id,
                trackUri = track.contentUri,
                artworkUri = track.artworkUri,
                filePath = track.filePath,
                contentDescription = track.title,
                cornerRadius = 22.dp,
                modifier = Modifier.size(sizeDp)
            )
            // Subtle glass play micro-pill at bottom-right of cover
            PrismaticGlassSurface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .size(30.dp),
                shape = CircleShape,
                elevated = true
            ) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        tint = colors.textPrimary,
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = track.title,
            color = colors.textPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
        Text(
            text = track.artist,
            color = colors.textSecondary,
            fontSize = 12.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 2.dp)
        )
    }
}

@Composable
private fun EditorialSectionHeader(title: String, subtitle: String? = null) {
    val colors = LocalTakamuraColors.current
    Column(modifier = Modifier.padding(horizontal = 20.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.headlineMedium,
            color = colors.textPrimary
        )
        if (subtitle != null) {
            Text(
                text = subtitle,
                color = colors.textMuted,
                fontSize = 12.sp
            )
        }
    }
}
