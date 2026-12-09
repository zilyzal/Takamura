package com.takamura.ui.screens.settings

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FolderOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.takamura.domain.model.PlayerStageStyle
import com.takamura.domain.model.ScrubberStyle
import com.takamura.domain.model.ThemePreset
import com.takamura.domain.model.UiFontScale
import com.takamura.domain.model.UserPrefs
import com.takamura.ui.LibraryUiState
import com.takamura.ui.TakamuraViewModel
import com.takamura.ui.components.HairlineDivider
import com.takamura.ui.components.PrecisionWaveScrubber
import com.takamura.ui.components.SumiCard
import com.takamura.ui.components.TakamuraBottomSheet
import com.takamura.ui.components.TakamuraSwitch
import com.takamura.ui.components.bouncingClickable
import com.takamura.ui.motion.StudioWaveformScrubber
import com.takamura.ui.theme.LocalTakamuraColors
import com.takamura.ui.theme.TakamuraMonoFont
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.abs

@Composable
fun SettingsScreen(
    library: LibraryUiState,
    prefs: UserPrefs,
    viewModel: TakamuraViewModel,
    onBack: () -> Unit
) {
    val colors = LocalTakamuraColors.current
    val allFolders by viewModel.allFoldersState.collectAsStateWithLifecycle()
    var showFolderManager by remember { mutableStateOf(false) }
    var showClearHistoryConfirm by remember { mutableStateOf(false) }
    var previewPositionMs by remember { mutableLongStateOf(92_000L) }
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

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .graphicsLayer {
                val s = 1f - backProgress * 0.08f
                scaleX = s
                scaleY = s
                alpha = 1f - backProgress * 0.25f
            },
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 52.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "settings_header") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SumiCard(
                    modifier = Modifier
                        .size(48.dp)
                        .bouncingClickable(onClick = onBack),
                    shape = CircleShape
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = colors.textPrimary, modifier = Modifier.size(21.dp))
                    }
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Settings", color = colors.textPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.6).sp)
                        Text("設定", color = colors.textMuted, fontSize = 12.sp, modifier = Modifier.padding(top = 2.dp))
                    }
                    Text("TAKAMURA v8.0 SHINRA · ANDROID 17 · 120HZ", color = colors.textMuted, fontFamily = TakamuraMonoFont, fontSize = 10.5.sp)
                }
            }
        }

        // 1. 7 Authentic Japanese Colorways with Live Mini-UI Preview Strips
        item(key = "colorways_card") {
            SumiCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SettingsSectionTitle("COLORWAY", "色彩")
                    ThemePreset.entries.chunked(2).forEach { pair ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { preset ->
                                val selected = prefs.themePreset == preset
                                val effectiveAccent = if (preset == ThemePreset.ADAPTIVE_OBI) colors.accent else preset.primaryPreview
                                val previewIsLight = preset == ThemePreset.WASHI_LIGHT
                                val previewSurface = if (previewIsLight) Color(0xFFF7F6F2) else Color(0xFF141418)
                                val previewBarPrimary = if (previewIsLight) Color(0xFF1F1F24) else Color(0xFFE4E4EA)
                                val previewBarMuted = if (previewIsLight) Color(0xFFA0A0A8) else Color(0xFF565660)

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) colors.surfaceElevated else colors.background)
                                        .border(
                                            width = if (selected) 1.25.dp else 0.6.dp,
                                            color = if (selected) effectiveAccent else colors.hairline,
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        .bouncingClickable { viewModel.setThemePreset(preset) }
                                        .padding(11.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    // Miniature UI Preview Strip (surface bar + accent pill + two hairline text bars)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(30.dp)
                                            .clip(RoundedCornerShape(7.dp))
                                            .background(previewSurface)
                                            .border(0.6.dp, colors.hairline, RoundedCornerShape(7.dp))
                                            .padding(horizontal = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(effectiveAccent)
                                        )
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(3.5.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(0.78f)
                                                    .height(3.dp)
                                                    .clip(CircleShape)
                                                    .background(previewBarPrimary)
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(0.48f)
                                                    .height(2.5.dp)
                                                    .clip(CircleShape)
                                                    .background(previewBarMuted)
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .width(14.dp)
                                                .height(6.dp)
                                                .clip(CircleShape)
                                                .background(effectiveAccent.copy(alpha = 0.85f))
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = preset.label,
                                                color = colors.textPrimary,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = preset.jpLabel,
                                                color = colors.textMuted,
                                                fontFamily = TakamuraMonoFont,
                                                fontSize = 10.sp,
                                                maxLines = 1
                                            )
                                        }
                                        if (selected) {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "Selected",
                                                tint = effectiveAccent,
                                                modifier = Modifier.size(16.dp)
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

        // 2. Display, Text Size, 5-Stage Picker & Live Interactive Scrubber Preview
        item(key = "display_card") {
            SumiCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    SettingsSectionTitle("DISPLAY & STAGE", "表示・舞台")

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Text Size", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            UiFontScale.entries.forEach { scale ->
                                val selected = prefs.uiFontScale == scale
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 42.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) colors.primaryButton else colors.background)
                                        .border(0.7.dp, if (selected) colors.primaryButton else colors.hairline, RoundedCornerShape(10.dp))
                                        .bouncingClickable { viewModel.setUiFontScale(scale) }
                                        .padding(horizontal = 4.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = scale.label,
                                        color = if (selected) colors.onPrimaryButton else colors.textSecondary,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    HairlineDivider()

                    // 5-Stage Picker (including Kintsugi · 金継)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Default Now Playing Stage", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        PlayerStageStyle.entries.chunked(2).forEach { pair ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                pair.forEach { style ->
                                    val selected = prefs.defaultStageStyle == style
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 52.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (selected) colors.primaryButton else colors.background)
                                            .border(0.7.dp, if (selected) colors.primaryButton else colors.hairline, RoundedCornerShape(12.dp))
                                            .bouncingClickable { viewModel.setDefaultStageStyle(style) }
                                            .padding(horizontal = 8.dp, vertical = 10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = style.label,
                                            color = if (selected) colors.onPrimaryButton else colors.textPrimary,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = style.jpLabel,
                                            color = if (selected) colors.onPrimaryButton.copy(alpha = 0.72f) else colors.textMuted,
                                            fontFamily = TakamuraMonoFont,
                                            fontSize = 9.5.sp,
                                            maxLines = 1
                                        )
                                    }
                                }
                                if (pair.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }

                    HairlineDivider()

                    // Live Interactive Scrubber Preview + 3-Way Selector
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Scrubber Style", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.background)
                                .border(0.6.dp, colors.hairline, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "LIVE PREVIEW · ${prefs.scrubberStyle.label.uppercase()}",
                                color = colors.textMuted,
                                fontFamily = TakamuraMonoFont,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.9.sp,
                                maxLines = 1
                            )
                            when (prefs.scrubberStyle) {
                                ScrubberStyle.WAVEFORM -> StudioWaveformScrubber(
                                    trackId = 808L,
                                    positionMs = previewPositionMs,
                                    durationMs = 214_000L,
                                    isPlaying = true,
                                    onSeekFraction = { frac -> previewPositionMs = (frac * 214_000L).toLong() }
                                )
                                ScrubberStyle.HARMONIC -> PrecisionWaveScrubber(
                                    positionMs = previewPositionMs,
                                    durationMs = 214_000L,
                                    isPlaying = true,
                                    wavyEnabled = true,
                                    onSeekFraction = { frac -> previewPositionMs = (frac * 214_000L).toLong() }
                                )
                                ScrubberStyle.MINIMAL -> PrecisionWaveScrubber(
                                    positionMs = previewPositionMs,
                                    durationMs = 214_000L,
                                    isPlaying = true,
                                    wavyEnabled = false,
                                    onSeekFraction = { frac -> previewPositionMs = (frac * 214_000L).toLong() }
                                )
                            }
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ScrubberStyle.entries.forEach { style ->
                                val selected = prefs.scrubberStyle == style
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 50.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (selected) colors.primaryButton else colors.background)
                                        .border(0.7.dp, if (selected) colors.primaryButton else colors.hairline, RoundedCornerShape(12.dp))
                                        .bouncingClickable { viewModel.setScrubberStyle(style) }
                                        .padding(horizontal = 6.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = style.label,
                                        color = if (selected) colors.onPrimaryButton else colors.textPrimary,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = style.jpLabel,
                                        color = if (selected) colors.onPrimaryButton.copy(alpha = 0.72f) else colors.textMuted,
                                        fontFamily = TakamuraMonoFont,
                                        fontSize = 9.5.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }

                    HairlineDivider()

                    if (!colors.isLight) {
                        SettingToggleRow("Pure AMOLED Black (#000000)", "Zero pixel emission on OLED displays", prefs.amoledBlack) {
                            viewModel.setAmoledBlack(it)
                        }
                    }
                    SettingToggleRow("Silk Mesh Ambient Backdrop", "Zero-banding album color silk glow in Now Playing", prefs.fluidShaderEnabled) {
                        viewModel.setFluidShader(it)
                    }
                    SettingToggleRow("Holographic 3D Album Tilt", "Gyroscope micro-parallax & thin-film foil sheen on album jacket", prefs.holographicTiltEnabled) {
                        viewModel.setHolographicTiltEnabled(it)
                    }
                    SettingToggleRow("Latest Feed Date Headers", "Group recent tracks by Today, This Week, and Earlier", prefs.dateHeadersEnabled) {
                        viewModel.setDateHeadersEnabled(it)
                    }
                }
            }
        }

        // 3. Pro Audio Engine Card
        item(key = "audio_engine_card") {
            SumiCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    SettingsSectionTitle("PRO AUDIO ENGINE", "音響処理")

                    SettingToggleRow(
                        title = "Live PCM FFT Visualizer",
                        subtitle = "Feed real-time 32-band PCM audio spectrum to Waves & Kintsugi stages",
                        checked = prefs.liveFftEnabled
                    ) { viewModel.setLiveFftEnabled(it) }

                    SettingToggleRow(
                        title = "Skip Silence",
                        subtitle = "Automatically trim quiet gaps & long silent outros via ExoPlayer",
                        checked = prefs.skipSilenceEnabled
                    ) { viewModel.setSkipSilence(it) }

                    SettingToggleRow(
                        title = "Smooth Analog Fade",
                        subtitle = "180ms gentle volume ramp on Play/Pause instead of abrupt cuts",
                        checked = prefs.smoothFadeEnabled
                    ) { viewModel.setSmoothFade(it) }

                    SettingToggleRow(
                        title = "Pitch-Locked Speed",
                        subtitle = "Maintain natural vocal pitch across 0.75×–2.0× tempo",
                        checked = prefs.pitchLockedSpeed
                    ) { viewModel.setPitchLockedSpeed(it) }

                    SettingToggleRow(
                        title = "Hardware Audio Offload",
                        subtitle = "Low-power DSP decode (automatically pauses when EQ or Skip Silence is active)",
                        checked = prefs.audioOffloadEnabled
                    ) { viewModel.setAudioOffload(it) }

                    HairlineDivider()

                    SettingToggleRow(
                        title = "Insert After Last Queued (FIFO)",
                        subtitle = "Queue consecutive \"Play Next\" picks in the order you tap them",
                        checked = prefs.insertAfterLastQueued
                    ) { viewModel.setInsertAfterLastQueued(it) }

                    SettingToggleRow(
                        title = "Mono Downmix",
                        subtitle = "Sum stereo channels cleanly for single-earbud or mono listening",
                        checked = prefs.monoDownmix
                    ) { viewModel.setMonoDownmix(it) }

                    // L/R Channel Balance Compact Pill Selector
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("L/R Channel Balance", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        val balanceOptions = remember {
                            listOf(
                                "L 50%" to -0.5f,
                                "L 20%" to -0.2f,
                                "Center" to 0f,
                                "R 20%" to 0.2f,
                                "R 50%" to 0.5f
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            balanceOptions.forEach { (label, value) ->
                                val selected = abs(prefs.audioBalance - value) < 0.05f
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 42.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (selected) colors.primaryButton else colors.background)
                                        .border(0.7.dp, if (selected) colors.primaryButton else colors.hairline, RoundedCornerShape(8.dp))
                                        .bouncingClickable { viewModel.setAudioBalance(value) }
                                        .padding(horizontal = 3.dp, vertical = 9.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        color = if (selected) colors.onPrimaryButton else colors.textSecondary,
                                        fontFamily = TakamuraMonoFont,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    HairlineDivider()

                    // Sleep Timer Fade & Shake-to-Extend
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Sleep Timer Fade-Out", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(5, 10, 20, 30).forEach { sec ->
                                val selected = prefs.sleepFadeSec == sec
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 42.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (selected) colors.primaryButton else colors.background)
                                        .border(0.7.dp, if (selected) colors.primaryButton else colors.hairline, RoundedCornerShape(8.dp))
                                        .bouncingClickable { viewModel.setSleepFadeSec(sec) }
                                        .padding(horizontal = 4.dp, vertical = 9.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "${sec}s",
                                        color = if (selected) colors.onPrimaryButton else colors.textSecondary,
                                        fontFamily = TakamuraMonoFont,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    SettingToggleRow(
                        title = "Shake to Extend Sleep Timer",
                        subtitle = "Gently shake device during sleep fade-out to add +10 minutes",
                        checked = prefs.sleepShakeToExtend
                    ) { viewModel.setSleepShakeToExtend(it) }
                }
            }
        }

        // 4. Library Hygiene & Folder Blacklist
        item(key = "library_hygiene_card") {
            SumiCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(13.dp)) {
                    SettingsSectionTitle("LIBRARY HYGIENE", "書庫管理")

                    Text("Minimum Track Duration", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0, 15, 20, 30, 60).forEach { sec ->
                            val selected = prefs.minDurationSec == sec
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 44.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) colors.primaryButton else colors.background)
                                    .border(0.7.dp, if (selected) colors.primaryButton else colors.hairline, RoundedCornerShape(8.dp))
                                    .bouncingClickable { viewModel.setMinDurationSec(sec) }
                                    .padding(horizontal = 4.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (sec == 0) "All" else "${sec}s",
                                    color = if (selected) colors.onPrimaryButton else colors.textSecondary,
                                    fontFamily = TakamuraMonoFont,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    HairlineDivider()

                    // Folder Blacklist Manager
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showFolderManager = true }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier.weight(1f).padding(end = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(11.dp)
                        ) {
                            Icon(Icons.Rounded.FolderOff, null, tint = colors.accent, modifier = Modifier.size(20.dp))
                            Column {
                                Text("Folder Filter & Blacklist", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                                Text(
                                    text = if (prefs.excludedFolders.isEmpty()) "All ${allFolders.size} audio folders visible" else "${prefs.excludedFolders.size} folders hidden",
                                    color = colors.textSecondary,
                                    fontSize = 12.sp
                                )
                            }
                        }
                        Text("Manage", color = colors.accent, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }

                    HairlineDivider()

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.surfaceElevated)
                                .border(0.6.dp, colors.hairline, RoundedCornerShape(10.dp))
                                .bouncingClickable { viewModel.manualRescan() }
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.Refresh, null, tint = colors.textPrimary, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "Rescan (${library.allTracks.size})",
                                    color = colors.textPrimary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.surfaceElevated)
                                .border(0.6.dp, colors.hairline, RoundedCornerShape(10.dp))
                                .bouncingClickable { showClearHistoryConfirm = true }
                                .padding(horizontal = 8.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.DeleteSweep, null, tint = colors.shuRed, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "Clear History",
                                    color = colors.shuRed,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showClearHistoryConfirm) {
        TakamuraBottomSheet(onDismiss = { showClearHistoryConfirm = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.DeleteSweep, null, tint = colors.shuRed, modifier = Modifier.size(22.dp))
                    Text(
                        text = "Clear Listening History?",
                        color = colors.textPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "This resets all track play counts, recent history, listening streaks, and heatmap insights. Your local audio files, loved tracks, and playlists will remain untouched.",
                    color = colors.textSecondary,
                    fontSize = 13.sp,
                    lineHeight = 19.sp
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.surfaceElevated)
                            .border(0.7.dp, colors.hairline, RoundedCornerShape(12.dp))
                            .bouncingClickable { showClearHistoryConfirm = false }
                            .padding(horizontal = 12.dp, vertical = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Cancel",
                            color = colors.textPrimary,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(colors.shuRed)
                            .bouncingClickable {
                                viewModel.clearPlayHistory()
                                showClearHistoryConfirm = false
                            }
                            .padding(horizontal = 12.dp, vertical = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Clear History",
                            color = Color.White,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }

    if (showFolderManager) {
        TakamuraBottomSheet(onDismiss = { showFolderManager = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Folder Filter", color = colors.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Text(
                    text = "Toggle off folders (such as voice notes or call recordings) to exclude them from Takamura.",
                    color = colors.textSecondary,
                    fontSize = 12.5.sp
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(allFolders, key = { it.path }) { folder ->
                        val included = folder.path !in prefs.excludedFolders
                        SumiCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                    Text(folder.name, color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${folder.trackCount} tracks · ${folder.path}", color = colors.textMuted, fontFamily = TakamuraMonoFont, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                TakamuraSwitch(
                                    checked = included,
                                    onCheckedChange = { viewModel.toggleExcludedFolder(folder.path) }
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}

@Composable
private fun SettingsSectionTitle(label: String, jpLabel: String) {
    val colors = LocalTakamuraColors.current
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
        Box(Modifier.size(5.dp).clip(CircleShape).background(colors.accent))
        Text(
            text = "$label · $jpLabel",
            color = colors.textSecondary,
            fontFamily = TakamuraMonoFont,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.1.sp
        )
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = LocalTakamuraColors.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 14.dp)) {
            Text(title, color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, color = colors.textSecondary, fontSize = 12.sp)
        }
        TakamuraSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
