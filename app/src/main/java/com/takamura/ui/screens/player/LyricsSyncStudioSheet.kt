package com.takamura.ui.screens.player

import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.takamura.domain.model.Track
import com.takamura.ui.TakamuraViewModel
import com.takamura.ui.components.HairlineDivider
import com.takamura.ui.components.SumiCard
import com.takamura.ui.components.TakamuraBottomSheet
import com.takamura.ui.components.bouncingClickable
import com.takamura.ui.motion.RollingDigitText
import com.takamura.ui.theme.LocalTakamuraColors
import com.takamura.ui.theme.TakamuraMonoFont
import com.takamura.ui.theme.TakamuraTouch

private val LrcPrefixRegex = Regex("""^\s*(?:\[\d{1,2}:\d{2}(?:[.:]\d{1,3})?\]\s*)+""")

private fun formatLrcTimestamp(ms: Long): String {
    val safeMs = ms.coerceAtLeast(0L)
    val mins = safeMs / 60_000L
    val secs = (safeMs % 60_000L) / 1000L
    val centis = (safeMs % 1000L) / 10L
    return "[%02d:%02d.%02d]".format(mins, secs, centis)
}

/**
 * Offline LRC Lyrics Studio with two modes:
 * 1. Edit Text (`編集`) — Paste or edit plain or `[mm:ss.xx]` synced LRC text.
 * 2. Tap-to-Stamp Sync (`同期`) — Real-time interactive LRC timestamp stamping against live playback.
 */
