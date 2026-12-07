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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.takamura.domain.model.UserPrefs
import com.takamura.ui.LibraryUiState
import com.takamura.ui.TakamuraViewModel
import com.takamura.ui.components.PrismaticGlassSurface
import com.takamura.ui.components.TakamuraSwitch
import com.takamura.ui.theme.LocalTakamuraColors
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
            .graphicsLayer {
                val s = 1f - backProgress * 0.08f
                scaleX = s
                scaleY = s
                alpha = 1f - backProgress * 0.25f
            },
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 12.dp, bottom = 54.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "settings_header") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PrismaticGlassSurface(
                    modifier = Modifier
                        .size(44.dp)
                        .clickable {
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            onBack()
                        },
                    shape = CircleShape,
                    elevated = true
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = colors.textPrimary, modifier = Modifier.size(20.dp))
                    }
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text("Settings", style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
                    Text("Takamura v2.0 · Android 17 · 120Hz AMOLED", color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        item(key = "display_motion_card") {
            PrismaticGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                elevated = true
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text("VISUALS & 120HZ MOTION", color = colors.accent, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp)

                    SettingToggleRow(
                        title = "True AMOLED Black (#000000)",
                        subtitle = "Zero pixel emission background for Redmi Note 14S OLED",
                        checked = prefs.amoledBlack,
                        onCheckedChange = { viewModel.setAmoledBlack(it) }
                    )
                    SettingToggleRow(
                        title = "Dithered Aurora Silk Shader",
                        subtitle = "10-bit band-free AGSL chromatic aura extracted from cover art",
                        checked = prefs.fluidShaderEnabled,
                        onCheckedChange = { viewModel.setFluidShader(it) }
                    )
                    SettingToggleRow(
                        title = "Elastic Harmonic Wave Scrubber",
                        subtitle = "Flowing waveform progress bar with floating timestamp preview",
                        checked = prefs.wavySeekbarEnabled,
                        onCheckedChange = { viewModel.setWavySeekbar(it) }
                    )
                    SettingToggleRow(
                        title = "Default to Spinning Vinyl Turntable",
                        subtitle = "Open Now Playing in 120Hz micro-grooved vinyl mode by default",
                        checked = prefs.vinylModeDefault,
                        onCheckedChange = { viewModel.setVinylModeDefault(it) }
                    )
                }
            }
        }

        item(key = "audio_dsp_card") {
            PrismaticGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(26.dp),
                elevated = true
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Text("AUDIO ENGINE & DSP", color = colors.accentSecondary, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, letterSpacing = 1.2.sp)

                    SettingToggleRow(
                        title = "Pitch-Locked Speed (Time-Stretch)",
                        subtitle = "Turn OFF for analog vinyl / slowed-reverb / nightcore pitch shift",
                        checked = prefs.pitchLockedSpeed,
                        onCheckedChange = { viewModel.setPitchLockedSpeed(it) }
                    )

                    SettingToggleRow(
                        title = "Hardware Audio Offload",
                        subtitle = "Ultra-low power screen-off playback (auto-pauses when EQ is enabled)",
                        checked = prefs.audioOffloadEnabled,
                        onCheckedChange = { viewModel.setAudioOffload(it) }
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Ignore Short Audio Clips (< ${prefs.minDurationSec}s)",
                            color = colors.textPrimary,
                            fontSize = 14.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(0, 15, 20, 30, 60).forEach { sec ->
                                val selected = prefs.minDurationSec == sec
                                val shape = RoundedCornerShape(14.dp)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(38.dp)
                                        .clip(shape)
                                        .background(if (selected) colors.accent.copy(alpha = 0.24f) else colors.subtleSurface)
                                        .border(
                                            0.8.dp,
                                            if (selected) colors.accent.copy(alpha = 0.6f) else colors.hairline,
                                            shape
                                        )
                                        .clickable {
                                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                            viewModel.setMinDurationSec(sec)
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (sec == 0) "Off" else "${sec}s",
                                        color = colors.textPrimary,
                                        fontSize = 12.5.sp,
                                        fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "rescan_card") {
            PrismaticGlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
                        viewModel.manualRescan()
                    },
                shape = RoundedCornerShape(26.dp),
                tintColor = colors.accent
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(colors.accent.copy(alpha = 0.20f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Refresh, null, tint = colors.accent, modifier = Modifier.size(22.dp))
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text("Rebuild Offline Media & Cover Cache", color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${library.allTracks.size} tracks · ${library.albums.size} albums · ${library.folders.size} folders indexed",
                            color = colors.textSecondary,
                            fontSize = 12.sp
                        )
                    }
                }
            }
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
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = colors.textPrimary, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(2.dp))
            Text(subtitle, color = colors.textSecondary, fontSize = 12.sp)
        }
        Spacer(modifier = Modifier.width(14.dp))
        TakamuraSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
