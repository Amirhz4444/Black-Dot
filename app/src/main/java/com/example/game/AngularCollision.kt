package com.example.game

import kotlin.math.abs
import kotlin.math.asin

/**
 * Pure, zero-allocation angular math helpers for BLACK DOT collision detection.
 * All angles are in degrees with 0° pointing right (+X) and 90° pointing down (+Y).
 */
object AngularCollision {

    private const val FULL_CIRCLE = 360f
    private const val HALF_CIRCLE = 180f
    private const val RAD_TO_DEG = 57.29578f

    /** Normalizes any degree value into [0f, 360f). */
    fun normalizeAngleDeg(angleDeg: Float): Float {
        var result = angleDeg % FULL_CIRCLE
        if (result < 0f) result += FULL_CIRCLE
        return if (result >= FULL_CIRCLE) 0f else result
    }

    /** Returns the shortest angular separation between two angles in [0f, 180f]. */
    fun shortestAngularDistanceDeg(aDeg: Float, bDeg: Float): Float {
        val diff = abs(normalizeAngleDeg(aDeg) - normalizeAngleDeg(bDeg))
        return if (diff > HALF_CIRCLE) FULL_CIRCLE - diff else diff
    }

    /**
     * Converts a launch angle in world coordinates (bottom launch = 90°)
     * into the local angle frame of the rotating core.
     */
    fun worldToLocalAngleDeg(worldAngleDeg: Float, coreRotationDeg: Float): Float {
        return normalizeAngleDeg(worldAngleDeg - coreRotationDeg)
    }

    /**
     * Calculates the exact minimum angular separation (in degrees) between two needle centers
     * so their circular heads do not overlap on the attach orbit.
     * Includes a tiny forgiveness factor (0.94f) so near-grazes feel fair and responsive.
     */
    fun computeMinClearanceDeg(
        needleHeadRadius: Float,
        attachOrbitRadius: Float,
        forgivenessFactor: Float = 0.94f,
    ): Float {
        if (attachOrbitRadius <= 0f || needleHeadRadius <= 0f) return 10f
        val ratio = (needleHeadRadius / attachOrbitRadius).coerceIn(0.01f, 0.95f)
        return (2f * asin(ratio) * RAD_TO_DEG) * forgivenessFactor
    }

    /**
     * Checks if inserting a needle at [candidateLocalAngleDeg] collides with any
     * of the first [existingCount] needles in [existingLocalAngles].
     * Returns the index of the colliding needle, or -1 if clear.
     */
    fun findCollisionIndex(
        candidateLocalAngleDeg: Float,
        existingLocalAngles: FloatArray,
        existingCount: Int,
        minClearanceDeg: Float,
    ): Int {
        val normalizedCandidate = normalizeAngleDeg(candidateLocalAngleDeg)
        for (i in 0 until existingCount) {
            val distance = shortestAngularDistanceDeg(normalizedCandidate, existingLocalAngles[i])
            if (distance < minClearanceDeg) {
                return i
            }
        }
        return -1
    }
}
