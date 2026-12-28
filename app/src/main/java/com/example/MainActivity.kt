package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ar.ArCompatibilityChecker
import com.example.audio.GameAudioEngine
import com.example.data.GameMode
import com.example.data.GameRepository
import com.example.data.SettingsStore
import com.example.data.TeamSide
import com.example.data.UiState
import com.example.data.authStateFlow
import com.example.data.getFirebaseAuthOrNull
import com.example.data.signOutGoogle
import com.example.ui.screens.AboutGameScreen
import com.example.ui.screens.ArBattleScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.FriendsScreen
import com.example.ui.screens.LeaderboardScreen
import com.example.ui.screens.LoadingScreen
import com.example.ui.screens.LobbyScreen
import com.example.ui.screens.MainMenuScreen
import com.example.ui.screens.MatchHistoryScreen
import com.example.ui.screens.MatchResultScreen
import com.example.ui.screens.ModeSelectionScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.RegistrationScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.CameraShooterTheme
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.PanelElevated
import com.example.ui.theme.TextPrimary
import com.example.viewmodel.GameViewModel
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.flowOf

private enum class StartupPhase { SPLASH, LOADING, READY }

private enum class GameDestination {
    MENU,
    MODES,
    LOBBY,
    BATTLE_PRACTICE,
    BATTLE_PVP,
    RESULT,
    PROFILE,
    LEADERBOARD,
    HISTORY,
    FRIENDS,
    SETTINGS,
    ABOUT
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CameraShooterTheme {
                CameraShooterRoot()
            }
        }
    }
}

