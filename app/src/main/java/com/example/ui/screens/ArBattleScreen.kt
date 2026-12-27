package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GpsFixed
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ar.ArBattleSimulator
import com.example.ar.ArCompatibilityChecker
import com.example.ar.CameraArenaViewport
import com.example.ar.OrientationTracker
import com.example.ar.TargetKind
import com.example.audio.GameAudioEngine
import com.example.data.BattleEvent
import com.example.data.GameMode
import com.example.data.GameRoom
import com.example.data.MatchOutcome
import com.example.data.RoomPlayerState
import com.example.data.RoomStatus
import com.example.data.SettingsState
import com.example.data.TeamSide
import com.example.data.UserProfile
import com.example.data.WinnerTeam
import com.example.ui.components.GlassPanel
import com.example.ui.components.NeonButton
import com.example.ui.components.NeonProgressBar
import com.example.ui.components.StatusPill
import com.example.ui.theme.BlueTeamColor
import com.example.ui.theme.CrimsonOrange
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.OrbitronFontFamily
import com.example.ui.theme.PlasmaGreen
import com.example.ui.theme.RedTeamColor
import com.example.ui.theme.SolarGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.delay

@Composable
fun ArBattleScreen(
    mode: GameMode,
    isPractice: Boolean,
    room: GameRoom?,
    profile: UserProfile?,
    currentUserId: String,
    battleEvents: List<BattleEvent>,
    settings: SettingsState,
    audioEngine: GameAudioEngine,
    onPromoteToInProgress: () -> Unit,
    onSyncCombat: (String, RoomPlayerState, Long, Long, WinnerTeam?) -> Unit,
    onPostEvent: (String, String, Int) -> Unit,
    onMatchFinished: (
        blueScore: Int,
        redScore: Int,
        playerScore: Int,
        hits: Int,
        eliminations: Int,
        deaths: Int,
        outcome: MatchOutcome,
        bestPlayerName: String,
        bestPlayerScore: Int
    ) -> Unit,
    onQuitMatch: () -> Unit
) {
    val context = LocalContext.current
    val playerTeam = remember(room?.roomCode, currentUserId) {
        if (isPractice) TeamSide.BLUE
        else TeamSide.fromRaw(room?.playerByUid(currentUserId)?.team)
    }
    var hasCameraPermission by remember { mutableStateOf(ArCompatibilityChecker.hasCameraPermission(context)) }
    val permLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasCameraPermission = granted
    }
    val arStatus = remember { ArCompatibilityChecker.checkArStatus(context) }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission && !settings.preferSimulatedArena && ArCompatibilityChecker.hasCameraHardware(context)) {
            permLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    val simulator = remember(mode, playerTeam, isPractice) {
        ArBattleSimulator(mode = mode, playerTeam = playerTeam, isPractice = isPractice)
    }
    var frameState by remember { mutableStateOf(simulator.state) }
    var countdownStep by remember { mutableIntStateOf(3) } // 3,2,1,0(START!),-1(Active)
    var finalizedOnce by remember { mutableStateOf(false) }

    // Gyro / rotation vector tracking for real AR aiming
    DisposableEffect(context) {
        val tracker = OrientationTracker(context) { dy, dp ->
            if (countdownStep < 0) {
                simulator.adjustAim(-dy * 1.15f, -dp * 1.05f)
            }
        }
        tracker.start()
        onDispose { tracker.stop() }
    }

    // Switch audio engine to battle ambience
    DisposableEffect(audioEngine) {
        audioEngine.startMusic(isBattle = true)
        onDispose { audioEngine.startMusic(isBattle = false) }
    }

    // Cinematic 3 -> 2 -> 1 -> START! countdown
    LaunchedEffect(Unit) {
        for (tick in listOf(3, 2, 1)) {
            countdownStep = tick
            audioEngine.playCountdownBeep(isGo = false)
            delay(850L)
        }
        countdownStep = 0
        audioEngine.playCountdownBeep(isGo = true)
        if (!isPractice) onPromoteToInProgress()
        delay(650L)
        countdownStep = -1
    }

    // Sync remote multiplayer room scores & rival avatars
    LaunchedEffect(room?.blueScore, room?.redScore, room?.status, room?.playerStates) {
        if (!isPractice && room != null) {
            val rivals = room.parsedPlayers().filter { it.uid != currentUserId && it.team != playerTeam.name }
            simulator.applyRemoteScores(room.blueScore.toInt(), room.redScore.toInt(), rivals)
            if (room.statusEnum() == RoomStatus.FINISHED && !finalizedOnce) {
                finalizedOnce = true
                val s = simulator.state
                val winEnum = room.winnerEnum()
                val outcome = when {
                    winEnum == WinnerTeam.DRAW -> MatchOutcome.DRAW
                    winEnum.name == playerTeam.name -> MatchOutcome.VICTORY
                    else -> MatchOutcome.DEFEAT
                }
                val topPlayer = room.parsedPlayers().maxByOrNull { it.score }
                onMatchFinished(
                    room.blueScore.toInt(),
                    room.redScore.toInt(),
                    s.playerScore,
                    s.hits,
                    s.eliminations,
                    s.deaths,
                    outcome,
                    topPlayer?.username ?: (profile?.username ?: "Pilot"),
                    topPlayer?.score?.toInt() ?: s.playerScore
                )
            }
        }
    }

    // Real-time game loop
    LaunchedEffect(countdownStep) {
        if (countdownStep >= 0) return@LaunchedEffect
        var lastNs = 0L
        while (!finalizedOnce) {
            withFrameNanos { ns ->
                if (lastNs != 0L) {
                    val dt = (ns - lastNs) / 1_000_000_000f
                    val tookDmg = simulator.step(dt)
                    if (tookDmg) audioEngine.playDamageTaken()
                    frameState = simulator.state
                }
                lastNs = ns
            }
            if (frameState.finished && !finalizedOnce) {
                finalizedOnce = true
                val s = frameState
                val outcome = when {
                    isPractice -> MatchOutcome.PRACTICE
                    s.blueScore == s.redScore -> MatchOutcome.DRAW
                    (playerTeam == TeamSide.BLUE && s.blueScore > s.redScore) ||
                        (playerTeam == TeamSide.RED && s.redScore > s.blueScore) -> MatchOutcome.VICTORY
                    else -> MatchOutcome.DEFEAT
                }
                if (!isPractice && room != null) {
                    val winner = when {
                        s.blueScore > s.redScore -> WinnerTeam.BLUE
                        s.redScore > s.blueScore -> WinnerTeam.RED
                        else -> WinnerTeam.DRAW
                    }
                    val mySynced = RoomPlayerState(
                        uid = currentUserId,
                        username = profile?.username ?: "Pilot",
                        avatarKey = profile?.avatarKey ?: "blue_pilot",
                        level = profile?.level ?: 1L,
                        team = playerTeam.name,
                        ready = true,
                        connected = true,
                        alive = s.alive,
                        health = s.health.toLong(),
                        energy = s.energy.toLong(),
                        shieldActive = s.shieldActive,
                        score = s.playerScore.toLong(),
                        hits = s.hits.toLong(),
                        eliminations = s.eliminations.toLong(),
                        deaths = s.deaths.toLong()
                    )
                    onSyncCombat(room.roomCode, mySynced, 0L, 0L, winner)
                }
                val topRemote = room?.parsedPlayers()?.maxByOrNull { it.score }
                val bestName = if (topRemote != null && topRemote.score > s.playerScore) topRemote.username else (profile?.username ?: "Pilot")
                val bestScore = maxOf(topRemote?.score?.toInt() ?: 0, s.playerScore)
                onMatchFinished(
                    s.blueScore,
                    s.redScore,
                    s.playerScore,
                    s.hits,
                    s.eliminations,
                    s.deaths,
                    outcome,
                    bestName,
                    bestScore
                )
            }
        }
    }

    BackHandler {
        simulator.setPaused(!simulator.state.paused)
        frameState = simulator.state
    }

    val useLiveCam = hasCameraPermission && !settings.preferSimulatedArena && ArCompatibilityChecker.hasCameraHardware(context)
    val teamColor = if (playerTeam == TeamSide.BLUE) BlueTeamColor else RedTeamColor

    Box(modifier = Modifier.fillMaxSize().background(ObsidianBlack)) {
        CameraArenaViewport(
            battleState = frameState,
            useLiveCamera = useLiveCam,
            showPlaneGrid = settings.graphicsQuality.particleMultiplier >= 0.7f,
            onDragAim = { dy, dp ->
                simulator.adjustAim(dy, dp)
                frameState = simulator.state
            }
        )

        // Top HUD Bar
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Blue score
                ScoreBadge(label = "BLUE", score = frameState.blueScore, color = BlueTeamColor)

                // Match timer
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val secs = frameState.timeRemainingSec.toInt()
                    val mm = secs / 60
                    val ss = secs % 60
                    Text(
                        text = "%d:%02d".format(mm, ss),
                        style = MaterialTheme.typography.headlineLarge,
                        color = if (secs <= 15) ErrorRed else TextPrimary
                    )
                    Text(
                        text = if (isPractice) "SOLO PRACTICE" else mode.shortLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = SolarGold
                    )
                }

                // Red score + Pause
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ScoreBadge(label = "RED", score = frameState.redScore, color = RedTeamColor)
                    IconButton(
                        onClick = {
                            simulator.setPaused(!frameState.paused)
                            frameState = simulator.state
                        },
                        modifier = Modifier.testTag("battle_pause_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Pause,
                            contentDescription = stringResource(R.string.cd_pause_match),
                            tint = TextPrimary
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

            // Status pills & Objective
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(text = playerTeam.label, color = teamColor)
                StatusPill(
                    text = if (useLiveCam) arStatus.label else "SIMULATED ARENA",
                    color = if (useLiveCam) PlasmaGreen else SolarGold
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (room != null && !isPractice) room.objectiveText else mode.objective,
                style = MaterialTheme.typography.labelSmall,
                color = TextPrimary.copy(alpha = 0.85f)
            )

            // Match event toast
            val bannerText = battleEvents.firstOrNull()?.message?.takeIf { !isPractice }
                ?: frameState.lastNotification
            if (bannerText.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clip(CutCornerShape(6.dp))
                        .background(Color(0xAA04070E))
                        .border(1.dp, SolarGold.copy(alpha = 0.55f), CutCornerShape(6.dp))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(bannerText, style = MaterialTheme.typography.labelSmall, color = SolarGold)
                }
            }
        }

        // Respawn Overlay
        if (!frameState.alive && countdownStep < 0) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x8822000A)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("SYSTEMS REBOOTING", style = MaterialTheme.typography.headlineMedium, color = ErrorRed)
                    Text(
                        text = "${"%.1f".format(frameState.respawnTimer)}s",
                        style = MaterialTheme.typography.displayLarge,
                        color = TextPrimary
                    )
                }
            }
        }

        // Bottom HUD: Health, Energy, Fire, Shield, Recenter
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // HP & Energy bars
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Favorite, contentDescription = null, tint = if (frameState.health > 30) PlasmaGreen else ErrorRed, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("HP ${frameState.health}%", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                    }
                    Spacer(Modifier.height(3.dp))
                    NeonProgressBar(
                        progress = frameState.health / 100f,
                        color = if (frameState.health > 30) PlasmaGreen else ErrorRed,
                        height = 8.dp
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Bolt, contentDescription = null, tint = ElectricBlue, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("ENERGY ${frameState.energy.toInt()}%", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                    }
                    Spacer(Modifier.height(3.dp))
                    NeonProgressBar(
                        progress = frameState.energy / 100f,
                        color = ElectricBlue,
                        height = 8.dp
                    )
                }

                // Recenter aim
                IconButton(
                    onClick = {
                        simulator.recenterAim()
                        frameState = simulator.state
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color(0xAA0D1526))
                        .border(1.dp, TextSecondary.copy(alpha = 0.45f), CircleShape)
                        .testTag("battle_recenter_button")
                ) {
                    Icon(Icons.Default.CenterFocusStrong, contentDescription = "Recenter aim", tint = TextPrimary)
                }

                // Virtual Shield button
                Box(
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .background(
                            if (frameState.shieldActive) ElectricBlue.copy(alpha = 0.45f)
                            else Color(0xCC0D1526)
                        )
                        .border(
                            2.dp,
                            if (frameState.shieldActive) ElectricBlue else ElectricBlue.copy(alpha = 0.55f),
                            CircleShape
                        )
                        .clickable {
                            audioEngine.playShieldToggle()
                            simulator.toggleShield()
                            frameState = simulator.state
                        }
                        .testTag("battle_shield_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Shield,
                        contentDescription = stringResource(R.string.cd_toggle_shield),
                        tint = if (frameState.shieldActive) Color.White else ElectricBlue,
                        modifier = Modifier.size(28.dp)
                    )
                }

                // Primary FIRE button
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(CrimsonOrange, Color(0xFFAA1E0A))
                            )
                        )
                        .border(3.dp, Color.White.copy(alpha = 0.8f), CircleShape)
                        .clickable(enabled = countdownStep < 0 && frameState.alive) {
                            val result = simulator.fireBlaster(settings.graphicsQuality.particleMultiplier)
                            frameState = simulator.state
                            if (result.fired) {
                                audioEngine.playLaserShot()
                                if (result.hit) audioEngine.playHitConfirm()
                                if (!isPractice && room != null && result.pointsScored > 0) {
                                    val s = simulator.state
                                    val myState = RoomPlayerState(
                                        uid = currentUserId,
                                        username = profile?.username ?: "Pilot",
                                        avatarKey = profile?.avatarKey ?: "blue_pilot",
                                        level = profile?.level ?: 1L,
                                        team = playerTeam.name,
                                        ready = true,
                                        connected = true,
                                        alive = s.alive,
                                        health = s.health.toLong(),
                                        energy = s.energy.toLong(),
                                        shieldActive = s.shieldActive,
                                        score = s.playerScore.toLong(),
                                        hits = s.hits.toLong(),
                                        eliminations = s.eliminations.toLong(),
                                        deaths = s.deaths.toLong()
                                    )
                                    val dBlue = if (playerTeam == TeamSide.BLUE) result.pointsScored.toLong() else 0L
                                    val dRed = if (playerTeam == TeamSide.RED) result.pointsScored.toLong() else 0L
                                    onSyncCombat(room.roomCode, myState, dBlue, dRed, null)
                                    if (result.eliminated) {
                                        val evType = if (result.targetKind == TargetKind.RIVAL_AVATAR) "ELIMINATION" else "TARGET"
                                        onPostEvent(evType, "${profile?.username ?: "Pilot"} hit ${result.targetLabel} +${result.pointsScored}", result.pointsScored)
                                    }
                                }
                            }
                        }
                        .testTag("battle_fire_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.GpsFixed,
                            contentDescription = stringResource(R.string.cd_fire_blaster),
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                        Text("FIRE", style = MaterialTheme.typography.labelSmall, color = Color.White)
                    }
                }
            }
        }

        // Cinematic 3-2-1-START! Countdown Overlay
        if (countdownStep >= 0) {
            val scale by animateFloatAsState(
                targetValue = if (countdownStep == 0) 1.2f else 1.0f,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "countdownScale"
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xAA04070E)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (isPractice) "SOLO PRACTICE ARENA" else "PREPARE FOR BATTLE",
                        style = MaterialTheme.typography.labelLarge,
                        color = ElectricBlue
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = if (countdownStep == 0) "START!" else "$countdownStep",
                        fontFamily = OrbitronFontFamily,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = if (countdownStep == 0) 54.sp else 92.sp,
                        color = if (countdownStep == 0) PlasmaGreen else CrimsonOrange,
                        modifier = Modifier.scale(scale)
                    )
                    if (!hasCameraPermission && ArCompatibilityChecker.hasCameraHardware(context)) {
                        Spacer(Modifier.height(16.dp))
                        StatusPill(text = "SIMULATED MODE • GRANT CAMERA IN SETTINGS FOR AR", color = SolarGold)
                    }
                }
            }
        }

        // Pause Menu Overlay
        if (frameState.paused) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xCC04070E)),
                contentAlignment = Alignment.Center
            ) {
                GlassPanel(
                    modifier = Modifier.padding(24.dp).fillMaxWidth(),
                    accentColor = ElectricBlue
                ) {
                    Text("MATCH PAUSED", style = MaterialTheme.typography.headlineLarge, color = ElectricBlue)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Score: ${frameState.playerScore} • Hits: ${frameState.hits} • KO: ${frameState.eliminations}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    if (!hasCameraPermission && ArCompatibilityChecker.hasCameraHardware(context)) {
                        Spacer(Modifier.height(12.dp))
                        NeonButton(
                            text = "ENABLE AR CAMERA",
                            icon = Icons.Default.Videocam,
                            accentColor = PlasmaGreen,
                            filled = false,
                            modifier = Modifier.fillMaxWidth(),
                            onClick = { permLauncher.launch(Manifest.permission.CAMERA) }
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    NeonButton(
                        text = "RESUME",
                        icon = Icons.Default.PlayArrow,
                        accentColor = ElectricBlue,
                        modifier = Modifier.fillMaxWidth(),
                        onClick = {
                            simulator.setPaused(false)
                            frameState = simulator.state
                        }
                    )
                    Spacer(Modifier.height(10.dp))
                    NeonButton(
                        text = "LEAVE MATCH",
                        accentColor = CrimsonOrange,
                        filled = false,
                        testTag = "battle_leave_match_button",
                        modifier = Modifier.fillMaxWidth(),
                        onClick = onQuitMatch
                    )
                }
            }
        }
    }
}

@Composable
private fun ScoreBadge(label: String, score: Int, color: Color) {
    Column(
        modifier = Modifier
            .clip(CutCornerShape(8.dp))
            .background(Color(0xAA04070E))
            .border(1.5.dp, color, CutCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = color)
        Text(score.toString(), style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
    }
}
