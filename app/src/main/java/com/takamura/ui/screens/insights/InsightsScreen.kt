package com.takamura.ui.screens.insights

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.takamura.domain.model.PlaybackMetaState
import com.takamura.domain.model.Track
import com.takamura.ui.LibraryUiState
import com.takamura.ui.components.AlbumArtImage
import com.takamura.ui.components.HairlineDivider
import com.takamura.ui.components.SumiCard
import com.takamura.ui.components.TrackRowItem
import com.takamura.ui.components.bouncingClickable
import com.takamura.ui.motion.AnimatedCodecDonut
import com.takamura.ui.motion.ListeningHeatmapGrid
import com.takamura.ui.motion.RollingDigitText
import com.takamura.ui.theme.LocalReducedMotion
import com.takamura.ui.theme.LocalTakamuraColors
import com.takamura.ui.theme.TakamuraMonoFont
import com.takamura.ui.theme.TakamuraTouch
import kotlinx.coroutines.delay
import kotlin.coroutines.cancellation.CancellationException

/**
 * Takamura v8.0 "KIROKU · 記録 v2" — Offline Listening Insights & Codec Telemetry Screen:
 * - Listening Archetype Card (聴取気質) with Current & Best Streak mono pills
 * - 28-Day Japanese Listening Rhythm Heatmap (聴取暦)
 * - Responsive Animated Radial Codec Ring Chart (Lossless vs Compressed)
 * - Top Albums Horizontal Showcase (名盤) with 1-tap playback
 * - Top Artists Bar Chart & Most-Spun Top 10 Leaderboard with mono spin badges
 */
