package com.example.game

import com.example.R

enum class GameMode {
    LEVELS,
    ENDLESS,
    DAILY,
}

enum class GamePhase {
    MENU,
    PLAYING,
    PAUSED,
    LEVEL_CLEAR,
    GAME_OVER,
}

enum class AppDestination {
    HOME,
    GAME,
    SETTINGS,
    THEMES,
    ACHIEVEMENTS,
}

enum class SpeedPattern {
    CONSTANT,
    PULSE,
    SWING,
    BURST,
    DIRECTION_FLIP,
}

enum class NeedleShape {
    SOLID_DOT,
    RING,
    DIAMOND,
    HOLLOW_DIAMOND,
}

enum class CoreStyle {
    SOLID,
    HOLLOW_RING,
    DOUBLE_RING,
}

enum class NeedleTheme(
    val id: String,
    val nameRes: Int,
    val descRes: Int,
    val reqRes: Int?,
    val isInverted: Boolean,
    val coreStyle: CoreStyle,
    val needleShape: NeedleShape,
) {
    CLASSIC(
        id = "classic",
        nameRes = R.string.theme_classic_name,
        descRes = R.string.theme_classic_desc,
        reqRes = null,
        isInverted = false,
        coreStyle = CoreStyle.SOLID,
        needleShape = NeedleShape.SOLID_DOT,
    ),
    OBSIDIAN(
        id = "obsidian",
        nameRes = R.string.theme_inverted_name,
        descRes = R.string.theme_inverted_desc,
        reqRes = R.string.theme_inverted_req,
        isInverted = true,
        coreStyle = CoreStyle.SOLID,
        needleShape = NeedleShape.SOLID_DOT,
    ),
    WIREFRAME(
        id = "wireframe",
        nameRes = R.string.theme_wireframe_name,
        descRes = R.string.theme_wireframe_desc,
        reqRes = R.string.theme_wireframe_req,
        isInverted = false,
        coreStyle = CoreStyle.HOLLOW_RING,
        needleShape = NeedleShape.RING,
    ),
    FACET(
        id = "facet",
        nameRes = R.string.theme_diamond_name,
        descRes = R.string.theme_diamond_desc,
        reqRes = R.string.theme_diamond_req,
        isInverted = false,
        coreStyle = CoreStyle.DOUBLE_RING,
        needleShape = NeedleShape.DIAMOND,
    ),
    ECLIPSE(
        id = "eclipse",
        nameRes = R.string.theme_eclipse_name,
        descRes = R.string.theme_eclipse_desc,
        reqRes = R.string.theme_eclipse_req,
        isInverted = true,
        coreStyle = CoreStyle.DOUBLE_RING,
        needleShape = NeedleShape.HOLLOW_DIAMOND,
    );

    fun isUnlocked(profile: GameProfile): Boolean = when (this) {
        CLASSIC -> true
        OBSIDIAN -> profile.highestLevelCleared >= 2 || profile.overallBestScore >= 25
        WIREFRAME -> profile.highestLevelCleared >= 4 || profile.overallBestScore >= 50
        FACET -> profile.highestLevelCleared >= 7 || profile.overallBestScore >= 80
        ECLIPSE -> profile.dailyCompletedStreak >= 1 || profile.highestLevelCleared >= 11
    }

    companion object {
        fun fromId(id: String): NeedleTheme =
            entries.firstOrNull { it.id == id } ?: CLASSIC
    }
}

