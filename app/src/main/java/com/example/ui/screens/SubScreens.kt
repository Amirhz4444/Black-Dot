package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.game.Achievement
import com.example.game.GameProfile
import com.example.game.NeedleTheme
import com.example.ui.components.BlackDotPainter
import com.example.ui.components.BlackDotSubScreenHeader
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.min

@Composable
fun SettingsScreen(
    profile: GameProfile,
    onBack: () -> Unit,
    onToggleMute: () -> Unit,
    onSetHaptics: (Boolean) -> Unit,
    onSetShowNumbers: (Boolean) -> Unit,
    onResetProgress: () -> Unit,
) {
    BackHandler(onBack = onBack)
    var showResetDialog by remember { mutableStateOf(false) }

    val bg = MaterialTheme.colorScheme.background
    val ink = MaterialTheme.colorScheme.onBackground
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val hairline = MaterialTheme.colorScheme.outlineVariant

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .padding(horizontal = 16.dp),
        ) {
            BlackDotSubScreenHeader(
                title = stringResource(R.string.settings_title),
                onBack = onBack,
                modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item {
                    SettingToggleRow(
                        title = stringResource(R.string.settings_sound),
                        description = stringResource(R.string.settings_sound_desc),
                        checked = !profile.soundMuted,
                        onCheckedChange = { onToggleMute() },
                        testTag = "setting_sound_switch",
                    )
                    HorizontalDivider(color = hairline)
                }

                item {
                    SettingToggleRow(
                        title = stringResource(R.string.settings_haptics),
                        description = stringResource(R.string.settings_haptics_desc),
                        checked = profile.hapticsEnabled,
                        onCheckedChange = onSetHaptics,
                        testTag = "setting_haptics_switch",
                    )
                    HorizontalDivider(color = hairline)
                }

                item {
                    SettingToggleRow(
                        title = stringResource(R.string.settings_numbers),
                        description = stringResource(R.string.settings_numbers_desc),
                        checked = profile.showNeedleNumbers,
                        onCheckedChange = onSetShowNumbers,
                        testTag = "setting_numbers_switch",
                    )
                    HorizontalDivider(color = hairline)
                }

                item {
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.settings_stats_heading),
                        style = MaterialTheme.typography.labelSmall,
                        color = muted,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, hairline, RoundedCornerShape(12.dp))
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        StatRow(
                            label = stringResource(R.string.settings_stat_highest_level),
                            value = profile.highestLevelReached.toString(),
                        )
                        StatRow(
                            label = stringResource(R.string.settings_stat_endless_best),
                            value = profile.bestScoreEndless.toString(),
                        )
                        StatRow(
                            label = stringResource(R.string.settings_stat_needles),
                            value = profile.totalNeedlesAttached.toString(),
                        )
                        StatRow(
                            label = stringResource(R.string.settings_stat_daily_streak),
                            value = profile.dailyCompletedStreak.toString(),
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, hairline, RoundedCornerShape(12.dp))
                            .clickable { showResetDialog = true }
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                            .testTag("reset_progress_button"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.RestartAlt,
                            contentDescription = null,
                            tint = ink,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.settings_reset_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = ink,
                            )
                            Text(
                                text = stringResource(R.string.settings_reset_desc),
                                style = MaterialTheme.typography.bodyMedium,
                                color = muted,
                            )
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(20.dp))
                    Text(
                        text = stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
                        style = MaterialTheme.typography.labelSmall,
                        color = muted,
                        modifier = Modifier.padding(bottom = 24.dp),
                    )
                }
            }
        }
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            containerColor = bg,
            titleContentColor = ink,
            textContentColor = muted,
            title = {
                Text(
                    text = stringResource(R.string.settings_reset_dialog_title),
                    style = MaterialTheme.typography.titleLarge,
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.settings_reset_dialog_body),
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onResetProgress()
                        showResetDialog = false
                    },
                    modifier = Modifier.testTag("confirm_reset_button"),
                ) {
                    Text(
                        text = stringResource(R.string.action_reset),
                        style = MaterialTheme.typography.labelLarge,
                        color = ink,
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(
                        text = stringResource(R.string.action_cancel),
                        style = MaterialTheme.typography.labelLarge,
                        color = muted,
                    )
                }
            },
        )
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    val ink = MaterialTheme.colorScheme.onBackground
    val bg = MaterialTheme.colorScheme.background
    val muted = MaterialTheme.colorScheme.onSurfaceVariant

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 16.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = ink,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = muted,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
            colors = SwitchDefaults.colors(
                checkedThumbColor = bg,
                checkedTrackColor = ink,
                uncheckedThumbColor = ink,
                uncheckedTrackColor = bg,
                uncheckedBorderColor = ink,
            ),
        )
    }
}

@Composable
private fun StatRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
            ),
            color = MaterialTheme.colorScheme.onBackground,
        )
    }
}

