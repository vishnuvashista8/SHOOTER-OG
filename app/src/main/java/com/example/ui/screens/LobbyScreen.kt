package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GameRoom
import com.example.data.LobbyChatMessage
import com.example.data.RoomPlayerState
import com.example.data.RoomStatus
import com.example.data.TeamSide
import com.example.ui.components.GlassPanel
import com.example.ui.components.NeonButton
import com.example.ui.components.PlayerAvatar
import com.example.ui.components.SciFiBackdrop
import com.example.ui.components.ScreenTopBar
import com.example.ui.components.StatusPill
import com.example.ui.theme.BlueTeamColor
import com.example.ui.theme.BlueTeamSurface
import com.example.ui.theme.CrimsonOrange
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.PlasmaGreen
import com.example.ui.theme.RedTeamColor
import com.example.ui.theme.RedTeamSurface
import com.example.ui.theme.SolarGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun LobbyScreen(
    room: GameRoom?,
    currentUserId: String,
    chatMessages: List<LobbyChatMessage>,
    onBackLeave: () -> Unit,
    onToggleReady: () -> Unit,
    onAutoBalance: () -> Unit,
    onAssignTeam: (String, TeamSide) -> Unit,
    onSendChat: (String) -> Unit,
    onStartMatch: () -> Unit,
    onEnterBattle: () -> Unit,
    onInviteCopied: (String) -> Unit
) {
    val context = LocalContext.current
    var chatInput by remember { mutableStateOf("") }

    // Transition all connected players straight into the battle countdown / arena
    LaunchedEffect(room?.status) {
        if (room?.statusEnum() == RoomStatus.COUNTDOWN || room?.statusEnum() == RoomStatus.IN_PROGRESS) {
            onEnterBattle()
        }
    }

    SciFiBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            ScreenTopBar(
                title = room?.modeEnum()?.label ?: "LOBBY",
                onBack = onBackLeave,
                trailing = {
                    if (room != null) {
                        StatusPill(
                            text = if (room.visibility == "PRIVATE") "PRIVATE" else "PUBLIC",
                            color = if (room.visibility == "PRIVATE") CrimsonOrange else ElectricBlue,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                    }
                }
            )

            if (room == null) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = ElectricBlue)
                        Spacer(Modifier.height(12.dp))
                        Text("SYNCHRONIZING LOBBY...", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                    }
                }
            } else {
                val isHost = room.hostUid == currentUserId
                val players = room.parsedPlayers()
                val myState = players.firstOrNull { it.uid == currentUserId }
                val bluePlayers = players.filter { it.team == TeamSide.BLUE.name }
                val redPlayers = players.filter { it.team == TeamSide.RED.name }
                val allReady = players.isNotEmpty() && players.all { it.ready }
                val slotsPerTeam = (room.maxPlayers.toInt() / 2).coerceAtLeast(1)

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()) {
                        // Room code + invite actions
                        GlassPanel(accentColor = ElectricBlue) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text("ROOM CODE", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                    Text(
                                        text = room.roomCode,
                                        style = MaterialTheme.typography.displayMedium,
                                        color = ElectricBlue
                                    )
                                }
                                Row {
                                    IconButton(
                                        onClick = {
                                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cb.setPrimaryClip(ClipData.newPlainText("Room Code", room.roomCode))
                                            onInviteCopied("Room code ${room.roomCode} copied!")
                                        },
                                        modifier = Modifier.testTag("copy_room_code_button")
                                    ) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = stringResource(R.string.cd_copy_code), tint = ElectricBlue)
                                    }
                                    IconButton(
                                        onClick = {
                                            val send = Intent(Intent.ACTION_SEND).apply {
                                                type = "text/plain"
                                                putExtra(
                                                    Intent.EXTRA_TEXT,
                                                    "Join my Camera Shooter AR battle! Room Code: ${room.roomCode} (${room.modeEnum().label})"
                                                )
                                            }
                                            context.startActivity(Intent.createChooser(send, "Invite Friends"))
                                        },
                                        modifier = Modifier.testTag("share_room_invite_button")
                                    ) {
                                        Icon(Icons.Default.Share, contentDescription = "Invite friends", tint = CrimsonOrange)
                                    }
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = "${players.size}/${room.maxPlayers} CONNECTED • ${players.count { it.ready }}/${players.size} READY • ${room.objectiveText}",
                                style = MaterialTheme.typography.labelSmall,
                                color = PlasmaGreen
                            )
                        }

                        Spacer(Modifier.height(12.dp))

                        // Team Formation Panels
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            TeamColumn(
                                team = TeamSide.BLUE,
                                players = bluePlayers,
                                slotsPerTeam = slotsPerTeam,
                                hostUid = room.hostUid,
                                viewerIsHost = isHost,
                                currentUserId = currentUserId,
                                onSwapTeam = { uid -> onAssignTeam(uid, TeamSide.RED) },
                                modifier = Modifier.weight(1f)
                            )
                            TeamColumn(
                                team = TeamSide.RED,
                                players = redPlayers,
                                slotsPerTeam = slotsPerTeam,
                                hostUid = room.hostUid,
                                viewerIsHost = isHost,
                                currentUserId = currentUserId,
                                onSwapTeam = { uid -> onAssignTeam(uid, TeamSide.BLUE) },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(Modifier.height(12.dp))

                        // Leader & Ready controls
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            NeonButton(
                                text = if (myState?.ready == true) "UNREADY" else "READY UP",
                                icon = Icons.Default.CheckCircle,
                                accentColor = if (myState?.ready == true) PlasmaGreen else ElectricBlue,
                                filled = myState?.ready != true,
                                testTag = "lobby_ready_button",
                                modifier = Modifier.weight(1f),
                                onClick = onToggleReady
                            )
                            if (isHost) {
                                NeonButton(
                                    text = "BALANCE",
                                    icon = Icons.Default.Balance,
                                    accentColor = SolarGold,
                                    filled = false,
                                    testTag = "lobby_balance_button",
                                    modifier = Modifier.weight(1f),
                                    onClick = onAutoBalance
                                )
                            }
                        }

                        if (isHost) {
                            Spacer(Modifier.height(10.dp))
                            NeonButton(
                                text = if (allReady) stringResource(R.string.start_match) else "WAITING FOR READY (${players.count { it.ready }}/${players.size})",
                                icon = Icons.Default.PlayArrow,
                                accentColor = if (allReady) CrimsonOrange else TextSecondary,
                                enabled = allReady,
                                testTag = "lobby_start_match_button",
                                modifier = Modifier.fillMaxWidth(),
                                onClick = onStartMatch
                            )
                        }

                        Spacer(Modifier.height(14.dp))

                        // Lobby Chat
                        GlassPanel(accentColor = ElectricBlue) {
                            Text("LOBBY COMMS", style = MaterialTheme.typography.labelLarge, color = ElectricBlue)
                            Spacer(Modifier.height(8.dp))
                            if (chatMessages.isEmpty()) {
                                Text(
                                    text = "No messages yet. Coordinate your AR squad strategy!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                            } else {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = 180.dp)
                                        .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    chatMessages.takeLast(20).forEach { msg ->
                                        val col = if (msg.senderTeam == TeamSide.BLUE.name) BlueTeamColor else RedTeamColor
                                        Row(modifier = Modifier.fillMaxWidth()) {
                                            Text(
                                                text = "${msg.senderName}: ",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = col
                                            )
                                            Text(
                                                text = msg.text,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = TextPrimary
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = chatInput,
                                    onValueChange = { chatInput = it.take(200) },
                                    placeholder = { Text("Type message...") },
                                    singleLine = true,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = ElectricBlue,
                                        unfocusedBorderColor = ElectricBlue.copy(alpha = 0.35f),
                                        focusedTextColor = TextPrimary,
                                        unfocusedTextColor = TextPrimary
                                    ),
                                    modifier = Modifier.weight(1f).testTag("lobby_chat_input")
                                )
                                IconButton(
                                    onClick = {
                                        if (chatInput.isNotBlank()) {
                                            onSendChat(chatInput)
                                            chatInput = ""
                                        }
                                    },
                                    modifier = Modifier.testTag("lobby_chat_send_button")
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = stringResource(R.string.cd_send_message), tint = ElectricBlue)
                                }
                            }
                        }
                        Spacer(Modifier.height(24.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun TeamColumn(
    team: TeamSide,
    players: List<RoomPlayerState>,
    slotsPerTeam: Int,
    hostUid: String,
    viewerIsHost: Boolean,
    currentUserId: String,
    onSwapTeam: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = if (team == TeamSide.BLUE) BlueTeamColor else RedTeamColor
    val bg = if (team == TeamSide.BLUE) BlueTeamSurface.copy(alpha = 0.55f) else RedTeamSurface.copy(alpha = 0.55f)

    GlassPanel(
        modifier = modifier,
        accentColor = accent,
        backgroundColor = bg
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(team.label, style = MaterialTheme.typography.labelLarge, color = accent)
            Text("${players.size}/$slotsPerTeam", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
        }
        Spacer(Modifier.height(8.dp))
        repeat(slotsPerTeam) { idx ->
            val p = players.getOrNull(idx)
            if (p != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clip(CutCornerShape(8.dp))
                        .background(Color(0x6604070E))
                        .border(
                            1.dp,
                            if (p.ready) PlasmaGreen.copy(alpha = 0.7f) else accent.copy(alpha = 0.25f),
                            CutCornerShape(8.dp)
                        )
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PlayerAvatar(avatarKey = p.avatarKey, size = 34.dp, borderColor = accent)
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = p.username + if (p.uid == currentUserId) " (YOU)" else "",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            maxLines = 1
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Default.Wifi, contentDescription = null, tint = if (p.connected) PlasmaGreen else CrimsonOrange, modifier = Modifier.size(12.dp))
                            Text(
                                text = if (p.ready) "READY" else "WAIT" + if (p.uid == hostUid) " • HOST" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (p.ready) PlasmaGreen else SolarGold
                            )
                        }
                    }
                    if (viewerIsHost) {
                        IconButton(onClick = { onSwapTeam(p.uid) }) {
                            Icon(Icons.Default.SwapHoriz, contentDescription = "Swap team", tint = accent, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .height(48.dp)
                        .clip(CutCornerShape(8.dp))
                        .border(1.dp, accent.copy(alpha = 0.2f), CutCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(accent.copy(alpha = 0.4f)))
                        Spacer(Modifier.width(6.dp))
                        Text("OPEN SLOT", style = MaterialTheme.typography.labelSmall, color = TextSecondary.copy(alpha = 0.6f))
                    }
                }
            }
        }
    }
}