enum class Achievement(
    val id: String,
    val titleRes: Int,
    val descRes: Int,
    val target: Int,
) {
    FIRST_STICK(
        id = "first_stick",
        titleRes = R.string.ach_first_stick_title,
        descRes = R.string.ach_first_stick_desc,
        target = 1,
    ),
    STEADY_HAND(
        id = "steady_hand",
        titleRes = R.string.ach_precision_10_title,
        descRes = R.string.ach_precision_10_desc,
        target = 25,
    ),
    LEVEL_5(
        id = "level_5",
        titleRes = R.string.ach_level_5_title,
        descRes = R.string.ach_level_5_desc,
        target = 5,
    ),
    LEVEL_10(
        id = "level_10",
        titleRes = R.string.ach_level_10_title,
        descRes = R.string.ach_level_10_desc,
        target = 10,
    ),
    ENDLESS_20(
        id = "endless_20",
        titleRes = R.string.ach_endless_20_title,
        descRes = R.string.ach_endless_20_desc,
        target = 20,
    ),
    ENDLESS_40(
        id = "endless_40",
        titleRes = R.string.ach_endless_40_title,
        descRes = R.string.ach_endless_40_desc,
        target = 40,
    ),
    DAILY_VICTOR(
        id = "daily_victor",
        titleRes = R.string.ach_daily_victor_title,
        descRes = R.string.ach_daily_victor_desc,
        target = 1,
    ),
    MINIMALIST_CURATOR(
        id = "minimalist_curator",
        titleRes = R.string.ach_collector_title,
        descRes = R.string.ach_collector_desc,
        target = 3,
    );

    fun currentProgress(profile: GameProfile): Int = when (this) {
        FIRST_STICK -> profile.totalNeedlesAttached.coerceAtMost(target)
        STEADY_HAND -> profile.totalNeedlesAttached.coerceAtMost(target)
        LEVEL_5 -> profile.highestLevelCleared.coerceAtMost(target)
        LEVEL_10 -> profile.highestLevelCleared.coerceAtMost(target)
        ENDLESS_20 -> profile.bestScoreEndless.coerceAtMost(target)
        ENDLESS_40 -> profile.bestScoreEndless.coerceAtMost(target)
        DAILY_VICTOR -> if (profile.dailyCompletedStreak > 0 || profile.lastDailyCompletedDate.isNotEmpty()) 1 else 0
        MINIMALIST_CURATOR -> NeedleTheme.entries.count { it.isUnlocked(profile) }.coerceAtMost(target)
    }

    fun isUnlocked(profile: GameProfile): Boolean =
        id in profile.unlockedAchievements || currentProgress(profile) >= target
}

data class LevelSpec(
    val levelNumber: Int,
    val requiredShots: Int,
    val preAttachedAnglesDeg: FloatArray,
    val baseSpeedDegPerSec: Float,
    val speedPattern: SpeedPattern,
    val direction: Int, // +1 clockwise, -1 counter-clockwise
    val dailyDateKey: String = "",
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is LevelSpec) return false
        return levelNumber == other.levelNumber &&
            requiredShots == other.requiredShots &&
            preAttachedAnglesDeg.contentEquals(other.preAttachedAnglesDeg) &&
            baseSpeedDegPerSec == other.baseSpeedDegPerSec &&
            speedPattern == other.speedPattern &&
            direction == other.direction &&
            dailyDateKey == other.dailyDateKey
    }

    override fun hashCode(): Int {
        var result = levelNumber
        result = 31 * result + requiredShots
        result = 31 * result + preAttachedAnglesDeg.contentHashCode()
        result = 31 * result + baseSpeedDegPerSec.hashCode()
        result = 31 * result + speedPattern.hashCode()
        result = 31 * result + direction
        result = 31 * result + dailyDateKey.hashCode()
        return result
    }
}

data class GameProfile(
    val bestScoreLevels: Int = 0,
    val bestScoreEndless: Int = 0,
    val highestLevelReached: Int = 1,
    val highestLevelCleared: Int = 0,
    val totalNeedlesAttached: Int = 0,
    val lastDailyCompletedDate: String = "",
    val dailyBestScore: Int = 0,
    val dailyCompletedStreak: Int = 0,
    val selectedThemeId: String = NeedleTheme.CLASSIC.id,
    val soundMuted: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val showNeedleNumbers: Boolean = true,
    val unlockedAchievements: Set<String> = emptySet(),
) {
    val overallBestScore: Int
        get() = maxOf(bestScoreLevels, bestScoreEndless, dailyBestScore)

    val selectedTheme: NeedleTheme
        get() = NeedleTheme.fromId(selectedThemeId).let {
            if (it.isUnlocked(this)) it else NeedleTheme.CLASSIC
        }
}

data class HudSnapshot(
    val phase: GamePhase = GamePhase.MENU,
    val mode: GameMode = GameMode.LEVELS,
    val levelNumber: Int = 1,
    val score: Int = 0,
    val runScore: Int = 0,
    val remainingShots: Int = 6,
    val requiredShots: Int = 6,
    val hasShotThisRound: Boolean = false,
    val isNewBest: Boolean = false,
    val bestForCurrentMode: Int = 0,
    val isCampaignComplete: Boolean = false,
    val dailyDateKey: String = "",
    val newlyUnlockedThemeNameRes: Int? = null,
    val newlyUnlockedAchievementTitleRes: Int? = null,
    val direction: Int = 1,
)

sealed interface GameEvent {
    data object ShotFired : GameEvent
    data class NeedleAttached(val progressFraction: Float) : GameEvent
    data class CollisionOccurred(val finalScore: Int, val mode: GameMode, val levelNumber: Int) : GameEvent
    data class LevelCleared(val levelNumber: Int, val mode: GameMode, val score: Int, val dailyDateKey: String) : GameEvent
}
