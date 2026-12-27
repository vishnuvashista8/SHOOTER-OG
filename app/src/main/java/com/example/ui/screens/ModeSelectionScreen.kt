package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddBox
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.GameMode
import com.example.data.GameRoom
import com.example.data.UiState
import com.example.ui.components.GlassPanel
import com.example.ui.components.NeonButton
import com.example.ui.components.SciFiBackdrop
import com.example.ui.components.ScreenTopBar
import com.example.ui.components.StatusPill
import com.example.ui.theme.CrimsonOrange
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.PlasmaGreen
import com.example.ui.theme.SolarGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ModeSelectionScreen(
    publicRoomsState: UiState<List<GameRoom>>,
    isBusy: Boolean,
    onBack: () -> Unit,
    onStartPractice: () -> Unit,
    onQuickMatchmake: (GameMode) -> Unit,
    onCreateRoom: (GameMode, Boolean) -> Unit,
    onJoinByCode: (String) -> Unit
) {
    var joinCode by remember { mutableStateOf("") }
    var selectedMode by remember { mutableStateOf(GameMode.TWO_V_TWO) }

    val pvpModes = listOf(
        GameMode.ONE_V_ONE,
        GameMode.TWO_V_TWO,
        GameMode.THREE_V_THREE,
        GameMode.FOUR_V_FOUR,
        GameMode.CUSTOM
    )

    SciFiBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            ScreenTopBar(title = "GAME MODES", onBack = onBack)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                    // Join by Room Code
                    GlassPanel(accentColor = CrimsonOrange) {
                        Text("JOIN PRIVATE ROOM", style = MaterialTheme.typography.labelLarge, color = CrimsonOrange)
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = joinCode,
                                onValueChange = { joinCode = it.uppercase().take(8) },
                                placeholder = { Text("ENTER CODE") },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = CrimsonOrange,
                                    unfocusedBorderColor = CrimsonOrange.copy(alpha = 0.4f),
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                ),
                                modifier = Modifier.weight(1f).testTag("join_room_code_input")
                            )
                            Spacer(Modifier.width(10.dp))
                            NeonButton(
                                text = "JOIN",
                                accentColor = CrimsonOrange,
                                enabled = !isBusy && joinCode.length >= 4,
                                testTag = "join_room_button",
                                onClick = { onJoinByCode(joinCode) }
                            )
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // Solo Practice Card
                    GlassPanel(accentColor = PlasmaGreen) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.TrackChanges, contentDescription = null, tint = PlasmaGreen, modifier = Modifier.size(30.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("SOLO PRACTICE", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                                Text("Train your AR aim against holographic waves & pulses", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        NeonButton(
                            text = "LAUNCH PRACTICE",
                            icon = Icons.Default.PlayArrow,
                            accentColor = PlasmaGreen,
                            testTag = "launch_practice_button",
                            modifier = Modifier.fillMaxWidth(),
                            onClick = onStartPractice
                        )
                    }

                    Spacer(Modifier.height(14.dp))
                    Text("MULTIPLAYER PvP MODES", style = MaterialTheme.typography.labelLarge, color = ElectricBlue)
                    Spacer(Modifier.height(8.dp))

                    pvpModes.forEach { mode ->
                        val isSelected = selectedMode == mode
                        GlassPanel(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp)
                                .clickable { selectedMode = mode },
                            accentColor = if (isSelected) ElectricBlue else TextSecondary,
                            borderAlpha = if (isSelected) 0.85f else 0.28f
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(mode.label, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                                        StatusPill(text = "${mode.maxPlayers} MAX", color = ElectricBlue)
                                    }
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = "${mode.objective} • ${mode.durationSec}s",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary
                                    )
                                }
                            }
                            if (isSelected) {
                                Spacer(Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (mode != GameMode.CUSTOM) {
                                        NeonButton(
                                            text = "QUICK MATCH",
                                            icon = Icons.Default.Public,
                                            accentColor = ElectricBlue,
                                            enabled = !isBusy,
                                            testTag = "quick_match_${mode.name}",
                                            modifier = Modifier.weight(1f),
                                            onClick = { onQuickMatchmake(mode) }
                                        )
                                    }
                                    NeonButton(
                                        text = if (mode == GameMode.CUSTOM) "CREATE PRIVATE" else "PRIVATE",
                                        icon = Icons.Default.Lock,
                                        accentColor = CrimsonOrange,
                                        filled = mode == GameMode.CUSTOM,
                                        enabled = !isBusy,
                                        testTag = "create_private_${mode.name}",
                                        modifier = Modifier.weight(1f),
                                        onClick = { onCreateRoom(mode, true) }
                                    )
                                }
                                Spacer(Modifier.height(8.dp))
                                if (mode != GameMode.CUSTOM) {
                                    NeonButton(
                                        text = "HOST PUBLIC LOBBY",
                                        icon = Icons.Default.AddBox,
                                        accentColor = SolarGold,
                                        filled = false,
                                        enabled = !isBusy,
                                        modifier = Modifier.fillMaxWidth(),
                                        onClick = { onCreateRoom(mode, false) }
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text("OPEN PUBLIC LOBBIES", style = MaterialTheme.typography.labelLarge, color = ElectricBlue)
                    Spacer(Modifier.height(8.dp))

                    when (publicRoomsState) {
                        UiState.Loading -> {
                            Box(modifier = Modifier.fillMaxWidth().padding(20.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = ElectricBlue, modifier = Modifier.size(28.dp))
                            }
                        }
                        is UiState.Error -> {
                            GlassPanel(accentColor = CrimsonOrange) {
                                Text(publicRoomsState.message, color = TextSecondary, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        is UiState.Success -> {
                            val rooms = publicRoomsState.data
                            if (rooms.isEmpty()) {
                                GlassPanel(accentColor = TextSecondary) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Groups, contentDescription = null, tint = TextSecondary)
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = "No public lobbies waiting right now. Tap Quick Match or Host Public Lobby to start one!",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondary
                                        )
                                    }
                                }
                            } else {
                                rooms.forEach { room ->
                                    GlassPanel(
                                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                        accentColor = ElectricBlue
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${room.modeEnum().label} • #${room.roomCode}",
                                                    style = MaterialTheme.typography.titleMedium,
                                                    color = TextPrimary
                                                )
                                                Text(
                                                    text = "${room.memberUids.size}/${room.maxPlayers} PLAYERS",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = PlasmaGreen
                                                )
                                            }
                                            NeonButton(
                                                text = "JOIN",
                                                accentColor = ElectricBlue,
                                                enabled = !isBusy,
                                                onClick = { onJoinByCode(room.roomCode) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}
