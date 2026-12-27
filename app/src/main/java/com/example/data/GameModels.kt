package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class GameMode(
    val label: String,
    val shortLabel: String,
    val maxPlayers: Int,
    val targetScore: Int,
    val durationSec: Int,
    val objective: String
) {
    PRACTICE(
        label = "SOLO PRACTICE",
        shortLabel = "SOLO",
        maxPlayers = 1,
        targetScore = 300,
        durationSec = 90,
        objective = "DESTROY AR TARGETS & DODGE PULSES"
    ),
    ONE_V_ONE(
        label = "1v1 PvP DUEL",
        shortLabel = "1v1",
        maxPlayers = 2,
        targetScore = 400,
        durationSec = 120,
        objective = "OUTSCORE YOUR RIVAL TO 400 PTS"
    ),
    TWO_V_TWO(
        label = "2v2 TEAM BATTLE",
        shortLabel = "2v2",
        maxPlayers = 4,
        targetScore = 600,
        durationSec = 150,
        objective = "FIRST SQUAD TO 600 PTS WINS"
    ),
    THREE_V_THREE(
        label = "3v3 TEAM BATTLE",
        shortLabel = "3v3",
        maxPlayers = 6,
        targetScore = 800,
        durationSec = 180,
        objective = "DOMINATE THE ARENA TO 800 PTS"
    ),
    FOUR_V_FOUR(
        label = "4v4 TEAM BATTLE",
        shortLabel = "4v4",
        maxPlayers = 8,
        targetScore = 1000,
        durationSec = 210,
        objective = "TOTAL CONTROL: FIRST TO 1000 PTS"
    ),
    CUSTOM(
        label = "PRIVATE CUSTOM",
        shortLabel = "CUSTOM",
        maxPlayers = 8,
        targetScore = 600,
        durationSec = 150,
        objective = "CUSTOM ARENA RULES"
    );

    companion object {
        fun fromRaw(raw: String?): GameMode =
            entries.firstOrNull { it.name == raw } ?: TWO_V_TWO
    }
}

enum class TeamSide(val label: String) {
    BLUE("BLUE TEAM"),
    RED("RED TEAM");

    fun opposite(): TeamSide = if (this == BLUE) RED else BLUE

    companion object {
        fun fromRaw(raw: String?): TeamSide =
            entries.firstOrNull { it.name == raw } ?: BLUE
    }
}

enum class RoomStatus {
    WAITING, COUNTDOWN, IN_PROGRESS, FINISHED;

    companion object {
        fun fromRaw(raw: String?): RoomStatus =
            entries.firstOrNull { it.name == raw } ?: WAITING
    }
}

enum class WinnerTeam {
    NONE, BLUE, RED, DRAW;

