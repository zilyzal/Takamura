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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.takamura.domain.model.PlayerStageStyle
import com.takamura.domain.model.ThemePreset
import com.takamura.domain.model.UserPrefs
import com.takamura.ui.LibraryUiState
import com.takamura.ui.TakamuraViewModel
import com.takamura.ui.components.TactileSurface
import com.takamura.ui.components.TakamuraSwitch
import com.takamura.ui.components.bouncingClickable
import com.takamura.ui.theme.LocalTakamuraColors
import com.takamura.ui.theme.TakamuraDisplayFont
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
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 54.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Editorial Header
        item(key = "settings_header") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TactileSurface(
                    modifier = Modifier
                        .size(44.dp)
                        .bouncingClickable(onClick = onBack),
                    shape = CircleShape,
                    elevated = true
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = colors.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text(
                        text = "ATELIER & ENGINE",
                        color = colors.accent,
                        fontFamily = TakamuraMonoFont,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.4.sp
                    )
                    Text(
                        text = "Preferences",
                        fontFamily = TakamuraDisplayFont,
                        fontStyle = FontStyle.Italic,
                        fontSize = 34.sp,
                        lineHeight = 36.sp,
                        color = colors.textPrimary
                    )
                }
            }
        }

        // 1. Live 6-Theme Visual Atelier Picker
        item(key = "theme_atelier") {
            TactileSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                elevated = true
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "COLOR ATMOSPHERE",
                        color = colors.accent,
                        fontFamily = TakamuraMonoFont,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                    val rows = ThemePreset.entries.chunked(2)
                    rows.forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { preset ->
                                val selected = prefs.themePreset == preset
                                ThemeSwatchCard(
                                    preset = preset,
                                    selected = selected,
                                    onClick = { viewModel.setThemePreset(preset) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Default Now Playing Visual Stage Picker
        item(key = "stage_style_picker") {
            TactileSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                elevated = true
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "NOW PLAYING STAGE",
                        color = colors.accent,
                        fontFamily = TakamuraMonoFont,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                    PlayerStageStyle.entries.forEach { style ->
                        val selected = prefs.defaultStageStyle == style
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(if (selected) colors.accent.copy(alpha = 0.14f) else colors.subtleSurface)
                                .border(
                                    width = if (selected) 1.dp else 0.5.dp,
                                    color = if (selected) colors.accent.copy(alpha = 0.55f) else colors.hairline,
                                    shape = RoundedCornerShape(16.dp)
                                )
                                .bouncingClickable(scaleDown = 0.97f) {
                                    viewModel.setDefaultStageStyle(style)
                                }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = style.label,
                                    color = if (selected) colors.accent else colors.textPrimary,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = style.subtitle,
                                    color = colors.textSecondary,
                                    fontSize = 12.sp
                                )
                            }
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(colors.accent),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Check, null, tint = colors.onAccent, modifier = Modifier.size(15.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // 3. Display & 120Hz Motion
        item(key = "display_motion_card") {
            TactileSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                elevated = true
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "DISPLAY & 120HZ MOTION",
                        color = colors.accent,
                        fontFamily = TakamuraMonoFont,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )

                    SettingToggleRow(
                        title = "True AMOLED Black (#000000)",
                        subtitle = "Pure pixel-off canvas for Redmi Note 14S AMOLED",
                        checked = prefs.amoledBlack,
                        onCheckedChange = { viewModel.setAmoledBlack(it) }
                    )
                    SettingToggleRow(
                        title = "Blurred Artwork Atmosphere",
                        subtitle = "Pre-blurred cover art wash with organic drift & film dithering",
                        checked = prefs.fluidShaderEnabled,
                        onCheckedChange = { viewModel.setFluidShader(it) }
                    )
                    SettingToggleRow(
                        title = "Harmonic Wave Scrubber",
                        subtitle = "Flowing waveform seekbar with A–B loop brackets",
                        checked = prefs.wavySeekbarEnabled,
                        onCheckedChange = { viewModel.setWavySeekbar(it) }
                    )
                }
            }
        }

        // 4. Audio Engine & DSP
        item(key = "audio_dsp_card") {
            TactileSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                elevated = true
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text(
                        text = "AUDIO ENGINE & DSP",
                        color = colors.accentSecondary,
                        fontFamily = TakamuraMonoFont,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                    SettingToggleRow(
                        title = "Pitch-Locked Speed Control",
                        subtitle = "Preserve natural vocal pitch across 0.75×–2.0× speeds",
                        checked = prefs.pitchLockedSpeed,
                        onCheckedChange = { viewModel.setPitchLockedSpeed(it) }
                    )
                    SettingToggleRow(
                        title = "Hardware Audio Offload",
                        subtitle = "Ultra-low power DSP decode (disables software EQ when active)",
                        checked = prefs.audioOffloadEnabled,
                        onCheckedChange = { viewModel.setAudioOffload(it) }
                    )
                }
            }
        }

        // 5. Library Scanner
        item(key = "library_scanner_card") {
            TactileSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                elevated = true
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Text(
                        text = "LOCAL LIBRARY SCANNER",
                        color = colors.emerald,
                        fontFamily = TakamuraMonoFont,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )

                    Text(
                        text = "Minimum Track Length Filter",
                        color = colors.textPrimary,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(0, 15, 20, 30, 60).forEach { sec ->
                            val selected = prefs.minDurationSec == sec
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) colors.accent else colors.subtleSurface)
                                    .border(
                                        0.7.dp,
                                        if (selected) colors.accent else colors.hairline,
                                        RoundedCornerShape(14.dp)
                                    )
                                    .clickable {
                                        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                        viewModel.setMinDurationSec(sec)
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = if (sec == 0) "All" else "${sec}s",
                                    color = if (selected) colors.onAccent else colors.textSecondary,
                                    fontFamily = TakamuraMonoFont,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.accent.copy(alpha = 0.14f))
                            .border(0.8.dp, colors.accent.copy(alpha = 0.38f), RoundedCornerShape(16.dp))
                            .bouncingClickable { viewModel.manualRescan() },
                        contentAlignment = Alignment.Center
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Refresh, null, tint = colors.accent, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Rescan Device Storage (${library.allTracks.size} tracks)",
                                color = colors.accent,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // 6. Signature Edition Footer
        item(key = "edition_footer") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Takamura — Kissa Edition",
                    fontFamily = TakamuraDisplayFont,
                    fontStyle = FontStyle.Italic,
                    fontSize = 24.sp,
                    color = colors.textPrimary
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "v3.0.0 · ANDROID 17 · 120HZ AMOLED · HELIO G99-ULTRA TUNED",
                    fontFamily = TakamuraMonoFont,
                    fontSize = 9.5.sp,
                    color = colors.textMuted,
                    letterSpacing = 0.8.sp
                )
            }
        }
    }
}

@Composable
private fun ThemeSwatchCard(
    preset: ThemePreset,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTakamuraColors.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) preset.primaryPreview.copy(alpha = 0.14f) else colors.subtleSurface)
            .border(
                width = if (selected) 1.2.dp else 0.6.dp,
                color = if (selected) preset.primaryPreview else colors.hairline,
                shape = RoundedCornerShape(18.dp)
            )
            .bouncingClickable(scaleDown = 0.95f, onClick = onClick)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(preset.primaryPreview)
                )
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(preset.secondaryPreview)
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Selected",
                    tint = preset.primaryPreview,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Column {
            Text(
                text = preset.label,
                color = colors.textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = preset.subtitle,
                color = colors.textSecondary,
                fontSize = 10.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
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
            Text(
                text = title,
                color = colors.textPrimary,
                fontSize = 14.5.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = colors.textSecondary,
                fontSize = 12.sp
            )
        }
        TakamuraSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
