package com.example.ar

import androidx.compose.ui.graphics.Color
import com.example.data.GameMode
import com.example.data.RoomPlayerState
import com.example.data.TeamSide
import com.example.ui.theme.BlueTeamColor
import com.example.ui.theme.CrimsonOrange
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.PlasmaGreen
import com.example.ui.theme.RedTeamColor
import com.example.ui.theme.SolarGold
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

enum class TargetKind(val points: Int, val maxHp: Int, val baseRadius: Float, val displayName: String) {
    STANDARD_DRONE(40, 2, 0.082f, "DRONE"),
    SHIELDED_CORE(75, 4, 0.095f, "CORE"),
    BONUS_CRYSTAL(110, 1, 0.068f, "CRYSTAL"),
    RIVAL_AVATAR(120, 4, 0.105f, "RIVAL")
}

data class ArenaTarget(
    val id: Int,
    val kind: TargetKind,
    val label: String,
    val rivalUid: String? = null,
    val teamColor: TeamSide,
    val yawDeg: Float,
    val pitchDeg: Float,
    val distanceM: Float,
    val hp: Int,
    val maxHp: Int,
    val driftSpeed: Float,
    val driftPhase: Float,
    val hitFlash: Float = 0f,
    val attackTimer: Float = 4.5f
)

data class PlasmaBeam(
    val id: Int,
    val startNormX: Float,
    val startNormY: Float,
    val endNormX: Float,
    val endNormY: Float,
    val color: Color,
    val life: Float // 1f -> 0f
)

data class BurstParticle(
    val xNorm: Float,
    val yNorm: Float,
    val vx: Float,
    val vy: Float,
    val color: Color,
    val radius: Float,
    val life: Float
)

data class ScorePopup(
    val id: Int,
    val text: String,
    val xNorm: Float,
    val yNorm: Float,
    val color: Color,
    val life: Float
)

data class BattleFrameState(
    val mode: GameMode = GameMode.PRACTICE,
    val playerTeam: TeamSide = TeamSide.BLUE,
    val cameraYawDeg: Float = 0f,
    val cameraPitchDeg: Float = 0f,
    val health: Int = 100,
    val energy: Float = 100f,
    val shieldActive: Boolean = false,
    val shotCooldown: Float = 0f,
    val alive: Boolean = true,
    val respawnTimer: Float = 0f,
    val playerScore: Int = 0,
    val blueScore: Int = 0,
    val redScore: Int = 0,
    val hits: Int = 0,
    val eliminations: Int = 0,
    val deaths: Int = 0,
    val combo: Int = 0,
    val comboTimer: Float = 0f,
    val timeRemainingSec: Float = 90f,
    val damageFlash: Float = 0f,
    val recoilKick: Float = 0f,
    val lockedTargetId: Int? = null,
    val planeLockStrength: Float = 0.2f,
    val surfaceAnchorCount: Int = 0,
    val targets: List<ArenaTarget> = emptyList(),
    val beams: List<PlasmaBeam> = emptyList(),
    val particles: List<BurstParticle> = emptyList(),
    val popups: List<ScorePopup> = emptyList(),
    val lastNotification: String = "",
    val paused: Boolean = false,
    val finished: Boolean = false
)

