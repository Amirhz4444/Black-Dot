package com.example.game

import java.util.Calendar
import java.util.Locale
import kotlin.random.Random

/**
 * Generates hand-tuned escalating Levels, progressive Endless waves,
 * and deterministic date-seeded Daily Challenges.
 */
object LevelGenerator {

    const val MAX_CAMPAIGN_LEVEL = 15

    fun todayDateKey(calendar: Calendar = Calendar.getInstance()): String {
        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH) + 1
        val day = calendar.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
    }

    fun generateCampaignLevel(levelNumber: Int): LevelSpec {
        val level = levelNumber.coerceAtLeast(1)
        val rng = Random(level * 7919 + 42)
        val direction = if (level % 2 == 1) 1 else -1

        return when (level) {
            1 -> LevelSpec(
                levelNumber = 1,
                requiredShots = 6,
                preAttachedAnglesDeg = evenAngles(2, 0f),
                baseSpeedDegPerSec = 58f,
                speedPattern = SpeedPattern.CONSTANT,
                direction = 1,
            )
            2 -> LevelSpec(
                levelNumber = 2,
                requiredShots = 8,
                preAttachedAnglesDeg = evenAngles(3, 30f),
                baseSpeedDegPerSec = 68f,
                speedPattern = SpeedPattern.CONSTANT,
                direction = -1,
            )
            3 -> LevelSpec(
                levelNumber = 3,
                requiredShots = 10,
                preAttachedAnglesDeg = evenAngles(4, 0f),
                baseSpeedDegPerSec = 76f,
                speedPattern = SpeedPattern.PULSE,
                direction = 1,
            )
            4 -> LevelSpec(
                levelNumber = 4,
                requiredShots = 11,
                preAttachedAnglesDeg = floatArrayOf(0f, 52f, 180f, 232f),
                baseSpeedDegPerSec = 84f,
                speedPattern = SpeedPattern.CONSTANT,
                direction = -1,
            )
            5 -> LevelSpec(
                levelNumber = 5,
                requiredShots = 12,
                preAttachedAnglesDeg = evenAngles(5, 18f),
                baseSpeedDegPerSec = 88f,
                speedPattern = SpeedPattern.DIRECTION_FLIP,
                direction = 1,
            )
            6 -> LevelSpec(
                levelNumber = 6,
                requiredShots = 13,
                preAttachedAnglesDeg = floatArrayOf(0f, 45f, 120f, 195f, 270f),
                baseSpeedDegPerSec = 94f,
                speedPattern = SpeedPattern.BURST,
                direction = -1,
            )
            7 -> LevelSpec(
                levelNumber = 7,
                requiredShots = 14,
                preAttachedAnglesDeg = evenAngles(6, 0f),
                baseSpeedDegPerSec = 96f,
                speedPattern = SpeedPattern.SWING,
                direction = 1,
            )
            8 -> LevelSpec(
                levelNumber = 8,
                requiredShots = 15,
                preAttachedAnglesDeg = floatArrayOf(10f, 40f, 130f, 160f, 250f, 280f),
                baseSpeedDegPerSec = 102f,
                speedPattern = SpeedPattern.PULSE,
                direction = -1,
            )
            9 -> LevelSpec(
                levelNumber = 9,
                requiredShots = 16,
                preAttachedAnglesDeg = evenAngles(5, 0f),
                baseSpeedDegPerSec = 108f,
                speedPattern = SpeedPattern.DIRECTION_FLIP,
                direction = 1,
            )
            10 -> LevelSpec(
                levelNumber = 10,
                requiredShots = 16,
                preAttachedAnglesDeg = evenAngles(7, 12f),
                baseSpeedDegPerSec = 112f,
                speedPattern = SpeedPattern.BURST,
                direction = -1,
            )
            11 -> LevelSpec(
                levelNumber = 11,
                requiredShots = 17,
                preAttachedAnglesDeg = floatArrayOf(0f, 36f, 72f, 180f, 216f, 252f),
                baseSpeedDegPerSec = 114f,
                speedPattern = SpeedPattern.SWING,
                direction = 1,
            )
            12 -> LevelSpec(
                levelNumber = 12,
                requiredShots = 18,
                preAttachedAnglesDeg = evenAngles(6, 30f),
                baseSpeedDegPerSec = 118f,
                speedPattern = SpeedPattern.DIRECTION_FLIP,
                direction = -1,
            )
            13 -> LevelSpec(
                levelNumber = 13,
                requiredShots = 19,
                preAttachedAnglesDeg = spacedAnglesWithJitter(6, 9f, rng),
                baseSpeedDegPerSec = 124f,
                speedPattern = SpeedPattern.BURST,
                direction = 1,
            )
            14 -> LevelSpec(
                levelNumber = 14,
                requiredShots = 20,
                preAttachedAnglesDeg = evenAngles(8, 0f),
                baseSpeedDegPerSec = 120f,
                speedPattern = SpeedPattern.PULSE,
                direction = -1,
            )
            else -> {
                val pattern = SpeedPattern.entries[level % SpeedPattern.entries.size]
                val preCount = (4 + (level % 5)).coerceAtMost(8)
                val shots = (14 + ((level - 1) * 2) % 10).coerceAtMost(24)
                val speed = (96f + (level.coerceAtMost(25) - 10) * 3.5f).coerceAtMost(148f)
                LevelSpec(
                    levelNumber = level,
                    requiredShots = shots,
                    preAttachedAnglesDeg = spacedAnglesWithJitter(preCount, 12f, rng),
                    baseSpeedDegPerSec = speed,
                    speedPattern = pattern,
                    direction = direction,
                )
            }
        }
    }

    fun generateEndlessWave(waveNumber: Int): LevelSpec {
        val wave = waveNumber.coerceAtLeast(1)
        val seed = wave * 104729 + 31337
        val rng = Random(seed)
        val pattern = when {
            wave == 1 -> SpeedPattern.CONSTANT
            wave == 2 -> SpeedPattern.PULSE
            else -> SpeedPattern.entries[(wave + rng.nextInt(3)) % SpeedPattern.entries.size]
        }
        val direction = if (rng.nextBoolean()) 1 else -1
        val preCount = (2 + (wave / 2)).coerceAtMost(7)
        val shots = (8 + wave).coerceAtMost(16)
        val speed = (68f + wave * 6.5f).coerceAtMost(150f)

        return LevelSpec(
            levelNumber = wave,
            requiredShots = shots,
            preAttachedAnglesDeg = spacedAnglesWithJitter(preCount, if (wave <= 2) 0f else 10f, rng),
            baseSpeedDegPerSec = speed,
            speedPattern = pattern,
            direction = direction,
        )
    }

    fun generateDailyChallenge(dateKey: String = todayDateKey()): LevelSpec {
        val numericSeed = dateKey.replace("-", "").toIntOrNull() ?: 20261226
        val rng = Random(numericSeed * 31 + 17)
        val preCount = 4 + rng.nextInt(4) // 4..7 initial needles
        val shots = 12 + rng.nextInt(6) // 12..17 required needles
        val pattern = SpeedPattern.entries[1 + rng.nextInt(SpeedPattern.entries.size - 1)]
        val direction = if (rng.nextBoolean()) 1 else -1
        val baseSpeed = 88f + rng.nextInt(36) // 88..123 deg/sec

        return LevelSpec(
            levelNumber = 1,
            requiredShots = shots,
            preAttachedAnglesDeg = spacedAnglesWithJitter(preCount, 12f, rng),
            baseSpeedDegPerSec = baseSpeed,
            speedPattern = pattern,
            direction = direction,
            dailyDateKey = dateKey,
        )
    }

    fun evenAngles(count: Int, offsetDeg: Float = 0f): FloatArray {
        if (count <= 0) return FloatArray(0)
        val step = 360f / count
        return FloatArray(count) { i -> AngularCollision.normalizeAngleDeg(offsetDeg + i * step) }
    }

    private fun spacedAnglesWithJitter(count: Int, maxJitterDeg: Float, rng: Random): FloatArray {
        if (count <= 0) return FloatArray(0)
        val step = 360f / count
        val offset = rng.nextFloat() * 360f
        return FloatArray(count) { i ->
            val jitter = if (maxJitterDeg > 0f) (rng.nextFloat() * 2f - 1f) * maxJitterDeg else 0f
            AngularCollision.normalizeAngleDeg(offset + i * step + jitter)
        }
    }
}
