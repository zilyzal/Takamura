package com.takamura.ui.screens.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.takamura.domain.model.AudioStreamInfo
import com.takamura.domain.model.EqualizerState
import com.takamura.domain.model.Track
import com.takamura.domain.model.UserPrefs
import com.takamura.domain.model.formatDuration
import com.takamura.playback.TakamuraAudioTap
import com.takamura.ui.TakamuraViewModel
import com.takamura.ui.components.HairlineDivider
import com.takamura.ui.components.SumiCard
import com.takamura.ui.components.TakamuraBottomSheet
import com.takamura.ui.theme.LocalTakamuraColors
import com.takamura.ui.theme.TakamuraMonoFont
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Japanese Blueprint Hi-Fi Signal Path modal (`信号経路`).
 * Traces the live audio pipeline from source bitstream through Media3 decode,
 * Takamura PCM tap, hardware DSP, and Android 17 AAudio output stage.
 */
@Composable
fun SignalPathSheet(
    track: Track,
    equalizer: EqualizerState,
    prefs: UserPrefs,
    viewModel: TakamuraViewModel,
    onDismiss: () -> Unit
) {
    val colors = LocalTakamuraColors.current
    val playback by viewModel.playbackState.collectAsStateWithLifecycle()
    var streamInfo by remember(track.id) { mutableStateOf<AudioStreamInfo?>(null) }

    LaunchedEffect(track.id) {
        streamInfo = viewModel.inspectAudioStream(track)
    }

    val info = streamInfo
    val isHiRes = (info?.isHiRes == true) || track.isLossless
    val codecName = info?.codecProfile?.takeIf { it.isNotBlank() } ?: track.codecLabel
    val sampleRateLabel = when {
        info == null -> "Probing..."
        info.sampleRateHz <= 0 -> "48.0 kHz"
        info.sampleRateHz % 1000 == 0 -> "${info.sampleRateHz / 1000}.0 kHz"
        else -> "${"%.1f".format(info.sampleRateHz / 1000.0)} kHz"
    }
    val bitDepthLabel = when {
        info == null -> "—"
        info.bitDepth > 0 -> "${info.bitDepth}-bit"
        track.isLossless -> "16/24-bit"
        else -> "16-bit PCM"
    }
    val channelLabel = when (info?.channelCount ?: 2) {
        1 -> "Mono 1ch"
        2 -> "Stereo 2ch"
        else -> "${info?.channelCount}ch Multi"
    }
    val bitrateLabel = if (track.bitrateKbps > 0) "${track.bitrateKbps} kbps" else "Lossless / VBR"

    val hardwareOffloadActive = prefs.audioOffloadEnabled && !equalizer.enabled
    val fftLiveActive = prefs.liveFftEnabled && !hardwareOffloadActive
    val fftSignalFresh = fftLiveActive && TakamuraAudioTap.isSignalFresh()

    val balanceLabel = when {
        abs(prefs.audioBalance) < 0.02f -> "Center"
        prefs.audioBalance < 0f -> "L ${(abs(prefs.audioBalance) * 100f).roundToInt()}%"
        else -> "R ${(abs(prefs.audioBalance) * 100f).roundToInt()}%"
    }
    val speedLabel = "${"%.2f".format(playback.playbackSpeed)}× · ${if (playback.pitchLocked) "Pitch Lock" else "Free Pitch"}"
    val eqPresetName = equalizer.presetNames.getOrElse(equalizer.presetIndex) { "Custom" }

    TakamuraBottomSheet(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Architectural Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "SIGNAL PATH · 信号経路",
                        color = colors.textMuted,
                        fontFamily = TakamuraMonoFont,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                        maxLines = 1,
                        softWrap = false
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = track.title,
                        color = colors.textPrimary,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${track.artist} · ${track.album}",
                        color = colors.textSecondary,
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (isHiRes) {
                    Spacer(Modifier.width(10.dp))
                    SignalStatusBadge(
                        text = "HI-RES",
                        color = colors.emerald
                    )
                }
            }

            // Blueprint Pipeline Chain (5 Vertical Architectural Stages)
            Column(modifier = Modifier.fillMaxWidth()) {
                // 1. Source File (音源)
                SignalBlueprintNode(
                    jpKanji = "音源",
                    stageTitle = "Source File",
                    statusText = if (isHiRes) "HI-RES" else track.codecLabel,
                    nodeColor = if (isHiRes) colors.emerald else colors.accent,
                    isLast = false
                ) {
                    SignalSpecPair("Codec", codecName)
                    SignalSpecPair("Format", "$sampleRateLabel · $bitDepthLabel")
                    SignalSpecPair("Channels", "$channelLabel · $bitrateLabel")
                }

                // 2. Media3 Decoder (復号)
                SignalBlueprintNode(
                    jpKanji = "復号",
                    stageTitle = "Media3 Decoder",
                    statusText = if (hardwareOffloadActive) "OFFLOAD" else "PCM",
                    nodeColor = if (hardwareOffloadActive) colors.amber else colors.accent,
                    isLast = false
                ) {
                    SignalSpecPair(
                        label = "Engine",
                        value = if (hardwareOffloadActive) {
                            "Hardware Offload · DSP Bypass"
                        } else {
                            "ExoPlayer 1.11 · PCM 16/32-bit"
                        }
                    )
                    SignalSpecPair(
                        label = "Flow",
                        value = "Skip Silence: ${if (prefs.skipSilenceEnabled) "On" else "Off"} · Fade: ${if (prefs.smoothFadeEnabled) "On" else "Off"}"
                    )
                }

                // 3. Takamura Audio Tap (処理)
                val tapActive = fftLiveActive || abs(prefs.audioBalance) >= 0.02f || prefs.monoDownmix
                SignalBlueprintNode(
                    jpKanji = "処理",
                    stageTitle = "Takamura Audio Tap",
                    statusText = when {
                        fftSignalFresh -> "LIVE FFT"
                        tapActive -> "ACTIVE"
                        else -> "BYPASS"
                    },
                    nodeColor = if (tapActive) colors.accentSecondary else colors.textMuted,
                    isLast = false
                ) {
                    SignalSpecPair(
                        label = "PCM FFT",
                        value = if (fftLiveActive) {
                            if (fftSignalFresh) "Active · 32-Band Live" else "Active · Ready"
                        } else {
                            "Bypass"
                        }
                    )
                    SignalSpecPair("Balance", "$balanceLabel · Mono: ${if (prefs.monoDownmix) "Active" else "Stereo"}")
                    SignalSpecPair("Tempo", speedLabel)
                }

                // 4. Hardware DSP (音響)
                SignalBlueprintNode(
                    jpKanji = "音響",
                    stageTitle = "Hardware DSP",
                    statusText = if (equalizer.enabled) "ACTIVE" else "BYPASS",
                    nodeColor = if (equalizer.enabled) colors.accent else colors.textMuted,
                    isLast = false
                ) {
                    SignalSpecPair(
                        label = "Equalizer",
                        value = if (equalizer.enabled) "Active · $eqPresetName" else "Flat Bypass"
                    )
                    SignalSpecPair(
                        label = "Dynamics",
                        value = "Bass ${equalizer.bassBoostStrength / 10}% · Width ${equalizer.virtualizerStrength / 10}%"
                    )
                    SignalSpecPair(
                        label = "Gain / Room",
                        value = "+${"%.1f".format(equalizer.loudnessGainMb / 100f)} dB · ${equalizer.reverbPreset.label}"
                    )
                }

                // 5. Output Stage (出力)
                SignalBlueprintNode(
                    jpKanji = "出力",
                    stageTitle = "Output Stage",
                    statusText = "HI-FI SINK",
                    nodeColor = colors.emerald,
                    isLast = true
                ) {
                    SignalSpecPair(
                        label = "Sink",
                        value = "AAudio / Android 17 Hi-Fi Sink · 120Hz UI Sync"
                    )
                }
            }

            // Source File Path & Storage Telemetry Footer
            SumiCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "FILE ARCHIVE · 保存先",
                            color = colors.textMuted,
                            fontFamily = TakamuraMonoFont,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                            maxLines = 1,
                            softWrap = false
                        )
                        Text(
                            text = "${track.sizeMbLabel} · ${formatDuration(track.durationMs)}",
                            color = colors.textSecondary,
                            fontFamily = TakamuraMonoFont,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    HairlineDivider()
                    Text(
                        text = track.filePath.ifBlank { track.contentUri.toString() },
                        color = colors.textSecondary,
                        fontFamily = TakamuraMonoFont,
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                    )
                }
            }

            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun SignalBlueprintNode(
    jpKanji: String,
    stageTitle: String,
    statusText: String,
    nodeColor: Color,
    isLast: Boolean,
    content: @Composable () -> Unit
) {
    val colors = LocalTakamuraColors.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        // Left Blueprint Connector Column
        Column(
            modifier = Modifier
                .width(24.dp)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .clip(CircleShape)
                    .background(nodeColor.copy(alpha = 0.20f))
                    .border(1.dp, nodeColor.copy(alpha = 0.72f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(nodeColor)
                )
            }
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(1.2.dp)
                        .weight(1f)
                        .background(nodeColor.copy(alpha = 0.35f))
                )
            }
        }

        Spacer(Modifier.width(8.dp))

        // Right Architectural Spec Card
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(bottom = if (isLast) 0.dp else 10.dp)
        ) {
            SumiCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                elevated = false
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = jpKanji,
                                color = nodeColor,
                                fontFamily = TakamuraMonoFont,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = stageTitle,
                                color = colors.textPrimary,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(6.dp))
                        SignalStatusBadge(text = statusText, color = nodeColor)
                    }
                    content()
                }
            }
        }
    }
}

@Composable
private fun SignalStatusBadge(
    text: String,
    color: Color
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(color.copy(alpha = 0.14f))
            .border(0.6.dp, color.copy(alpha = 0.42f), RoundedCornerShape(5.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = color,
            fontFamily = TakamuraMonoFont,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 0.5.sp,
            maxLines = 1,
            softWrap = false
        )
    }
}

@Composable
private fun SignalSpecPair(
    label: String,
    value: String
) {
    val colors = LocalTakamuraColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label.uppercase(),
            color = colors.textMuted,
            fontFamily = TakamuraMonoFont,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(end = 10.dp)
        )
        Text(
            text = value,
            color = colors.textSecondary,
            fontFamily = TakamuraMonoFont,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}
