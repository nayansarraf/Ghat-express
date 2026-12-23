package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.PlayerProfileEntity
import com.example.ui.theme.CastIronGlass
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.GoldenMarigold
import com.example.ui.theme.GoldenMarigoldBright
import com.example.ui.theme.HazardRed
import com.example.ui.theme.MonsoonTealBright
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.SandstoneDusk
import com.example.ui.theme.SandstoneMist
import com.example.ui.theme.SmokedTeak
import com.example.ui.theme.TarnishedBrass

@Composable
fun SettingsDialog(
    profile: PlayerProfileEntity,
    onUpdateAudio: (enabled: Boolean, sfx: Float, ambient: Float) -> Unit,
    onUpdateGameSettings: (
        driverName: String,
        difficultyPreset: String,
        trafficDensity: String,
        metricUnits: Boolean,
        autoAssistSystems: Boolean,
        showScienceHud: Boolean,
        highParticles: Boolean,
        hapticsEnabled: Boolean
    ) -> Unit,
    onResetProgress: () -> Unit,
    onDismiss: () -> Unit
) {
    var confirmReset by remember { mutableStateOf(false) }
    var draftName by remember(profile.driverName) { mutableStateOf(profile.driverName) }

    fun push(
        driverName: String = draftName.ifBlank { "Raju Sharma" },
        diff: String = profile.difficultyPreset,
        traffic: String = profile.trafficDensity,
        metric: Boolean = profile.metricUnits,
        assist: Boolean = profile.autoAssistSystems,
        science: Boolean = profile.showScienceHud,
        particles: Boolean = profile.highParticles,
        haptics: Boolean = profile.hapticsEnabled
    ) {
        onUpdateGameSettings(driverName, diff, traffic, metric, assist, science, particles, haptics)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xB80A0D11)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .width(560.dp)
                .fillMaxHeight(0.88f)
                .background(CastIronGlass, RoundedCornerShape(20.dp))
                .border(1.5.dp, TarnishedBrass, RoundedCornerShape(20.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("GAME SETTINGS", fontFamily = DisplayFontFamily, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = GoldenMarigoldBright, letterSpacing = 2.sp)
                    Text("Driver profile, realism difficulty, units, graphics & audio", color = SandstoneMist, fontSize = 10.sp)
                }
                Column(
                    modifier = Modifier
                        .background(GoldenMarigold.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
                        .border(1.dp, TarnishedBrass.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Text("EARLY DEMO", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = GoldenMarigoldBright, letterSpacing = 1.sp)
                    Text("Proudly Made in India", fontSize = 8.sp, color = ParchmentCream)
                }
            }

            Column(
                modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Driver Profile
                SettingsSectionHeader("DRIVER PROFILE")
                OutlinedTextField(
                    value = draftName,
                    onValueChange = {
                        draftName = it.take(22)
                        push(driverName = draftName.ifBlank { "Raju Sharma" })
                    },
                    label = { Text("Driver Name", color = SandstoneMist) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = GoldenMarigold,
                        unfocusedBorderColor = TarnishedBrass.copy(alpha = 0.55f),
                        focusedTextColor = ParchmentCream,
                        unfocusedTextColor = ParchmentCream
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("settings_driver_name")
                )

                // Difficulty & Realism
                SettingsSectionHeader("SIMULATION DIFFICULTY")
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("EASY", "REALISTIC", "EXTREME").forEach { mode ->
                        SettingsChoicePill(
                            label = mode,
                            selected = profile.difficultyPreset == mode,
                            accent = if (mode == "EXTREME") HazardRed else GoldenMarigold,
                            modifier = Modifier.weight(1f)
                        ) { push(diff = mode) }
                    }
                }

                // Traffic Density
                SettingsSectionHeader("HIGHWAY TRAFFIC DENSITY")
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("LOW", "NORMAL", "HEAVY").forEach { density ->
                        SettingsChoicePill(
                            label = density,
                            selected = profile.trafficDensity == density,
                            accent = MonsoonTealBright,
                            modifier = Modifier.weight(1f)
                        ) { push(traffic = density) }
                    }
                }

                // Speed Units
                SettingsSectionHeader("DASHBOARD UNITS")
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SettingsChoicePill("KM/H (METRIC)", profile.metricUnits, GoldenMarigold, Modifier.weight(1f)) { push(metric = true) }
                    SettingsChoicePill("MPH (IMPERIAL)", !profile.metricUnits, GoldenMarigold, Modifier.weight(1f)) { push(metric = false) }
                }

                // Gameplay & Visual Toggles
                SettingsSectionHeader("CONTROLS & VISUALS")
                SettingsToggleRow("Auto Wipers & Tunnel Lamps", "Automatically switches on rain & Surang tunnels", profile.autoAssistSystems) {
                    push(assist = !profile.autoAssistSystems)
                }
                SettingsToggleRow("Torsion Roll & Science HUD", "Shows live anti-roll & leaf spring telemetry gauge", profile.showScienceHud) {
                    push(science = !profile.showScienceHud)
                }
                SettingsToggleRow("High-Detail Weather & Smoke VFX", "Denser rain, snow squalls & engine damage smoke", profile.highParticles) {
                    push(particles = !profile.highParticles)
                }
                SettingsToggleRow("Haptic Impact Feedback", "Vibration feedback on bumps & collisions", profile.hapticsEnabled) {
                    push(haptics = !profile.hapticsEnabled)
                }

                // Audio Mixer
                SettingsSectionHeader("AUDIO MIXER")
                SettingsToggleRow("Engine & Cabin Audio", "Master toggle for horns, diesel rumble & weather", profile.soundEnabled) {
                    onUpdateAudio(!profile.soundEnabled, profile.sfxVolume, profile.ambientVolume)
                }
                Column {
                    Text("Horn & Mechanical SFX (${(profile.sfxVolume * 100).toInt()}%)", style = MaterialTheme.typography.labelSmall, color = SandstoneMist)
                    Slider(
                        value = profile.sfxVolume,
                        onValueChange = { onUpdateAudio(profile.soundEnabled, it, profile.ambientVolume) },
                        colors = SliderDefaults.colors(thumbColor = GoldenMarigold, activeTrackColor = GoldenMarigold)
                    )
                }
                Column {
                    Text("Engine & Monsoon Rain (${(profile.ambientVolume * 100).toInt()}%)", style = MaterialTheme.typography.labelSmall, color = SandstoneMist)
                    Slider(
                        value = profile.ambientVolume,
                        onValueChange = { onUpdateAudio(profile.soundEnabled, profile.sfxVolume, it) },
                        colors = SliderDefaults.colors(thumbColor = GoldenMarigold, activeTrackColor = GoldenMarigold)
                    )
                }
            }

            Spacer(modifier = Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!confirmReset) {
                    OutlinedButton(onClick = { confirmReset = true }, modifier = Modifier.height(48.dp)) {
                        Text("RESET PROGRESS", color = HazardRed, style = MaterialTheme.typography.labelSmall)
                    }
                } else {
                    OutlinedButton(
                        onClick = {
                            confirmReset = false
                            onResetProgress()
                            onDismiss()
                        },
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text("CONFIRM RESET", color = HazardRed, style = MaterialTheme.typography.labelSmall)
                    }
                }
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = GoldenMarigold, contentColor = SandstoneDusk),
                    modifier = Modifier.height(48.dp).testTag("settings_done_button")
                ) {
                    Text("DONE", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionHeader(text: String) {
    Text(text, style = MaterialTheme.typography.labelSmall, color = GoldenMarigoldBright, letterSpacing = 1.2.sp, fontSize = 10.sp)
}

@Composable
private fun SettingsChoicePill(
    label: String,
    selected: Boolean,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) accent.copy(alpha = 0.25f) else SmokedTeak)
            .border(if (selected) 1.5.dp else 1.dp, if (selected) accent else TarnishedBrass.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = if (selected) ParchmentCream else SandstoneMist, maxLines = 1)
    }
}

@Composable
private fun SettingsToggleRow(title: String, subtitle: String, checked: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(SmokedTeak, RoundedCornerShape(10.dp))
            .border(1.dp, TarnishedBrass.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
            .clickable(onClick = onToggle)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = ParchmentCream)
            Text(subtitle, fontSize = 9.5.sp, color = SandstoneMist)
        }
        Switch(
            checked = checked,
            onCheckedChange = { onToggle() },
            colors = SwitchDefaults.colors(checkedThumbColor = SandstoneDusk, checkedTrackColor = GoldenMarigold)
        )
    }
}
