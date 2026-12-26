package com.example.ui

import android.app.Application
import android.content.Intent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.audio.SoundEngine
import com.example.data.GamePreferencesRepository
import com.example.game.AppDestination
import com.example.game.GameEngine
import com.example.game.GameEvent
import com.example.game.GameMode
import com.example.game.GameProfile
import com.example.game.HudSnapshot
import com.example.game.LevelGenerator
import com.example.game.NeedleTheme
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface HapticPulse {
    data object Light : HapticPulse
    data object Impact : HapticPulse
    data object Success : HapticPulse
}

class BlackDotViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = GamePreferencesRepository(application.applicationContext)
    val soundEngine = SoundEngine()

    val profile: StateFlow<GameProfile> = repository.profileFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = GameProfile(),
    )

    private val _destination = MutableStateFlow(AppDestination.HOME)
    val destination: StateFlow<AppDestination> = _destination.asStateFlow()

    private val _haptics = MutableSharedFlow<HapticPulse>(extraBufferCapacity = 8)
    val haptics: SharedFlow<HapticPulse> = _haptics.asSharedFlow()

    val todayDateKey: String = LevelGenerator.todayDateKey()

    val engine = GameEngine(onEvent = ::handleGameEvent)

    val hudState: StateFlow<HudSnapshot> = engine.hudState

    init {
        engine.returnToMenu()
        viewModelScope.launch {
            profile.collect { current ->
                soundEngine.isMuted = current.soundMuted
            }
        }
    }

    private fun handleGameEvent(event: GameEvent) {
        when (event) {
            GameEvent.ShotFired -> {
                soundEngine.playShoot()
                if (profile.value.hapticsEnabled) {
                    _haptics.tryEmit(HapticPulse.Light)
                }
            }

            is GameEvent.NeedleAttached -> {
                soundEngine.playHit(event.progressFraction)
                if (profile.value.hapticsEnabled) {
                    _haptics.tryEmit(HapticPulse.Light)
                }
                viewModelScope.launch {
                    repository.recordNeedleAttached()
                }
            }

            is GameEvent.CollisionOccurred -> {
                soundEngine.playCollision()
                if (profile.value.hapticsEnabled) {
                    _haptics.tryEmit(HapticPulse.Impact)
                }
                viewModelScope.launch {
                    val delta = when (event.mode) {
                        GameMode.LEVELS -> repository.recordLevelScoreOnly(event.finalScore)
                        GameMode.ENDLESS -> repository.recordEndlessScore(event.finalScore)
                        GameMode.DAILY -> com.example.data.UnlockDelta(null, null)
                    }
                    if (delta.theme != null || delta.achievement != null) {
                        engine.markUnlocks(delta.theme?.nameRes, delta.achievement?.titleRes)
                    }
                }
            }

            is GameEvent.LevelCleared -> {
                soundEngine.playSuccess()
                if (profile.value.hapticsEnabled) {
                    _haptics.tryEmit(HapticPulse.Success)
                }
                viewModelScope.launch {
                    val delta = when (event.mode) {
                        GameMode.LEVELS -> repository.recordCampaignProgress(
                            levelCleared = event.levelNumber,
                            runScore = event.score,
                        )
                        GameMode.ENDLESS -> repository.recordEndlessScore(event.score)
                        GameMode.DAILY -> repository.recordDailyCompleted(
                            dateKey = event.dailyDateKey.ifEmpty { todayDateKey },
                            score = event.score,
                        )
                    }
                    if (delta.theme != null || delta.achievement != null) {
                        engine.markUnlocks(delta.theme?.nameRes, delta.achievement?.titleRes)
                    }
                }
            }
        }
    }

    fun startCampaign() {
        val current = profile.value
        val startLevel = current.highestLevelReached.coerceIn(1, LevelGenerator.MAX_CAMPAIGN_LEVEL)
        val spec = LevelGenerator.generateCampaignLevel(startLevel)
        engine.startSession(
            gameMode = GameMode.LEVELS,
            spec = spec,
            bestScore = current.bestScoreLevels,
            keepRunScore = false,
        )
        _destination.value = AppDestination.GAME
    }

    fun startEndless() {
        val current = profile.value
        val spec = LevelGenerator.generateEndlessWave(1)
        engine.startSession(
            gameMode = GameMode.ENDLESS,
            spec = spec,
            bestScore = current.bestScoreEndless,
            keepRunScore = false,
        )
        _destination.value = AppDestination.GAME
    }

    fun startDailyChallenge() {
        val current = profile.value
        val spec = LevelGenerator.generateDailyChallenge(todayDateKey)
        engine.startSession(
            gameMode = GameMode.DAILY,
            spec = spec,
            bestScore = current.dailyBestScore,
            keepRunScore = false,
        )
        _destination.value = AppDestination.GAME
    }

    fun restartCurrentSession() {
        val current = profile.value
        when (engine.mode) {
            GameMode.LEVELS -> {
                val spec = LevelGenerator.generateCampaignLevel(engine.levelSpec.levelNumber)
                engine.startSession(
                    gameMode = GameMode.LEVELS,
                    spec = spec,
                    bestScore = current.bestScoreLevels,
                    keepRunScore = false,
                )
            }
            GameMode.ENDLESS -> {
                val spec = LevelGenerator.generateEndlessWave(1)
                engine.startSession(
                    gameMode = GameMode.ENDLESS,
                    spec = spec,
                    bestScore = current.bestScoreEndless,
                    keepRunScore = false,
                )
            }
            GameMode.DAILY -> {
                val spec = LevelGenerator.generateDailyChallenge(todayDateKey)
                engine.startSession(
                    gameMode = GameMode.DAILY,
                    spec = spec,
                    bestScore = current.dailyBestScore,
                    keepRunScore = false,
                )
            }
        }
    }

    fun advanceNextCampaignLevel() {
        val current = profile.value
        val nextLevel = engine.levelSpec.levelNumber + 1
        val spec = LevelGenerator.generateCampaignLevel(nextLevel)
        engine.startSession(
            gameMode = GameMode.LEVELS,
            spec = spec,
            bestScore = current.bestScoreLevels,
            keepRunScore = true,
        )
    }

    fun pauseGame() {
        engine.pause()
    }

    fun resumeGame() {
        engine.resume()
    }

    fun navigateTo(dest: AppDestination) {
        if (dest == AppDestination.HOME) {
            engine.returnToMenu()
        }
        _destination.value = dest
    }

    fun goHome() {
        engine.returnToMenu()
        _destination.value = AppDestination.HOME
    }

    fun toggleMute() {
        val next = !profile.value.soundMuted
        soundEngine.isMuted = next
        viewModelScope.launch { repository.setMuted(next) }
    }

    fun setHaptics(enabled: Boolean) {
        viewModelScope.launch { repository.setHapticsEnabled(enabled) }
    }

    fun setShowNeedleNumbers(show: Boolean) {
        viewModelScope.launch { repository.setShowNeedleNumbers(show) }
    }

    fun selectTheme(theme: NeedleTheme) {
        if (!theme.isUnlocked(profile.value)) return
        viewModelScope.launch { repository.selectTheme(theme.id) }
    }

    fun resetProgress() {
        viewModelScope.launch { repository.resetProgress() }
    }

    fun createShareIntent(): Intent {
        val app = getApplication<Application>()
        val hud = hudState.value
        val scoreToShare = if (hud.runScore > 0) hud.runScore else profile.value.overallBestScore
        val shareText = when (hud.mode) {
            GameMode.ENDLESS -> app.getString(R.string.share_text_endless, scoreToShare)
            GameMode.DAILY -> app.getString(R.string.share_text_daily, scoreToShare)
            GameMode.LEVELS -> app.getString(R.string.share_text_standard, scoreToShare)
        }
        val sendIntent = Intent().apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, shareText)
            type = "text/plain"
        }
        return Intent.createChooser(sendIntent, app.getString(R.string.share_chooser_title))
    }

    override fun onCleared() {
        soundEngine.release()
        super.onCleared()
    }
}
