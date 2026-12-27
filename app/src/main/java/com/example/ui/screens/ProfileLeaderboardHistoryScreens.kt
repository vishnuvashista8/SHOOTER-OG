package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Save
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.GameCatalog
import com.example.data.GameMode
import com.example.data.MatchHistoryEntry
import com.example.data.MatchOutcome
import com.example.data.PublicPlayerCard
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.GlassPanel
import com.example.ui.components.NeonButton
import com.example.ui.components.NeonProgressBar
import com.example.ui.components.PlayerAvatar
import com.example.ui.components.SciFiBackdrop
import com.example.ui.components.ScreenTopBar
import com.example.ui.components.StatusPill
import com.example.ui.theme.BlueTeamColor
import com.example.ui.theme.CrimsonOrange
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.PlasmaGreen
import com.example.ui.theme.RedTeamColor
import com.example.ui.theme.SolarGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun ProfileScreen(
    profile: UserProfile?,
    isBusy: Boolean,
    onBack: () -> Unit,
    onSaveProfile: (String, String) -> Unit,
    onCopiedCode: (String) -> Unit
) {
    val context = LocalContext.current
    var username by remember(profile?.username) { mutableStateOf(profile?.username ?: "Pilot") }
    var avatarKey by remember(profile?.avatarKey) { mutableStateOf(profile?.avatarKey ?: "blue_pilot") }
    val lvl = profile?.level?.toInt() ?: 1
    val xp = profile?.xp?.toInt() ?: 0
    val (curXp, nextXp) = GameCatalog.levelProgress(xp)

    SciFiBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            ScreenTopBar(title = "PLAYER PROFILE", onBack = onBack)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                    // Identity Card
                    GlassPanel(accentColor = ElectricBlue) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            PlayerAvatar(avatarKey = avatarKey, size = 72.dp, borderColor = ElectricBlue)
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(profile?.username?.uppercase() ?: "PILOT", style = MaterialTheme.typography.headlineLarge, color = TextPrimary)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "ID: ${profile?.playerCode ?: "---"}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ElectricBlue
                                    )
                                    IconButton(
                                        onClick = {
                                            val code = profile?.playerCode ?: return@IconButton
                                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            cb.setPrimaryClip(ClipData.newPlainText("Player ID", code))
                                            onCopiedCode("Copied ID: $code")
                                        }
                                    ) {
                                        Icon(Icons.Default.ContentCopy, contentDescription = "Copy player ID", tint = ElectricBlue, modifier = Modifier.size(18.dp))
                                    }
                                }
                                StatusPill(text = "LEVEL $lvl • $xp TOTAL XP", color = SolarGold)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        NeonProgressBar(
                            progress = if (nextXp > 0) curXp.toFloat() / nextXp else 0f,
                            color = ElectricBlue,
                            height = 8.dp
                        )
                        Spacer(Modifier.height(4.dp))
                        Text("$curXp / $nextXp XP TO LEVEL ${lvl + 1}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }

                    Spacer(Modifier.height(12.dp))

                    // Stats summary
                    GlassPanel(accentColor = CrimsonOrange) {
                        Text("CAREER STATS", style = MaterialTheme.typography.labelLarge, color = CrimsonOrange)
                        Spacer(Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            ProfileStat("WINS", "${profile?.wins ?: 0}", PlasmaGreen)
                            ProfileStat("LOSSES", "${profile?.losses ?: 0}", ErrorRed)
                            ProfileStat("DRAWS", "${profile?.draws ?: 0}", ElectricBlue)
                            ProfileStat("MATCHES", "${profile?.totalMatches ?: 0}", SolarGold)
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            ProfileStat("BEST SCORE", "${profile?.bestScore ?: 0}", SolarGold)
                            ProfileStat("TOTAL HITS", "${profile?.totalHits ?: 0}", ElectricBlue)
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Edit Callsign & Avatar
                    GlassPanel(accentColor = ElectricBlue) {
                        Text("CUSTOMIZE PILOT", style = MaterialTheme.typography.labelLarge, color = ElectricBlue)
                        Spacer(Modifier.height(10.dp))
                        OutlinedTextField(
                            value = username,
                            onValueChange = { username = it.take(24) },
                            label = { Text("USERNAME") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ElectricBlue,
                                unfocusedBorderColor = ElectricBlue.copy(alpha = 0.4f),
                                focusedTextColor = TextPrimary,
                                unfocusedTextColor = TextPrimary
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("profile_username_input")
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            GameCatalog.avatars.forEach { av ->
                                val selected = avatarKey == av.key
                                Column(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) CrimsonOrange else Color.Transparent,
                                            shape = RoundedCornerShape(10.dp)
                                        )
                                        .clickable { avatarKey = av.key }
                                        .padding(6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    PlayerAvatar(avatarKey = av.key, size = 50.dp, borderColor = if (selected) CrimsonOrange else ElectricBlue.copy(alpha = 0.4f))
                                    Text(av.label.substringBefore(" "), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        NeonButton(
                            text = if (isBusy) "SAVING..." else "SAVE PROFILE",
                            icon = Icons.Default.Save,
                            enabled = !isBusy && username.trim().length >= 2,
                            testTag = "profile_save_button",
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { onSaveProfile(username, avatarKey) }
                        )
                    }

                    Spacer(Modifier.height(12.dp))

                    // Cosmetic Skins
                    GlassPanel(accentColor = SolarGold) {
                        Text("UNLOCKABLE SKINS", style = MaterialTheme.typography.labelLarge, color = SolarGold)
                        Spacer(Modifier.height(8.dp))
                        GameCatalog.skins.forEach { skin ->
                            val unlocked = lvl >= skin.unlockLevel || (profile?.unlockedSkins?.contains(skin.key) == true)
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = if (unlocked) Icons.Default.CheckCircle else Icons.Default.Lock,
                                        contentDescription = null,
                                        tint = if (unlocked) PlasmaGreen else TextSecondary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(skin.label, style = MaterialTheme.typography.bodyLarge, color = if (unlocked) TextPrimary else TextSecondary)
                                }
                                StatusPill(
                                    text = if (unlocked) "UNLOCKED" else "LVL ${skin.unlockLevel}",
                                    color = if (unlocked) PlasmaGreen else TextSecondary
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Achievements
                    GlassPanel(accentColor = PlasmaGreen) {
                        Text("ACHIEVEMENTS", style = MaterialTheme.typography.labelLarge, color = PlasmaGreen)
                        Spacer(Modifier.height(8.dp))
                        GameCatalog.achievements.forEach { ach ->
                            val unlocked = profile?.unlockedAchievements?.contains(ach.key) == true
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (unlocked) Icons.Default.EmojiEvents else Icons.Default.Lock,
                                    contentDescription = null,
                                    tint = if (unlocked) SolarGold else TextSecondary.copy(alpha = 0.5f),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(ach.title, style = MaterialTheme.typography.titleMedium, color = if (unlocked) TextPrimary else TextSecondary)
                                    Text(ach.desc, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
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

@Composable
private fun ProfileStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineMedium, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}

@Composable
fun LeaderboardScreen(
    leaderboardState: UiState<List<PublicPlayerCard>>,
    currentUserId: String,
    onBack: () -> Unit
) {
    SciFiBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            ScreenTopBar(title = "LEADERBOARD", accentColor = SolarGold, onBack = onBack)
            when (leaderboardState) {
                UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = SolarGold)
                }
                is UiState.Error -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    GlassPanel(accentColor = CrimsonOrange) {
                        Text(leaderboardState.message, color = TextPrimary)
                    }
                }
                is UiState.Success -> {
                    val players = leaderboardState.data
                    if (players.isEmpty()) {
                        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                            GlassPanel {
                                Text("No ranked pilots yet. Play a match to claim #1!", color = TextSecondary)
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            itemsIndexed(players, key = { _, p -> p.uid }) { idx, p ->
                                val rankColor = when (idx) {
                                    0 -> SolarGold
                                    1 -> ElectricBlue
                                    2 -> CrimsonOrange
                                    else -> TextSecondary
                                }
                                val isMe = p.uid == currentUserId
                                GlassPanel(
                                    modifier = Modifier.fillMaxWidth(),
                                    accentColor = if (isMe) PlasmaGreen else rankColor,
                                    borderAlpha = if (isMe) 0.9f else 0.38f
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "#${idx + 1}",
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = rankColor,
                                            modifier = Modifier.width(42.dp)
                                        )
                                        PlayerAvatar(avatarKey = p.avatarKey, size = 44.dp, borderColor = rankColor)
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = p.username + if (isMe) " (YOU)" else "",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = TextPrimary
                                            )
                                            Text(
                                                text = "LVL ${p.level} • ${p.wins}W ${p.losses}L • BEST ${p.bestScore}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextSecondary
                                            )
                                        }
                                        StatusPill(text = "${p.xp} XP", color = SolarGold)
                                    }
                                }
                            }
                            item { Spacer(Modifier.height(20.dp)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MatchHistoryScreen(
    historyState: UiState<List<MatchHistoryEntry>>,
    onBack: () -> Unit
) {
    SciFiBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            ScreenTopBar(title = "MATCH HISTORY", accentColor = CrimsonOrange, onBack = onBack)
            when (historyState) {
                UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = CrimsonOrange)
                }
                is UiState.Error -> Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    GlassPanel(accentColor = CrimsonOrange) { Text(historyState.message, color = TextPrimary) }
                }
                is UiState.Success -> {
                    val itemsList = historyState.data
                    if (itemsList.isEmpty()) {
                        Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                            GlassPanel {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.History, contentDescription = null, tint = TextSecondary)
                                    Spacer(Modifier.width(10.dp))
                                    Text("No completed matches yet. Jump into Solo Practice or PvP!", color = TextSecondary)
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(itemsList, key = { it.id.ifBlank { "${it.roomCode}_${it.createdAt?.nanoseconds}" } }) { entry ->
                                val outcome = MatchOutcome.fromRaw(entry.outcome)
                                val accent = when (outcome) {
                                    MatchOutcome.VICTORY -> SolarGold
                                    MatchOutcome.DEFEAT -> ErrorRed
                                    MatchOutcome.DRAW -> ElectricBlue
                                    MatchOutcome.PRACTICE -> PlasmaGreen
                                }
                                GlassPanel(accentColor = accent, modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                StatusPill(text = outcome.name, color = accent)
                                                Text(
                                                    text = GameMode.fromRaw(entry.mode).shortLabel,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = TextPrimary
                                                )
                                            }
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = "Score: ${entry.playerScore} • Hits: ${entry.hits} • KO: ${entry.eliminations} • +${entry.xpEarned} XP",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = TextSecondary
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text("${entry.blueScore}", style = MaterialTheme.typography.titleMedium, color = BlueTeamColor)
                                            Text("${entry.redScore}", style = MaterialTheme.typography.titleMedium, color = RedTeamColor)
                                        }
                                    }
                                }
                            }
                            item { Spacer(Modifier.height(20.dp)) }
                        }
                    }
                }
            }
        }
    }
}
