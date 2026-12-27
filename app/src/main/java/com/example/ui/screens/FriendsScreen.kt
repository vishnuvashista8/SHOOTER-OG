package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Friendship
import com.example.data.GameMode
import com.example.data.MatchHistoryEntry
import com.example.data.PublicPlayerCard
import com.example.data.UiState
import com.example.ui.components.GlassPanel
import com.example.ui.components.NeonButton
import com.example.ui.components.PlayerAvatar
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
fun FriendsScreen(
    currentUserId: String,
    myPlayerCode: String,
    friendshipsState: UiState<List<Friendship>>,
    leaderboardState: UiState<List<PublicPlayerCard>>,
    historyState: UiState<List<MatchHistoryEntry>>,
    searchResult: PublicPlayerCard?,
    searchFeedback: String?,
    onBack: () -> Unit,
    onSearch: (String) -> Unit,
    onSendRequest: (PublicPlayerCard) -> Unit,
    onAcceptRequest: (String) -> Unit,
    onRemoveFriend: (String) -> Unit,
    onHostFriendRoom: () -> Unit,
    onJoinFriendRoom: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    val allCards = (leaderboardState as? UiState.Success)?.data.orEmpty()
    val onlineMap = allCards.associateBy { it.uid }
    val recentPlayers = (historyState as? UiState.Success)?.data
        .orEmpty()
        .map { it.bestPlayerName }
        .filter { it.isNotBlank() }
        .distinct()
        .take(6)

    SciFiBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            ScreenTopBar(title = "FRIENDS & SQUAD", accentColor = CrimsonOrange, onBack = onBack)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                    // Quick host private room with friends
                    GlassPanel(accentColor = ElectricBlue) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("YOUR PLAYER ID", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                Text(myPlayerCode.ifBlank { "---" }, style = MaterialTheme.typography.headlineMedium, color = ElectricBlue)
                            }
                            NeonButton(
                                text = "HOST ROOM",
                                icon = Icons.Default.MeetingRoom,
                                accentColor = CrimsonOrange,
                                testTag = "friends_host_room_button",
                                onClick = onHostFriendRoom
                            )
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Add Friend search
                    GlassPanel(accentColor = CrimsonOrange) {
                        Text("ADD FRIEND", style = MaterialTheme.typography.labelLarge, color = CrimsonOrange)
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = query,
                                onValueChange = { query = it.take(24) },
                                placeholder = { Text("Code (CS-XXXXXX) or Name") },
                                singleLine = true,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = CrimsonOrange,
                                    unfocusedBorderColor = CrimsonOrange.copy(alpha = 0.4f),
                                    focusedTextColor = TextPrimary,
                                    unfocusedTextColor = TextPrimary
                                ),
                                modifier = Modifier.weight(1f).testTag("friend_search_input")
                            )
                            IconButton(
                                onClick = { onSearch(query) },
                                modifier = Modifier.testTag("friend_search_button")
                            ) {
                                Icon(Icons.Default.Search, contentDescription = "Search player", tint = CrimsonOrange)
                            }
                        }
                        if (searchFeedback != null) {
                            Spacer(Modifier.height(6.dp))
                            Text(searchFeedback, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                        if (searchResult != null) {
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    PlayerAvatar(avatarKey = searchResult.avatarKey, size = 40.dp, borderColor = ElectricBlue)
                                    Spacer(Modifier.width(8.dp))
                                    Column {
                                        Text(searchResult.username, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                        Text(searchResult.playerCode, style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                                    }
                                }
                                NeonButton(
                                    text = "ADD",
                                    icon = Icons.Default.PersonAdd,
                                    accentColor = PlasmaGreen,
                                    testTag = "friend_send_request_button",
                                    onClick = { onSendRequest(searchResult) }
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    when (friendshipsState) {
                        UiState.Loading -> CircularProgressIndicator(color = ElectricBlue)
                        is UiState.Error -> GlassPanel(accentColor = ErrorRed) {
                            Text(friendshipsState.message, color = TextPrimary)
                        }
                        is UiState.Success -> {
                            val list = friendshipsState.data
                            val pending = list.filter { it.status == "PENDING" }
                            val accepted = list.filter { it.status == "ACCEPTED" }

                            if (pending.isNotEmpty()) {
                                Text("FRIEND REQUESTS (${pending.size})", style = MaterialTheme.typography.labelLarge, color = SolarGold)
                                Spacer(Modifier.height(8.dp))
                                pending.forEach { req ->
                                    val incoming = req.targetUid == currentUserId
                                    val otherName = if (incoming) req.requesterName else req.targetName
                                    val otherAvatar = if (incoming) req.requesterAvatar else req.targetAvatar
                                    val otherCode = if (incoming) req.requesterCode else req.targetCode
                                    GlassPanel(accentColor = SolarGold, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                            PlayerAvatar(avatarKey = otherAvatar, size = 42.dp, borderColor = SolarGold)
                                            Spacer(Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(otherName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                                Text(if (incoming) "Incoming • $otherCode" else "Pending • $otherCode", style = MaterialTheme.typography.labelSmall, color = SolarGold)
                                            }
                                            if (incoming) {
                                                IconButton(onClick = { onAcceptRequest(req.id) }) {
                                                    Icon(Icons.Default.Check, contentDescription = "Accept request", tint = PlasmaGreen)
                                                }
                                            }
                                            IconButton(onClick = { onRemoveFriend(req.id) }) {
                                                Icon(Icons.Default.Close, contentDescription = "Decline request", tint = ErrorRed)
                                            }
                                        }
                                    }
                                }
                                Spacer(Modifier.height(10.dp))
                            }

                            Text("FRIENDS (${accepted.size})", style = MaterialTheme.typography.labelLarge, color = ElectricBlue)
                            Spacer(Modifier.height(8.dp))
                            if (accepted.isEmpty()) {
                                GlassPanel(accentColor = TextSecondary) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.GroupAdd, contentDescription = null, tint = TextSecondary)
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = "No friends added yet. Share your ID (${myPlayerCode.ifBlank { "---" }}) or search above!",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondary
                                        )
                                    }
                                }
                            } else {
                                accepted.forEach { fr ->
                                    val otherUid = if (fr.requesterUid == currentUserId) fr.targetUid else fr.requesterUid
                                    val otherName = if (fr.requesterUid == currentUserId) fr.targetName else fr.requesterName
                                    val otherAvatar = if (fr.requesterUid == currentUserId) fr.targetAvatar else fr.requesterAvatar
                                    val card = onlineMap[otherUid]
                                    val isOnline = card?.online == true
                                    val activeRoom = card?.currentRoomCode.orEmpty()
                                    GlassPanel(accentColor = if (isOnline) PlasmaGreen else TextSecondary, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                            PlayerAvatar(avatarKey = otherAvatar, size = 44.dp, borderColor = if (isOnline) PlasmaGreen else TextSecondary)
                                            Spacer(Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(otherName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                                StatusPill(
                                                    text = if (isOnline) "ONLINE" else "OFFLINE",
                                                    color = if (isOnline) PlasmaGreen else TextSecondary
                                                )
                                            }
                                            if (activeRoom.isNotBlank()) {
                                                NeonButton(
                                                    text = "JOIN",
                                                    accentColor = ElectricBlue,
                                                    onClick = { onJoinFriendRoom(activeRoom) }
                                                )
                                            }
                                            IconButton(onClick = { onRemoveFriend(fr.id) }) {
                                                Icon(Icons.Default.Close, contentDescription = stringResource(R.string.cd_add_friend), tint = ErrorRed)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Text("RECENT PLAYERS", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                    Spacer(Modifier.height(8.dp))
                    if (recentPlayers.isEmpty()) {
                        Text("Play matches to populate recent opponents and MVPs.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    } else {
                        GlassPanel(accentColor = TextSecondary) {
                            recentPlayers.forEach { name ->
                                Text("• $name", style = MaterialTheme.typography.bodyLarge, color = TextPrimary, modifier = Modifier.padding(vertical = 2.dp))
                            }
                        }
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}