@Composable
fun LyricsSyncStudioSheet(
    track: Track,
    isPlaying: Boolean,
    viewModel: TakamuraViewModel,
    onDismiss: () -> Unit
) {
    val colors = LocalTakamuraColors.current
    val view = LocalView.current
    val progress by viewModel.progressState.collectAsStateWithLifecycle()

    var activeTab by remember(track.id) { mutableIntStateOf(0) } // 0 = Edit Text, 1 = Tap-to-Stamp
    var draft by remember(track.id) { mutableStateOf("") }
    var loaded by remember(track.id) { mutableStateOf(false) }

    LaunchedEffect(track.id) {
        draft = viewModel.readCustomLyricsRaw(track.id)
        loaded = true
    }

    val cleanLines = remember(draft) {
        draft.lines()
            .map { it.replace(LrcPrefixRegex, "").trim() }
            .filter { it.isNotEmpty() }
    }

    var stampIndex by remember(track.id, cleanLines) { mutableIntStateOf(0) }
    var stampedTimes by remember(track.id, cleanLines) {
        mutableStateOf<List<Long?>>(List(cleanLines.size) { null })
    }

    TakamuraBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "LYRICS SYNC STUDIO · 歌詞工房",
                    color = colors.textMuted,
                    fontFamily = TakamuraMonoFont,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.1.sp,
                    maxLines = 1,
                    softWrap = false
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = track.title,
                    color = colors.textPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Segmented Mode Tabs: Edit Text (編集) | Tap-to-Stamp Sync (同期)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surface)
                    .border(0.7.dp, colors.hairline, RoundedCornerShape(12.dp))
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val tabs = listOf("編集 · Edit Text", "同期 · Tap Sync")
                tabs.forEachIndexed { idx, label ->
                    val selected = activeTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 40.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (selected) colors.primaryButton else Color.Transparent)
                            .clickable(role = Role.Tab) {
                                view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                activeTab = idx
                            }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (selected) colors.onPrimaryButton else colors.textSecondary,
                            fontSize = 12.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (activeTab == 0) {
                // MODE 1: Edit Text (編集)
                Text(
                    text = "Paste plain lyrics or synced [mm:ss.xx] LRC lines. Stored offline on device.",
                    color = colors.textSecondary,
                    fontSize = 12.sp
                )
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    enabled = loaded,
                    placeholder = {
                        Text(
                            text = "[00:12.50] First line of lyrics\n[00:18.00] Second line...",
                            color = colors.textMuted,
                            fontSize = 12.5.sp
                        )
                    },
                    minLines = 7,
                    maxLines = 11,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.hairline,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary,
                        cursorColor = colors.accent
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 46.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.surface)
                            .border(0.7.dp, colors.hairline, RoundedCornerShape(10.dp))
                            .bouncingClickable {
                                viewModel.saveCustomLyrics(track.id, "")
                                onDismiss()
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Clear",
                            color = colors.shuRed,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(2f)
                            .heightIn(min = 46.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.primaryButton)
                            .bouncingClickable {
                                viewModel.saveCustomLyrics(track.id, draft)
                                onDismiss()
                            }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Save Lyrics",
                            color = colors.onPrimaryButton,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            } else {
                // MODE 2: Tap-to-Stamp Sync (同期)
                if (cleanLines.isEmpty()) {
                    SumiCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "No Lyric Lines Yet",
                                color = colors.textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Paste plain lyrics in Edit Text first, then switch back here to tap-stamp timestamps live.",
                                color = colors.textSecondary,
                                fontSize = 12.5.sp,
                                textAlign = TextAlign.Center
                            )
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 42.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(colors.primaryButton)
                                    .bouncingClickable { activeTab = 0 }
                                    .padding(horizontal = 16.dp, vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Open Edit Text",
                                    color = colors.onPrimaryButton,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                } else {
                    val stampedCount = stampedTimes.count { it != null }
                    val isComplete = stampIndex >= cleanLines.size

                    // Live Clock + Play/Pause Transport Telemetry Bar
                    SumiCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        elevated = true
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "LIVE CLOCK · $stampedCount/${cleanLines.size} STAMPED",
                                    color = colors.textMuted,
                                    fontFamily = TakamuraMonoFont,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                RollingDigitText(
                                    text = formatLrcTimestamp(progress.positionMs),
                                    color = colors.accent,
                                    fontSize = 18.sp
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .size(TakamuraTouch.compact)
                                    .clip(CircleShape)
                                    .background(colors.primaryButton)
                                    .bouncingClickable { viewModel.togglePlayPause() },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause playback" else "Play track",
                                    tint = colors.onPrimaryButton,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }

                    // Active Line + Upcoming 2 Lines Cue Deck
                    SumiCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val prevIdx = stampIndex - 1
                            if (prevIdx in cleanLines.indices) {
                                val prevStamp = stampedTimes.getOrNull(prevIdx)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = prevStamp?.let { formatLrcTimestamp(it) } ?: "—",
                                        color = colors.emerald,
                                        fontFamily = TakamuraMonoFont,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Text(
                                        text = cleanLines[prevIdx],
                                        color = colors.textMuted,
                                        fontSize = 12.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                HairlineDivider()
                            }

                            if (isComplete) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.emerald.copy(alpha = 0.12f))
                                        .border(0.8.dp, colors.emerald.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
                                        .padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = "SYNC COMPLETE · 同期完了",
                                        color = colors.emerald,
                                        fontFamily = TakamuraMonoFont,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp
                                    )
                                    Text(
                                        text = "All ${cleanLines.size} lines stamped. Tap Save Synced LRC below.",
                                        color = colors.textPrimary,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            } else {
                                // Current Target Line (Highlighted in Accent)
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(colors.accent.copy(alpha = 0.12f))
                                        .border(1.dp, colors.accent.copy(alpha = 0.55f), RoundedCornerShape(10.dp))
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "LINE ${stampIndex + 1} OF ${cleanLines.size} · TAP ON CUE",
                                        color = colors.accent,
                                        fontFamily = TakamuraMonoFont,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.8.sp,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Text(
                                        text = cleanLines[stampIndex],
                                        color = colors.textPrimary,
                                        fontSize = 16.sp,
                                        lineHeight = 22.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                // Next 2 Upcoming Lines
                                val next1 = cleanLines.getOrNull(stampIndex + 1)
                                val next2 = cleanLines.getOrNull(stampIndex + 2)
                                if (next1 != null) {
                                    Text(
                                        text = next1,
                                        color = colors.textSecondary,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 4.dp)
                                    )
                                }
                                if (next2 != null) {
                                    Text(
                                        text = next2,
                                        color = colors.textMuted,
                                        fontSize = 12.5.sp,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 4.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Large Tactile Stamp Line (打刻) Trigger
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 54.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (!isComplete) colors.accent else colors.subtleSurface
                            )
                            .bouncingClickable(
                                enabled = !isComplete,
                                haptic = false
                            ) {
                                if (stampIndex in cleanLines.indices) {
                                    view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                                    val nowMs = progress.positionMs
                                    stampedTimes = stampedTimes.toMutableList().also { list ->
                                        list[stampIndex] = nowMs
                                    }
                                    stampIndex++
                                }
                            }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.TouchApp,
                            contentDescription = null,
                            tint = if (!isComplete) colors.onAccent else colors.textMuted,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (!isComplete) "打刻 · Stamp Line" else "All Lines Stamped",
                            color = if (!isComplete) colors.onAccent else colors.textMuted,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    // Secondary Row: Step Back (戻す) & Save Synced LRC
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 46.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.surface)
                                .border(0.7.dp, colors.hairline, RoundedCornerShape(10.dp))
                                .bouncingClickable(enabled = stampIndex > 0) {
                                    val prev = (stampIndex - 1).coerceAtLeast(0)
                                    stampedTimes = stampedTimes.toMutableList().also { list ->
                                        if (prev in list.indices) list[prev] = null
                                    }
                                    stampIndex = prev
                                }
                                .padding(horizontal = 10.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Undo,
                                contentDescription = "Step back one line",
                                tint = if (stampIndex > 0) colors.textPrimary else colors.textMuted,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "戻す · Back",
                                color = if (stampIndex > 0) colors.textPrimary else colors.textMuted,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        Row(
                            modifier = Modifier
                                .weight(1.6f)
                                .heightIn(min = 46.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (stampedCount > 0) colors.primaryButton else colors.subtleSurface)
                                .bouncingClickable(enabled = stampedCount > 0) {
                                    val formattedLrc = buildString {
                                        cleanLines.forEachIndexed { idx, line ->
                                            val ts = stampedTimes.getOrNull(idx)
                                            if (ts != null) {
                                                append(formatLrcTimestamp(ts))
                                                append(' ')
                                            }
                                            append(line)
                                            if (idx < cleanLines.lastIndex) append('\n')
                                        }
                                    }
                                    draft = formattedLrc
                                    viewModel.saveCustomLyrics(track.id, formattedLrc)
                                    onDismiss()
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = if (stampedCount > 0) colors.onPrimaryButton else colors.textMuted,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Save Synced LRC",
                                color = if (stampedCount > 0) colors.onPrimaryButton else colors.textMuted,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
        }
    }
}
