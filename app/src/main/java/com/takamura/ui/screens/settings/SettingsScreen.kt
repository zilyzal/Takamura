package com.takamura.ui.screens.settings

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
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.takamura.ui.TakamuraUiState
import com.takamura.ui.TakamuraViewModel
import com.takamura.ui.components.LiquidGlassSurface
import com.takamura.ui.theme.LocalTakamuraColors

@Composable
fun SettingsScreen(
    uiState: TakamuraUiState,
    viewModel: TakamuraViewModel,
    onBack: () -> Unit
) {
    val colors = LocalTakamuraColors.current
    val prefs = uiState.prefs

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 48.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "settings_top") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                LiquidGlassSurface(
                    modifier = Modifier
                        .size(44.dp)
                        .clickable(onClick = onBack),
                    shape = CircleShape,
                    elevated = true
                ) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back", tint = colors.textPrimary)
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text("Settings", color = colors.textPrimary, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Text("Takamura · 120Hz AMOLED Engine", color = colors.textSecondary, fontSize = 12.sp)
                }
            }
        }

        item(key = "visual_settings") {
            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                elevated = true
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Display & Motion", color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)

                    SettingSwitchRow(
                        title = "Pure AMOLED Black",
                        subtitle = "Zero-emission #000000 OLED canvas",
                        checked = prefs.amoledBlack,
                        onCheckedChange = { viewModel.setAmoledBlack(it) }
                    )
                    SettingSwitchRow(
                        title = "Fluid Chromatic Shader",
                        subtitle = "Lightweight Mali-G57 AGSL album-art backdrop",
                        checked = prefs.fluidShaderEnabled,
                        onCheckedChange = { viewModel.setFluidShader(it) }
                    )
                    SettingSwitchRow(
                        title = "Expressive Wavy Seekbar",
                        subtitle = "Animated organic wave progress bar",
                        checked = prefs.wavySeekbarEnabled,
                        onCheckedChange = { viewModel.setWavySeekbar(it) }
                    )
                }
            }
        }

        item(key = "audio_settings") {
            LiquidGlassSurface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                elevated = true
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Audio Engine & Library", color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)

                    SettingSwitchRow(
                        title = "Hardware Audio Offload",
                        subtitle = "Lower CPU wakeups during screen-off playback (disables EQ when active)",
                        checked = prefs.audioOffloadEnabled,
                        onCheckedChange = { viewModel.setAudioOffload(it) }
                    )

                    Text(
                        text = "Hide Short Audio Clips (< ${prefs.minDurationSec}s)",
                        color = colors.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0, 15, 30, 60).forEach { sec ->
                            val selected = prefs.minDurationSec == sec
                            LiquidGlassSurface(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .clickable { viewModel.setMinDurationSec(sec) },
                                shape = RoundedCornerShape(14.dp),
                                tintColor = if (selected) colors.accent else null
                            ) {
                                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                    Text(
                                        text = if (sec == 0) "Off" else "${sec}s",
                                        color = colors.textPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "library_scan") {
            LiquidGlassSurface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { viewModel.refreshPermissionAndRescan() },
                shape = RoundedCornerShape(24.dp),
                tintColor = colors.accent
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Refresh, null, tint = colors.accent, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text("Rescan Local Music", color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${uiState.allTracks.size} tracks · ${uiState.albums.size} albums · ${uiState.folders.size} folders",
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
private fun SettingSwitchRow(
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
            Text(title, color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = colors.textSecondary, fontSize = 12.sp)
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
