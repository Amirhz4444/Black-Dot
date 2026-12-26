package com.example.game

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/**
 * High-performance, allocation-free simulation engine for BLACK DOT.
 * All hot-path state lives in primitive fields and pre-allocated arrays so the
 * 60 FPS frame loop never allocates heap objects.
 */
class GameEngine(
    private val onEvent: (GameEvent) -> Unit = {},
) {
    companion object {
        const val MAX_ATTACHED = 128
        const val MAX_FLYING = 8
        const val MAX_PARTICLES = 96
        const val MAX_RIPPLES = 8
        private const val LAUNCH_ANGLE_WORLD_DEG = 90f
        private const val SHOT_DEBOUNCE_SEC = 0.055f
        private const val FLYING_SPEED_NORM_PER_SEC = 5.4f
        private const val HIT_STOP_DURATION_SEC = 0.09f
        private const val SHAKE_DURATION_SEC = 0.42f
        private const val CLEAR_ANIM_DURATION_SEC = 0.85f
    }

    // Read-only low-frequency HUD snapshot for Compose UI overlays
    private val _hudState = MutableStateFlow(HudSnapshot())
    val hudState: StateFlow<HudSnapshot> = _hudState.asStateFlow()

    // Current configuration
    var mode: GameMode = GameMode.LEVELS
        private set
    var phase: GamePhase = GamePhase.MENU
        private set
    var levelSpec: LevelSpec = LevelGenerator.generateCampaignLevel(1)
        private set

    // Rotation state
    var coreRotationDeg: Float = 0f
        private set
    var currentAngularSpeedDeg: Float = 60f
        private set
    private var patternElapsedSec: Float = 0f
    private var flipTimerSec: Float = 0f
    private var activeDirection: Int = 1

    // Core visual pulse & camera shake
    var corePulseScale: Float = 1f
        private set
    var shakeOffsetX: Float = 0f
        private set
    var shakeOffsetY: Float = 0f
        private set
    private var shakeRemainingSec: Float = 0f
    private var hitStopRemainingSec: Float = 0f
    private var clearAnimProgress: Float = 0f
    var clearBurstProgress: Float = 0f
        private set

    // Score & round tracking
    var levelScore: Int = 0
        private set
    var runScore: Int = 0
        private set
    var remainingToLaunch: Int = 6
        private set
    var hasShotThisRound: Boolean = false
        private set
    var collidingAttachedIndex: Int = -1
        private set
    var collidingShotLocalAngleDeg: Float = 0f
        private set
    var showCollisionMarker: Boolean = false
        private set
    private var shotCooldownSec: Float = 0f
    private var bestForCurrentMode: Int = 0
    private var isNewBest: Boolean = false

    // Geometry ratio set dynamically by the renderer (keeps physics exact on any screen size)
    var minClearanceDeg: Float = 16.5f
        private set

    // Attached needles (pre-allocated)
    val attachedAnglesDeg = FloatArray(MAX_ATTACHED)
    val attachedNumbers = IntArray(MAX_ATTACHED) // 0 = pre-attached obstacle, >0 = remaining shot number
    val attachedSettle = FloatArray(MAX_ATTACHED) // 0f settled, 1f just attached
    var attachedCount: Int = 0
        private set

    // Flying needles (normalized vertical progress: 0f = muzzle, 1f = target attach orbit)
    val flyingActive = BooleanArray(MAX_FLYING)
    val flyingProgress = FloatArray(MAX_FLYING)
    val flyingNumber = IntArray(MAX_FLYING)

    // Geometric particle pool (stored in normalized units relative to attachRadius around the hit point)
    val particleActive = BooleanArray(MAX_PARTICLES)
    val particleAngleRad = FloatArray(MAX_PARTICLES)
    val particleDist = FloatArray(MAX_PARTICLES)
    val particleSpeed = FloatArray(MAX_PARTICLES)
    val particleLife = FloatArray(MAX_PARTICLES)
    val particleMaxLife = FloatArray(MAX_PARTICLES)
    val particleSize = FloatArray(MAX_PARTICLES)
    val particleVx = FloatArray(MAX_PARTICLES)
    val particleVy = FloatArray(MAX_PARTICLES)
    val particleOriginX = FloatArray(MAX_PARTICLES)
    val particleOriginY = FloatArray(MAX_PARTICLES)
    private var particleCursor = 0

    // Concentric ripple pool
    val rippleActive = BooleanArray(MAX_RIPPLES)
    val rippleProgress = FloatArray(MAX_RIPPLES)
    val rippleIsCrash = BooleanArray(MAX_RIPPLES)
    private var rippleCursor = 0

    private val rng = Random(System.nanoTime())

    // Reusable flag for wave auto-transition in Endless mode
    private var pendingEndlessWaveAdvance = false
    private var endlessAdvanceDelaySec = 0f

    fun updateGeometryClearance(needleHeadRadiusPx: Float, attachOrbitRadiusPx: Float) {
        minClearanceDeg = AngularCollision.computeMinClearanceDeg(
            needleHeadRadius = needleHeadRadiusPx,
            attachOrbitRadius = attachOrbitRadiusPx,
            forgivenessFactor = 0.93f,
        )
    }

    fun startSession(
        gameMode: GameMode,
        spec: LevelSpec,
        bestScore: Int,
        keepRunScore: Boolean = false,
    ) {
        mode = gameMode
        levelSpec = spec
        bestForCurrentMode = bestScore
        if (!keepRunScore) {
            runScore = 0
            isNewBest = false
        }
        loadSpecIntoArena(spec)
        phase = GamePhase.PLAYING
        emitHudSnapshot()
    }

    fun returnToMenu() {
        phase = GamePhase.MENU
        clearTransientEffects()
        // Populate an attractive rotating preview on the menu screen
        val preview = LevelGenerator.generateCampaignLevel(3)
        levelSpec = preview
        attachedCount = 0
        for (i in preview.preAttachedAnglesDeg.indices) {
            if (attachedCount < MAX_ATTACHED) {
                attachedAnglesDeg[attachedCount] = preview.preAttachedAnglesDeg[i]
                attachedNumbers[attachedCount] = 0
                attachedSettle[attachedCount] = 0f
                attachedCount++
            }
        }
        // Add two decorative extra spokes for symmetry on the home illustration
        val extra = floatArrayOf(45f, 225f)
        for (a in extra) {
            if (attachedCount < MAX_ATTACHED) {
                attachedAnglesDeg[attachedCount] = a
                attachedNumbers[attachedCount] = 0
                attachedSettle[attachedCount] = 0f
                attachedCount++
            }
        }
        activeDirection = 1
        currentAngularSpeedDeg = 42f
        emitHudSnapshot()
    }

    private fun loadSpecIntoArena(spec: LevelSpec) {
        levelSpec = spec
        levelScore = 0
        remainingToLaunch = spec.requiredShots
        hasShotThisRound = false
        coreRotationDeg = 0f
        patternElapsedSec = 0f
        flipTimerSec = 2.6f
        activeDirection = spec.direction
        currentAngularSpeedDeg = spec.baseSpeedDegPerSec * activeDirection
        collidingAttachedIndex = -1
        collidingShotLocalAngleDeg = 0f
        showCollisionMarker = false
        clearAnimProgress = 0f
        clearBurstProgress = 0f
        pendingEndlessWaveAdvance = false
        endlessAdvanceDelaySec = 0f
        shotCooldownSec = 0f
        corePulseScale = 1f

        clearTransientEffects()

        attachedCount = 0
        for (angle in spec.preAttachedAnglesDeg) {
            if (attachedCount < MAX_ATTACHED) {
                attachedAnglesDeg[attachedCount] = AngularCollision.normalizeAngleDeg(angle)
                attachedNumbers[attachedCount] = 0
                attachedSettle[attachedCount] = 0f
                attachedCount++
            }
        }
    }

    private fun clearTransientEffects() {
        for (i in 0 until MAX_FLYING) flyingActive[i] = false
        for (i in 0 until MAX_PARTICLES) particleActive[i] = false
        for (i in 0 until MAX_RIPPLES) rippleActive[i] = false
        shakeOffsetX = 0f
        shakeOffsetY = 0f
        shakeRemainingSec = 0f
        hitStopRemainingSec = 0f
    }

    fun pause() {
        if (phase == GamePhase.PLAYING) {
            phase = GamePhase.PAUSED
            emitHudSnapshot()
        }
    }

    fun resume() {
        if (phase == GamePhase.PAUSED) {
            phase = GamePhase.PLAYING
            emitHudSnapshot()
        }
    }

    /**
     * Attempts to fire a needle upward. Protected by a short debounce to
     * prevent accidental double-taps while keeping rapid rhythm taps crisp.
     */
    fun fireNeedle(): Boolean {
        if (phase != GamePhase.PLAYING) return false
        if (pendingEndlessWaveAdvance) return false
        if (remainingToLaunch <= 0) return false
        if (shotCooldownSec > 0f) return false

        var slot = -1
        for (i in 0 until MAX_FLYING) {
            if (!flyingActive[i]) {
                slot = i
                break
            }
        }
        if (slot == -1) return false

        flyingActive[slot] = true
        flyingProgress[slot] = 0f
        flyingNumber[slot] = remainingToLaunch
        remainingToLaunch--
        hasShotThisRound = true
        shotCooldownSec = SHOT_DEBOUNCE_SEC

        onEvent(GameEvent.ShotFired)
        emitHudSnapshot()
        return true
    }

    /**
     * Advances simulation by [rawDtSec]. Safe against lag spikes via clamping.
     */
    fun step(rawDtSec: Float) {
        val dt = rawDtSec.coerceIn(0f, 0.05f)
        if (dt <= 0f) return

        // Always update particles, ripples, and decay pulses cleanly
        updateParticles(dt)
        updateRipples(dt)
        updateCorePulse(dt)
        updateNeedleSettle(dt)
        updateShake(dt)

        when (phase) {
            GamePhase.MENU -> {
                coreRotationDeg = AngularCollision.normalizeAngleDeg(coreRotationDeg + 34f * dt)
            }
            GamePhase.PAUSED -> Unit
            GamePhase.GAME_OVER -> {
                if (hitStopRemainingSec > 0f) {
                    hitStopRemainingSec -= dt
                }
            }
            GamePhase.LEVEL_CLEAR -> {
                clearAnimProgress = (clearAnimProgress + dt / CLEAR_ANIM_DURATION_SEC).coerceAtMost(1f)
                clearBurstProgress = clearAnimProgress
                coreRotationDeg = AngularCollision.normalizeAngleDeg(coreRotationDeg + currentAngularSpeedDeg * 0.45f * dt)
            }
            GamePhase.PLAYING -> {
                if (shotCooldownSec > 0f) {
                    shotCooldownSec = (shotCooldownSec - dt).coerceAtLeast(0f)
                }

                if (pendingEndlessWaveAdvance) {
                    clearAnimProgress = (clearAnimProgress + dt / 0.52f).coerceAtMost(1f)
                    clearBurstProgress = clearAnimProgress
                    endlessAdvanceDelaySec -= dt
                    coreRotationDeg = AngularCollision.normalizeAngleDeg(coreRotationDeg + currentAngularSpeedDeg * 0.5f * dt)
                    if (endlessAdvanceDelaySec <= 0f) {
                        val nextWave = LevelGenerator.generateEndlessWave(levelSpec.levelNumber + 1)
                        loadSpecIntoArena(nextWave)
                        emitHudSnapshot()
                    }
                    return
                }

                updateRotationSpeed(dt)
                coreRotationDeg = AngularCollision.normalizeAngleDeg(coreRotationDeg + currentAngularSpeedDeg * dt)
                updateFlyingNeedles(dt)
            }
        }
    }

    private fun updateRotationSpeed(dt: Float) {
        patternElapsedSec += dt
        val base = levelSpec.baseSpeedDegPerSec

        val multiplier = when (levelSpec.speedPattern) {
            SpeedPattern.CONSTANT -> 1f
            SpeedPattern.PULSE -> {
                0.68f + 0.58f * ((sin(patternElapsedSec * 1.9f) + 1f) * 0.5f)
            }
            SpeedPattern.SWING -> {
                val wave = sin(patternElapsedSec * 1.45f)
                if (wave >= 0f) 0.4f + 0.9f * wave else -(0.4f + 0.9f * (-wave))
            }
            SpeedPattern.BURST -> {
                val cycle = patternElapsedSec % 3.2f
                when {
                    cycle < 1.3f -> 0.55f
                    cycle < 2.2f -> 1.65f
                    else -> 0.85f
                }
            }
            SpeedPattern.DIRECTION_FLIP -> {
                flipTimerSec -= dt
                if (flipTimerSec <= 0f) {
                    activeDirection = -activeDirection
                    flipTimerSec = 2.4f + rng.nextFloat() * 1.2f
                }
                1.08f
            }
        }

        val targetSpeed = base * multiplier * activeDirection
        // Smooth velocity interpolation to eliminate jarring snaps
        val lerpAlpha = (dt * 7.5f).coerceAtMost(1f)
        currentAngularSpeedDeg += (targetSpeed - currentAngularSpeedDeg) * lerpAlpha
    }

    private fun updateFlyingNeedles(dt: Float) {
        for (i in 0 until MAX_FLYING) {
            if (!flyingActive[i]) continue
            flyingProgress[i] += FLYING_SPEED_NORM_PER_SEC * dt
            if (flyingProgress[i] >= 1f) {
                flyingActive[i] = false
                val number = flyingNumber[i]
                resolveImpact(number)
                if (phase == GamePhase.GAME_OVER) return
            }
        }
    }

    private fun resolveImpact(shotNumber: Int) {
        val localAngle = AngularCollision.worldToLocalAngleDeg(LAUNCH_ANGLE_WORLD_DEG, coreRotationDeg)
        val hitIndex = AngularCollision.findCollisionIndex(
            candidateLocalAngleDeg = localAngle,
            existingLocalAngles = attachedAnglesDeg,
            existingCount = attachedCount,
            minClearanceDeg = minClearanceDeg,
        )

        if (hitIndex != -1) {
            // COLLISION — Game Over!
            collidingAttachedIndex = hitIndex
            collidingShotLocalAngleDeg = localAngle
            showCollisionMarker = true
            hitStopRemainingSec = HIT_STOP_DURATION_SEC
            shakeRemainingSec = SHAKE_DURATION_SEC
            phase = GamePhase.GAME_OVER
            spawnRipple(isCrash = true)
            spawnImpactParticles(count = 24, isCrash = true)
            if (runScore > bestForCurrentMode) {
                bestForCurrentMode = runScore
                isNewBest = true
            }
            onEvent(
                GameEvent.CollisionOccurred(
                    finalScore = runScore,
                    mode = mode,
                    levelNumber = levelSpec.levelNumber,
                )
            )
            emitHudSnapshot()
            return
        }

        // SUCCESSFUL HIT — attach needle to rotating core
        if (attachedCount < MAX_ATTACHED) {
            attachedAnglesDeg[attachedCount] = localAngle
            attachedNumbers[attachedCount] = shotNumber
            attachedSettle[attachedCount] = 1f
            attachedCount++
        }

        levelScore++
        runScore++
        if (runScore > bestForCurrentMode) {
            bestForCurrentMode = runScore
            isNewBest = true
        }
        corePulseScale = 1.075f
        spawnRipple(isCrash = false)
        spawnImpactParticles(count = 10, isCrash = false)

        val progress = if (levelSpec.requiredShots > 0) {
            levelScore.toFloat() / levelSpec.requiredShots.toFloat()
        } else 1f
        onEvent(GameEvent.NeedleAttached(progress.coerceIn(0f, 1f)))

        if (levelScore >= levelSpec.requiredShots) {
            spawnImpactParticles(count = 20, isCrash = false)
            if (mode == GameMode.ENDLESS) {
                // Smooth quick wave transition in Endless mode
                pendingEndlessWaveAdvance = true
                endlessAdvanceDelaySec = 0.56f
                clearAnimProgress = 0f
                clearBurstProgress = 0f
                onEvent(
                    GameEvent.LevelCleared(
                        levelNumber = levelSpec.levelNumber,
                        mode = mode,
                        score = runScore,
                        dailyDateKey = levelSpec.dailyDateKey,
                    )
                )
            } else {
                phase = GamePhase.LEVEL_CLEAR
                clearAnimProgress = 0f
                clearBurstProgress = 0f
                onEvent(
                    GameEvent.LevelCleared(
                        levelNumber = levelSpec.levelNumber,
                        mode = mode,
                        score = runScore,
                        dailyDateKey = levelSpec.dailyDateKey,
                    )
                )
            }
        }
        emitHudSnapshot()
    }

    private fun spawnImpactParticles(count: Int, isCrash: Boolean) {
        val baseAngle = (PI / 2.0).toFloat() // bottom impact point in Canvas radians
        for (k in 0 until count) {
            val idx = particleCursor
            particleCursor = (particleCursor + 1) % MAX_PARTICLES
            particleActive[idx] = true
            particleOriginX[idx] = 0f
            particleOriginY[idx] = 1f // normalized radius 1.0 at bottom of circle
            val spread = if (isCrash) (PI * 2.0).toFloat() else (PI * 0.85).toFloat()
            val angle = baseAngle + (rng.nextFloat() - 0.5f) * spread
            val speed = if (isCrash) {
                0.7f + rng.nextFloat() * 1.9f
            } else {
                0.45f + rng.nextFloat() * 1.15f
            }
            particleVx[idx] = cos(angle) * speed
            particleVy[idx] = sin(angle) * speed
            particleAngleRad[idx] = angle
            particleDist[idx] = 0f
            particleSpeed[idx] = speed
            val maxLife = if (isCrash) 0.45f + rng.nextFloat() * 0.35f else 0.25f + rng.nextFloat() * 0.22f
            particleMaxLife[idx] = maxLife
            particleLife[idx] = maxLife
            particleSize[idx] = if (isCrash) 2.2f + rng.nextFloat() * 3.4f else 1.5f + rng.nextFloat() * 2.4f
        }
    }

    private fun spawnRipple(isCrash: Boolean) {
        val idx = rippleCursor
        rippleCursor = (rippleCursor + 1) % MAX_RIPPLES
        rippleActive[idx] = true
        rippleProgress[idx] = 0f
        rippleIsCrash[idx] = isCrash
    }

    private fun updateParticles(dt: Float) {
        for (i in 0 until MAX_PARTICLES) {
            if (!particleActive[i]) continue
            particleLife[i] -= dt
            if (particleLife[i] <= 0f) {
                particleActive[i] = false
                continue
            }
            particleOriginX[i] += particleVx[i] * dt
            particleOriginY[i] += particleVy[i] * dt
            // Subtle drag for tactile crispness
            val drag = (1f - dt * 3.4f).coerceAtLeast(0.7f)
            particleVx[i] *= drag
            particleVy[i] *= drag
        }
    }

    private fun updateRipples(dt: Float) {
        for (i in 0 until MAX_RIPPLES) {
            if (!rippleActive[i]) continue
            val speed = if (rippleIsCrash[i]) 1.85f else 2.8f
            rippleProgress[i] += dt * speed
            if (rippleProgress[i] >= 1f) {
                rippleActive[i] = false
            }
        }
    }

    private fun updateCorePulse(dt: Float) {
        if (corePulseScale > 1f) {
            corePulseScale = (corePulseScale - dt * 0.95f).coerceAtLeast(1f)
        }
    }

    private fun updateNeedleSettle(dt: Float) {
        for (i in 0 until attachedCount) {
            if (attachedSettle[i] > 0f) {
                attachedSettle[i] = (attachedSettle[i] - dt * 7f).coerceAtLeast(0f)
            }
        }
    }

    private fun updateShake(dt: Float) {
        if (shakeRemainingSec <= 0f) {
            shakeOffsetX = 0f
            shakeOffsetY = 0f
            return
        }
        shakeRemainingSec = (shakeRemainingSec - dt).coerceAtLeast(0f)
        val norm = shakeRemainingSec / SHAKE_DURATION_SEC
        val magnitude = norm * norm * 16f
        shakeOffsetX = (rng.nextFloat() * 2f - 1f) * magnitude
        shakeOffsetY = (rng.nextFloat() * 2f - 1f) * magnitude
    }

    fun markUnlocks(themeNameRes: Int?, achievementTitleRes: Int?) {
        _hudState.value = _hudState.value.copy(
            newlyUnlockedThemeNameRes = themeNameRes,
            newlyUnlockedAchievementTitleRes = achievementTitleRes,
        )
    }

    fun updateBestScore(bestScore: Int) {
        bestForCurrentMode = maxOf(bestForCurrentMode, bestScore)
        emitHudSnapshot()
    }

    fun emitHudSnapshot() {
        val prev = _hudState.value
        _hudState.value = HudSnapshot(
            phase = phase,
            mode = mode,
            levelNumber = levelSpec.levelNumber,
            score = levelScore,
            runScore = runScore,
            remainingShots = remainingToLaunch,
            requiredShots = levelSpec.requiredShots,
            hasShotThisRound = hasShotThisRound,
            isNewBest = isNewBest,
            bestForCurrentMode = bestForCurrentMode,
            isCampaignComplete = mode == GameMode.LEVELS &&
                phase == GamePhase.LEVEL_CLEAR &&
                levelSpec.levelNumber >= LevelGenerator.MAX_CAMPAIGN_LEVEL,
            dailyDateKey = levelSpec.dailyDateKey,
            newlyUnlockedThemeNameRes = if (phase == GamePhase.PLAYING) null else prev.newlyUnlockedThemeNameRes,
            newlyUnlockedAchievementTitleRes = if (phase == GamePhase.PLAYING) null else prev.newlyUnlockedAchievementTitleRes,
            direction = activeDirection,
        )
    }
}
