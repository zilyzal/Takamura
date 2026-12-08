package com.takamura.ui.screens.home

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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.HighQuality
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Whatshot
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.takamura.domain.model.PlaybackMetaState
import com.takamura.domain.model.Track
import com.takamura.ui.LibraryUiState
import com.takamura.ui.components.AlbumArtImage
import com.takamura.ui.components.AnimatedSpectrumBars
import com.takamura.ui.components.TrackRowItem
import com.takamura.ui.components.bouncingClickable
import com.takamura.ui.motion.LiveMirroredVisualizer
import com.takamura.ui.motion.RollingDigitText
import com.takamura.ui.motion.StaggeredReveal
import com.takamura.ui.motion.prismalSpecularRim
import com.takamura.ui.motion.prismalTouchRipple
import com.takamura.ui.theme.LocalReducedMotion
import com.takamura.ui.theme.LocalTakamuraColors
import com.takamura.ui.theme.TakamuraMonoFont
import java.util.Calendar
import kotlin.math.abs

/**
 * Takamura v5.0 "STAGE · 舞台" (Complete Ground-Up Main Page):
 * - 3D Perspective Spotlight Carousel (HorizontalPager with rotationY + cameraDistance)
 * - Japanese Tatami Asymmetric Bento Grid (Tonight's Flow + Lossless Vault + Loved Cuts)
 * - Smart Curated Capsules + Recently Spun Strip + Dual-Swipe Track Feed
 */
