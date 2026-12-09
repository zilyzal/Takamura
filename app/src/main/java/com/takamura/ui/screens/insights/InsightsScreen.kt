package com.takamura.ui.screens.insights

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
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
import com.takamura.ui.motion.RollingDigitText
import com.takamura.ui.motion.StaggeredReveal
import com.takamura.ui.theme.LocalReducedMotion
import com.takamura.ui.theme.LocalTakamuraColors
import com.takamura.ui.theme.TakamuraMonoFont
import kotlinx.coroutines.delay
import kotlin.coroutines.cancellation.CancellationException

/**
 * Takamura v7.0 "KIROKU · 記録" — Offline Listening Insights & Codec Telemetry Screen:
 * - Animated Radial Codec Ring Chart (Lossless vs Lossy)
 * - Staggered Growing Top Artists Bar Chart
 * - Most-Spun Tracks Leaderboard with 1-tap playback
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
                        .size(46.dp)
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

        // Animated Radial Codec Donut Card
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
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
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
                            Text("HI-RES", color = colors.textMuted, fontFamily = TakamuraMonoFont, fontSize = 8.5.sp)
                        }
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("SIGNAL PURITY · 音質", color = colors.textMuted, fontFamily = TakamuraMonoFont, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                        CodecLegendRow("Lossless (FLAC / WAV / ALAC)", "$losslessCount", colors.emerald)
                        CodecLegendRow("Compressed (MP3 / AAC / OPUS)", "${(library.allTracks.size - losslessCount).coerceAtLeast(0)}", colors.accent)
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

                            StaggeredReveal(index = idx, key = "artist_stat") {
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
                                                fontSize = 10.5.sp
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
        }

        // Most Played Tracks Leaderboard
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
                TrackRowItem(
                    track = track,
                    isCurrent = playback.currentTrack?.id == track.id,
                    isPlaying = playback.isPlaying,
                    indexLabel = "%02d".format(idx + 1),
                    onClick = { onPlayTracks(topTen, idx, false) },
                    onMoreClick = { onTrackMore(track) },
                    onPlayNext = { onPlayNext(track) },
                    onToggleFavorite = { onToggleFavorite(track) },
                    showDivider = idx < topTen.lastIndex
                )
            }
        }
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
            Text(label, color = colors.textMuted, fontFamily = TakamuraMonoFont, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp, maxLines = 1)
            RollingDigitText(text = value, color = valueColor, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = colors.textSecondary, fontSize = 11.5.sp, maxLines = 1)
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
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(dotColor))
            Text(label, color = colors.textSecondary, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(count, color = colors.textPrimary, fontFamily = TakamuraMonoFont, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}