@Composable
fun ThemesScreen(
    profile: GameProfile,
    onBack: () -> Unit,
    onSelectTheme: (NeedleTheme) -> Unit,
) {
    BackHandler(onBack = onBack)
    val bg = MaterialTheme.colorScheme.background
    val ink = MaterialTheme.colorScheme.onBackground
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val hairline = MaterialTheme.colorScheme.outlineVariant
    val selected = profile.selectedTheme

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .padding(horizontal = 16.dp),
        ) {
            BlackDotSubScreenHeader(
                title = stringResource(R.string.themes_title),
                subtitle = stringResource(R.string.themes_subtitle),
                onBack = onBack,
                modifier = Modifier.padding(top = 4.dp, bottom = 14.dp),
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(NeedleTheme.entries) { theme ->
                    val unlocked = theme.isUnlocked(profile)
                    val isSelected = theme == selected
                    val themeName = stringResource(theme.nameRes)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) ink else hairline,
                                shape = RoundedCornerShape(14.dp),
                            )
                            .clickable(enabled = unlocked) { onSelectTheme(theme) }
                            .padding(14.dp)
                            .testTag("theme_card_${theme.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ThemeMiniaturePreview(
                            theme = theme,
                            contentDesc = stringResource(R.string.cd_theme_preview, themeName),
                        )
                        Spacer(modifier = Modifier.width(16.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = themeName,
                                style = MaterialTheme.typography.titleLarge,
                                color = if (unlocked) ink else muted,
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = stringResource(theme.descRes),
                                style = MaterialTheme.typography.bodyMedium,
                                color = muted,
                            )
                            if (!unlocked && theme.reqRes != null) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = stringResource(theme.reqRes),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ink,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        when {
                            isSelected -> {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(ink),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = stringResource(R.string.action_equipped),
                                        tint = bg,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                            !unlocked -> {
                                Icon(
                                    imageVector = Icons.Outlined.Lock,
                                    contentDescription = stringResource(R.string.action_locked),
                                    tint = muted,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            else -> {
                                Box(
                                    modifier = Modifier
                                        .border(1.dp, ink, RoundedCornerShape(100.dp))
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.action_equip),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ink,
                                    )
                                }
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(20.dp)) }
            }
        }
    }
}

@Composable
private fun ThemeMiniaturePreview(
    theme: NeedleTheme,
    contentDesc: String,
) {
    val painter = remember { BlackDotPainter() }
    val previewBg = if (theme.isInverted) Color.Black else Color.White
    val previewInk = if (theme.isInverted) Color.White else Color.Black
    val border = MaterialTheme.colorScheme.outlineVariant

    Canvas(
        modifier = Modifier
            .size(64.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(previewBg)
            .border(1.dp, border, RoundedCornerShape(12.dp))
            .semantics { contentDescription = contentDesc },
    ) {
        val center = Offset(size.width * 0.5f, size.height * 0.5f)
        val dim = min(size.width, size.height)
        val coreR = dim * 0.16f
        val attachR = dim * 0.36f
        val headR = dim * 0.055f
        val stem = 2f
        with(painter) {
            for (angle in floatArrayOf(0f, 90f, 180f, 270f, 45f)) {
                drawNeedle(
                    center = center,
                    angleDeg = angle,
                    coreRadius = coreR,
                    attachRadius = attachR,
                    headRadius = headR,
                    stemWidth = stem,
                    theme = theme,
                    ink = previewInk,
                    bg = previewBg,
                )
            }
            drawCore(
                center = center,
                radius = coreR,
                theme = theme,
                ink = previewInk,
                bg = previewBg,
            )
        }
    }
}

@Composable
fun AchievementsScreen(
    profile: GameProfile,
    onBack: () -> Unit,
) {
    BackHandler(onBack = onBack)
    val bg = MaterialTheme.colorScheme.background
    val ink = MaterialTheme.colorScheme.onBackground
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val hairline = MaterialTheme.colorScheme.outlineVariant
    val unlockedCount = Achievement.entries.count { it.isUnlocked(profile) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bg)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 520.dp)
                .padding(horizontal = 16.dp),
        ) {
            BlackDotSubScreenHeader(
                title = stringResource(R.string.badges_title),
                subtitle = stringResource(R.string.badges_subtitle, unlockedCount, Achievement.entries.size),
                onBack = onBack,
                modifier = Modifier.padding(top = 4.dp, bottom = 14.dp),
            )

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(Achievement.entries) { ach ->
                    val unlocked = ach.isUnlocked(profile)
                    val progress = ach.currentProgress(profile)
                    val fraction = (progress.toFloat() / ach.target.toFloat()).coerceIn(0f, 1f)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .border(
                                width = if (unlocked) 1.5.dp else 1.dp,
                                color = if (unlocked) ink else hairline,
                                shape = RoundedCornerShape(12.dp),
                            )
                            .padding(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(ach.titleRes),
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = if (unlocked) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = if (unlocked) ink else muted,
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = stringResource(ach.descRes),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = muted,
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            if (unlocked) {
                                Box(
                                    modifier = Modifier
                                        .size(26.dp)
                                        .clip(CircleShape)
                                        .background(ink),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Check,
                                        contentDescription = null,
                                        tint = bg,
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                            } else {
                                Text(
                                    text = "$progress/${ach.target}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ink,
                                )
                            }
                        }

                        if (!unlocked) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.dp)
                                    .background(hairline),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(fraction)
                                        .height(3.dp)
                                        .background(ink),
                                )
                            }
                        }
                    }
                }
                item { Spacer(modifier = Modifier.height(20.dp)) }
            }
        }
    }
}
