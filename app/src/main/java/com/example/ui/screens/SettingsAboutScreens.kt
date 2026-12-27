package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PrivacyTip
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ar.ArCompatibilityChecker
import com.example.data.GraphicsQuality
import com.example.data.SettingsState
import com.example.ui.components.CameraShooterLogo
import com.example.ui.components.GlassPanel
import com.example.ui.components.NeonButton
import com.example.ui.components.SciFiBackdrop
import com.example.ui.components.ScreenTopBar
import com.example.ui.components.StatusPill
import com.example.ui.theme.CrimsonOrange
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.PlasmaGreen
import com.example.ui.theme.SolarGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun SettingsScreen(
    settings: SettingsState,
    userEmail: String?,
    onBack: () -> Unit,
    onMusicVolumeChange: (Float) -> Unit,
    onSfxVolumeChange: (Float) -> Unit,
    onQualityChange: (GraphicsQuality) -> Unit,
    onPreferSimulatedChange: (Boolean) -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    var camGranted by remember { mutableStateOf(ArCompatibilityChecker.hasCameraPermission(context)) }
    val arStatus = remember { ArCompatibilityChecker.checkArStatus(context) }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        camGranted = it
    }

    SciFiBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            ScreenTopBar(title = "SETTINGS", onBack = onBack)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                    // Audio controls
                    GlassPanel(accentColor = ElectricBlue) {
                        Text("AUDIO MIXER", style = MaterialTheme.typography.labelLarge, color = ElectricBlue)
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.MusicNote, contentDescription = null, tint = ElectricBlue)
                                Spacer(Modifier.width(6.dp))
                                Text("Music Volume", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            }
                            Text("${(settings.musicVolume * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = ElectricBlue)
                        }
                        Slider(
                            value = settings.musicVolume,
                            onValueChange = onMusicVolumeChange,
                            colors = SliderDefaults.colors(thumbColor = ElectricBlue, activeTrackColor = ElectricBlue)
                        )
                        Spacer(Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.VolumeUp, contentDescription = null, tint = CrimsonOrange)
                                Spacer(Modifier.width(6.dp))
                                Text("Sound Effects Volume", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            }
                            Text("${(settings.sfxVolume * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = CrimsonOrange)
                        }
                        Slider(
                            value = settings.sfxVolume,
                            onValueChange = onSfxVolumeChange,
                            colors = SliderDefaults.colors(thumbColor = CrimsonOrange, activeTrackColor = CrimsonOrange)
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    // Graphics Quality
                    GlassPanel(accentColor = SolarGold) {
                        Text("GRAPHICS QUALITY", style = MaterialTheme.typography.labelLarge, color = SolarGold)
                        Spacer(Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            GraphicsQuality.entries.forEach { q ->
                                val selected = settings.graphicsQuality == q
                                FilterChip(
                                    selected = selected,
                                    onClick = { onQualityChange(q) },
                                    label = { Text(q.label, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = SolarGold.copy(alpha = 0.25f),
                                        selectedLabelColor = SolarGold
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Camera & AR Compatibility
                    GlassPanel(accentColor = PlasmaGreen) {
                        Text("AR & CAMERA STATUS", style = MaterialTheme.typography.labelLarge, color = PlasmaGreen)
                        Spacer(Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("Camera Permission", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                            StatusPill(
                                text = if (camGranted) "GRANTED" else "NOT GRANTED",
                                color = if (camGranted) PlasmaGreen else CrimsonOrange
                            )
                        }
                        if (!camGranted) {
                            Spacer(Modifier.height(8.dp))
                            NeonButton(
                                text = "GRANT CAMERA ACCESS",
                                icon = Icons.Default.Videocam,
                                accentColor = PlasmaGreen,
                                filled = false,
                                modifier = Modifier.fillMaxWidth(),
                                onClick = { permLauncher.launch(Manifest.permission.CAMERA) }
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("ARCore Compatibility", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                            StatusPill(text = arStatus.label, color = if (arStatus.isArCoreReady) PlasmaGreen else SolarGold)
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Simulated Arena Mode", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                                Text("Use futuristic laser grid instead of live camera", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                            Switch(
                                checked = settings.preferSimulatedArena,
                                onCheckedChange = onPreferSimulatedChange,
                                colors = SwitchDefaults.colors(checkedThumbColor = ElectricBlue, checkedTrackColor = ElectricBlue.copy(alpha = 0.4f))
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Account & Privacy
                    GlassPanel(accentColor = ElectricBlue) {
                        Text("ACCOUNT & PRIVACY", style = MaterialTheme.typography.labelLarge, color = ElectricBlue)
                        Spacer(Modifier.height(8.dp))
                        Text("Signed in: ${userEmail ?: "Google Account"}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(Icons.Default.PrivacyTip, contentDescription = null, tint = ElectricBlue)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Camera Shooter processes camera frames strictly on-device for AR tracking and never records, uploads, or stores video or photos. Only your non-PII gamer card, scores, friends, and lobby state sync to Cloud Firestore.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                        Spacer(Modifier.height(14.dp))
                        NeonButton(
                            text = "LOGOUT",
                            icon = Icons.AutoMirrored.Filled.Logout,
                            accentColor = ErrorRed,
                            filled = false,
                            testTag = "settings_logout_button",
                            modifier = Modifier.fillMaxWidth(),
                            onClick = onLogout
                        )
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
fun AboutGameScreen(onBack: () -> Unit) {
    SciFiBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            ScreenTopBar(title = "ABOUT GAME", onBack = onBack)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    CameraShooterLogo(compact = true)
                    Spacer(Modifier.height(16.dp))
                    GlassPanel(accentColor = ElectricBlue, modifier = Modifier.fillMaxWidth()) {
                        Text("MISSION BRIEFING", style = MaterialTheme.typography.labelLarge, color = ElectricBlue)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "CAMERA SHOOTER transforms your real-world surroundings into a futuristic Augmented Reality PvP arcade arena. Aim with your phone sensors or drag the screen, activate your hexagonal Energy Shield to absorb incoming pulses, and compete in Solo Practice, 1v1, 2v2, 3v3, 4v4, and Private Custom Rooms.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    GlassPanel(accentColor = CrimsonOrange, modifier = Modifier.fillMaxWidth()) {
                        Text("TECHNICAL ARCHITECTURE", style = MaterialTheme.typography.labelLarge, color = CrimsonOrange)
                        Spacer(Modifier.height(6.dp))
                        Text("• AR Engine: Google ARCore + CameraX + Rotation Vector fusion with automatic Simulated Arena fallback.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        Text("• Multiplayer Backend: Cloud Firestore real-time rooms, lobbies, team formation, chat, leaderboards, friends, and live score sync.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        Text("• Auth: Google Sign-In via Jetpack Credential Manager. To optionally enable Guest/Email-Password auth or server-side Cloud Functions tick validation, configure them in the Firebase Console.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        Text("• Audio: Synthesized procedural sci-fi soundtracks & combat SFX with independent volume controls.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}
