package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class GameRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun generatePlayerCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val suffix = (1..6).map { chars[Random.nextInt(chars.length)] }.joinToString("")
        return "CS-$suffix"
    }

    private fun generateRoomCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return (1..6).map { chars[Random.nextInt(chars.length)] }.joinToString("")
    }

    private fun <T> Flow<T>.logAndRethrow(op: OperationType, path: String, expectedUid: String): Flow<T> =
        this.catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val exc = fsError ?: (error as? Exception)
            if (exc != null && auth.currentUser?.uid == expectedUid) {
                handleFirestoreError(exc, op, path)
            }
            throw error
        }

    // ---------- Profile & Registration ----------

    suspend fun ensureUserProfile(suggestedName: String?): Result<UserProfile> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val snap = db.collection("users").document(uid).get().await()
            if (snap.exists()) {
                val existing = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (existing != null) {
                    // Sync online status without touching createdAt
                    db.collection("users").document(uid).update(
                        mapOf("online" to true, "updatedAt" to FieldValue.serverTimestamp())
                    ).await()
                    db.collection("players").document(uid).update(
                        mapOf("online" to true, "updatedAt" to FieldValue.serverTimestamp())
                    ).await()
                    return Result.success(existing)
                }
            }
            val cleanName = (suggestedName?.replace(Regex("[^a-zA-Z0-9_ -]"), "")?.trim() ?: "")
                .take(20)
                .ifBlank { "Pilot_${uid.take(4).uppercase()}" }
                .let { if (it.length < 2) "Pilot01" else it }
            val code = generatePlayerCode()
            val userPayload = mapOf(
                "uid" to uid,
                "playerCode" to code,
                "username" to cleanName,
                "avatarKey" to "blue_pilot",
                "level" to 1L,
                "xp" to 0L,
                "wins" to 0L,
                "losses" to 0L,
                "draws" to 0L,
                "totalMatches" to 0L,
                "bestScore" to 0L,
                "totalHits" to 0L,
                "unlockedSkins" to listOf("neon_blue"),
                "unlockedAchievements" to emptyList<String>(),
                "online" to true,
                "currentRoomCode" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val publicPayload = mapOf(
                "uid" to uid,
                "playerCode" to code,
                "username" to cleanName,
                "avatarKey" to "blue_pilot",
                "level" to 1L,
                "xp" to 0L,
                "wins" to 0L,
                "losses" to 0L,
                "draws" to 0L,
                "totalMatches" to 0L,
                "bestScore" to 0L,
                "online" to true,
                "currentRoomCode" to "",
                "visibility" to "PUBLIC",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.runBatch { batch ->
                batch.set(db.collection("users").document(uid), userPayload)
                batch.set(db.collection("players").document(uid), publicPayload)
            }.await()
            val fresh = db.collection("users").document(uid).get().await()
                .toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: UserProfile(uid = uid, playerCode = code, username = cleanName)
            Result.success(fresh)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logAndRethrow(OperationType.GET, path, userId)
        )
    }

    suspend fun updateProfile(username: String, avatarKey: String): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            val cleanName = username.trim().take(24)
            require(cleanName.length >= 2) { "Username must be at least 2 characters" }
            val validAvatar = if (GameCatalog.avatars.any { it.key == avatarKey }) avatarKey else "blue_pilot"
            path = "users/$uid"
            db.runBatch { batch ->
                val updates = mapOf(
                    "username" to cleanName,
                    "avatarKey" to validAvatar,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.update(db.collection("users").document(uid), updates)
                batch.update(db.collection("players").document(uid), updates)
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun setOnlineStatus(online: Boolean, currentRoomCode: String = ""): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = auth.currentUser?.uid ?: return Result.success(Unit)
            path = "users/$uid"
            val updates = mapOf(
                "online" to online,
                "currentRoomCode" to currentRoomCode.take(16),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).update(updates).await()
            db.collection("players").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ---------- Leaderboard & Match History ----------

    fun observeLeaderboard(userId: String): Flow<List<PublicPlayerCard>> = flow {
        val path = "players"
        emitAll(
            db.collection("players")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(PublicPlayerCard::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedWith(compareByDescending<PublicPlayerCard> { it.xp }.thenByDescending { it.wins })
                        .take(50)
                }
                .logAndRethrow(OperationType.LIST, path, userId)
        )
    }

    fun observeMatchHistory(userId: String): Flow<List<MatchHistoryEntry>> = flow {
        val path = "users/$userId/match_history"
        emitAll(
            db.collection("users").document(userId).collection("match_history")
                .snapshots()
                .map { snap ->
                    snap.toObjects(MatchHistoryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                        .take(40)
                }
                .logAndRethrow(OperationType.LIST, path, userId)
        )
    }

    suspend fun recordMatchResult(
        profile: UserProfile,
        roomCode: String,
        mode: GameMode,
        team: TeamSide,
        blueScore: Int,
        redScore: Int,
        playerScore: Int,
        hits: Int,
        eliminations: Int,
        deaths: Int,
        outcome: MatchOutcome,
        bestPlayerName: String,
        bestPlayerScore: Int
    ): Result<MatchResultSummary> {
        var path = "users/${profile.uid}/match_history"
        return try {
            val uid = requireUserId()
            check(uid == profile.uid) { "User mismatch" }
            val xpEarned = when (outcome) {
                MatchOutcome.VICTORY -> 160 + (playerScore / 10).coerceAtMost(120)
                MatchOutcome.DRAW -> 100 + (playerScore / 12).coerceAtMost(80)
                MatchOutcome.DEFEAT -> 65 + (playerScore / 15).coerceAtMost(60)
                MatchOutcome.PRACTICE -> 45 + (playerScore / 15).coerceAtMost(65)
            }
            val newXp = profile.xp.toInt() + xpEarned
            val newLevel = GameCatalog.levelFromXp(newXp)
            val leveledUp = newLevel > profile.level.toInt()
            val newTotal = profile.totalMatches.toInt() + 1
            val newWins = profile.wins.toInt() + if (outcome == MatchOutcome.VICTORY) 1 else 0
            val newLosses = profile.losses.toInt() + if (outcome == MatchOutcome.DEFEAT) 1 else 0
            val newDraws = profile.draws.toInt() + if (outcome == MatchOutcome.DRAW) 1 else 0
            val newBest = maxOf(profile.bestScore.toInt(), playerScore)
            val newHits = profile.totalHits.toInt() + hits

            val unlockedAchievements = profile.unlockedAchievements.toMutableSet()
            val freshRewards = mutableListOf<String>()
            if (unlockedAchievements.add("first_blood")) freshRewards.add("Badge: First Contact")
            if (newHits >= 25 && unlockedAchievements.add("sharpshooter")) freshRewards.add("Badge: Sharpshooter")
            if (outcome == MatchOutcome.VICTORY && unlockedAchievements.add("victor_1")) freshRewards.add("Badge: Arena Victor")
            if (playerScore >= 500 && unlockedAchievements.add("ace_500")) freshRewards.add("Badge: Apex Striker")
            if (newTotal >= 10 && unlockedAchievements.add("veteran")) freshRewards.add("Badge: Squad Veteran")

            val unlockedSkins = profile.unlockedSkins.toMutableSet()
            GameCatalog.skins.forEach { skin ->
                if (newLevel >= skin.unlockLevel && unlockedSkins.add(skin.key)) {
                    freshRewards.add("Skin: ${skin.label}")
                }
            }

            val historyRef = db.collection("users").document(uid).collection("match_history").document()
            path = historyRef.path
            val historyPayload = mapOf(
                "userId" to uid,
                "roomCode" to roomCode.take(16).ifBlank { "SOLO" },
                "mode" to mode.name,
                "team" to team.name,
                "blueScore" to blueScore.coerceIn(0, 50000).toLong(),
                "redScore" to redScore.coerceIn(0, 50000).toLong(),
                "playerScore" to playerScore.coerceIn(0, 50000).toLong(),
                "hits" to hits.coerceIn(0, 5000).toLong(),
                "eliminations" to eliminations.coerceIn(0, 500).toLong(),
                "deaths" to deaths.coerceIn(0, 500).toLong(),
                "outcome" to outcome.name,
                "xpEarned" to xpEarned.coerceIn(0, 5000).toLong(),
                "bestPlayerName" to bestPlayerName.take(32),
                "createdAt" to FieldValue.serverTimestamp()
            )
            val userUpdates = mapOf(
                "level" to newLevel.toLong(),
                "xp" to newXp.toLong(),
                "wins" to newWins.toLong(),
                "losses" to newLosses.toLong(),
                "draws" to newDraws.toLong(),
                "totalMatches" to newTotal.toLong(),
                "bestScore" to newBest.toLong(),
                "totalHits" to newHits.toLong(),
                "unlockedSkins" to unlockedSkins.toList().take(20),
                "unlockedAchievements" to unlockedAchievements.toList().take(30),
                "currentRoomCode" to "",
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val publicUpdates = mapOf(
                "level" to newLevel.toLong(),
                "xp" to newXp.toLong(),
                "wins" to newWins.toLong(),
                "losses" to newLosses.toLong(),
                "draws" to newDraws.toLong(),
                "totalMatches" to newTotal.toLong(),
                "bestScore" to newBest.toLong(),
                "currentRoomCode" to "",
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.runBatch { batch ->
                batch.set(historyRef, historyPayload)
                batch.update(db.collection("users").document(uid), userUpdates)
                batch.update(db.collection("players").document(uid), publicUpdates)
            }.await()

            Result.success(
                MatchResultSummary(
                    roomCode = roomCode,
                    mode = mode,
                    playerTeam = team,
                    blueScore = blueScore,
                    redScore = redScore,
                    playerScore = playerScore,
                    hits = hits,
                    eliminations = eliminations,
                    deaths = deaths,
                    outcome = outcome,
                    xpEarned = xpEarned,
                    newLevel = newLevel,
                    leveledUp = leveledUp,
                    bestPlayerName = bestPlayerName,
                    bestPlayerScore = bestPlayerScore,
                    unlockedRewards = freshRewards,
                    isPractice = mode == GameMode.PRACTICE
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // ---------- Friends System ----------

    fun observeFriendships(userId: String): Flow<List<Friendship>> = flow {
        val path = "friendships"
        emitAll(
            db.collection("friendships")
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { it.toObjects(Friendship::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logAndRethrow(OperationType.LIST, path, userId)
        )
    }

    suspend fun findPlayerByCodeOrName(query: String): Result<PublicPlayerCard?> {
        val path = "players"
        return try {
            val uid = requireUserId()
            val clean = query.trim().uppercase()
            if (clean.isBlank()) return Result.success(null)
            val snap = db.collection("players")
                .whereEqualTo("visibility", "PUBLIC")
                .get()
                .await()
            val match = snap.toObjects(PublicPlayerCard::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .firstOrNull {
                    it.uid != uid && (
                        it.playerCode.equals(clean, ignoreCase = true) ||
                        it.username.equals(query.trim(), ignoreCase = true)
                    )
                }
            Result.success(match)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun sendFriendRequest(me: UserProfile, target: PublicPlayerCard): Result<Unit> {
        var path = "friendships"
        return try {
            val uid = requireUserId()
            check(uid == me.uid) { "User mismatch" }
            require(target.uid != uid) { "Cannot add yourself as a friend" }
            val ordered = listOf(uid, target.uid).sorted()
            val pairId = "${ordered[0]}_${ordered[1]}"
            path = "friendships/$pairId"
            val docRef = db.collection("friendships").document(pairId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                return Result.failure(IllegalStateException("Friend request or friendship already exists"))
            }
            val payload = mapOf(
                "memberUids" to ordered,
                "requesterUid" to uid,
                "targetUid" to target.uid,
                "requesterName" to me.username.take(24),
                "targetName" to target.username.take(24),
                "requesterAvatar" to me.avatarKey,
                "targetAvatar" to target.avatarKey,
                "requesterCode" to me.playerCode,
                "targetCode" to target.playerCode,
                "status" to "PENDING",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun acceptFriendRequest(pairId: String): Result<Unit> {
        val path = "friendships/$pairId"
        return try {
            requireUserId()
            db.collection("friendships").document(pairId).update(
                mapOf(
                    "status" to "ACCEPTED",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun removeFriendship(pairId: String): Result<Unit> {
        val path = "friendships/$pairId"
        return try {
            requireUserId()
            db.collection("friendships").document(pairId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // ---------- Multiplayer Rooms & Lobbies ----------

    fun observePublicRooms(userId: String): Flow<List<GameRoom>> = flow {
        val path = "rooms"
        emitAll(
            db.collection("rooms")
                .whereEqualTo("visibility", "PUBLIC")
                .snapshots()
                .map { snap ->
                    snap.toObjects(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.status == RoomStatus.WAITING.name }
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .logAndRethrow(OperationType.LIST, path, userId)
        )
    }

    fun observeRoom(roomCode: String, userId: String): Flow<GameRoom?> = flow {
        val path = "rooms/$roomCode"
        emitAll(
            db.collection("rooms").document(roomCode)
                .snapshots()
                .map { it.toObject(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logAndRethrow(OperationType.GET, path, userId)
        )
    }

    fun observeLobbyChat(roomCode: String, userId: String): Flow<List<LobbyChatMessage>> = flow {
        val path = "rooms/$roomCode/chat"
        emitAll(
            db.collection("rooms").document(roomCode).collection("chat")
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(LobbyChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedBy { it.createdAt?.seconds ?: Long.MAX_VALUE }
                }
                .logAndRethrow(OperationType.LIST, path, userId)
        )
    }

    fun observeBattleEvents(roomCode: String, userId: String): Flow<List<BattleEvent>> = flow {
        val path = "rooms/$roomCode/events"
        emitAll(
            db.collection("rooms").document(roomCode).collection("events")
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snap ->
                    snap.toObjects(BattleEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                        .take(12)
                }
                .logAndRethrow(OperationType.LIST, path, userId)
        )
    }

    suspend fun createRoom(
        profile: UserProfile,
        mode: GameMode,
        isPrivate: Boolean
    ): Result<String> {
        val validMode = if (mode == GameMode.PRACTICE) GameMode.ONE_V_ONE else mode
        val code = generateRoomCode()
        val path = "rooms/$code"
        return try {
            val uid = requireUserId()
            check(uid == profile.uid) { "User mismatch" }
            val hostState = RoomPlayerState(
                uid = uid,
                username = profile.username.take(24),
                avatarKey = profile.avatarKey,
                level = profile.level,
                team = TeamSide.BLUE.name,
                ready = false,
                connected = true
            )
            val payload = mapOf(
                "roomCode" to code,
                "hostUid" to uid,
                "mode" to validMode.name,
                "maxPlayers" to validMode.maxPlayers.toLong(),
                "visibility" to if (isPrivate) "PRIVATE" else "PUBLIC",
                "status" to RoomStatus.WAITING.name,
                "blueScore" to 0L,
                "redScore" to 0L,
                "targetScore" to validMode.targetScore.toLong(),
                "matchDurationSec" to validMode.durationSec.toLong(),
                "objectiveText" to validMode.objective.take(100),
                "winnerTeam" to WinnerTeam.NONE.name,
                "memberUids" to listOf(uid),
                "playerStates" to mapOf(uid to hostState.toMap()),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("rooms").document(code).set(payload).await()
            setOnlineStatus(true, code)
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinRoomByCode(profile: UserProfile, rawCode: String): Result<String> {
        val code = rawCode.trim().uppercase()
        val path = "rooms/$code"
        return try {
            val uid = requireUserId()
            require(code.length in 4..12) { "Enter a valid room code" }
            val docRef = db.collection("rooms").document(code)
            db.runTransaction { tx ->
                val snap = tx.get(docRef)
                if (!snap.exists()) throw IllegalStateException("Room $code not found")
                val room = snap.toObject(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: throw IllegalStateException("Invalid room data")
                if (uid in room.memberUids) return@runTransaction
                if (room.statusEnum() != RoomStatus.WAITING) {
                    throw IllegalStateException("Match already in progress")
                }
                if (room.memberUids.size >= room.maxPlayers.toInt()) {
                    throw IllegalStateException("Room is full")
                }
                val players = room.parsedPlayers()
                val blueCount = players.count { it.team == TeamSide.BLUE.name }
                val redCount = players.count { it.team == TeamSide.RED.name }
                val assignedTeam = if (blueCount <= redCount) TeamSide.BLUE else TeamSide.RED
                val myState = RoomPlayerState(
                    uid = uid,
                    username = profile.username.take(24),
                    avatarKey = profile.avatarKey,
                    level = profile.level,
                    team = assignedTeam.name,
                    ready = false,
                    connected = true
                )
                val updatedMembers = (room.memberUids + uid).distinct()
                tx.update(
                    docRef,
                    mapOf(
                        "memberUids" to updatedMembers,
                        "playerStates.$uid" to myState.toMap(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }.await()
            setOnlineStatus(true, code)
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun quickMatchmake(profile: UserProfile, mode: GameMode): Result<String> {
        val path = "rooms"
        return try {
            val uid = requireUserId()
            val snap = db.collection("rooms")
                .whereEqualTo("visibility", "PUBLIC")
                .get()
                .await()
            val candidate = snap.toObjects(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .firstOrNull {
                    it.mode == mode.name &&
                        it.status == RoomStatus.WAITING.name &&
                        (it.memberUids.size < it.maxPlayers.toInt() || uid in it.memberUids)
                }
            if (candidate != null) {
                joinRoomByCode(profile, candidate.roomCode)
            } else {
                createRoom(profile, mode, isPrivate = false)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun toggleReady(room: GameRoom, ready: Boolean): Result<Unit> {
        val path = "rooms/${room.roomCode}"
        return try {
            val uid = requireUserId()
            val me = room.playerByUid(uid) ?: return Result.failure(IllegalStateException("Not in room"))
            val updated = me.copy(ready = ready, connected = true)
            db.collection("rooms").document(room.roomCode).update(
                mapOf(
                    "playerStates.$uid" to updated.toMap(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun assignTeam(room: GameRoom, targetUid: String, team: TeamSide): Result<Unit> {
        val path = "rooms/${room.roomCode}"
        return try {
            val uid = requireUserId()
            check(room.hostUid == uid) { "Only room leader can assign teams" }
            val target = room.playerByUid(targetUid) ?: return Result.failure(IllegalStateException("Player not found"))
            val updated = target.copy(team = team.name)
            db.collection("rooms").document(room.roomCode).update(
                mapOf(
                    "playerStates.$targetUid" to updated.toMap(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun autoBalanceTeams(room: GameRoom): Result<Unit> {
        val path = "rooms/${room.roomCode}"
        return try {
            val uid = requireUserId()
            check(room.hostUid == uid) { "Only room leader can balance teams" }
            val sorted = room.parsedPlayers().sortedByDescending { it.level }
            val updatedMap = mutableMapOf<String, Map<String, Any>>()
            sorted.forEachIndexed { idx, p ->
                val t = if (idx % 2 == 0) TeamSide.BLUE.name else TeamSide.RED.name
                updatedMap[p.uid] = p.copy(team = t).toMap()
            }
            db.collection("rooms").document(room.roomCode).update(
                mapOf(
                    "playerStates" to updatedMap,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun leaveRoom(room: GameRoom): Result<Unit> {
        val path = "rooms/${room.roomCode}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("rooms").document(room.roomCode)
            val remainingMembers = room.memberUids.filter { it != uid }
            if (remainingMembers.isEmpty() && room.hostUid == uid) {
                docRef.delete().await()
            } else {
                val updatedStates = room.playerStates.toMutableMap().apply { remove(uid) }
                val newHost = if (room.hostUid == uid) remainingMembers.first() else room.hostUid
                val updates = mutableMapOf<String, Any>(
                    "memberUids" to remainingMembers,
                    "playerStates" to updatedStates,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (room.hostUid == uid) {
                    updates["hostUid"] = newHost
                }
                docRef.update(updates).await()
            }
            setOnlineStatus(true, "")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun startMatchCountdown(room: GameRoom): Result<Unit> {
        val path = "rooms/${room.roomCode}"
        return try {
            val uid = requireUserId()
            check(room.hostUid == uid) { "Only room leader can start match" }
            val now = System.currentTimeMillis()
            db.collection("rooms").document(room.roomCode).update(
                mapOf(
                    "status" to RoomStatus.COUNTDOWN.name,
                    "countdownEndsAtMs" to (now + 3800L),
                    "matchStartedAtMs" to (now + 3800L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun promoteRoomToInProgress(room: GameRoom): Result<Unit> {
        val path = "rooms/${room.roomCode}"
        return try {
            val uid = requireUserId()
            if (room.hostUid != uid || room.statusEnum() == RoomStatus.IN_PROGRESS) {
                return Result.success(Unit)
            }
            db.collection("rooms").document(room.roomCode).update(
                mapOf(
                    "status" to RoomStatus.IN_PROGRESS.name,
                    "matchStartedAtMs" to System.currentTimeMillis(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncLiveCombatState(
        roomCode: String,
        myState: RoomPlayerState,
        deltaBlue: Long,
        deltaRed: Long,
        finishWinner: WinnerTeam? = null
    ): Result<Unit> {
        val path = "rooms/$roomCode"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("rooms").document(roomCode)
            db.runTransaction { tx ->
                val snap = tx.get(docRef)
                if (!snap.exists()) return@runTransaction
                val room = snap.toObject(GameRoom::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: return@runTransaction
                if (room.statusEnum() == RoomStatus.FINISHED) return@runTransaction

                val nextBlue = (room.blueScore + deltaBlue).coerceIn(0L, 50000L)
                val nextRed = (room.redScore + deltaRed).coerceIn(0L, 50000L)
                val target = room.targetScore
                val computedWinner = when {
                    finishWinner != null -> finishWinner
                    nextBlue >= target && nextBlue > nextRed -> WinnerTeam.BLUE
                    nextRed >= target && nextRed > nextBlue -> WinnerTeam.RED
                    nextBlue >= target && nextRed >= target -> WinnerTeam.DRAW
                    else -> null
                }
                val updates = mutableMapOf<String, Any>(
                    "playerStates.$uid" to myState.toMap(),
                    "blueScore" to nextBlue,
                    "redScore" to nextRed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (computedWinner != null) {
                    updates["status"] = RoomStatus.FINISHED.name
                    updates["winnerTeam"] = computedWinner.name
                }
                tx.update(docRef, updates)
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendLobbyChat(room: GameRoom, sender: RoomPlayerState, text: String): Result<Unit> {
        val clean = text.trim().take(240)
        if (clean.isBlank()) return Result.success(Unit)
        val path = "rooms/${room.roomCode}/chat"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("rooms").document(room.roomCode).collection("chat").document()
            docRef.set(
                mapOf(
                    "roomCode" to room.roomCode,
                    "senderUid" to uid,
                    "senderName" to sender.username.take(24),
                    "senderTeam" to sender.team,
                    "text" to clean,
                    "memberUids" to room.memberUids.take(8),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun postBattleEvent(
        room: GameRoom,
        actor: RoomPlayerState,
        eventType: String,
        message: String,
        points: Int
    ): Result<Unit> {
        val path = "rooms/${room.roomCode}/events"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("rooms").document(room.roomCode).collection("events").document()
            docRef.set(
                mapOf(
                    "roomCode" to room.roomCode,
                    "actorUid" to uid,
                    "actorName" to actor.username.take(24),
                    "team" to actor.team,
                    "eventType" to eventType,
                    "message" to message.take(120),
                    "points" to points.coerceIn(0, 500).toLong(),
                    "memberUids" to room.memberUids.take(8),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    @Suppress("unused")
    fun forceMergeRoomHelperRef() {
        SetOptions.merge()
    }
}