    companion object {
        fun fromRaw(raw: String?): WinnerTeam =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class MatchOutcome {
    VICTORY, DEFEAT, DRAW, PRACTICE;

    companion object {
        fun fromRaw(raw: String?): MatchOutcome =
            entries.firstOrNull { it.name == raw } ?: PRACTICE
    }
}

enum class GraphicsQuality(val label: String, val particleMultiplier: Float) {
    LOW("LOW", 0.4f),
    MEDIUM("MEDIUM", 0.7f),
    HIGH("HIGH", 1.0f),
    ULTRA("ULTRA", 1.4f);

    companion object {
        fun fromRaw(raw: String?): GraphicsQuality =
            entries.firstOrNull { it.name == raw } ?: HIGH
    }
}

data class AvatarOption(val key: String, val label: String)

object GameCatalog {
    val avatars = listOf(
        AvatarOption("blue_pilot", "Aero Pilot"),
        AvatarOption("red_striker", "Crimson Striker"),
        AvatarOption("cyber_ghost", "Cyber Ghost"),
        AvatarOption("plasma_guard", "Plasma Guard")
    )

    data class SkinDef(val key: String, val label: String, val unlockLevel: Int)

    val skins = listOf(
        SkinDef("neon_blue", "Electric Cyan", 1),
        SkinDef("solar_flare", "Solar Flare", 2),
        SkinDef("phantom_violet", "Phantom Violet", 4),
        SkinDef("omega_gold", "Omega Gold", 6)
    )

    data class AchievementDef(val key: String, val title: String, val desc: String)

    val achievements = listOf(
        AchievementDef("first_blood", "First Contact", "Complete your first AR match"),
        AchievementDef("sharpshooter", "Sharpshooter", "Land 25 total plasma hits"),
        AchievementDef("victor_1", "Arena Victor", "Win a competitive PvP match"),
        AchievementDef("ace_500", "Apex Striker", "Score 500+ points in one battle"),
        AchievementDef("veteran", "Squad Veteran", "Play 10 total matches")
    )

    fun xpForNextLevel(level: Int): Int = level * 250
    fun levelFromXp(xp: Int): Int {
        var lvl = 1
        var rem = xp
        while (rem >= xpForNextLevel(lvl) && lvl < 999) {
            rem -= xpForNextLevel(lvl)
            lvl++
        }
        return lvl
    }

    fun levelProgress(xp: Int): Pair<Int, Int> {
        var lvl = 1
        var rem = xp
        while (rem >= xpForNextLevel(lvl) && lvl < 999) {
            rem -= xpForNextLevel(lvl)
            lvl++
        }
        return rem to xpForNextLevel(lvl)
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val uid: String = "",
    val playerCode: String = "",
    val username: String = "Pilot",
    val avatarKey: String = "blue_pilot",
    val level: Long = 1L,
    val xp: Long = 0L,
    val wins: Long = 0L,
    val losses: Long = 0L,
    val draws: Long = 0L,
    val totalMatches: Long = 0L,
    val bestScore: Long = 0L,
    val totalHits: Long = 0L,
    val unlockedSkins: List<String> = listOf("neon_blue"),
    val unlockedAchievements: List<String> = emptyList(),
    val online: Boolean = true,
    val currentRoomCode: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PublicPlayerCard(
    @DocumentId val id: String = "",
    val uid: String = "",
    val playerCode: String = "",
    val username: String = "Pilot",
    val avatarKey: String = "blue_pilot",
    val level: Long = 1L,
    val xp: Long = 0L,
    val wins: Long = 0L,
    val losses: Long = 0L,
    val draws: Long = 0L,
    val totalMatches: Long = 0L,
    val bestScore: Long = 0L,
    val online: Boolean = true,
    val currentRoomCode: String = "",
    val visibility: String = "PUBLIC",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MatchHistoryEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val roomCode: String = "",
    val mode: String = "PRACTICE",
    val team: String = "BLUE",
    val blueScore: Long = 0L,
    val redScore: Long = 0L,
    val playerScore: Long = 0L,
    val hits: Long = 0L,
    val eliminations: Long = 0L,
    val deaths: Long = 0L,
    val outcome: String = "PRACTICE",
    val xpEarned: Long = 0L,
    val bestPlayerName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Friendship(
    @DocumentId val id: String = "",
    val memberUids: List<String> = emptyList(),
    val requesterUid: String = "",
    val targetUid: String = "",
    val requesterName: String = "",
    val targetName: String = "",
    val requesterAvatar: String = "blue_pilot",
    val targetAvatar: String = "red_striker",
    val requesterCode: String = "",
    val targetCode: String = "",
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class RoomPlayerState(
    val uid: String = "",
    val username: String = "Pilot",
    val avatarKey: String = "blue_pilot",
    val level: Long = 1L,
    val team: String = "BLUE",
    val ready: Boolean = false,
    val connected: Boolean = true,
    val alive: Boolean = true,
    val health: Long = 100L,
    val energy: Long = 100L,
    val shieldActive: Boolean = false,
    val score: Long = 0L,
    val hits: Long = 0L,
    val eliminations: Long = 0L,
    val deaths: Long = 0L
) {
    fun toMap(): Map<String, Any> = mapOf(
        "uid" to uid,
        "username" to username.take(24).ifBlank { "Pilot" },
        "avatarKey" to avatarKey,
        "level" to level.coerceIn(1L, 999L),
        "team" to team,
        "ready" to ready,
        "connected" to connected,
        "alive" to alive,
        "health" to health.coerceIn(0L, 100L),
        "energy" to energy.coerceIn(0L, 100L),
        "shieldActive" to shieldActive,
        "score" to score.coerceIn(0L, 50000L),
        "hits" to hits.coerceIn(0L, 5000L),
        "eliminations" to eliminations.coerceIn(0L, 500L),
        "deaths" to deaths.coerceIn(0L, 500L)
    )

    companion object {
        fun fromMap(map: Map<*, *>): RoomPlayerState = RoomPlayerState(
            uid = map["uid"] as? String ?: "",
            username = map["username"] as? String ?: "Pilot",
            avatarKey = map["avatarKey"] as? String ?: "blue_pilot",
            level = (map["level"] as? Number)?.toLong() ?: 1L,
            team = map["team"] as? String ?: "BLUE",
            ready = map["ready"] as? Boolean ?: false,
            connected = map["connected"] as? Boolean ?: true,
            alive = map["alive"] as? Boolean ?: true,
            health = (map["health"] as? Number)?.toLong() ?: 100L,
            energy = (map["energy"] as? Number)?.toLong() ?: 100L,
            shieldActive = map["shieldActive"] as? Boolean ?: false,
            score = (map["score"] as? Number)?.toLong() ?: 0L,
            hits = (map["hits"] as? Number)?.toLong() ?: 0L,
            eliminations = (map["eliminations"] as? Number)?.toLong() ?: 0L,
            deaths = (map["deaths"] as? Number)?.toLong() ?: 0L
        )
    }
}

@Keep
@IgnoreExtraProperties
data class GameRoom(
    @DocumentId val id: String = "",
    val roomCode: String = "",
    val hostUid: String = "",
    val mode: String = "TWO_V_TWO",
    val maxPlayers: Long = 4L,
    val visibility: String = "PUBLIC",
    val status: String = "WAITING",
    val blueScore: Long = 0L,
    val redScore: Long = 0L,
    val targetScore: Long = 600L,
    val matchDurationSec: Long = 150L,
    val objectiveText: String = "FIRST SQUAD TO 600 PTS WINS",
    val winnerTeam: String = "NONE",
    val memberUids: List<String> = emptyList(),
    val playerStates: Map<String, Map<String, Any>> = emptyMap(),
    val countdownEndsAtMs: Long = 0L,
    val matchStartedAtMs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedPlayers(): List<RoomPlayerState> =
        playerStates.values.map { RoomPlayerState.fromMap(it) }
            .sortedWith(compareBy({ it.team }, { it.username }))

    fun playerByUid(uid: String): RoomPlayerState? =
        playerStates[uid]?.let { RoomPlayerState.fromMap(it) }

    fun modeEnum(): GameMode = GameMode.fromRaw(mode)
    fun statusEnum(): RoomStatus = RoomStatus.fromRaw(status)
    fun winnerEnum(): WinnerTeam = WinnerTeam.fromRaw(winnerTeam)
}

@Keep
@IgnoreExtraProperties
data class LobbyChatMessage(
    @DocumentId val id: String = "",
    val roomCode: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val senderTeam: String = "BLUE",
    val text: String = "",
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BattleEvent(
    @DocumentId val id: String = "",
    val roomCode: String = "",
    val actorUid: String = "",
    val actorName: String = "",
    val team: String = "BLUE",
    val eventType: String = "TARGET",
    val message: String = "",
    val points: Long = 0L,
    val memberUids: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

data class SettingsState(
    val musicVolume: Float = 0.45f,
    val sfxVolume: Float = 0.8f,
    val graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH,
    val preferSimulatedArena: Boolean = false
)

data class MatchResultSummary(
    val roomCode: String,
    val mode: GameMode,
    val playerTeam: TeamSide,
    val blueScore: Int,
    val redScore: Int,
    val playerScore: Int,
    val hits: Int,
    val eliminations: Int,
    val deaths: Int,
    val outcome: MatchOutcome,
    val xpEarned: Int,
    val newLevel: Int,
    val leveledUp: Boolean,
    val bestPlayerName: String,
    val bestPlayerScore: Int,
    val unlockedRewards: List<String>,
    val isPractice: Boolean
)
