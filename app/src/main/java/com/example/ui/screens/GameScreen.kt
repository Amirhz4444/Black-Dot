package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.GameEngine
import com.example.game.GameMode
import com.example.game.GamePhase
import com.example.game.GameProfile
import com.example.game.HudSnapshot
import com.example.ui.components.BlackDotOutlinedButton
import com.example.ui.components.BlackDotPainter
import com.example.ui.components.BlackDotPrimaryButton
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

@Composable
fun GameScreen(
    engine: GameEngine,
    hud: HudSnapshot,
    profile: GameProfile,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onNextLevel: () -> Unit,
    onStartEndless: () -> Unit,
    onHome: () -> Unit,
    onToggleMute: () -> Unit,
    onShareScore: () -> Unit,
) {
    val theme = profile.selectedTheme
    val bgColor = MaterialTheme.colorScheme.background
    val inkColor = MaterialTheme.colorScheme.onBackground
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
    val hairlineColor = MaterialTheme.colorScheme.outlineVariant

    val painter = remember { BlackDotPainter() }
    val canvasCd = stringResource(R.string.cd_gameplay_canvas)

    // Back button pauses during play or exits cleanly to Home from overlays
    BackHandler {
        when (hud.phase) {
            GamePhase.PLAYING -> onPause()
            GamePhase.PAUSED -> onResume()
            else -> onHome()
        }
    }

    // 60+ FPS frame loop driving ONLY Canvas draw phase via frameTick state read inside Canvas
    var frameTick by remember { mutableLongStateOf(0L) }
    LaunchedEffect(engine) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos != 0L) {
                    val dt = (now - lastNanos) / 1_000_000_000f
                    engine.step(dt)
                }
                lastNanos = now
                frameTick++
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor),
    ) {
        // Full-bleed edge-to-edge Canvas gameplay board
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .semantics { contentDescription = canvasCd }
                .testTag("gameplay_canvas")
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false)
                        engine.fireNeedle()
                    }
                },
        ) {
            // Reading frameTick invalidates ONLY the Canvas draw pass, never recomposing HUD/menus
            @Suppress("UNUSED_EXPRESSION")
            frameTick

            val w = size.width
            val h = size.height
            val minDim = min(w, h)
            val centerX = w * 0.5f
            val centerY = h * 0.405f
            val baseCoreRadius = (minDim * 0.132f).coerceIn(36f, 150f)
            val coreRadius = baseCoreRadius * engine.corePulseScale
            val attachRadius = (minDim * 0.315f).coerceIn(baseCoreRadius * 2.15f, h * 0.295f)
            val headRadius = (minDim * 0.032f).coerceIn(10f, 34f)
            val stemWidth = (minDim * 0.0068f).coerceIn(2.4f, 6f)
            val muzzleY = (h * 0.78f).coerceAtLeast(centerY + attachRadius + headRadius * 2.6f)

            // Sync exact geometry collision clearance with the simulation engine
            engine.updateGeometryClearance(headRadius, attachRadius)

            val shakeX = engine.shakeOffsetX
            val shakeY = engine.shakeOffsetY
            val clearBurst = engine.clearBurstProgress
            val burstOffset = clearBurst * (minDim * 0.36f)
            val burstAlpha = (1f - clearBurst).coerceIn(0f, 1f)

            translate(left = shakeX, top = shakeY) {
                val center = Offset(centerX, centerY)

                // Ultra-subtle architectural crosshair lines around the core
                val guideLen = attachRadius * 1.12f
                drawLine(
                    color = hairlineColor.copy(alpha = hairlineColor.alpha * 0.55f),
                    start = Offset(centerX, centerY - guideLen),
                    end = Offset(centerX, muzzleY - headRadius * 1.4f),
                    strokeWidth = 1f,
                )
                drawLine(
                    color = hairlineColor.copy(alpha = hairlineColor.alpha * 0.45f),
                    start = Offset(centerX - guideLen, centerY),
                    end = Offset(centerX + guideLen, centerY),
                    strokeWidth = 1f,
                )

                // Expanding concentric ripples
                for (i in 0 until GameEngine.MAX_RIPPLES) {
                    if (!engine.rippleActive[i]) continue
                    val p = engine.rippleProgress[i]
                    val isCrash = engine.rippleIsCrash[i]
                    val rippleRadius = if (isCrash) {
                        attachRadius * 0.55f + p * attachRadius * 0.95f
                    } else {
                        baseCoreRadius + p * (attachRadius - baseCoreRadius) * 0.85f
                    }
                    val rippleAlpha = ((1f - p) * (if (isCrash) 0.75f else 0.36f)).coerceIn(0f, 1f)
                    drawCircle(
                        color = inkColor.copy(alpha = rippleAlpha),
                        radius = rippleRadius,
                        center = center,
                        style = Stroke(width = if (isCrash) (4f * (1f - p) + 1f) else 2f),
                    )
                }

                with(painter) {
                    // Draw attached needles
                    for (i in 0 until engine.attachedCount) {
                        val worldAngle = engine.attachedAnglesDeg[i] + engine.coreRotationDeg
                        val settle = engine.attachedSettle[i]
                        val dynamicAttach = attachRadius + (settle * headRadius * 0.55f) + burstOffset
                        val isColliding = engine.showCollisionMarker && i == engine.collidingAttachedIndex
                        val num = engine.attachedNumbers[i]
                        val label = if (profile.showNeedleNumbers && num > 0) num.toString() else null

                        drawNeedle(
                            center = center,
                            angleDeg = worldAngle,
                            coreRadius = coreRadius + burstOffset * 0.5f,
                            attachRadius = dynamicAttach,
                            headRadius = headRadius,
                            stemWidth = stemWidth,
                            theme = theme,
                            ink = inkColor,
                            bg = bgColor,
                            numberLabel = label,
                            isHighlightedCollision = isColliding,
                            alpha = if (clearBurst > 0f) burstAlpha else 1f,
                        )
                    }

                    // Draw colliding incoming needle frozen at impact point
                    if (engine.showCollisionMarker) {
                        val crashWorldAngle = engine.collidingShotLocalAngleDeg + engine.coreRotationDeg
                        drawNeedle(
                            center = center,
                            angleDeg = crashWorldAngle,
                            coreRadius = coreRadius,
                            attachRadius = attachRadius + headRadius * 0.4f,
                            headRadius = headRadius,
                            stemWidth = stemWidth,
                            theme = theme,
                            ink = inkColor,
                            bg = bgColor,
                            numberLabel = "×",
                            isHighlightedCollision = true,
                        )
                    }

                    // Draw active flying needles with sleek motion trail
                    for (i in 0 until GameEngine.MAX_FLYING) {
                        if (!engine.flyingActive[i]) continue
                        val prog = engine.flyingProgress[i].coerceIn(0f, 1f)
                        val targetY = centerY + attachRadius
                        val y = muzzleY + (targetY - muzzleY) * prog
                        val tailLen = (attachRadius * 0.34f) * (1f - prog * 0.3f)

                        drawLine(
                            color = inkColor.copy(alpha = 0.25f),
                            start = Offset(centerX, y + headRadius),
                            end = Offset(centerX, (y + headRadius + tailLen).coerceAtMost(muzzleY + headRadius)),
                            strokeWidth = stemWidth,
                        )
                        drawLine(
                            color = inkColor,
                            start = Offset(centerX, y - headRadius * 0.7f),
                            end = Offset(centerX, y + headRadius * 0.2f),
                            strokeWidth = stemWidth,
                        )
                        val num = engine.flyingNumber[i]
                        drawNeedleHead(
                            tipCenter = Offset(centerX, y),
                            headRadius = headRadius,
                            angleRad = (PI * 0.5).toFloat(),
                            shape = theme.needleShape,
                            ink = inkColor,
                            bg = bgColor,
                            isInverted = theme.isInverted,
                            label = if (profile.showNeedleNumbers && num > 0) num.toString() else null,
                        )
                    }

                    // Draw central BLACK DOT core with remaining shots (or score in Endless)
                    val centerLabel = when {
                        engine.phase == GamePhase.LEVEL_CLEAR -> "✓"
                        engine.mode == GameMode.ENDLESS -> engine.runScore.toString()
                        else -> engine.remainingToLaunch.coerceAtLeast(0).toString()
                    }
                    drawCore(
                        center = center,
                        radius = coreRadius,
                        theme = theme,
                        ink = inkColor,
                        bg = bgColor,
                        centerLabel = centerLabel,
                        labelSizePx = baseCoreRadius * (if (centerLabel.length >= 3) 0.54f else 0.74f),
                    )

                    // Draw particle bursts (strictly geometric monochrome squares/dots)
                    for (i in 0 until GameEngine.MAX_PARTICLES) {
                        if (!engine.particleActive[i]) continue
                        val lifeNorm = (engine.particleLife[i] / engine.particleMaxLife[i]).coerceIn(0f, 1f)
                        val px = centerX + engine.particleOriginX[i] * attachRadius
                        val py = centerY + engine.particleOriginY[i] * attachRadius
                        val pSize = engine.particleSize[i] * (0.4f + lifeNorm * 0.8f) * (minDim / 360f)
                        drawCircle(
                            color = inkColor.copy(alpha = lifeNorm),
                            radius = pSize,
                            center = Offset(px, py),
                        )
                    }

                    // Draw Launcher Queue at bottom
                    val queueCount = engine.remainingToLaunch.coerceAtMost(4)
                    val queueSpacing = headRadius * 2.55f
                    val muzzleGap = if (engine.remainingToLaunch > 0) 0f else -headRadius
                    for (q in 0 until queueCount) {
                        val qy = muzzleY + q * queueSpacing + muzzleGap
                        if (qy > h + headRadius) break
                        val qAlpha = when (q) {
                            0 -> 1f
                            1 -> 0.78f
                            2 -> 0.5f
                            else -> 0.28f
                        }
                        val shotNum = engine.remainingToLaunch - q
                        drawNeedleHead(
                            tipCenter = Offset(centerX, qy),
                            headRadius = if (q == 0) headRadius else headRadius * 0.9f,
                            angleRad = (PI * 0.5).toFloat(),
                            shape = theme.needleShape,
                            ink = inkColor.copy(alpha = qAlpha),
                            bg = bgColor,
                            isInverted = theme.isInverted,
                            label = if (profile.showNeedleNumbers && q == 0) shotNum.toString() else null,
                        )
                    }

                    // Subtle launcher baseline tick
                    if (engine.phase == GamePhase.PLAYING && engine.remainingToLaunch > 0) {
                        drawLine(
                            color = hairlineColor,
                            start = Offset(centerX - headRadius * 2.6f, muzzleY),
                            end = Offset(centerX - headRadius * 1.45f, muzzleY),
                            strokeWidth = 1.5f,
                        )
                        drawLine(
                            color = hairlineColor,
                            start = Offset(centerX + headRadius * 1.45f, muzzleY),
                            end = Offset(centerX + headRadius * 2.6f, muzzleY),
                            strokeWidth = 1.5f,
                        )
                    }
                }
            }
        }

        // Top HUD Overlay
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.padding(start = 4.dp)) {
                    val modeLabel = when (hud.mode) {
                        GameMode.LEVELS -> stringResource(R.string.label_level_header, hud.levelNumber)
                        GameMode.ENDLESS -> stringResource(R.string.label_endless_mode)
                        GameMode.DAILY -> stringResource(R.string.label_daily_mode)
                    }
                    Text(
                        text = modeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = mutedColor,
                        modifier = Modifier.testTag("hud_mode_label"),
                    )
                    Text(
                        text = hud.runScore.toString(),
                        style = MaterialTheme.typography.headlineLarge.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            letterSpacing = 1.sp,
                        ),
                        color = inkColor,
                        modifier = Modifier.testTag("hud_score_text"),
                    )
                }

                // Remaining shots pill + action buttons
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (hud.mode != GameMode.ENDLESS) {
                        Box(
                            modifier = Modifier
                                .border(1.dp, hairlineColor, RoundedCornerShape(100.dp))
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                        ) {
                            Text(
                                text = "${hud.score}/${hud.requiredShots}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = inkColor,
                                modifier = Modifier.testTag("hud_progress_text"),
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                    }

                    IconButton(
                        onClick = onToggleMute,
                        modifier = Modifier.testTag("game_mute_button"),
                    ) {
                        Icon(
                            imageVector = if (profile.soundMuted) {
                                Icons.AutoMirrored.Outlined.VolumeOff
                            } else {
                                Icons.AutoMirrored.Outlined.VolumeUp
                            },
                            contentDescription = stringResource(
                                if (profile.soundMuted) R.string.action_unmute else R.string.action_mute
                            ),
                            tint = inkColor,
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    IconButton(
                        onClick = {
                            if (hud.phase == GamePhase.PLAYING) onPause() else if (hud.phase == GamePhase.PAUSED) onResume()
                        },
                        modifier = Modifier.testTag("pause_button"),
                    ) {
                        Icon(
                            imageVector = if (hud.phase == GamePhase.PAUSED) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                            contentDescription = stringResource(R.string.action_pause),
                            tint = inkColor,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }

            // Hairline level progress bar
            if (hud.requiredShots > 0) {
                val fraction = (hud.score.toFloat() / hud.requiredShots.toFloat()).coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                        .height(2.dp)
                        .background(hairlineColor),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction)
                            .height(2.dp)
                            .background(inkColor),
                    )
                }
            }
        }

        // Subtle first-shot instruction prompt
        AnimatedVisibility(
            visible = hud.phase == GamePhase.PLAYING && !hud.hasShotThisRound,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(bottom = 26.dp),
        ) {
            Text(
                text = stringResource(R.string.label_tap_to_shoot),
                style = MaterialTheme.typography.labelSmall,
                color = mutedColor,
                textAlign = TextAlign.Center,
            )
        }

        // Pause Overlay
        AnimatedVisibility(
            visible = hud.phase == GamePhase.PAUSED,
            enter = fadeIn() + scaleIn(initialScale = 0.94f),
            exit = fadeOut(),
        ) {
            ModalScrimCard(bgColor = bgColor, inkColor = inkColor) {
                Text(
                    text = stringResource(R.string.label_paused),
                    style = MaterialTheme.typography.displayMedium,
                    color = inkColor,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "${stringResource(R.string.label_score)} ${hud.runScore}",
                    style = MaterialTheme.typography.labelMedium,
                    color = mutedColor,
                )
                Spacer(modifier = Modifier.height(24.dp))
                BlackDotPrimaryButton(
                    text = stringResource(R.string.action_resume),
                    onClick = onResume,
                    leadingIcon = Icons.Filled.PlayArrow,
                    testTag = "resume_button",
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(10.dp))
                BlackDotOutlinedButton(
                    text = stringResource(R.string.action_restart),
                    onClick = onRestart,
                    leadingIcon = Icons.Filled.Refresh,
                    testTag = "pause_restart_button",
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(10.dp))
                BlackDotOutlinedButton(
                    text = stringResource(R.string.action_home),
                    onClick = onHome,
                    leadingIcon = Icons.Outlined.Home,
                    testTag = "pause_home_button",
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        // Level Clear Overlay
        AnimatedVisibility(
            visible = hud.phase == GamePhase.LEVEL_CLEAR,
            enter = fadeIn() + scaleIn(
                initialScale = 0.92f,
                animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
            ),
            exit = fadeOut(),
        ) {
            ModalScrimCard(bgColor = bgColor, inkColor = inkColor) {
                val title = when {
                    hud.mode == GameMode.DAILY -> stringResource(R.string.label_daily_cleared)
                    hud.isCampaignComplete -> stringResource(R.string.label_campaign_cleared)
                    else -> stringResource(R.string.label_level_cleared)
                }
                Text(
                    text = if (hud.mode == GameMode.LEVELS && !hud.isCampaignComplete) {
                        stringResource(R.string.label_level_header, hud.levelNumber)
                    } else {
                        hud.dailyDateKey
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = mutedColor,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineLarge,
                    color = inkColor,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = hud.runScore.toString(),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        letterSpacing = 2.sp,
                    ),
                    color = inkColor,
                )
                UnlockChips(
                    themeNameRes = hud.newlyUnlockedThemeNameRes,
                    achTitleRes = hud.newlyUnlockedAchievementTitleRes,
                    inkColor = inkColor,
                    bgColor = bgColor,
                )
                Spacer(modifier = Modifier.height(24.dp))
                when {
                    hud.mode == GameMode.DAILY -> {
                        BlackDotPrimaryButton(
                            text = stringResource(R.string.action_share_score),
                            onClick = onShareScore,
                            leadingIcon = Icons.Outlined.Share,
                            testTag = "clear_share_button",
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        BlackDotOutlinedButton(
                            text = stringResource(R.string.action_home),
                            onClick = onHome,
                            leadingIcon = Icons.Outlined.Home,
                            testTag = "clear_home_button",
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    hud.isCampaignComplete -> {
                        BlackDotPrimaryButton(
                            text = stringResource(R.string.action_play_endless),
                            onClick = onStartEndless,
                            leadingIcon = Icons.Filled.AllInclusive,
                            testTag = "enter_endless_button",
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        BlackDotOutlinedButton(
                            text = stringResource(R.string.action_home),
                            onClick = onHome,
                            leadingIcon = Icons.Outlined.Home,
                            testTag = "clear_home_button",
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    else -> {
                        BlackDotPrimaryButton(
                            text = stringResource(R.string.action_next_level),
                            onClick = onNextLevel,
                            leadingIcon = Icons.AutoMirrored.Filled.ArrowForward,
                            testTag = "next_level_button",
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        BlackDotOutlinedButton(
                            text = stringResource(R.string.action_home),
                            onClick = onHome,
                            leadingIcon = Icons.Outlined.Home,
                            testTag = "clear_home_button",
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }

        // Game Over Overlay
        AnimatedVisibility(
            visible = hud.phase == GamePhase.GAME_OVER,
            enter = fadeIn() + scaleIn(
                initialScale = 0.90f,
                animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMediumLow),
            ),
            exit = fadeOut(),
        ) {
            ModalScrimCard(bgColor = bgColor, inkColor = inkColor) {
                if (hud.isNewBest) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(100.dp))
                            .background(inkColor)
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.label_new_best),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = bgColor,
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                }

                Text(
                    text = stringResource(R.string.label_game_over),
                    style = MaterialTheme.typography.displayMedium,
                    color = inkColor,
                    modifier = Modifier.testTag("game_over_title"),
                )

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, hairlineColor, RoundedCornerShape(12.dp))
                        .padding(vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(R.string.label_score),
                            style = MaterialTheme.typography.labelSmall,
                            color = mutedColor,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = hud.runScore.toString(),
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                letterSpacing = 1.sp,
                            ),
                            color = inkColor,
                            modifier = Modifier.testTag("game_over_score"),
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(width = 1.dp, height = 40.dp)
                            .background(hairlineColor),
                    )

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(R.string.label_best),
                            style = MaterialTheme.typography.labelSmall,
                            color = mutedColor,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = maxOf(hud.bestForCurrentMode, hud.runScore).toString(),
                            style = MaterialTheme.typography.displayMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                letterSpacing = 1.sp,
                            ),
                            color = inkColor,
                            modifier = Modifier.testTag("game_over_best"),
                        )
                    }
                }

                UnlockChips(
                    themeNameRes = hud.newlyUnlockedThemeNameRes,
                    achTitleRes = hud.newlyUnlockedAchievementTitleRes,
                    inkColor = inkColor,
                    bgColor = bgColor,
                )

                Spacer(modifier = Modifier.height(22.dp))

                BlackDotPrimaryButton(
                    text = stringResource(R.string.action_restart),
                    onClick = onRestart,
                    leadingIcon = Icons.Filled.Refresh,
                    testTag = "restart_button",
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(10.dp))
                BlackDotOutlinedButton(
                    text = stringResource(R.string.action_share_score),
                    onClick = onShareScore,
                    leadingIcon = Icons.Outlined.Share,
                    testTag = "share_score_button",
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(10.dp))
                BlackDotOutlinedButton(
                    text = stringResource(R.string.action_home),
                    onClick = onHome,
                    leadingIcon = Icons.Outlined.Home,
                    testTag = "game_over_home_button",
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun ModalScrimCard(
    bgColor: Color,
    inkColor: Color,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor.copy(alpha = 0.88f))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 380.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(bgColor)
                .border(1.5.dp, inkColor, RoundedCornerShape(18.dp))
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            content()
        }
    }
}

@Composable
private fun UnlockChips(
    themeNameRes: Int?,
    achTitleRes: Int?,
    inkColor: Color,
    bgColor: Color,
) {
    if (themeNameRes != null) {
        Spacer(modifier = Modifier.height(12.dp))
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(100.dp))
                .background(inkColor)
                .padding(horizontal = 14.dp, vertical = 5.dp),
        ) {
            Text(
                text = stringResource(R.string.label_unlocked_prefix, stringResource(themeNameRes)),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = bgColor,
            )
        }
    }
    if (achTitleRes != null) {
        Spacer(modifier = Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .border(1.dp, inkColor, RoundedCornerShape(100.dp))
                .padding(horizontal = 14.dp, vertical = 5.dp),
        ) {
            Text(
                text = stringResource(R.string.label_unlocked_prefix, stringResource(achTitleRes)),
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = inkColor,
            )
        }
    }
}
