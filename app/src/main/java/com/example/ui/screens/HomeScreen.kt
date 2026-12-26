package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Contrast
import androidx.compose.material.icons.outlined.MilitaryTech
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.GameProfile
import com.example.game.NeedleTheme
import com.example.ui.components.BlackDotOutlinedButton
import com.example.ui.components.BlackDotPainter
import com.example.ui.components.BlackDotPrimaryButton
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun HomeScreen(
    profile: GameProfile,
    todayDateKey: String,
    onPlayClick: () -> Unit,
    onEndlessClick: () -> Unit,
    onDailyClick: () -> Unit,
    onThemesClick: () -> Unit,
    onBadgesClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onToggleMute: () -> Unit,
) {
    val theme = profile.selectedTheme
    val dailyCompleted = profile.lastDailyCompletedDate == todayDateKey
    val bgColor = MaterialTheme.colorScheme.background
    val inkColor = MaterialTheme.colorScheme.onBackground
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
    val hairlineColor = MaterialTheme.colorScheme.outlineVariant

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgColor)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top Utility Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onToggleMute,
                    modifier = Modifier.testTag("home_mute_button"),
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

                // Minimalist Level indicator pill
                Box(
                    modifier = Modifier
                        .border(1.dp, hairlineColor, RoundedCornerShape(100.dp))
                        .padding(horizontal = 14.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = stringResource(R.string.label_level_short, profile.highestLevelReached),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = mutedColor,
                    )
                }

                IconButton(
                    onClick = onSettingsClick,
                    modifier = Modifier.testTag("settings_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = stringResource(R.string.action_settings),
                        tint = inkColor,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Brand Logo
            Text(
                text = stringResource(R.string.brand_black_dot),
                style = MaterialTheme.typography.displayMedium,
                color = inkColor,
                modifier = Modifier.testTag("home_logo"),
            )

            // Live Animated Rotating Centerpiece Illustration
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center,
            ) {
                val maxSize = min(maxWidth, maxHeight)
                val illustrationSize = (maxSize * 0.88f).coerceIn(180.dp, 310.dp)
                AnimatedHomeIllustration(
                    theme = theme,
                    ink = inkColor,
                    bg = bgColor,
                    hairline = hairlineColor,
                    modifier = Modifier
                        .size(illustrationSize)
                        .testTag("home_illustration"),
                )
            }

            // Best Score Readout
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = stringResource(R.string.label_best_score),
                    style = MaterialTheme.typography.labelSmall,
                    color = mutedColor,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = profile.overallBestScore.toString(),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        letterSpacing = 2.sp,
                    ),
                    color = inkColor,
                    modifier = Modifier.testTag("best_score_text"),
                )
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Primary Action Buttons
            BlackDotPrimaryButton(
                text = stringResource(R.string.action_play),
                onClick = onPlayClick,
                leadingIcon = Icons.Filled.PlayArrow,
                testTag = "play_button",
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(12.dp))

            BlackDotOutlinedButton(
                text = stringResource(R.string.action_endless),
                onClick = onEndlessClick,
                leadingIcon = Icons.Filled.AllInclusive,
                testTag = "endless_button",
                modifier = Modifier.fillMaxWidth(),
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Minimalist Mode & Customization Dock
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, hairlineColor, RoundedCornerShape(14.dp))
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                HomeDockItem(
                    icon = Icons.Outlined.CalendarToday,
                    label = stringResource(R.string.action_daily),
                    badgeDot = !dailyCompleted,
                    onClick = onDailyClick,
                    testTag = "daily_button",
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .size(width = 1.dp, height = 28.dp)
                        .background(hairlineColor),
                )
                HomeDockItem(
                    icon = Icons.Outlined.Contrast,
                    label = stringResource(R.string.action_themes),
                    badgeDot = false,
                    onClick = onThemesClick,
                    testTag = "themes_button",
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .size(width = 1.dp, height = 28.dp)
                        .background(hairlineColor),
                )
                HomeDockItem(
                    icon = Icons.Outlined.MilitaryTech,
                    label = stringResource(R.string.action_badges),
                    badgeDot = false,
                    onClick = onBadgesClick,
                    testTag = "badges_button",
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun HomeDockItem(
    icon: ImageVector,
    label: String,
    badgeDot: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 4.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(20.dp),
            )
            if (badgeDot) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onBackground),
                )
            }
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
        )
    }
}

@Composable
private fun AnimatedHomeIllustration(
    theme: NeedleTheme,
    ink: androidx.compose.ui.graphics.Color,
    bg: androidx.compose.ui.graphics.Color,
    hairline: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
) {
    val painter = remember { BlackDotPainter() }
    val description = stringResource(R.string.cd_home_illustration)
    var angleDeg by remember { mutableFloatStateOf(0f) }
    val demoAngles = remember { floatArrayOf(0f, 48f, 112f, 175f, 228f, 290f) }
    val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(6f, 10f), 0f) }

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos != 0L) {
                    val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                    angleDeg = (angleDeg + dt * 32f) % 360f
                }
                lastNanos = now
            }
        }
    }

    Canvas(
        modifier = modifier.semantics { contentDescription = description },
    ) {
        val center = Offset(size.width * 0.5f, size.height * 0.5f)
        val dim = kotlin.math.min(size.width, size.height)
        val coreRadius = dim * 0.165f
        val attachRadius = dim * 0.39f
        val headRadius = dim * 0.044f
        val stemWidth = (dim * 0.009f).coerceAtLeast(2.2f)

        // Architectural outer guide orbit
        drawCircle(
            color = hairline,
            radius = attachRadius,
            center = center,
            style = Stroke(width = 1.5f, pathEffect = dashEffect),
        )

        // Attached demo needles
        with(painter) {
            for (i in demoAngles.indices) {
                drawNeedle(
                    center = center,
                    angleDeg = demoAngles[i] + angleDeg,
                    coreRadius = coreRadius,
                    attachRadius = attachRadius,
                    headRadius = headRadius,
                    stemWidth = stemWidth,
                    theme = theme,
                    ink = ink,
                    bg = bg,
                )
            }

            // Central dot core
            drawCore(
                center = center,
                radius = coreRadius,
                theme = theme,
                ink = ink,
                bg = bg,
            )

            // Crisp miniature center dot inside core for visual depth
            val innerDotColor = when (theme.coreStyle) {
                com.example.game.CoreStyle.HOLLOW_RING -> ink
                else -> bg
            }
            drawCircle(
                color = innerDotColor,
                radius = coreRadius * 0.18f,
                center = center,
            )
        }
    }
}
