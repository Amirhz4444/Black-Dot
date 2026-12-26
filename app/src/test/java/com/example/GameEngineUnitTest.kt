package com.example

import com.example.game.AngularCollision
import com.example.game.GameEngine
import com.example.game.GameEvent
import com.example.game.GameMode
import com.example.game.GamePhase
import com.example.game.LevelGenerator
import com.example.game.LevelSpec
import com.example.game.SpeedPattern
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GameEngineUnitTest {

    @Test
    fun normalizeAngleDeg_wrapsPositiveAndNegativeValues() {
        assertEquals(0f, AngularCollision.normalizeAngleDeg(360f), 0.001f)
        assertEquals(350f, AngularCollision.normalizeAngleDeg(-10f), 0.001f)
        assertEquals(45f, AngularCollision.normalizeAngleDeg(405f), 0.001f)
    }

    @Test
    fun shortestAngularDistanceDeg_handlesWrapAroundAtZero() {
        assertEquals(2f, AngularCollision.shortestAngularDistanceDeg(359f, 1f), 0.001f)
        assertEquals(180f, AngularCollision.shortestAngularDistanceDeg(0f, 180f), 0.001f)
        assertEquals(90f, AngularCollision.shortestAngularDistanceDeg(270f, 0f), 0.001f)
    }

    @Test
    fun findCollisionIndex_detectsOverlapAcrossZeroDegreeBoundary() {
        val attached = floatArrayOf(2f, 120f, 240f)
        val hit = AngularCollision.findCollisionIndex(
            candidateLocalAngleDeg = 358f,
            existingLocalAngles = attached,
            existingCount = 3,
            minClearanceDeg = 12f,
        )
        assertEquals(0, hit)

        val clear = AngularCollision.findCollisionIndex(
            candidateLocalAngleDeg = 60f,
            existingLocalAngles = attached,
            existingCount = 3,
            minClearanceDeg = 12f,
        )
        assertEquals(-1, clear)
    }

    @Test
    fun dailyChallengeGenerator_isDeterministicPerDate() {
        val first = LevelGenerator.generateDailyChallenge("2026-12-26")
        val second = LevelGenerator.generateDailyChallenge("2026-12-26")
        val nextDay = LevelGenerator.generateDailyChallenge("2026-12-27")

        assertEquals(first, second)
        assertTrue(first.preAttachedAnglesDeg.isNotEmpty())
        assertTrue(first.requiredShots >= 12)
        assertTrue(first != nextDay)
    }

    @Test
    fun engine_preventsAccidentalDoubleTapWithinDebounce() {
        val engine = GameEngine()
        val spec = LevelSpec(
            levelNumber = 1,
            requiredShots = 4,
            preAttachedAnglesDeg = floatArrayOf(0f),
            baseSpeedDegPerSec = 0f,
            speedPattern = SpeedPattern.CONSTANT,
            direction = 1,
        )
        engine.startSession(GameMode.LEVELS, spec, bestScore = 0)
        assertTrue(engine.fireNeedle())
        assertFalse(engine.fireNeedle()) // immediately rejected by debounce
        engine.step(0.05f)
        engine.step(0.02f)
        assertTrue(engine.fireNeedle())
    }

    @Test
    fun engine_detectsCollisionAndTriggersGameOver() {
        var collided = false
        val engine = GameEngine { event ->
            if (event is GameEvent.CollisionOccurred) collided = true
        }
        // Stationary circle with a needle directly at the bottom launch angle (90°)
        val spec = LevelSpec(
            levelNumber = 1,
            requiredShots = 3,
            preAttachedAnglesDeg = floatArrayOf(90f),
            baseSpeedDegPerSec = 0f,
            speedPattern = SpeedPattern.CONSTANT,
            direction = 1,
        )
        engine.startSession(GameMode.LEVELS, spec, bestScore = 0)
        assertTrue(engine.fireNeedle())
        // Advance enough clamped frames for needle to reach attach orbit
        repeat(10) { engine.step(0.03f) }

        assertEquals(GamePhase.GAME_OVER, engine.phase)
        assertTrue(collided)
        assertTrue(engine.showCollisionMarker)
    }

    @Test
    fun engine_attachesNeedleAndClearsLevelWhenAllRequiredShotsLand() {
        var cleared = false
        val engine = GameEngine { event ->
            if (event is GameEvent.LevelCleared) cleared = true
        }
        val spec = LevelSpec(
            levelNumber = 1,
            requiredShots = 1,
            preAttachedAnglesDeg = floatArrayOf(270f),
            baseSpeedDegPerSec = 0f,
            speedPattern = SpeedPattern.CONSTANT,
            direction = 1,
        )
        engine.startSession(GameMode.LEVELS, spec, bestScore = 0)
        assertTrue(engine.fireNeedle())
        repeat(10) { engine.step(0.03f) }

        assertEquals(GamePhase.LEVEL_CLEAR, engine.phase)
        assertEquals(1, engine.levelScore)
        assertEquals(1, engine.runScore)
        assertTrue(cleared)
    }
}
