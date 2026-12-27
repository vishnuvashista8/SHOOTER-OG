package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BattleEvent
import com.example.data.Friendship
import com.example.data.GameMode
import com.example.data.GameRepository
import com.example.data.GameRoom
import com.example.data.GraphicsQuality
import com.example.data.LobbyChatMessage
import com.example.data.MatchHistoryEntry
import com.example.data.MatchOutcome
import com.example.data.MatchResultSummary
import com.example.data.PublicPlayerCard
import com.example.data.RoomPlayerState
import com.example.data.SettingsState
import com.example.data.SettingsStore
import com.example.data.TeamSide
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WinnerTeam
import com.example.data.unwrapFirestoreMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GameViewModel(
    private val repository: GameRepository,
    private val settingsStore: SettingsStore,
    val currentUserId: String,
    private val initialDisplayName: String?
) : ViewModel() {

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _needsRegistration = MutableStateFlow(false)
    val needsRegistration: StateFlow<Boolean> = _needsRegistration.asStateFlow()

    private val _activeRoomCode = MutableStateFlow<String?>(null)
    val activeRoomCode: StateFlow<String?> = _activeRoomCode.asStateFlow()

    private val _activeRoom = MutableStateFlow<GameRoom?>(null)
    val activeRoom: StateFlow<GameRoom?> = _activeRoom.asStateFlow()

    private val _lobbyChat = MutableStateFlow<List<LobbyChatMessage>>(emptyList())
    val lobbyChat: StateFlow<List<LobbyChatMessage>> = _lobbyChat.asStateFlow()

    private val _battleEvents = MutableStateFlow<List<BattleEvent>>(emptyList())
    val battleEvents: StateFlow<List<BattleEvent>> = _battleEvents.asStateFlow()

    private val _lastMatchResult = MutableStateFlow<MatchResultSummary?>(null)
    val lastMatchResult: StateFlow<MatchResultSummary?> = _lastMatchResult.asStateFlow()

    private val _searchResult = MutableStateFlow<PublicPlayerCard?>(null)
    val searchResult: StateFlow<PublicPlayerCard?> = _searchResult.asStateFlow()

    private val _searchFeedback = MutableStateFlow<String?>(null)
    val searchFeedback: StateFlow<String?> = _searchFeedback.asStateFlow()

    private var roomJob: Job? = null
    private var chatJob: Job? = null
    private var eventJob: Job? = null

    val settings: StateFlow<SettingsState> = settingsStore.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), SettingsState())

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { err ->
            val fsErr = generateSequence(err) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsErr == null && err is CancellationException) throw err
            Log.w(TAG, "Profile stream error", fsErr ?: err)
            emit(UiState.Error(unwrapFirestoreMessage(err, "Failed to load profile")))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val leaderboardState: StateFlow<UiState<List<PublicPlayerCard>>> = repository.observeLeaderboard(currentUserId)
        .map<List<PublicPlayerCard>, UiState<List<PublicPlayerCard>>> { UiState.Success(it) }
        .catch { err ->
            val fsErr = generateSequence(err) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsErr == null && err is CancellationException) throw err
            Log.w(TAG, "Leaderboard stream error", fsErr ?: err)
            emit(UiState.Error(unwrapFirestoreMessage(err, "Failed to load leaderboard")))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val matchHistoryState: StateFlow<UiState<List<MatchHistoryEntry>>> = repository.observeMatchHistory(currentUserId)
        .map<List<MatchHistoryEntry>, UiState<List<MatchHistoryEntry>>> { UiState.Success(it) }
        .catch { err ->
            val fsErr = generateSequence(err) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsErr == null && err is CancellationException) throw err
            Log.w(TAG, "History stream error", fsErr ?: err)
            emit(UiState.Error(unwrapFirestoreMessage(err, "Failed to load match history")))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val friendshipsState: StateFlow<UiState<List<Friendship>>> = repository.observeFriendships(currentUserId)
        .map<List<Friendship>, UiState<List<Friendship>>> { UiState.Success(it) }
        .catch { err ->
            val fsErr = generateSequence(err) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsErr == null && err is CancellationException) throw err
            Log.w(TAG, "Friendships stream error", fsErr ?: err)
            emit(UiState.Error(unwrapFirestoreMessage(err, "Failed to load friends")))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val publicRoomsState: StateFlow<UiState<List<GameRoom>>> = repository.observePublicRooms(currentUserId)
        .map<List<GameRoom>, UiState<List<GameRoom>>> { UiState.Success(it) }
        .catch { err ->
            val fsErr = generateSequence(err) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsErr == null && err is CancellationException) throw err
            Log.w(TAG, "Public rooms stream error", fsErr ?: err)
            emit(UiState.Error(unwrapFirestoreMessage(err, "Failed to load lobbies")))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    init {
        viewModelScope.launch {
            val res = repository.ensureUserProfile(initialDisplayName)
            res.onSuccess { p ->
                if (p.totalMatches == 0L && p.xp == 0L && p.username.startsWith("Pilot_")) {
                    _needsRegistration.value = true
                }
            }.onFailure {
                _statusBanner.value = "Could not sync profile: ${it.localizedMessage}"
            }
        }
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun showBanner(message: String) {
        _statusBanner.value = message
    }

    fun currentProfile(): UserProfile? =
        (profileState.value as? UiState.Success)?.data

    fun completeRegistration(username: String, avatarKey: String) {
        viewModelScope.launch {
            _isBusy.value = true
            repository.updateProfile(username, avatarKey)
                .onSuccess {
                    _needsRegistration.value = false
                    _statusBanner.value = "Callsign registered!"
                }
                .onFailure {
                    _statusBanner.value = it.localizedMessage ?: "Failed to update profile"
                }
            _isBusy.value = false
        }
    }

    fun updateProfile(username: String, avatarKey: String) = completeRegistration(username, avatarKey)

    // ---------- Settings ----------
    fun setMusicVolume(v: Float) = viewModelScope.launch { settingsStore.setMusicVolume(v) }
    fun setSfxVolume(v: Float) = viewModelScope.launch { settingsStore.setSfxVolume(v) }
    fun setGraphicsQuality(q: GraphicsQuality) = viewModelScope.launch { settingsStore.setGraphicsQuality(q) }
    fun setPreferSimulatedArena(p: Boolean) = viewModelScope.launch { settingsStore.setPreferSimulatedArena(p) }

    // ---------- Friends ----------
    fun searchPlayer(query: String) {
        viewModelScope.launch {
            _searchFeedback.value = null
            _searchResult.value = null
            repository.findPlayerByCodeOrName(query)
                .onSuccess { card ->
                    if (card != null) {
                        _searchResult.value = card
                    } else {
                        _searchFeedback.value = "No player found matching \"$query\""
                    }
                }
                .onFailure {
                    _searchFeedback.value = it.localizedMessage ?: "Search failed"
                }
        }
    }

    fun sendFriendRequest(target: PublicPlayerCard) {
        val me = currentProfile() ?: return
        viewModelScope.launch {
            repository.sendFriendRequest(me, target)
                .onSuccess {
                    _statusBanner.value = "Friend request sent to ${target.username}"
                    _searchResult.value = null
                }
                .onFailure {
                    _statusBanner.value = it.localizedMessage ?: "Could not send request"
                }
        }
    }

    fun acceptFriend(pairId: String) = viewModelScope.launch {
        repository.acceptFriendRequest(pairId)
            .onSuccess { _statusBanner.value = "Friend request accepted!" }
            .onFailure { _statusBanner.value = it.localizedMessage }
    }

    fun removeFriend(pairId: String) = viewModelScope.launch {
        repository.removeFriendship(pairId)
            .onSuccess { _statusBanner.value = "Removed from friends" }
            .onFailure { _statusBanner.value = it.localizedMessage }
    }

    // ---------- Matchmaking & Rooms ----------
    fun attachRoom(roomCode: String) {
        if (_activeRoomCode.value == roomCode && roomJob?.isActive == true) return
        detachRoom()
        _activeRoomCode.value = roomCode
        roomJob = viewModelScope.launch {
            repository.observeRoom(roomCode, currentUserId)
                .catch { err ->
                    val fsErr = generateSequence(err) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && err is CancellationException) throw err
                    Log.w(TAG, "Room stream error", fsErr ?: err)
                    _statusBanner.value = unwrapFirestoreMessage(err, "Lost room connection")
                }
                .collect { _activeRoom.value = it }
        }
        chatJob = viewModelScope.launch {
            repository.observeLobbyChat(roomCode, currentUserId)
                .catch { err ->
                    val fsErr = generateSequence(err) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && err is CancellationException) throw err
                    Log.w(TAG, "Chat stream error", fsErr ?: err)
                }
                .collect { _lobbyChat.value = it }
        }
        eventJob = viewModelScope.launch {
            repository.observeBattleEvents(roomCode, currentUserId)
                .catch { err ->
                    val fsErr = generateSequence(err) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && err is CancellationException) throw err
                    Log.w(TAG, "Event stream error", fsErr ?: err)
                }
                .collect { _battleEvents.value = it }
        }
    }

    fun detachRoom() {
        roomJob?.cancel()
        chatJob?.cancel()
        eventJob?.cancel()
        roomJob = null
        chatJob = null
        eventJob = null
        _activeRoomCode.value = null
        _activeRoom.value = null
        _lobbyChat.value = emptyList()
        _battleEvents.value = emptyList()
    }

    fun createRoom(mode: GameMode, isPrivate: Boolean, onJoined: (String) -> Unit) {
        val me = currentProfile() ?: return
        viewModelScope.launch {
            _isBusy.value = true
            repository.createRoom(me, mode, isPrivate)
                .onSuccess { code ->
                    attachRoom(code)
                    onJoined(code)
                }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to create room" }
            _isBusy.value = false
        }
    }

    fun joinRoomByCode(code: String, onJoined: (String) -> Unit) {
        val me = currentProfile() ?: return
        viewModelScope.launch {
            _isBusy.value = true
            repository.joinRoomByCode(me, code)
                .onSuccess { validCode ->
                    attachRoom(validCode)
                    onJoined(validCode)
                }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Could not join room" }
            _isBusy.value = false
        }
    }

    fun quickMatchmake(mode: GameMode, onJoined: (String) -> Unit) {
        val me = currentProfile() ?: return
        viewModelScope.launch {
            _isBusy.value = true
            repository.quickMatchmake(me, mode)
                .onSuccess { code ->
                    attachRoom(code)
                    onJoined(code)
                }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Matchmaking failed" }
            _isBusy.value = false
        }
    }

    fun toggleReady() {
        val room = _activeRoom.value ?: return
        val me = room.playerByUid(currentUserId) ?: return
        viewModelScope.launch {
            repository.toggleReady(room, !me.ready)
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun assignTeam(targetUid: String, team: TeamSide) {
        val room = _activeRoom.value ?: return
        viewModelScope.launch {
            repository.assignTeam(room, targetUid, team)
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun autoBalanceTeams() {
        val room = _activeRoom.value ?: return
        viewModelScope.launch {
            repository.autoBalanceTeams(room)
                .onSuccess { _statusBanner.value = "Teams auto-balanced!" }
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun sendChat(text: String) {
        val room = _activeRoom.value ?: return
        val me = room.playerByUid(currentUserId) ?: return
        viewModelScope.launch {
            repository.sendLobbyChat(room, me, text)
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun startMatch() {
        val room = _activeRoom.value ?: return
        viewModelScope.launch {
            repository.startMatchCountdown(room)
                .onFailure { _statusBanner.value = it.localizedMessage }
        }
    }

    fun promoteToInProgress() {
        val room = _activeRoom.value ?: return
        viewModelScope.launch { repository.promoteRoomToInProgress(room) }
    }

    fun leaveActiveRoom(onLeft: () -> Unit = {}) {
        val room = _activeRoom.value
        viewModelScope.launch {
            if (room != null) {
                repository.leaveRoom(room)
            }
            detachRoom()
            onLeft()
        }
    }

    fun syncCombat(
        roomCode: String,
        myState: RoomPlayerState,
        deltaBlue: Long,
        deltaRed: Long,
        finishWinner: WinnerTeam? = null
    ) {
        viewModelScope.launch {
            repository.syncLiveCombatState(roomCode, myState, deltaBlue, deltaRed, finishWinner)
        }
    }

    fun postEvent(eventType: String, message: String, points: Int) {
        val room = _activeRoom.value ?: return
        val me = room.playerByUid(currentUserId) ?: return
        viewModelScope.launch {
            repository.postBattleEvent(room, me, eventType, message, points)
        }
    }

    fun finalizeMatchResult(
        roomCode: String,
        mode: GameMode,
        playerTeam: TeamSide,
        blueScore: Int,
        redScore: Int,
        playerScore: Int,
        hits: Int,
        eliminations: Int,
        deaths: Int,
        outcome: MatchOutcome,
        bestPlayerName: String,
        bestPlayerScore: Int,
        onDone: () -> Unit
    ) {
        val profile = currentProfile()
        if (profile == null) {
            onDone()
            return
        }
        viewModelScope.launch {
            repository.recordMatchResult(
                profile = profile,
                roomCode = roomCode,
                mode = mode,
                team = playerTeam,
                blueScore = blueScore,
                redScore = redScore,
                playerScore = playerScore,
                hits = hits,
                eliminations = eliminations,
                deaths = deaths,
                outcome = outcome,
                bestPlayerName = bestPlayerName,
                bestPlayerScore = bestPlayerScore
            ).onSuccess { summary ->
                _lastMatchResult.value = summary
            }.onFailure {
                _lastMatchResult.value = MatchResultSummary(
                    roomCode = roomCode,
                    mode = mode,
                    playerTeam = playerTeam,
                    blueScore = blueScore,
                    redScore = redScore,
                    playerScore = playerScore,
                    hits = hits,
                    eliminations = eliminations,
                    deaths = deaths,
                    outcome = outcome,
                    xpEarned = 60,
                    newLevel = profile.level.toInt(),
                    leveledUp = false,
                    bestPlayerName = bestPlayerName,
                    bestPlayerScore = bestPlayerScore,
                    unlockedRewards = emptyList(),
                    isPractice = mode == GameMode.PRACTICE
                )
            }
            onDone()
        }
    }

    suspend fun prepareSignOutCleanup() {
        val room = _activeRoom.value
        if (room != null) {
            repository.leaveRoom(room)
        }
        repository.setOnlineStatus(false, "")
        detachRoom()
    }

    override fun onCleared() {
        super.onCleared()
        detachRoom()
    }

    private companion object {
        const val TAG = "GameViewModel"
    }
}