class ArBattleSimulator(
    val mode: GameMode,
    val playerTeam: TeamSide,
    val isPractice: Boolean
) {
    private var nextId = 1
    private var elapsed = 0f

    var state = BattleFrameState(
        mode = mode,
        playerTeam = playerTeam,
        timeRemainingSec = mode.durationSec.toFloat(),
        blueScore = 0,
        redScore = 0
    )
        private set

    init {
        spawnInitialTargets(emptyList())
    }

    private fun spawnInitialTargets(rivals: List<RoomPlayerState>) {
        val list = mutableListOf<ArenaTarget>()
        val rivalTeam = playerTeam.opposite()
        rivals.take(4).forEachIndexed { idx, rival ->
            list.add(
                ArenaTarget(
                    id = nextId++,
                    kind = TargetKind.RIVAL_AVATAR,
                    label = rival.username.uppercase(),
                    rivalUid = rival.uid,
                    teamColor = rivalTeam,
                    yawDeg = -32f + idx * 22f,
                    pitchDeg = -4f + (idx % 2) * 10f,
                    distanceM = 4.2f + (idx % 2) * 0.8f,
                    hp = 4,
                    maxHp = 4,
                    driftSpeed = 0.8f + idx * 0.15f,
                    driftPhase = idx * 1.4f,
                    attackTimer = 3.8f + idx * 1.1f
                )
            )
        }
        repeat(4) { i ->
            list.add(createRandomTarget(rivalTeam, spreadIndex = i))
        }
        state = state.copy(
            targets = list,
            surfaceAnchorCount = list.size
        )
    }

    private fun createRandomTarget(rivalTeam: TeamSide, spreadIndex: Int = -1): ArenaTarget {
        val roll = Random.nextFloat()
        val kind = when {
            roll < 0.55f -> TargetKind.STANDARD_DRONE
            roll < 0.82f -> TargetKind.SHIELDED_CORE
            else -> TargetKind.BONUS_CRYSTAL
        }
        val baseYaw = if (spreadIndex >= 0) {
            -42f + spreadIndex * 28f
        } else {
            Random.nextFloat() * 96f - 48f
        }
        val basePitch = Random.nextFloat() * 34f - 14f
        val dist = Random.nextFloat() * 3.5f + 2.8f
        return ArenaTarget(
            id = nextId++,
            kind = kind,
            label = kind.displayName,
            teamColor = rivalTeam,
            yawDeg = baseYaw,
            pitchDeg = basePitch,
            distanceM = dist,
            hp = kind.maxHp,
            maxHp = kind.maxHp,
            driftSpeed = Random.nextFloat() * 0.85f + 0.45f,
            driftPhase = Random.nextFloat() * 6.28f,
            attackTimer = Random.nextFloat() * 3.5f + 3.0f
        )
    }

    fun applyRemoteScores(blue: Int, red: Int, rivals: List<RoomPlayerState>) {
        if (isPractice) return
        val existingRivalUids = state.targets.mapNotNull { it.rivalUid }.toSet()
        val newTargets = state.targets.toMutableList()
        val rivalTeam = playerTeam.opposite()
        rivals.forEach { r ->
            if (r.uid !in existingRivalUids && r.alive) {
                newTargets.add(
                    ArenaTarget(
                        id = nextId++,
                        kind = TargetKind.RIVAL_AVATAR,
                        label = r.username.uppercase(),
                        rivalUid = r.uid,
                        teamColor = rivalTeam,
                        yawDeg = Random.nextFloat() * 70f - 35f,
                        pitchDeg = Random.nextFloat() * 18f - 6f,
                        distanceM = 4.2f,
                        hp = 4,
                        maxHp = 4,
                        driftSpeed = 0.9f,
                        driftPhase = Random.nextFloat() * 6.28f,
                        attackTimer = 4.2f
                    )
                )
            }
        }
        state = state.copy(
            blueScore = maxOf(state.blueScore, blue),
            redScore = maxOf(state.redScore, red),
            targets = newTargets
        )
    }

    fun adjustAim(deltaYaw: Float, deltaPitch: Float) {
        if (state.paused || state.finished) return
        state = state.copy(
            cameraYawDeg = (state.cameraYawDeg + deltaYaw).coerceIn(-68f, 68f),
            cameraPitchDeg = (state.cameraPitchDeg + deltaPitch).coerceIn(-36f, 36f)
        )
    }

    fun recenterAim() {
        state = state.copy(cameraYawDeg = 0f, cameraPitchDeg = 0f)
    }

    fun setPaused(paused: Boolean) {
        state = state.copy(paused = paused)
    }

    fun toggleShield(): Boolean {
        if (!state.alive || state.paused || state.finished) return false
        val next = if (!state.shieldActive && state.energy >= 12f) true else false
        state = state.copy(
            shieldActive = next,
            lastNotification = if (next) "ENERGY SHIELD ONLINE" else "SHIELD DISENGAGED"
        )
        return next
    }

    data class FireResult(
        val fired: Boolean,
        val hit: Boolean,
        val eliminated: Boolean,
        val pointsScored: Int,
        val targetLabel: String = "",
        val targetKind: TargetKind? = null
    )

    fun fireBlaster(particleMultiplier: Float = 1f): FireResult {
        val s = state
        if (!s.alive || s.paused || s.finished || s.shotCooldown > 0f || s.energy < 8f) {
            return FireResult(fired = false, hit = false, eliminated = false, pointsScored = 0)
        }

        val locked = findReticleTarget(s)
        val beamColor = if (playerTeam == TeamSide.BLUE) ElectricBlue else CrimsonOrange
        val targetScreen = locked?.let { projectTarget(it, s.cameraYawDeg, s.cameraPitchDeg) }
        val endX = targetScreen?.first ?: 0.5f
        val endY = targetScreen?.second ?: 0.5f

        val newBeams = (s.beams + PlasmaBeam(
            id = nextId++,
            startNormX = 0.5f,
            startNormY = 0.94f,
            endNormX = endX,
            endNormY = endY,
            color = beamColor,
            life = 1f
        )).takeLast(8)

        val newParticles = s.particles.toMutableList()
        val newPopups = s.popups.toMutableList()
        val newTargets = s.targets.toMutableList()

        var hit = false
        var eliminated = false
        var points = 0
        var newCombo = s.combo
        var label = ""
        var hitKind: TargetKind? = null
        var notif = s.lastNotification

        if (locked != null) {
            hit = true
            label = locked.label
            hitKind = locked.kind
            val idx = newTargets.indexOfFirst { it.id == locked.id }
            if (idx >= 0) {
                val nextHp = locked.hp - 1
                val pCount = (if (nextHp <= 0) 14 else 6) * particleMultiplier
                val hitColor = when (locked.kind) {
                    TargetKind.BONUS_CRYSTAL -> SolarGold
                    TargetKind.SHIELDED_CORE -> PlasmaGreen
                    TargetKind.RIVAL_AVATAR -> RedTeamColor
                    TargetKind.STANDARD_DRONE -> BlueTeamColor
                }
                repeat(pCount.toInt().coerceIn(4, 24)) {
                    newParticles.add(
                        BurstParticle(
                            xNorm = endX,
                            yNorm = endY,
                            vx = (Random.nextFloat() - 0.5f) * 0.7f,
                            vy = (Random.nextFloat() - 0.5f) * 0.7f,
                            color = hitColor,
                            radius = Random.nextFloat() * 5f + 2.5f,
                            life = 1f
                        )
                    )
                }
                if (nextHp <= 0) {
                    eliminated = true
                    newCombo = (s.combo + 1).coerceAtMost(8)
                    val bonus = if (newCombo >= 2) (newCombo - 1) * 15 else 0
                    points = locked.kind.points + bonus
                    newTargets[idx] = createRandomTarget(playerTeam.opposite())
                    val comboTxt = if (newCombo >= 2) " x$newCombo" else ""
                    newPopups.add(
                        ScorePopup(
                            id = nextId++,
                            text = "+$points$comboTxt",
                            xNorm = endX,
                            yNorm = (endY - 0.05f).coerceAtLeast(0.14f),
                            color = SolarGold,
                            life = 1f
                        )
                    )
                    notif = if (locked.kind == TargetKind.RIVAL_AVATAR) {
                        "ELIMINATED ${locked.label}! +$points"
                    } else {
                        "${locked.kind.displayName} DESTROYED! +$points"
                    }
                } else {
                    points = 15
                    newTargets[idx] = locked.copy(hp = nextHp, hitFlash = 1f)
                    newPopups.add(
                        ScorePopup(
                            id = nextId++,
                            text = "+$points",
                            xNorm = endX,
                            yNorm = (endY - 0.04f).coerceAtLeast(0.14f),
                            color = beamColor,
                            life = 0.85f
                        )
                    )
                }
            }
        } else {
            newCombo = 0
        }

        val nextBlue = s.blueScore + if (playerTeam == TeamSide.BLUE) points else 0
        val nextRed = s.redScore + if (playerTeam == TeamSide.RED) points else 0
        val reachedTarget = !isPractice && (nextBlue >= mode.targetScore || nextRed >= mode.targetScore)

        state = s.copy(
            energy = (s.energy - 9f).coerceAtLeast(0f),
            shotCooldown = 0.16f,
            recoilKick = 1f,
            hits = s.hits + if (hit) 1 else 0,
            eliminations = s.eliminations + if (eliminated) 1 else 0,
            playerScore = s.playerScore + points,
            blueScore = nextBlue,
            redScore = nextRed,
            combo = newCombo,
            comboTimer = if (hit) 4.0f else s.comboTimer,
            beams = newBeams,
            particles = newParticles.takeLast(60),
            popups = newPopups.takeLast(12),
            targets = newTargets,
            lastNotification = notif,
            finished = s.finished || reachedTarget
        )
        return FireResult(fired = true, hit = hit, eliminated = eliminated, pointsScored = points, targetLabel = label, targetKind = hitKind)
    }

    fun step(dtSec: Float): Boolean {
        val dt = dtSec.coerceIn(0f, 0.08f)
        val s = state
        if (s.paused || s.finished) return false

        elapsed += dt
        val nextTime = (s.timeRemainingSec - dt).coerceAtLeast(0f)

        var hp = s.health
        var alive = s.alive
        var respawn = s.respawnTimer
        var deaths = s.deaths
        var dmgFlash = (s.damageFlash - dt * 2.5f).coerceAtLeast(0f)
        var shield = s.shieldActive
        var energy = s.energy
        var notif = s.lastNotification
        var tookDamage = false
        var nextBlue = s.blueScore
        var nextRed = s.redScore

        if (!alive) {
            respawn = (respawn - dt).coerceAtLeast(0f)
            if (respawn <= 0f) {
                alive = true
                hp = 100
                energy = 100f
                shield = false
                notif = "RESPAWNED - BACK IN ACTION"
            }
        } else {
            if (shield) {
                energy = (energy - dt * 24f).coerceAtLeast(0f)
                if (energy <= 1f) {
                    shield = false
                    notif = "SHIELD DEPLETED"
                }
            } else {
                energy = (energy + dt * 19f).coerceAtMost(100f)
            }
        }

        // Move targets gently in AR space + occasional enemy pulse in Solo Practice
        val updatedTargets = s.targets.map { t ->
            val driftYaw = t.yawDeg + sin(elapsed * t.driftSpeed + t.driftPhase) * dt * 11f
            val driftPitch = t.pitchDeg + sin(elapsed * (t.driftSpeed * 0.7f) + t.driftPhase + 1.2f) * dt * 6f
            val wrappedYaw = driftYaw.coerceIn(-58f, 58f)
            val wrappedPitch = driftPitch.coerceIn(-28f, 26f)
            var nextAtk = t.attackTimer - dt
            if (alive && nextAtk <= 0f && isPractice && t.kind != TargetKind.BONUS_CRYSTAL) {
                nextAtk = Random.nextFloat() * 4.5f + 4.5f
                val rawDmg = if (t.kind == TargetKind.SHIELDED_CORE) 14 else 9
                val finalDmg = if (shield) (rawDmg * 0.2f).toInt().coerceAtLeast(1) else rawDmg
                hp = (hp - finalDmg).coerceAtLeast(0)
                dmgFlash = 1f
                tookDamage = true
                if (shield) {
                    notif = "SHIELD ABSORBED INCOMING PULSE"
                }
                if (isPractice) {
                    nextRed += if (shield) 2 else 8
                }
                if (hp <= 0) {
                    alive = false
                    respawn = 3.0f
                    deaths++
                    shield = false
                    notif = "DOWN! RESPAWNING IN 3s..."
                }
            }
            t.copy(
                yawDeg = wrappedYaw,
                pitchDeg = wrappedPitch,
                hitFlash = (t.hitFlash - dt * 5f).coerceAtLeast(0f),
                attackTimer = nextAtk
            )
        }

        val updatedBeams = s.beams.mapNotNull { b ->
            val next = b.life - dt * 5.2f
            if (next <= 0f) null else b.copy(life = next)
        }
        val updatedParticles = s.particles.mapNotNull { p ->
            val next = p.life - dt * 2.1f
            if (next <= 0f) null else p.copy(
                xNorm = p.xNorm + p.vx * dt,
                yNorm = p.yNorm + p.vy * dt + dt * 0.14f,
                life = next
            )
        }
        val updatedPopups = s.popups.mapNotNull { pop ->
            val next = pop.life - dt * 1.15f
            if (next <= 0f) null else pop.copy(yNorm = pop.yNorm - dt * 0.08f, life = next)
        }

        val nextComboTimer = (s.comboTimer - dt).coerceAtLeast(0f)
        val nextCombo = if (nextComboTimer <= 0f) 0 else s.combo
        val planeStrength = (0.35f + 0.65f * ((elapsed / 4f).coerceIn(0f, 1f)))
        val tempState = s.copy(
            cameraYawDeg = s.cameraYawDeg,
            cameraPitchDeg = s.cameraPitchDeg,
            targets = updatedTargets
        )
        val lockedId = findReticleTarget(tempState)?.id

        val isFinished = nextTime <= 0f || (!isPractice && (nextBlue >= mode.targetScore || nextRed >= mode.targetScore))

        state = s.copy(
            timeRemainingSec = nextTime,
            health = hp,
            energy = energy,
            shieldActive = shield,
            shotCooldown = (s.shotCooldown - dt).coerceAtLeast(0f),
            recoilKick = (s.recoilKick - dt * 6f).coerceAtLeast(0f),
            damageFlash = dmgFlash,
            alive = alive,
            respawnTimer = respawn,
            deaths = deaths,
            combo = nextCombo,
            comboTimer = nextComboTimer,
            blueScore = nextBlue,
            redScore = nextRed,
            targets = updatedTargets,
            beams = updatedBeams,
            particles = updatedParticles,
            popups = updatedPopups,
            lockedTargetId = lockedId,
            planeLockStrength = planeStrength,
            lastNotification = notif,
            finished = isFinished
        )
        return tookDamage
    }

    fun projectTarget(target: ArenaTarget, camYaw: Float, camPitch: Float): Pair<Float, Float> {
        val relYaw = target.yawDeg - camYaw
        val relPitch = target.pitchDeg - camPitch
        val x = 0.5f + (relYaw / 68f) * 0.5f
        val y = 0.48f - (relPitch / 44f) * 0.42f
        return x to y
    }

    private fun findReticleTarget(s: BattleFrameState): ArenaTarget? {
        var best: ArenaTarget? = null
        var bestDist = Float.MAX_VALUE
        for (t in s.targets) {
            val (px, py) = projectTarget(t, s.cameraYawDeg, s.cameraPitchDeg)
            val dx = abs(px - 0.5f)
            val dy = abs(py - 0.48f)
            val dist = kotlin.math.sqrt(dx * dx + dy * dy)
            val hitRadius = t.kind.baseRadius + 0.045f
            if (dist <= hitRadius && dist < bestDist) {
                best = t
                bestDist = dist
            }
        }
        return best
    }
}