@Composable
fun InsightsScreen(
    library: LibraryUiState,
    playback: PlaybackMetaState,
    onBack: () -> Unit,
    onPlayTracks: (List<Track>, Int, Boolean) -> Unit,
    onTrackMore: (Track) -> Unit,
    onPlayNext: (Track) -> Unit,
    onToggleFavorite: (Track) -> Unit
) {
    val colors = LocalTakamuraColors.current
    val reducedMotion = LocalReducedMotion.current
    var backProgress by remember { mutableFloatStateOf(0f) }

    PredictiveBackHandler { progress ->
        try {
            progress.collect { backProgress = it.progress }
            backProgress = 0f
            onBack()
        } catch (_: CancellationException) {
            backProgress = 0f
        }
    }

    val totalTracks = library.allTracks.size.coerceAtLeast(1)
    val losslessCount = library.losslessTracks.size
    val losslessRatio = losslessCount.toFloat() / totalTracks.toFloat()
    val losslessPct = (losslessRatio * 100f).toInt()
    val totalHours = library.totalDurationMs / 3_600_000.0
    val storageGb = library.totalStorageBytes / (1024.0 * 1024.0 * 1024.0)
    val storageLabel = if (storageGb >= 1.0) "%.2f GB".format(storageGb) else "%.0f MB".format(library.totalStorageBytes / (1024.0 * 1024.0))
    val dailyPlayCounts = remember(library.dailyHeatmap) {
        library.dailyHeatmap.map { it.playCount }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .graphicsLayer {
                val s = 1f - backProgress * 0.08f
                scaleX = s
                scaleY = s
                alpha = 1f - backProgress * 0.25f
            },
        contentPadding = PaddingValues(top = 12.dp, bottom = 52.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header
        item(key = "insights_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SumiCard(
                    modifier = Modifier
                        .size(TakamuraTouch.min)
                        .bouncingClickable(onClick = onBack),
                    shape = CircleShape
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = colors.textPrimary, modifier = Modifier.size(20.dp))
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Listening Insights", color = colors.textPrimary, fontSize = 23.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp)
                        Text("記録", color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Text("LOCAL AUDIO TELEMETRY · 100% OFFLINE", color = colors.textMuted, fontFamily = TakamuraMonoFont, fontSize = 10.sp)
                }
            }
        }

        // Listening Archetype Card (聴取気質) + Streaks
        item(key = "listening_archetype_card") {
            val archetype = library.listeningArchetype
            SumiCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                shape = RoundedCornerShape(16.dp),
                elevated = true,
                accentBorder = true
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(colors.accent)
                            )
                            Text(
                                text = "LISTENING ARCHETYPE · 聴取気質",
                                color = colors.textMuted,
                                fontFamily = TakamuraMonoFont,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.9.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(colors.accent.copy(alpha = 0.14f))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = archetype.jpTitle,
                                color = colors.accent,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Text(
                        text = archetype.title,
                        color = colors.textPrimary,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.4).sp
                    )

                    Text(
                        text = archetype.summary,
                        color = colors.textSecondary,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StreakMonoPill(
                            label = "STREAK",
                            value = "${library.currentStreakDays}d",
                            highlight = library.currentStreakDays > 0
                        )
                        StreakMonoPill(
                            label = "BEST",
                            value = "${library.longestStreakDays}d",
                            highlight = false
                        )
                    }
                }
            }
        }

        // 28-Day Japanese Listening Rhythm Heatmap (聴取暦)
        item(key = "listening_heatmap_card") {
            SumiCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                ListeningHeatmapGrid(
                    dailyPlayCounts = dailyPlayCounts,
                    accentColor = colors.accent
                )
            }
        }

        // 4-Tile Overview Grid
        item(key = "insights_metrics") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile("LIBRARY TIME", "%.1f hrs".format(totalHours), "${library.allTracks.size} tracks", colors.textPrimary, Modifier.weight(1f))
                    StatTile("AUDIO STORAGE", storageLabel, "${library.albums.size} albums", colors.textPrimary, Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile("TOTAL SPINS", library.totalPlayCount.toString(), "recorded plays", colors.accent, Modifier.weight(1f))
                    StatTile("LOVED CUTS", library.favorites.size.toString(), "favorites saved", colors.shuRed, Modifier.weight(1f))
                }
            }
        }

        // Animated Radial Codec Donut Card (Responsive at LARGE font scale)
        item(key = "codec_donut_card") {
            SumiCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                shape = RoundedCornerShape(16.dp),
                elevated = true
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(modifier = Modifier.size(96.dp), contentAlignment = Alignment.Center) {
                        AnimatedCodecDonut(
                            losslessFraction = losslessRatio,
                            modifier = Modifier.fillMaxSize()
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            RollingDigitText(
                                text = "$losslessPct%",
                                color = colors.emerald,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text("HI-RES", color = colors.textMuted, fontFamily = TakamuraMonoFont, fontSize = 8.5.sp, maxLines = 1, softWrap = false)
                        }
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "SIGNAL PURITY · 音質",
                            color = colors.textMuted,
                            fontFamily = TakamuraMonoFont,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            maxLines = 2
                        )
                        CodecLegendRow("Lossless (FLAC / WAV / ALAC)", "$losslessCount", colors.emerald)
                        CodecLegendRow("Compressed (MP3 / AAC / OPUS)", "${(library.allTracks.size - losslessCount).coerceAtLeast(0)}", colors.accent)
                    }
                }
            }
        }

        // Top Albums Horizontal Showcase (名盤)
        if (library.topAlbums.isNotEmpty()) {
            item(key = "top_albums_showcase") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Box(Modifier.size(5.dp).clip(CircleShape).background(colors.accent))
                        Text(
                            text = "TOP ALBUMS · 名盤",
                            color = colors.textSecondary,
                            fontFamily = TakamuraMonoFont,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp
                        )
                    }

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(library.topAlbums, key = { it.album.id }) { stat ->
                            val album = stat.album
                            Column(
                                modifier = Modifier
                                    .width(136.dp)
                                    .bouncingClickable(scaleDown = 0.96f) {
                                        val albumTracks = library.allTracks
                                            .filter { it.albumId == album.id }
                                            .sortedWith(compareBy({ it.trackNumber }, { it.title.lowercase() }))
                                        if (albumTracks.isNotEmpty()) {
                                            onPlayTracks(albumTracks, 0, false)
                                        }
                                    }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                ) {
                                    AlbumArtImage(
                                        albumId = album.id,
                                        trackUri = album.representativeTrackUri,
                                        artworkUri = album.artworkUri,
                                        filePath = album.representativeFilePath,
                                        contentDescription = album.name,
                                        cornerRadius = 14.dp,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(7.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color.Black.copy(alpha = 0.72f))
                                            .border(0.6.dp, colors.accent.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                                            .padding(horizontal = 7.dp, vertical = 3.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${stat.playCount}×",
                                            color = Color.White,
                                            fontFamily = TakamuraMonoFont,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                                Spacer(Modifier.height(7.dp))
                                Text(
                                    text = album.name,
                                    color = colors.textPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = album.artist,
                                    color = colors.textSecondary,
                                    fontSize = 11.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Animated Top Artists Bar Chart
        if (library.topArtists.isNotEmpty()) {
            item(key = "top_artists_card") {
                val maxMetric = remember(library.topArtists) {
                    library.topArtists.maxOf { if (it.playCount > 0) it.playCount else it.trackCount }.coerceAtLeast(1)
                }
                SumiCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                            Box(Modifier.size(5.dp).clip(CircleShape).background(colors.accent))
                            Text("TOP ARTISTS · 奏者", color = colors.textSecondary, fontFamily = TakamuraMonoFont, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        }

                        library.topArtists.forEachIndexed { idx, stat ->
                            val value = if (stat.playCount > 0) stat.playCount else stat.trackCount
                            val targetFrac = (value.toFloat() / maxMetric.toFloat()).coerceIn(0.08f, 1f)
                            val barAnim = remember(stat.name, targetFrac) { Animatable(if (reducedMotion) targetFrac else 0f) }

                            LaunchedEffect(stat.name, targetFrac) {
                                if (!reducedMotion) {
                                    delay(idx * 55L)
                                    barAnim.animateTo(
                                        targetValue = targetFrac,
                                        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                val rep = stat.representativeTrack
                                AlbumArtImage(
                                    albumId = rep?.albumId ?: 0L,
                                    trackId = rep?.id ?: 0L,
                                    trackUri = rep?.contentUri,
                                    artworkUri = rep?.artworkUri,
                                    filePath = rep?.filePath ?: "",
                                    contentDescription = stat.name,
                                    shape = CircleShape,
                                    modifier = Modifier.size(36.dp)
                                )

                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = stat.name,
                                            color = colors.textPrimary,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                                        )
                                        Text(
                                            text = if (stat.playCount > 0) "${stat.playCount} plays" else "${stat.trackCount} tracks",
                                            color = colors.textMuted,
                                            fontFamily = TakamuraMonoFont,
                                            fontSize = 10.5.sp,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }

                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(CircleShape)
                                            .background(colors.trackRail)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(barAnim.value)
                                                .fillMaxHeight()
                                                .clip(CircleShape)
                                                .background(if (idx == 0) colors.accent else colors.textSecondary)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Most Played Tracks Leaderboard (or Calm Empty Onboarding Card)
        if (library.mostPlayed.isNotEmpty()) {
            item(key = "top_tracks_header") {
                Column(modifier = Modifier.padding(horizontal = 18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                        Box(Modifier.size(5.dp).clip(CircleShape).background(colors.accent))
                        Text("MOST SPUN TRACKS · 最多再生", color = colors.textSecondary, fontFamily = TakamuraMonoFont, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                    }
                    Spacer(Modifier.height(6.dp))
                    HairlineDivider()
                }
            }

            val topTen = library.mostPlayed.take(10)
            itemsIndexed(topTen, key = { idx, t -> "top_${idx}_${t.id}" }) { idx, track ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .animateItem(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier
                            .padding(start = 16.dp)
                            .widthIn(min = 44.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = "%02d".format(idx + 1),
                            color = if (idx == 0) colors.accent else colors.textMuted,
                            fontFamily = TakamuraMonoFont,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (idx == 0) colors.accent.copy(alpha = 0.16f) else colors.surfaceElevated)
                                .border(
                                    width = 0.6.dp,
                                    color = if (idx == 0) colors.accent.copy(alpha = 0.45f) else colors.hairline,
                                    shape = RoundedCornerShape(6.dp)
                                )
                                .padding(horizontal = 5.dp, vertical = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "${track.playCount}×",
                                color = if (idx == 0) colors.accent else colors.textSecondary,
                                fontFamily = TakamuraMonoFont,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    TrackRowItem(
                        track = track,
                        isCurrent = playback.currentTrack?.id == track.id,
                        isPlaying = playback.isPlaying,
                        onClick = { onPlayTracks(topTen, idx, false) },
                        onMoreClick = { onTrackMore(track) },
                        onPlayNext = { onPlayNext(track) },
                        onToggleFavorite = { onToggleFavorite(track) },
                        showDivider = idx < topTen.lastIndex,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        } else {
            item(key = "empty_listening_onboarding") {
                SumiCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 22.dp, vertical = 26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("聴", color = colors.accent, fontSize = 26.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Your Listening Journal Awaits",
                            color = colors.textPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Play your local tracks to unlock your most-spun Top 10, Top Albums showcase, listening streaks, and 28-day rhythm heatmap — 100% private and offline.",
                            color = colors.textSecondary,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StreakMonoPill(
    label: String,
    value: String,
    highlight: Boolean
) {
    val colors = LocalTakamuraColors.current
    Row(
        modifier = Modifier
            .heightIn(min = 32.dp)
            .clip(CircleShape)
            .background(if (highlight) colors.accent.copy(alpha = 0.14f) else colors.surface)
            .border(
                width = 0.7.dp,
                color = if (highlight) colors.accent.copy(alpha = 0.45f) else colors.hairline,
                shape = CircleShape
            )
            .padding(horizontal = 11.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = label,
            color = colors.textMuted,
            fontFamily = TakamuraMonoFont,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.7.sp,
            maxLines = 1,
            softWrap = false
        )
        Text(
            text = value,
            color = if (highlight) colors.accent else colors.textPrimary,
            fontFamily = TakamuraMonoFont,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    subtitle: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    SumiCard(modifier = modifier, shape = RoundedCornerShape(14.dp)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(label, color = colors.textMuted, fontFamily = TakamuraMonoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            RollingDigitText(text = value, color = valueColor, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = colors.textSecondary, fontSize = 11.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun CodecLegendRow(label: String, count: String, dotColor: Color) {
    val colors = LocalTakamuraColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        ) {
            Box(
                modifier = Modifier
                    .padding(top = 4.dp)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = label,
                color = colors.textSecondary,
                fontSize = 12.sp,
                lineHeight = 15.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
        Text(
            text = count,
            color = colors.textPrimary,
            fontFamily = TakamuraMonoFont,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false
        )
    }
}