@Composable
private fun CameraShooterRoot() {
    val context = LocalContext.current
    val auth = remember(context) { getFirebaseAuthOrNull(context) }
    val authFlow = remember(auth) { auth?.authStateFlow() ?: flowOf(null) }
    val currentUser by authFlow.collectAsStateWithLifecycle(initialValue = auth?.currentUser)
    var startupPhase by rememberSaveable { mutableStateOf(StartupPhase.SPLASH) }
    val audioEngine = remember { GameAudioEngine() }

    DisposableEffect(Unit) {
        audioEngine.startMusic(isBattle = false)
        onDispose { audioEngine.release() }
    }

    when (startupPhase) {
        StartupPhase.SPLASH -> SplashScreen(onFinished = { startupPhase = StartupPhase.LOADING })
        StartupPhase.LOADING -> LoadingScreen(onComplete = { startupPhase = StartupPhase.READY })
        StartupPhase.READY -> {
            val user = currentUser
            if (user == null) {
                AuthScreen(
                    isFirebaseConfigured = auth != null,
                    onAuthSuccess = { audioEngine.playNotification() }
                )
            } else {
                key(user.uid) {
                    AuthenticatedGameApp(
                        currentUserId = user.uid,
                        displayName = user.displayName,
                        email = user.email,
                        audioEngine = audioEngine
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedGameApp(
    currentUserId: String,
    displayName: String?,
    email: String?,
    audioEngine: GameAudioEngine
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: GameViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                GameViewModel(
                    repository = GameRepository(db),
                    settingsStore = SettingsStore(app),
                    currentUserId = currentUserId,
                    initialDisplayName = displayName
                )
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val profile = (profileState as? UiState.Success)?.data
    val needsRegistration by viewModel.needsRegistration.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val leaderboardState by viewModel.leaderboardState.collectAsStateWithLifecycle()
    val historyState by viewModel.matchHistoryState.collectAsStateWithLifecycle()
    val friendshipsState by viewModel.friendshipsState.collectAsStateWithLifecycle()
    val publicRoomsState by viewModel.publicRoomsState.collectAsStateWithLifecycle()
    val activeRoom by viewModel.activeRoom.collectAsStateWithLifecycle()
    val lobbyChat by viewModel.lobbyChat.collectAsStateWithLifecycle()
    val battleEvents by viewModel.battleEvents.collectAsStateWithLifecycle()
    val lastResult by viewModel.lastMatchResult.collectAsStateWithLifecycle()
    val searchResult by viewModel.searchResult.collectAsStateWithLifecycle()
    val searchFeedback by viewModel.searchFeedback.collectAsStateWithLifecycle()

    val arStatus = remember { ArCompatibilityChecker.checkArStatus(context) }
    var destination by rememberSaveable { mutableStateOf(GameDestination.MENU) }
    var lastPlayedMode by rememberSaveable { mutableStateOf(GameMode.PRACTICE) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(settings.musicVolume, settings.sfxVolume) {
        audioEngine.updateVolumes(settings.musicVolume, settings.sfxVolume)
    }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBanner()
        }
    }

    if (needsRegistration) {
        RegistrationScreen(
            suggestedName = profile?.username ?: displayName ?: "Pilot",
            isBusy = isBusy,
            onRegister = { name, avatar ->
                audioEngine.playButtonClick()
                viewModel.completeRegistration(name, avatar)
            }
        )
        return
    }

    // Back handling for secondary screens
    if (destination != GameDestination.MENU &&
        destination != GameDestination.BATTLE_PRACTICE &&
        destination != GameDestination.BATTLE_PVP
    ) {
        BackHandler {
            audioEngine.playButtonClick()
            if (destination == GameDestination.LOBBY) {
                viewModel.leaveActiveRoom { destination = GameDestination.MODES }
            } else {
                destination = GameDestination.MENU
            }
        }
    }

    Scaffold(
        containerColor = ObsidianBlack,
        snackbarHost = {
            SnackbarHost(snackbarHostState, modifier = Modifier.navigationBarsPadding().padding(bottom = 12.dp)) { data ->
                Snackbar(
                    snackbarData = data,
                    containerColor = PanelElevated,
                    contentColor = TextPrimary,
                    actionColor = ElectricBlue
                )
            }
        }
    ) { innerPadding ->
        @Suppress("UNUSED_EXPRESSION") innerPadding
        Box(modifier = Modifier.fillMaxSize()) {
            when (destination) {
                GameDestination.MENU -> MainMenuScreen(
                    profile = profile,
                    arStatusLabel = arStatus.label,
                    onPlayClick = {
                        audioEngine.playButtonClick()
                        destination = GameDestination.MODES
                    },
                    onPlayFriendsClick = {
                        audioEngine.playButtonClick()
                        destination = GameDestination.FRIENDS
                    },
                    onPracticeClick = {
                        audioEngine.playButtonClick()
                        lastPlayedMode = GameMode.PRACTICE
                        destination = GameDestination.BATTLE_PRACTICE
                    },
                    onProfileClick = {
                        audioEngine.playButtonClick()
                        destination = GameDestination.PROFILE
                    },
                    onLeaderboardClick = {
                        audioEngine.playButtonClick()
                        destination = GameDestination.LEADERBOARD
                    },
                    onHistoryClick = {
                        audioEngine.playButtonClick()
                        destination = GameDestination.HISTORY
                    },
                    onSettingsClick = {
                        audioEngine.playButtonClick()
                        destination = GameDestination.SETTINGS
                    },
                    onAboutClick = {
                        audioEngine.playButtonClick()
                        destination = GameDestination.ABOUT
                    }
                )

                GameDestination.MODES -> ModeSelectionScreen(
                    publicRoomsState = publicRoomsState,
                    isBusy = isBusy,
                    onBack = {
                        audioEngine.playButtonClick()
                        destination = GameDestination.MENU
                    },
                    onStartPractice = {
                        audioEngine.playButtonClick()
                        lastPlayedMode = GameMode.PRACTICE
                        destination = GameDestination.BATTLE_PRACTICE
                    },
                    onQuickMatchmake = { mode ->
                        audioEngine.playButtonClick()
                        lastPlayedMode = mode
                        viewModel.quickMatchmake(mode) { destination = GameDestination.LOBBY }
                    },
                    onCreateRoom = { mode, isPrivate ->
                        audioEngine.playButtonClick()
                        lastPlayedMode = mode
                        viewModel.createRoom(mode, isPrivate) { destination = GameDestination.LOBBY }
                    },
                    onJoinByCode = { code ->
                        audioEngine.playButtonClick()
                        viewModel.joinRoomByCode(code) { destination = GameDestination.LOBBY }
                    }
                )

                GameDestination.LOBBY -> LobbyScreen(
                    room = activeRoom,
                    currentUserId = currentUserId,
                    chatMessages = lobbyChat,
                    onBackLeave = {
                        audioEngine.playButtonClick()
                        viewModel.leaveActiveRoom { destination = GameDestination.MODES }
                    },
                    onToggleReady = {
                        audioEngine.playButtonClick()
                        viewModel.toggleReady()
                    },
                    onAutoBalance = {
                        audioEngine.playButtonClick()
                        viewModel.autoBalanceTeams()
                    },
                    onAssignTeam = { uid, team ->
                        audioEngine.playButtonClick()
                        viewModel.assignTeam(uid, team)
                    },
                    onSendChat = { msg ->
                        audioEngine.playNotification()
                        viewModel.sendChat(msg)
                    },
                    onStartMatch = {
                        audioEngine.playButtonClick()
                        viewModel.startMatch()
                    },
                    onEnterBattle = {
                        lastPlayedMode = activeRoom?.modeEnum() ?: GameMode.TWO_V_TWO
                        destination = GameDestination.BATTLE_PVP
                    },
                    onInviteCopied = { msg ->
                        audioEngine.playNotification()
                        viewModel.showBanner(msg)
                    }
                )

                GameDestination.BATTLE_PRACTICE -> ArBattleScreen(
                    mode = GameMode.PRACTICE,
                    isPractice = true,
                    room = null,
                    profile = profile,
                    currentUserId = currentUserId,
                    battleEvents = emptyList(),
                    settings = settings,
                    audioEngine = audioEngine,
                    onPromoteToInProgress = {},
                    onSyncCombat = { _, _, _, _, _ -> },
                    onPostEvent = { _, _, _ -> },
                    onMatchFinished = { blue, red, pScore, hits, elims, deaths, outcome, bestName, bestScore ->
                        viewModel.finalizeMatchResult(
                            roomCode = "SOLO",
                            mode = GameMode.PRACTICE,
                            playerTeam = TeamSide.BLUE,
                            blueScore = blue,
                            redScore = red,
                            playerScore = pScore,
                            hits = hits,
                            eliminations = elims,
                            deaths = deaths,
                            outcome = outcome,
                            bestPlayerName = bestName,
                            bestPlayerScore = bestScore
                        ) { destination = GameDestination.RESULT }
                    },
                    onQuitMatch = {
                        audioEngine.playButtonClick()
                        destination = GameDestination.MENU
                    }
                )

                GameDestination.BATTLE_PVP -> {
                    val room = activeRoom
                    val myTeam = TeamSide.fromRaw(room?.playerByUid(currentUserId)?.team)
                    ArBattleScreen(
                        mode = room?.modeEnum() ?: lastPlayedMode,
                        isPractice = false,
                        room = room,
                        profile = profile,
                        currentUserId = currentUserId,
                        battleEvents = battleEvents,
                        settings = settings,
                        audioEngine = audioEngine,
                        onPromoteToInProgress = { viewModel.promoteToInProgress() },
                        onSyncCombat = { code, state, dBlue, dRed, win ->
                            viewModel.syncCombat(code, state, dBlue, dRed, win)
                        },
                        onPostEvent = { type, msg, pts -> viewModel.postEvent(type, msg, pts) },
                        onMatchFinished = { blue, red, pScore, hits, elims, deaths, outcome, bestName, bestScore ->
                            viewModel.finalizeMatchResult(
                                roomCode = room?.roomCode ?: "PVP",
                                mode = room?.modeEnum() ?: lastPlayedMode,
                                playerTeam = myTeam,
                                blueScore = blue,
                                redScore = red,
                                playerScore = pScore,
                                hits = hits,
                                eliminations = elims,
                                deaths = deaths,
                                outcome = outcome,
                                bestPlayerName = bestName,
                                bestPlayerScore = bestScore
                            ) {
                                viewModel.detachRoom()
                                destination = GameDestination.RESULT
                            }
                        },
                        onQuitMatch = {
                            audioEngine.playButtonClick()
                            viewModel.leaveActiveRoom { destination = GameDestination.MENU }
                        }
                    )
                }

                GameDestination.RESULT -> MatchResultScreen(
                    result = lastResult,
                    audioEngine = audioEngine,
                    onPlayAgain = {
                        audioEngine.playButtonClick()
                        if (lastPlayedMode == GameMode.PRACTICE) {
                            destination = GameDestination.BATTLE_PRACTICE
                        } else {
                            viewModel.quickMatchmake(lastPlayedMode) { destination = GameDestination.LOBBY }
                        }
                    },
                    onReturnToMenu = {
                        audioEngine.playButtonClick()
                        destination = GameDestination.MENU
                    }
                )

                GameDestination.PROFILE -> ProfileScreen(
                    profile = profile,
                    isBusy = isBusy,
                    onBack = {
                        audioEngine.playButtonClick()
                        destination = GameDestination.MENU
                    },
                    onSaveProfile = { name, av ->
                        audioEngine.playButtonClick()
                        viewModel.updateProfile(name, av)
                    },
                    onCopiedCode = { msg ->
                        audioEngine.playNotification()
                        viewModel.showBanner(msg)
                    }
                )

                GameDestination.LEADERBOARD -> LeaderboardScreen(
                    leaderboardState = leaderboardState,
                    currentUserId = currentUserId,
                    onBack = {
                        audioEngine.playButtonClick()
                        destination = GameDestination.MENU
                    }
                )

                GameDestination.HISTORY -> MatchHistoryScreen(
                    historyState = historyState,
                    onBack = {
                        audioEngine.playButtonClick()
                        destination = GameDestination.MENU
                    }
                )

                GameDestination.FRIENDS -> FriendsScreen(
                    currentUserId = currentUserId,
                    myPlayerCode = profile?.playerCode ?: "",
                    friendshipsState = friendshipsState,
                    leaderboardState = leaderboardState,
                    historyState = historyState,
                    searchResult = searchResult,
                    searchFeedback = searchFeedback,
                    onBack = {
                        audioEngine.playButtonClick()
                        destination = GameDestination.MENU
                    },
                    onSearch = { viewModel.searchPlayer(it) },
                    onSendRequest = {
                        audioEngine.playButtonClick()
                        viewModel.sendFriendRequest(it)
                    },
                    onAcceptRequest = {
                        audioEngine.playNotification()
                        viewModel.acceptFriend(it)
                    },
                    onRemoveFriend = {
                        audioEngine.playButtonClick()
                        viewModel.removeFriend(it)
                    },
                    onHostFriendRoom = {
                        audioEngine.playButtonClick()
                        lastPlayedMode = GameMode.CUSTOM
                        viewModel.createRoom(GameMode.CUSTOM, isPrivate = true) {
                            destination = GameDestination.LOBBY
                        }
                    },
                    onJoinFriendRoom = { code ->
                        audioEngine.playButtonClick()
                        viewModel.joinRoomByCode(code) { destination = GameDestination.LOBBY }
                    }
                )

                GameDestination.SETTINGS -> SettingsScreen(
                    settings = settings,
                    userEmail = email,
                    onBack = {
                        audioEngine.playButtonClick()
                        destination = GameDestination.MENU
                    },
                    onMusicVolumeChange = { viewModel.setMusicVolume(it) },
                    onSfxVolumeChange = { viewModel.setSfxVolume(it) },
                    onQualityChange = {
                        audioEngine.playButtonClick()
                        viewModel.setGraphicsQuality(it)
                    },
                    onPreferSimulatedChange = {
                        audioEngine.playButtonClick()
                        viewModel.setPreferSimulatedArena(it)
                    },
                    onLogout = {
                        audioEngine.playButtonClick()
                        signOutGoogle(
                            credentialManager = credentialManager,
                            scope = scope,
                            beforeSignOut = { viewModel.prepareSignOutCleanup() }
                        )
                    }
                )

                GameDestination.ABOUT -> AboutGameScreen(
                    onBack = {
                        audioEngine.playButtonClick()
                        destination = GameDestination.MENU
                    }
                )
            }
        }
    }
}
