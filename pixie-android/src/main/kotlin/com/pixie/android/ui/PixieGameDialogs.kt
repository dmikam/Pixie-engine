package com.pixie.android.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

/**
 * Standard themeable, slot-based M3 retro Pause Dialog for Pixie Engine games.
 *
 * Includes built-in Audio & Haptic toggles, optional [topCustomSlot] (e.g. Difficulty/World
 * selector) and [bottomCustomSlot] (e.g. Layer Inspector), plus standard Resume/Restart/Exit actions.
 */
@Composable
fun PixiePauseDialog(
    isSoundEnabled: Boolean,
    isHapticEnabled: Boolean,
    onToggleSound: (Boolean) -> Unit,
    onToggleHaptic: (Boolean) -> Unit,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onExitToMenu: () -> Unit,
    title: String = "GAME PAUSED",
    subtitle: String? = null,
    soundSectionLabel: String = "SOUND & HAPTIC RESPONSE",
    soundLabel: String = "Sound Effects (SFX)",
    soundSubtitleEnabled: String = "Enabled (8-bit arcade audio)",
    soundSubtitleDisabled: String = "Muted",
    hapticLabel: String = "Haptic Response",
    hapticSubtitleEnabled: String = "Enabled (Tactile vibrations)",
    hapticSubtitleDisabled: String = "Disabled",
    resumeLabel: String = "RESUME",
    restartLabel: String = "RESTART",
    exitLabel: String = "EXIT TO MENU",
    palette: PixieDialogPalette = PixieDialogPalette.PauseDefault,
    tags: PixieDialogTags = PixieDialogTags.Default,
    topCustomSlot: (@Composable ColumnScope.() -> Unit)? = null,
    bottomCustomSlot: (@Composable ColumnScope.() -> Unit)? = null,
    extraActionSlot: (@Composable ColumnScope.() -> Unit)? = null
) {
    PixieRetroDialogShell(
        palette = palette,
        dialogTag = tags.pauseDialog,
        onDismissRequest = onResume
    ) {
        PixieDialogHeader(title = title, subtitle = subtitle, palette = palette)
        Spacer(modifier = Modifier.height(14.dp))

        if (topCustomSlot != null) {
            topCustomSlot()
            Spacer(modifier = Modifier.height(14.dp))
        }

        PixieAudioHapticPanel(
            sectionLabel = soundSectionLabel,
            soundLabel = soundLabel,
            soundSubtitle = if (isSoundEnabled) soundSubtitleEnabled else soundSubtitleDisabled,
            hapticLabel = hapticLabel,
            hapticSubtitle = if (isHapticEnabled) hapticSubtitleEnabled else hapticSubtitleDisabled,
            isSoundEnabled = isSoundEnabled,
            isHapticEnabled = isHapticEnabled,
            onToggleSound = onToggleSound,
            onToggleHaptic = onToggleHaptic,
            palette = palette,
            soundTag = tags.soundSwitch,
            hapticTag = tags.hapticSwitch
        )

        if (bottomCustomSlot != null) {
            Spacer(modifier = Modifier.height(14.dp))
            bottomCustomSlot()
        }

        Spacer(modifier = Modifier.height(18.dp))
        PixiePauseActionsColumn(
            resumeLabel = resumeLabel,
            restartLabel = restartLabel,
            exitLabel = exitLabel,
            palette = palette,
            tags = tags,
            onResume = onResume,
            onRestart = onRestart,
            onExitToMenu = onExitToMenu,
            extraActionSlot = extraActionSlot
        )
    }
}

@Composable
private fun PixiePauseActionsColumn(
    resumeLabel: String,
    restartLabel: String,
    exitLabel: String,
    palette: PixieDialogPalette,
    tags: PixieDialogTags,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onExitToMenu: () -> Unit,
    extraActionSlot: (@Composable ColumnScope.() -> Unit)?
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        PixiePrimaryDialogButton(
            label = resumeLabel,
            containerColor = palette.primaryButtonColor,
            contentColor = palette.primaryButtonTextColor,
            testTag = tags.resumeButton,
            icon = Icons.Default.PlayArrow,
            onClick = onResume
        )
        PixieSecondaryDialogButton(
            label = restartLabel,
            borderColor = palette.secondaryButtonBorderColor,
            contentColor = palette.secondaryButtonTextColor,
            testTag = tags.restartButton,
            icon = Icons.Default.Refresh,
            onClick = onRestart
        )
        extraActionSlot?.invoke(this)
        PixieExitDialogButton(
            label = exitLabel,
            palette = palette,
            testTag = tags.exitButton,
            onClick = onExitToMenu
        )
    }
}

/**
 * Standard themeable, slot-based M3 retro Game Over Dialog for Pixie Engine games.
 */
