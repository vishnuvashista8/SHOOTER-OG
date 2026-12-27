package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.GameCatalog
import com.example.data.UserProfile
import com.example.ui.components.GlassPanel
import com.example.ui.components.NeonButton
import com.example.ui.components.NeonProgressBar
import com.example.ui.components.PlayerAvatar
import com.example.ui.components.SciFiBackdrop
import com.example.ui.components.StatusPill
import com.example.ui.theme.CrimsonOrange
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PlasmaGreen
import com.example.ui.theme.SolarGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun MainMenuScreen(
    profile: UserProfile?,
    arStatusLabel: String,
    onPlayClick: () -> Unit,
    onPlayFriendsClick: () -> Unit,
    onPracticeClick: () -> Unit,
    onProfileClick: () -> Unit,
    onLeaderboardClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onAboutClick: () -> Unit
) {
    val xp = profile?.xp?.toInt() ?: 0
    val lvl = profile?.level?.toInt() ?: 1
    val (curXp, nextXp) = GameCatalog.levelProgress(xp)
    val previewHero = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_arena_hero_1798378225576)
    } else null

    SciFiBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(modifier = Modifier.widthIn(max = 600.dp).fillMaxWidth()) {
                // Player header card
                GlassPanel(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onProfileClick() }
                        .testTag("menu_player_header"),
                    accentColor = ElectricBlue
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PlayerAvatar(
                            avatarKey = profile?.avatarKey ?: "blue_pilot",
                            size = 54.dp,
                            borderColor = ElectricBlue
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = profile?.username?.uppercase() ?: "PILOT",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = TextPrimary,
                                    maxLines = 1
                                )
                                StatusPill(text = "LVL $lvl", color = SolarGold)
                            }
                            Text(
                                text = profile?.playerCode ?: "SYNCING ID...",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricBlue
                            )
                            Spacer(Modifier.height(6.dp))
                            NeonProgressBar(
                                progress = if (nextXp > 0) curXp.toFloat() / nextXp else 0f,
                                color = ElectricBlue,
                                height = 6.dp
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "$curXp / $nextXp XP",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Hero Arena Key Art Card
                val heroShape = CutCornerShape(topStart = 18.dp, bottomEnd = 18.dp, topEnd = 6.dp, bottomStart = 6.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(heroShape)
                ) {
                    AsyncImage(
                        model = R.drawable.img_arena_hero_1798378225576,
                        contentDescription = "Camera Shooter AR Battle Arena",
                        placeholder = previewHero,
                        error = previewHero,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color.Transparent, ObsidianBlack.copy(alpha = 0.86f))
                                )
                            )
                    )
                    Row(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatusPill(text = arStatusLabel, color = PlasmaGreen)
                        StatusPill(text = "ONLINE PVP", color = ElectricBlue)
                    }
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(14.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.game_title_upper),
                            style = MaterialTheme.typography.displayMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = "REAL-WORLD AR ARCADE COMBAT",
                            style = MaterialTheme.typography.labelSmall,
                            color = ElectricBlue
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Primary Actions
                NeonButton(
                    text = stringResource(R.string.menu_play),
                    icon = Icons.Default.PlayArrow,
                    accentColor = ElectricBlue,
                    filled = true,
                    testTag = "menu_play_button",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onPlayClick
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    NeonButton(
                        text = "FRIENDS",
                        icon = Icons.Default.Groups,
                        accentColor = CrimsonOrange,
                        filled = true,
                        testTag = "menu_friends_button",
                        modifier = Modifier.weight(1f),
                        onClick = onPlayFriendsClick
                    )
                    NeonButton(
                        text = stringResource(R.string.menu_practice),
                        icon = Icons.Default.TrackChanges,
                        accentColor = PlasmaGreen,
                        filled = false,
                        testTag = "menu_practice_button",
                        modifier = Modifier.weight(1f),
                        onClick = onPracticeClick
                    )
                }

                Spacer(Modifier.height(16.dp))

                // Secondary Menu Grid
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MenuTile(
                        title = stringResource(R.string.menu_profile),
                        subtitle = "${profile?.wins ?: 0}W • ${profile?.losses ?: 0}L",
                        icon = Icons.Default.Person,
                        accent = ElectricBlue,
                        testTag = "menu_profile_tile",
                        modifier = Modifier.weight(1f),
                        onClick = onProfileClick
                    )
                    MenuTile(
                        title = stringResource(R.string.menu_leaderboard),
                        subtitle = "GLOBAL RANKS",
                        icon = Icons.Default.EmojiEvents,
                        accent = SolarGold,
                        testTag = "menu_leaderboard_tile",
                        modifier = Modifier.weight(1f),
                        onClick = onLeaderboardClick
                    )
                }
                Spacer(Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MenuTile(
                        title = stringResource(R.string.menu_history),
                        subtitle = "${profile?.totalMatches ?: 0} MATCHES",
                        icon = Icons.Default.History,
                        accent = CrimsonOrange,
                        testTag = "menu_history_tile",
                        modifier = Modifier.weight(1f),
                        onClick = onHistoryClick
                    )
                    MenuTile(
                        title = stringResource(R.string.menu_settings),
                        subtitle = "AUDIO & AR",
                        icon = Icons.Default.Settings,
                        accent = ElectricBlue,
                        testTag = "menu_settings_tile",
                        modifier = Modifier.weight(1f),
                        onClick = onSettingsClick
                    )
                }
                Spacer(Modifier.height(10.dp))
                MenuTile(
                    title = stringResource(R.string.menu_about),
                    subtitle = "ARCore, Firebase & Game Guide",
                    icon = Icons.Default.Info,
                    accent = TextSecondary,
                    testTag = "menu_about_tile",
                    modifier = Modifier.fillMaxWidth(),
                    onClick = onAboutClick
                )
            }
        }
    }
}

@Composable
private fun MenuTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val shape = CutCornerShape(topStart = 12.dp, bottomEnd = 12.dp, topEnd = 4.dp, bottomStart = 4.dp)
    Surface(
        modifier = modifier
            .heightIn(min = 72.dp)
            .testTag(testTag)
            .clickable(onClick = onClick),
        shape = shape,
        color = GlassSurface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(26.dp)
            )
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = TextPrimary,
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1
                )
            }
        }
    }
}
