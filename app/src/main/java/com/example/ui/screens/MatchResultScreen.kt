package com.example.ui.screens

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.audio.GameAudioEngine
import com.example.data.MatchOutcome
import com.example.data.MatchResultSummary
import com.example.ui.components.GlassPanel
import com.example.ui.components.NeonButton
import com.example.ui.components.SciFiBackdrop
import com.example.ui.components.StatusPill
import com.example.ui.theme.BlueTeamColor
import com.example.ui.theme.CrimsonOrange
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.PlasmaGreen
import com.example.ui.theme.RedTeamColor
import com.example.ui.theme.SolarGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun MatchResultScreen(
    result: MatchResultSummary?,
    audioEngine: GameAudioEngine,
    onPlayAgain: () -> Unit,
    onReturnToMenu: () -> Unit
) {
    val outcome = result?.outcome ?: MatchOutcome.PRACTICE
    val accent = when (outcome) {
        MatchOutcome.VICTORY -> SolarGold
        MatchOutcome.DEFEAT -> ErrorRed
        MatchOutcome.DRAW -> ElectricBlue
        MatchOutcome.PRACTICE -> PlasmaGreen
    }
    val headline = when (outcome) {
        MatchOutcome.VICTORY -> "VICTORY"
        MatchOutcome.DEFEAT -> "DEFEAT"
        MatchOutcome.DRAW -> "DRAW"
        MatchOutcome.PRACTICE -> "RUN COMPLETE"
    }

    LaunchedEffect(outcome) {
        when (outcome) {
            MatchOutcome.VICTORY, MatchOutcome.PRACTICE -> audioEngine.playVictoryFanfare()
            MatchOutcome.DEFEAT -> audioEngine.playDefeatSweep()
            MatchOutcome.DRAW -> audioEngine.playNotification()
        }
    }

    val inf = rememberInfiniteTransition(label = "resultParticles")
    val phase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(tween(4200), RepeatMode.Restart),
        label = "phase"
    )

    SciFiBackdrop {
        Box(modifier = Modifier.fillMaxSize()) {
            // Animated celebration / pulse backdrop
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height * 0.22f
                val count = if (outcome == MatchOutcome.VICTORY) 18 else 10
                for (i in 0 until count) {
                    val ang = phase + i * (6.283f / count)
                    val r = 90f + (i % 3) * 55f
                    drawCircle(
                        color = accent.copy(alpha = 0.22f),
                        radius = (5f + (i % 4) * 3f),
                        center = Offset(cx + cos(ang) * r, cy + sin(ang) * r * 0.6f)
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Column(
                    modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.EmojiEvents,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(64.dp)
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = headline,
                        fontFamily = OrbitronFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 38.sp,
                        letterSpacing = 4.sp,
                        color = accent,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = result?.mode?.label ?: "CAMERA SHOOTER",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )

                    Spacer(Modifier.height(20.dp))

                    // Final Scoreboard
                    GlassPanel(accentColor = accent, modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("BLUE TEAM", style = MaterialTheme.typography.labelSmall, color = BlueTeamColor)
                                Text("${result?.blueScore ?: 0}", style = MaterialTheme.typography.displayMedium, color = TextPrimary)
                            }
                            Text("VS", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("RED TEAM", style = MaterialTheme.typography.labelSmall, color = RedTeamColor)
                                Text("${result?.redScore ?: 0}", style = MaterialTheme.typography.displayMedium, color = TextPrimary)
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Player Stats & MVP
                    GlassPanel(accentColor = ElectricBlue, modifier = Modifier.fillMaxWidth()) {
                        Text("YOUR COMBAT STATS", style = MaterialTheme.typography.labelLarge, color = ElectricBlue)
                        Spacer(Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            StatBlock("SCORE", "${result?.playerScore ?: 0}", SolarGold)
                            StatBlock("HITS", "${result?.hits ?: 0}", ElectricBlue)
                            StatBlock("KO", "${result?.eliminations ?: 0}", PlasmaGreen)
                            StatBlock("DEATHS", "${result?.deaths ?: 0}", ErrorRed)
                        }
                        Spacer(Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Star, contentDescription = null, tint = SolarGold, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "MVP: ${result?.bestPlayerName ?: "Pilot"} (${result?.bestPlayerScore ?: 0})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary
                                )
                            }
                            StatusPill(text = "+${result?.xpEarned ?: 0} XP", color = PlasmaGreen)
                        }
                        if (result?.leveledUp == true) {
                            Spacer(Modifier.height(8.dp))
                            StatusPill(text = "LEVEL UP! NOW LEVEL ${result.newLevel}", color = SolarGold)
                        }
                        if (!result?.unlockedRewards.isNullOrEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            Text("REWARDS UNLOCKED", style = MaterialTheme.typography.labelSmall, color = SolarGold)
                            result.unlockedRewards.forEach { reward ->
                                Text("• $reward", style = MaterialTheme.typography.bodyMedium, color = PlasmaGreen)
                            }
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    NeonButton(
                        text = if (outcome == MatchOutcome.VICTORY) "PLAY AGAIN" else "REMATCH",
                        icon = Icons.Default.Replay,
                        accentColor = accent,
                        testTag = "result_play_again_button",
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onPlayAgain
                    )
                    Spacer(Modifier.height(10.dp))
                    NeonButton(
                        text = "RETURN TO MENU",
                        icon = Icons.Default.Home,
                        accentColor = ElectricBlue,
                        filled = false,
                        testTag = "result_return_menu_button",
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onReturnToMenu
                    )
                }
            }
        }
    }
}

@Composable
private fun StatBlock(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineMedium, color = color)
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}
