package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.Achievement
import com.example.game.GameProfile
import com.example.game.NeedleTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.blackDotDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "black_dot_prefs"
)

class GamePreferencesRepository(private val context: Context) {

    private object Keys {
        val BEST_LEVELS = intPreferencesKey("best_score_levels")
        val BEST_ENDLESS = intPreferencesKey("best_score_endless")
        val HIGHEST_LEVEL_REACHED = intPreferencesKey("highest_level_reached")
        val HIGHEST_LEVEL_CLEARED = intPreferencesKey("highest_level_cleared")
        val TOTAL_NEEDLES = intPreferencesKey("total_needles_attached")
        val LAST_DAILY_DATE = stringPreferencesKey("last_daily_completed_date")
        val DAILY_BEST_SCORE = intPreferencesKey("daily_best_score")
        val DAILY_STREAK = intPreferencesKey("daily_completed_streak")
        val SELECTED_THEME = stringPreferencesKey("selected_theme_id")
        val SOUND_MUTED = booleanPreferencesKey("sound_muted")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val SHOW_NEEDLE_NUMBERS = booleanPreferencesKey("show_needle_numbers")
        val UNLOCKED_ACHIEVEMENTS = stringSetPreferencesKey("unlocked_achievements")
    }

    val profileFlow: Flow<GameProfile> = context.blackDotDataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(androidx.datastore.preferences.core.emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { prefs ->
            GameProfile(
                bestScoreLevels = prefs[Keys.BEST_LEVELS] ?: 0,
                bestScoreEndless = prefs[Keys.BEST_ENDLESS] ?: 0,
                highestLevelReached = (prefs[Keys.HIGHEST_LEVEL_REACHED] ?: 1).coerceAtLeast(1),
                highestLevelCleared = prefs[Keys.HIGHEST_LEVEL_CLEARED] ?: 0,
                totalNeedlesAttached = prefs[Keys.TOTAL_NEEDLES] ?: 0,
                lastDailyCompletedDate = prefs[Keys.LAST_DAILY_DATE] ?: "",
                dailyBestScore = prefs[Keys.DAILY_BEST_SCORE] ?: 0,
                dailyCompletedStreak = prefs[Keys.DAILY_STREAK] ?: 0,
                selectedThemeId = prefs[Keys.SELECTED_THEME] ?: NeedleTheme.CLASSIC.id,
                soundMuted = prefs[Keys.SOUND_MUTED] ?: false,
                hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
                showNeedleNumbers = prefs[Keys.SHOW_NEEDLE_NUMBERS] ?: true,
                unlockedAchievements = prefs[Keys.UNLOCKED_ACHIEVEMENTS] ?: emptySet(),
            )
        }

    suspend fun recordNeedleAttached() {
        context.blackDotDataStore.edit { prefs ->
            val nextTotal = (prefs[Keys.TOTAL_NEEDLES] ?: 0) + 1
            prefs[Keys.TOTAL_NEEDLES] = nextTotal
            val ach = (prefs[Keys.UNLOCKED_ACHIEVEMENTS] ?: emptySet()).toMutableSet()
            if (nextTotal >= Achievement.FIRST_STICK.target) ach.add(Achievement.FIRST_STICK.id)
            if (nextTotal >= Achievement.STEADY_HAND.target) ach.add(Achievement.STEADY_HAND.id)
            prefs[Keys.UNLOCKED_ACHIEVEMENTS] = ach
        }
    }

    suspend fun recordCampaignProgress(levelCleared: Int, runScore: Int): UnlockDelta {
        var unlockedTheme: NeedleTheme? = null
        var unlockedAchievement: Achievement? = null

        context.blackDotDataStore.edit { prefs ->
            val beforeProfile = readProfile(prefs)
            val prevBest = prefs[Keys.BEST_LEVELS] ?: 0
            val prevCleared = prefs[Keys.HIGHEST_LEVEL_CLEARED] ?: 0
            val prevReached = prefs[Keys.HIGHEST_LEVEL_REACHED] ?: 1

            if (runScore > prevBest) prefs[Keys.BEST_LEVELS] = runScore
            if (levelCleared > prevCleared) prefs[Keys.HIGHEST_LEVEL_CLEARED] = levelCleared
            val nextReached = levelCleared + 1
            if (nextReached > prevReached) prefs[Keys.HIGHEST_LEVEL_REACHED] = nextReached

            val afterRaw = readProfile(prefs)
            val result = computeNewUnlocks(beforeProfile, afterRaw)
            unlockedTheme = result.first
            unlockedAchievement = result.second
            prefs[Keys.UNLOCKED_ACHIEVEMENTS] = result.third
        }
        return UnlockDelta(unlockedTheme, unlockedAchievement)
    }

    suspend fun recordLevelScoreOnly(runScore: Int): UnlockDelta {
        var unlockedTheme: NeedleTheme? = null
        var unlockedAchievement: Achievement? = null

        context.blackDotDataStore.edit { prefs ->
            val beforeProfile = readProfile(prefs)
            val prevBest = prefs[Keys.BEST_LEVELS] ?: 0
            if (runScore > prevBest) prefs[Keys.BEST_LEVELS] = runScore

            val afterRaw = readProfile(prefs)
            val result = computeNewUnlocks(beforeProfile, afterRaw)
            unlockedTheme = result.first
            unlockedAchievement = result.second
            prefs[Keys.UNLOCKED_ACHIEVEMENTS] = result.third
        }
        return UnlockDelta(unlockedTheme, unlockedAchievement)
    }

    suspend fun recordEndlessScore(score: Int): UnlockDelta {
        var unlockedTheme: NeedleTheme? = null
        var unlockedAchievement: Achievement? = null

        context.blackDotDataStore.edit { prefs ->
            val beforeProfile = readProfile(prefs)
            val prevBest = prefs[Keys.BEST_ENDLESS] ?: 0
            if (score > prevBest) prefs[Keys.BEST_ENDLESS] = score

            val afterRaw = readProfile(prefs)
            val result = computeNewUnlocks(beforeProfile, afterRaw)
            unlockedTheme = result.first
            unlockedAchievement = result.second
            prefs[Keys.UNLOCKED_ACHIEVEMENTS] = result.third
        }
        return UnlockDelta(unlockedTheme, unlockedAchievement)
    }

    suspend fun recordDailyCompleted(dateKey: String, score: Int): UnlockDelta {
        var unlockedTheme: NeedleTheme? = null
        var unlockedAchievement: Achievement? = null

        context.blackDotDataStore.edit { prefs ->
            val beforeProfile = readProfile(prefs)
            val prevBest = prefs[Keys.DAILY_BEST_SCORE] ?: 0
            val prevDate = prefs[Keys.LAST_DAILY_DATE] ?: ""
            val prevStreak = prefs[Keys.DAILY_STREAK] ?: 0

            if (score > prevBest) prefs[Keys.DAILY_BEST_SCORE] = score
            if (prevDate != dateKey) {
                prefs[Keys.LAST_DAILY_DATE] = dateKey
                prefs[Keys.DAILY_STREAK] = prevStreak + 1
            }

            val afterRaw = readProfile(prefs)
            val result = computeNewUnlocks(beforeProfile, afterRaw)
            unlockedTheme = result.first
            unlockedAchievement = result.second
            prefs[Keys.UNLOCKED_ACHIEVEMENTS] = result.third
        }
        return UnlockDelta(unlockedTheme, unlockedAchievement)
    }

    suspend fun selectTheme(themeId: String) {
        context.blackDotDataStore.edit { prefs ->
            prefs[Keys.SELECTED_THEME] = themeId
        }
    }

    suspend fun setMuted(muted: Boolean) {
        context.blackDotDataStore.edit { prefs ->
            prefs[Keys.SOUND_MUTED] = muted
        }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.blackDotDataStore.edit { prefs ->
            prefs[Keys.HAPTICS_ENABLED] = enabled
        }
    }

    suspend fun setShowNeedleNumbers(show: Boolean) {
        context.blackDotDataStore.edit { prefs ->
            prefs[Keys.SHOW_NEEDLE_NUMBERS] = show
        }
    }

    suspend fun resetProgress() {
        context.blackDotDataStore.edit { prefs ->
            prefs[Keys.BEST_LEVELS] = 0
            prefs[Keys.BEST_ENDLESS] = 0
            prefs[Keys.HIGHEST_LEVEL_REACHED] = 1
            prefs[Keys.HIGHEST_LEVEL_CLEARED] = 0
            prefs[Keys.TOTAL_NEEDLES] = 0
            prefs[Keys.LAST_DAILY_DATE] = ""
            prefs[Keys.DAILY_BEST_SCORE] = 0
            prefs[Keys.DAILY_STREAK] = 0
            prefs[Keys.SELECTED_THEME] = NeedleTheme.CLASSIC.id
            prefs[Keys.UNLOCKED_ACHIEVEMENTS] = emptySet()
        }
    }

    private fun readProfile(prefs: Preferences): GameProfile = GameProfile(
        bestScoreLevels = prefs[Keys.BEST_LEVELS] ?: 0,
        bestScoreEndless = prefs[Keys.BEST_ENDLESS] ?: 0,
        highestLevelReached = (prefs[Keys.HIGHEST_LEVEL_REACHED] ?: 1).coerceAtLeast(1),
        highestLevelCleared = prefs[Keys.HIGHEST_LEVEL_CLEARED] ?: 0,
        totalNeedlesAttached = prefs[Keys.TOTAL_NEEDLES] ?: 0,
        lastDailyCompletedDate = prefs[Keys.LAST_DAILY_DATE] ?: "",
        dailyBestScore = prefs[Keys.DAILY_BEST_SCORE] ?: 0,
        dailyCompletedStreak = prefs[Keys.DAILY_STREAK] ?: 0,
        selectedThemeId = prefs[Keys.SELECTED_THEME] ?: NeedleTheme.CLASSIC.id,
        soundMuted = prefs[Keys.SOUND_MUTED] ?: false,
        hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
        showNeedleNumbers = prefs[Keys.SHOW_NEEDLE_NUMBERS] ?: true,
        unlockedAchievements = prefs[Keys.UNLOCKED_ACHIEVEMENTS] ?: emptySet(),
    )

    private fun computeNewUnlocks(
        before: GameProfile,
        after: GameProfile,
    ): Triple<NeedleTheme?, Achievement?, Set<String>> {
        val newlyUnlockedTheme = NeedleTheme.entries.firstOrNull {
            !it.isUnlocked(before) && it.isUnlocked(after)
        }
        val achSet = after.unlockedAchievements.toMutableSet()
        var newlyUnlockedAch: Achievement? = null
        for (ach in Achievement.entries) {
            if (ach.id !in before.unlockedAchievements && ach.currentProgress(after) >= ach.target) {
                achSet.add(ach.id)
                if (newlyUnlockedAch == null) newlyUnlockedAch = ach
            }
        }
        return Triple(newlyUnlockedTheme, newlyUnlockedAch, achSet)
    }
}

data class UnlockDelta(
    val theme: NeedleTheme?,
    val achievement: Achievement?,
)
