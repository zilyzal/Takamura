package com.takamura.ui.screens.settings

import android.view.HapticFeedbackConstants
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.takamura.domain.model.PlayerStageStyle
import com.takamura.domain.model.ScrubberStyle
import com.takamura.domain.model.ThemePreset
import com.takamura.domain.model.UserPrefs
import com.takamura.ui.LibraryUiState
import com.takamura.ui.TakamuraViewModel
import com.takamura.ui.components.HairlineDivider
import com.takamura.ui.components.SumiCard
import com.takamura.ui.components.TakamuraBottomSheet
import com.takamura.ui.components.TakamuraSwitch
import com.takamura.ui.components.bouncingClickable
import com.takamura.ui.theme.LocalTakamuraColors
import com.takamura.ui.theme.TakamuraMonoFont
import kotlin.coroutines.cancellation.CancellationException

@Composable
fun SettingsScreen(
    library: LibraryUiState,
    prefs: UserPrefs,
    viewModel: TakamuraViewModel,
    onBack: () -> Unit
) {
    val colors = LocalTakamuraColors.current
    val view = LocalView.current
    val allFolders by viewModel.allFoldersState.collectAsStateWithLifecycle()
    var showFolderManager by remember { mutableStateOf(false) }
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
                    Text("TAKAMURA v7.0 MIYABI · ANDROID 17 · 120HZ", color = colors.textMuted, fontFamily = TakamuraMonoFont, fontSize = 10.5.sp)
                }
            }
        }

        // 1. 7 Authentic Japanese Colorways (6 Dark Sumi + Washi Paper Light!)
        item(key = "colorways_card") {
            SumiCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SettingsSectionTitle("COLORWAY", "色彩")
                    ThemePreset.entries.chunked(2).forEach { pair ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            pair.forEach { preset ->
                                val selected = prefs.themePreset == preset
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) colors.surfaceElevated else colors.background)
                                        .border(
                                            width = if (selected) 1.2.dp else 0.6.dp,
                                            color = if (selected) preset.primaryPreview else colors.hairline,
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .bouncingClickable { viewModel.setThemePreset(preset) }
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                Modifier
                                                    .size(13.dp)
                                                    .clip(CircleShape)
                                                    .background(preset.primaryPreview)
                                                    .border(0.5.dp, colors.hairline, CircleShape)
                                            )
                                            Text(preset.jpLabel, color = colors.textMuted, fontSize = 11.sp, maxLines = 1)
                                        }
                                        if (selected) {
                                            Icon(Icons.Rounded.Check, null, tint = preset.primaryPreview, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    Text(preset.label, color = colors.textPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // 2. Display, Text Size & Player View
        item(key = "display_card") {
            SumiCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    SettingsSectionTitle("DISPLAY & TEXT", "表示")

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Text Size", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            com.takamura.domain.model.UiFontScale.entries.forEach { scale ->
                                val selected = prefs.uiFontScale == scale
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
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

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Default Now Playing Stage", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        PlayerStageStyle.entries.chunked(2).forEach { pair ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                pair.forEach { style ->
                                    val selected = prefs.defaultStageStyle == style
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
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

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Scrubber Style", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ScrubberStyle.entries.forEach { style ->
                                val selected = prefs.scrubberStyle == style
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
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
                    SettingToggleRow("Latest Feed Date Headers", "Group recent tracks by Today, This Week, and Earlier", prefs.dateHeadersEnabled) {
                        viewModel.setDateHeadersEnabled(it)
                    }
                }
            }
        }

        // 3. Audio Engine (Non-UI Features!)
        item(key = "audio_engine_card") {
            SumiCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    SettingsSectionTitle("AUDIO ENGINE", "音響")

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
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (selected) colors.primaryButton else colors.background)
                                    .border(0.7.dp, if (selected) colors.primaryButton else colors.hairline, RoundedCornerShape(8.dp))
                                    .bouncingClickable { viewModel.setMinDurationSec(sec) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (sec == 0) "All" else "${sec}s",
                                    color = if (selected) colors.onPrimaryButton else colors.textSecondary,
                                    fontFamily = TakamuraMonoFont,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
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
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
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
                        Text("Manage", color = colors.accent, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }

                    HairlineDivider()

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.surfaceElevated)
                                .border(0.6.dp, colors.hairline, RoundedCornerShape(10.dp))
                                .bouncingClickable { viewModel.manualRescan() },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.Refresh, null, tint = colors.textPrimary, modifier = Modifier.size(16.dp))
                                Text("Rescan (${library.allTracks.size})", color = colors.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.surfaceElevated)
                                .border(0.6.dp, colors.hairline, RoundedCornerShape(10.dp))
                                .bouncingClickable { viewModel.clearPlayHistory() },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.DeleteSweep, null, tint = colors.shuRed, modifier = Modifier.size(16.dp))
                                Text("Clear History", color = colors.shuRed, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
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