@Composable
fun HomeScreen(
    library: LibraryUiState,
    playback: PlaybackMetaState,
    topPadding: Dp,
    bottomPadding: Dp,
    onShuffleAll: () -> Unit,
    onPlayTrackList: (List<Track>, Int, Boolean) -> Unit,
    onTrackMore: (Track) -> Unit,
    onPlayNext: (Track) -> Unit,
    onToggleFavorite: (Track) -> Unit,
    onOpenSoundStudio: () -> Unit,
    onOpenCrate: () -> Unit
) {
    val colors = LocalTakamuraColors.current
    val reducedMotion = LocalReducedMotion.current

    val greeting = remember {
        when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "朝 · MORNING STAGE"
            in 12..16 -> "昼 · AFTERNOON STAGE"
            in 17..20 -> "夕 · EVENING STAGE"
            else -> "夜 · LATE NIGHT STAGE"
        }
    }

    // Curated spotlight deck (prefer favorites / recent / picks with distinct albums)
    val spotlightTracks = remember(library.forYouPicks, library.recentlyPlayed, library.favorites) {
        (library.recentlyPlayed.take(3) + library.favorites.take(3) + library.forYouPicks)
            .distinctBy { if (it.albumId > 0L) it.albumId else it.id }
            .take(8)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = topPadding, bottom = bottomPadding)
    ) {
        // 1. Minimal Japanese Editorial Masthead
        item(key = "stage_masthead") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = greeting,
                        color = colors.accent,
                        fontFamily = TakamuraMonoFont,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp
                    )
                    Text(
                        text = "Hibiki Stage",
                        color = colors.textPrimary,
                        fontSize = 27.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.8).sp
                    )
                }

                // Quick Sound Studio pill
                Row(
                    modifier = Modifier
                        .height(38.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceElevated)
                        .prismalSpecularRim(cornerRadius = 19.dp, borderWidth = 1.dp)
                        .bouncingClickable(scaleDown = 0.94f, onClick = onOpenSoundStudio)
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = "Sound Studio",
                        tint = colors.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "DSP",
                        color = colors.textPrimary,
                        fontFamily = TakamuraMonoFont,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        // Empty Library State
        if (library.allTracks.isEmpty()) {
            item(key = "empty_stage") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 28.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(colors.surface)
                        .prismalSpecularRim(cornerRadius = 22.dp)
                        .padding(28.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("音", color = colors.accent, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold)
                        Spacer(Modifier.height(10.dp))
                        Text("Your Stage Is Quiet", color = colors.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Add local FLAC, WAV, MP3, or OPUS tracks to your device storage and rescan from the menu.",
                            color = colors.textSecondary,
                            fontSize = 13.sp
                        )
                    }
                }
            }
            return@LazyColumn
        }

        // 2. 3D PERSPECTIVE SPOTLIGHT CAROUSEL (Hero Cover Deck)
        if (spotlightTracks.isNotEmpty()) {
            item(key = "spotlight_3d_carousel") {
                val pagerState = rememberPagerState(initialPage = 0, pageCount = { spotlightTracks.size })
                Spacer(Modifier.height(8.dp))
                HorizontalPager(
                    state = pagerState,
                    contentPadding = PaddingValues(horizontal = 24.dp),
                    pageSpacing = 14.dp,
                    beyondViewportPageCount = 1,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(236.dp)
                ) { page ->
                    val track = spotlightTracks[page]
                    val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction)
                    val absOffset = abs(pageOffset).coerceIn(0f, 1.5f)
                    val isCurrent = playback.currentTrack?.id == track.id

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                if (!reducedMotion) {
                                    rotationY = (pageOffset * -15f).coerceIn(-22f, 22f)
                                    cameraDistance = 14f * density
                                    val s = 1f - absOffset * 0.08f
                                    scaleX = s
                                    scaleY = s
                                    alpha = 1f - absOffset * 0.25f
                                }
                            }
                            .clip(RoundedCornerShape(24.dp))
                            .background(colors.surfaceElevated)
                            .prismalSpecularRim(cornerRadius = 24.dp, borderWidth = 1.35.dp)
                            .prismalTouchRipple(colors.accent.copy(alpha = 0.65f))
                            .bouncingClickable(scaleDown = 0.97f) {
                                val idx = library.allTracks.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
                                onPlayTrackList(library.allTracks, idx, false)
                            }
                    ) {
                        AlbumArtImage(
                            albumId = track.albumId,
                            trackId = track.id,
                            trackUri = track.contentUri,
                            artworkUri = track.artworkUri,
                            filePath = track.filePath,
                            contentDescription = track.title,
                            heroQuality = true,
                            cornerRadius = 24.dp,
                            modifier = Modifier.fillMaxSize()
                        )

                        // Deep Japanese ink scrim for guaranteed AAA legibility over any cover
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0.0f to Color.Black.copy(alpha = 0.16f),
                                        0.45f to Color.Black.copy(alpha = 0.22f),
                                        0.78f to Color.Black.copy(alpha = 0.78f),
                                        1.0f to Color.Black.copy(alpha = 0.92f)
                                    )
                                )
                        )

                        // Top Spotlight Index Pill
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(14.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.56f))
                                .border(0.7.dp, Color.White.copy(alpha = 0.20f), CircleShape)
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(if (isCurrent) colors.accent else Color.White)
                            )
                            Text(
                                text = "%02d · %s".format(page + 1, track.codecLabel),
                                color = Color.White,
                                fontFamily = TakamuraMonoFont,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                        }

                        // Bottom Metadata + Optical Play Orb
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                                Text(
                                    text = track.album.uppercase(),
                                    color = Color.White.copy(alpha = 0.72f),
                                    fontFamily = TakamuraMonoFont,
                                    fontSize = 9.5.sp,
                                    letterSpacing = 1.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = track.title,
                                    color = Color.White,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.4).sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = track.artist,
                                    color = Color.White.copy(alpha = 0.82f),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(if (isCurrent) colors.accent else Color.White),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isCurrent && playback.isPlaying) {
                                    AnimatedSpectrumBars(
                                        isPlaying = true,
                                        color = colors.onAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = "Play spotlight",
                                        tint = if (isCurrent) colors.onAccent else Color(0xFF0A0A0D),
                                        modifier = Modifier
                                            .size(26.dp)
                                            .offset(x = 1.5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }

        // 3. JAPANESE TATAMI ASYMMETRIC BENTO GRID
        item(key = "tatami_bento_grid") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .height(204.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Tall Left Tile: Tonight's Flow with Live Animated Soundwave
                Box(
                    modifier = Modifier
                        .weight(1.08f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    colors.accent.copy(alpha = if (colors.isLight) 0.14f else 0.24f),
                                    colors.surface
                                )
                            )
                        )
                        .prismalSpecularRim(cornerRadius = 22.dp, borderWidth = 1.25.dp)
                        .prismalTouchRipple(colors.accent.copy(alpha = 0.55f))
                        .bouncingClickable(scaleDown = 0.96f, onClick = onShuffleAll)
                        .padding(16.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "今夜の響",
                                color = colors.accent,
                                fontFamily = TakamuraMonoFont,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(colors.accent),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Shuffle,
                                    contentDescription = "Shuffle flow",
                                    tint = colors.onAccent,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        // Live animated kinetic wave preview inside Bento card!
                        LiveMirroredVisualizer(
                            isPlaying = playback.isPlaying,
                            primaryColor = colors.accent,
                            secondaryColor = colors.accentSecondary,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        )

                        Column {
                            Text(
                                text = "Tonight's Flow",
                                color = colors.textPrimary,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.4).sp
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                RollingDigitText(
                                    text = library.allTracks.size.toString(),
                                    color = colors.accent,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "tracks · instant mix",
                                    color = colors.textSecondary,
                                    fontSize = 11.5.sp
                                )
                            }
                        }
                    }
                }

                // Right Column: Two Stacked Tatami Bento Tiles
                Column(
                    modifier = Modifier
                        .weight(0.92f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Top Right: Lossless Vault
                    BentoMetricTile(
                        jpLabel = "無損失",
                        title = "Lossless Vault",
                        count = library.losslessTracks.size.toString(),
                        unit = if (library.losslessTracks.isNotEmpty()) "FLAC/WAV" else "Albums",
                        icon = Icons.Rounded.HighQuality,
                        accent = colors.emerald,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        onClick = {
                            if (library.losslessTracks.isNotEmpty()) {
                                onPlayTrackList(library.losslessTracks, 0, true)
                            } else {
                                onOpenCrate()
                            }
                        }
                    )

                    // Bottom Right: Loved Cuts
                    BentoMetricTile(
                        jpLabel = "喜愛",
                        title = "Loved Cuts",
                        count = library.favorites.size.toString(),
                        unit = "favorites",
                        icon = Icons.Rounded.Favorite,
                        accent = colors.shuRed,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        onClick = {
                            if (library.favorites.isNotEmpty()) {
                                onPlayTrackList(library.favorites, 0, false)
                            } else {
                                onShuffleAll()
                            }
                        }
                    )
                }
            }
            Spacer(Modifier.height(22.dp))
        }

        // 4. STAGGERED SMART MIX CAPSULES
        item(key = "smart_capsules_strip") {
            val capsules = remember(library) {
                buildList {
                    if (library.mostPlayed.isNotEmpty()) add(MixCapsule("Top Spins", "再生順", library.mostPlayed, Icons.Rounded.Whatshot, colors.amber))
                    if (library.forgottenGems.isNotEmpty()) add(MixCapsule("Hidden Gems", "未聴", library.forgottenGems, Icons.Rounded.AutoAwesome, colors.accent))
                    if (library.freshlyAdded.isNotEmpty()) add(MixCapsule("Fresh Cuts", "新着", library.freshlyAdded, Icons.Rounded.History, colors.emerald))
                }
            }
            if (capsules.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    itemsIndexed(capsules, key = { _, c -> c.title }) { idx, cap ->
                        StaggeredReveal(index = idx, key = "mix_cap") {
                            Row(
                                modifier = Modifier
                                    .height(52.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(colors.surface)
                                    .prismalSpecularRim(cornerRadius = 16.dp, borderWidth = 1.dp)
                                    .prismalTouchRipple(cap.accent.copy(alpha = 0.5f))
                                    .bouncingClickable(scaleDown = 0.95f) {
                                        onPlayTrackList(cap.tracks, 0, true)
                                    }
                                    .padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(cap.accent.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(cap.icon, null, tint = cap.accent, modifier = Modifier.size(17.dp))
                                }
                                Column {
                                    Text(cap.title, color = colors.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                                    Text("${cap.jpLabel} · ${cap.tracks.size}", color = colors.textMuted, fontFamily = TakamuraMonoFont, fontSize = 10.sp)
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }

        // 5. RECENTLY SPUN HORIZONTAL TAPE STRIP
        val tapeStrip = if (library.recentlyPlayed.isNotEmpty()) library.recentlyPlayed else library.forYouPicks
        if (tapeStrip.isNotEmpty()) {
            item(key = "recent_tape_header") {
                StageSectionHeader(
                    title = if (library.recentlyPlayed.isNotEmpty()) "Recently Spun" else "Curated Tape",
                    jpLabel = if (library.recentlyPlayed.isNotEmpty()) "履歴" else "選曲",
                    actionLabel = "Play All",
                    onAction = { onPlayTrackList(tapeStrip, 0, false) }
                )
            }
            item(key = "recent_tape_row") {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    itemsIndexed(tapeStrip.take(12), key = { idx, t -> "tape_${idx}_${t.id}" }) { idx, track ->
                        val isCurrent = playback.currentTrack?.id == track.id
                        Column(
                            modifier = Modifier
                                .width(126.dp)
                                .bouncingClickable(scaleDown = 0.96f) {
                                    onPlayTrackList(tapeStrip, idx, false)
                                }
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                            ) {
                                AlbumArtImage(
                                    albumId = track.albumId,
                                    trackId = track.id,
                                    trackUri = track.contentUri,
                                    artworkUri = track.artworkUri,
                                    filePath = track.filePath,
                                    contentDescription = track.title,
                                    cornerRadius = 14.dp,
                                    modifier = Modifier.fillMaxSize()
                                )
                                if (isCurrent) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(8.dp)
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(colors.accent),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        AnimatedSpectrumBars(isPlaying = playback.isPlaying, color = colors.onAccent, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                            Spacer(Modifier.height(7.dp))
                            Text(
                                text = track.title,
                                color = if (isCurrent) colors.accent else colors.textPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = track.artist,
                                color = colors.textMuted,
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                Spacer(Modifier.height(26.dp))
            }
        }

        // 6. QUICK FEED (Dual Elastic Swipe: Right = Play Next, Left = Love)
        val feedTracks = library.forYouPicks.ifEmpty { library.allTracks.take(14) }
        if (feedTracks.isNotEmpty()) {
            item(key = "feed_header") {
                StageSectionHeader(
                    title = "Ready to Spin",
                    jpLabel = "次曲",
                    actionLabel = "Shuffle",
                    onAction = { onPlayTrackList(feedTracks, 0, true) }
                )
            }
            itemsIndexed(feedTracks, key = { idx, t -> "stage_feed_${idx}_${t.id}" }) { idx, track ->
                TrackRowItem(
                    track = track,
                    isCurrent = playback.currentTrack?.id == track.id,
                    isPlaying = playback.isPlaying,
                    onClick = { onPlayTrackList(feedTracks, idx, false) },
                    onMoreClick = { onTrackMore(track) },
                    onPlayNext = { onPlayNext(track) },
                    onToggleFavorite = { onToggleFavorite(track) },
                    showDivider = idx < feedTracks.lastIndex
                )
            }
        }
    }
}

private data class MixCapsule(
    val title: String,
    val jpLabel: String,
    val tracks: List<Track>,
    val icon: ImageVector,
    val accent: Color
)

@Composable
private fun BentoMetricTile(
    jpLabel: String,
    title: String,
    count: String,
    unit: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = LocalTakamuraColors.current
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surface)
            .prismalSpecularRim(cornerRadius = 20.dp, borderWidth = 1.15.dp)
            .prismalTouchRipple(accent.copy(alpha = 0.55f))
            .bouncingClickable(scaleDown = 0.96f, onClick = onClick)
            .padding(14.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = jpLabel,
                    color = accent,
                    fontFamily = TakamuraMonoFont,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    RollingDigitText(
                        text = count,
                        color = colors.textPrimary,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = unit,
                        color = colors.textMuted,
                        fontFamily = TakamuraMonoFont,
                        fontSize = 9.5.sp
                    )
                }
                Text(
                    text = title,
                    color = colors.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun StageSectionHeader(
    title: String,
    jpLabel: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    val colors = LocalTakamuraColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 18.dp, end = 18.dp, bottom = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(colors.accent))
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
                fontSize = 11.5.sp
            )
        }
        if (actionLabel != null && onAction != null) {
            Text(
                text = actionLabel,
                color = colors.accent,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .bouncingClickable(onClick = onAction)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}
