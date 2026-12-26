package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.AppDestination
import com.example.ui.BlackDotViewModel
import com.example.ui.HapticPulse
import com.example.ui.screens.AchievementsScreen
import com.example.ui.screens.GameScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.ThemesScreen
import com.example.ui.theme.BlackDotTheme

class MainActivity : ComponentActivity() {

    private val viewModel: BlackDotViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val profile by viewModel.profile.collectAsStateWithLifecycle()
            val destination by viewModel.destination.collectAsStateWithLifecycle()
            val hud by viewModel.hudState.collectAsStateWithLifecycle()
            val haptic = LocalHapticFeedback.current
            val context = LocalContext.current

            LaunchedEffect(viewModel) {
                viewModel.haptics.collect { pulse ->
                    val type = when (pulse) {
                        HapticPulse.Light -> HapticFeedbackType.TextHandleMove
                        HapticPulse.Impact -> HapticFeedbackType.LongPress
                        HapticPulse.Success -> HapticFeedbackType.LongPress
                    }
                    haptic.performHapticFeedback(type)
                }
            }

            BlackDotTheme(inverted = profile.selectedTheme.isInverted) {
                Crossfade(
                    targetState = destination,
                    animationSpec = tween(durationMillis = 180),
                    label = "screen_crossfade",
                ) { screen ->
                    when (screen) {
                        AppDestination.HOME -> HomeScreen(
                            profile = profile,
                            todayDateKey = viewModel.todayDateKey,
                            onPlayClick = viewModel::startCampaign,
                            onEndlessClick = viewModel::startEndless,
                            onDailyClick = viewModel::startDailyChallenge,
                            onThemesClick = { viewModel.navigateTo(AppDestination.THEMES) },
                            onBadgesClick = { viewModel.navigateTo(AppDestination.ACHIEVEMENTS) },
                            onSettingsClick = { viewModel.navigateTo(AppDestination.SETTINGS) },
                            onToggleMute = viewModel::toggleMute,
                        )

                        AppDestination.GAME -> GameScreen(
                            engine = viewModel.engine,
                            hud = hud,
                            profile = profile,
                            onPause = viewModel::pauseGame,
                            onResume = viewModel::resumeGame,
                            onRestart = viewModel::restartCurrentSession,
                            onNextLevel = viewModel::advanceNextCampaignLevel,
                            onStartEndless = viewModel::startEndless,
                            onHome = viewModel::goHome,
                            onToggleMute = viewModel::toggleMute,
                            onShareScore = {
                                runCatching {
                                    context.startActivity(viewModel.createShareIntent())
                                }
                            },
                        )

                        AppDestination.SETTINGS -> SettingsScreen(
                            profile = profile,
                            onBack = viewModel::goHome,
                            onToggleMute = viewModel::toggleMute,
                            onSetHaptics = viewModel::setHaptics,
                            onSetShowNumbers = viewModel::setShowNeedleNumbers,
                            onResetProgress = viewModel::resetProgress,
                        )

                        AppDestination.THEMES -> ThemesScreen(
                            profile = profile,
                            onBack = viewModel::goHome,
                            onSelectTheme = viewModel::selectTheme,
                        )

                        AppDestination.ACHIEVEMENTS -> AchievementsScreen(
                            profile = profile,
                            onBack = viewModel::goHome,
                        )
                    }
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        viewModel.pauseGame()
    }
}