@Composable
fun PixieGameOverDialog(
    onRestart: () -> Unit,
    onExitToMenu: () -> Unit,
    title: String = "GAME OVER",
    subtitle: String? = null,
    stats: List<PixieStatItem> = emptyList(),
    restartLabel: String = "TRY AGAIN",
    exitLabel: String = "EXIT TO MENU",
    palette: PixieDialogPalette = PixieDialogPalette.GameOverDefault,
    tags: PixieDialogTags = PixieDialogTags.Default,
    primaryCustomActionSlot: (@Composable ColumnScope.() -> Unit)? = null
) {
    PixieRetroDialogShell(
        palette = palette,
        dialogTag = tags.gameOverDialog,
        onDismissRequest = {}
    ) {
        PixieDialogHeader(title = title, subtitle = subtitle, palette = palette)
        if (stats.isNotEmpty()) {
            Spacer(modifier = Modifier.height(14.dp))
            PixieStatCard(stats = stats, palette = palette)
        }
        Spacer(modifier = Modifier.height(18.dp))
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            primaryCustomActionSlot?.invoke(this)
            PixiePrimaryDialogButton(
                label = restartLabel,
                containerColor = palette.primaryButtonColor,
                contentColor = palette.primaryButtonTextColor,
                testTag = tags.gameOverRestartButton,
                icon = Icons.Default.Refresh,
                onClick = onRestart
            )
            PixieExitDialogButton(
                label = exitLabel,
                palette = palette,
                testTag = tags.gameOverExitButton,
                onClick = onExitToMenu
            )
        }
    }
}

/**
 * Standard themeable, slot-based M3 retro Victory / Stage Cleared Dialog for Pixie Engine games.
 */
@Composable
fun PixieVictoryDialog(
    title: String = "VICTORY!",
    subtitle: String? = null,
    stats: List<PixieStatItem> = emptyList(),
    hasNextLevel: Boolean = false,
    onNextLevel: (() -> Unit)? = null,
    onRestart: (() -> Unit)? = null,
    onExitToMenu: (() -> Unit)? = null,
    nextLevelLabel: String = "NEXT LEVEL",
    replayLabel: String = "PLAY AGAIN",
    exitLabel: String = "EXIT TO MENU",
    icon: ImageVector? = Icons.Default.Star,
    palette: PixieDialogPalette = PixieDialogPalette.VictoryDefault,
    tags: PixieDialogTags = PixieDialogTags.Default,
    topActionSlot: (@Composable ColumnScope.() -> Unit)? = null
) {
    PixieRetroDialogShell(
        palette = palette,
        dialogTag = tags.victoryDialog,
        onDismissRequest = {}
    ) {
        PixieDialogHeader(title = title, subtitle = subtitle, palette = palette, icon = icon)
        if (stats.isNotEmpty()) {
            Spacer(modifier = Modifier.height(14.dp))
            PixieStatCard(stats = stats, palette = palette)
        }
        Spacer(modifier = Modifier.height(18.dp))
        PixieVictoryActionsColumn(
            hasNextLevel = hasNextLevel,
            nextLevelLabel = nextLevelLabel,
            replayLabel = replayLabel,
            exitLabel = exitLabel,
            palette = palette,
            tags = tags,
            onNextLevel = onNextLevel,
            onRestart = onRestart,
            onExitToMenu = onExitToMenu,
            topActionSlot = topActionSlot
        )
    }
}

@Composable
private fun PixieVictoryActionsColumn(
    hasNextLevel: Boolean,
    nextLevelLabel: String,
    replayLabel: String,
    exitLabel: String,
    palette: PixieDialogPalette,
    tags: PixieDialogTags,
    onNextLevel: (() -> Unit)?,
    onRestart: (() -> Unit)?,
    onExitToMenu: (() -> Unit)?,
    topActionSlot: (@Composable ColumnScope.() -> Unit)?
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        topActionSlot?.invoke(this)
        if (hasNextLevel && onNextLevel != null) {
            PixiePrimaryDialogButton(
                label = nextLevelLabel,
                containerColor = palette.primaryButtonColor,
                contentColor = palette.primaryButtonTextColor,
                testTag = tags.victoryNextButton,
                icon = Icons.Default.PlayArrow,
                onClick = onNextLevel
            )
            if (onRestart != null) {
                PixieSecondaryDialogButton(
                    label = replayLabel,
                    borderColor = palette.secondaryButtonBorderColor,
                    contentColor = palette.secondaryButtonTextColor,
                    testTag = tags.victoryReplayButton,
                    icon = Icons.Default.Refresh,
                    onClick = onRestart
                )
            }
        } else if (onRestart != null) {
            PixiePrimaryDialogButton(
                label = replayLabel,
                containerColor = palette.primaryButtonColor,
                contentColor = palette.primaryButtonTextColor,
                testTag = tags.victoryReplayButton,
                icon = Icons.Default.Refresh,
                onClick = onRestart
            )
        }
        if (onExitToMenu != null) {
            PixieExitDialogButton(
                label = exitLabel,
                palette = palette,
                testTag = tags.victoryExitButton,
                onClick = onExitToMenu
            )
        }
    }
}
