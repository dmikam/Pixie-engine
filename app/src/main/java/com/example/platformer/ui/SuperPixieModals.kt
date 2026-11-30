package com.example.platformer.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.pixie.android.ui.PixieDialogPalette
import com.pixie.android.ui.PixieDialogTags
import com.pixie.android.ui.PixieGameOverDialog
import com.pixie.android.ui.PixiePauseDialog
import com.pixie.android.ui.PixieStatItem
import com.pixie.android.ui.PixieVictoryDialog

private val SuperPixieDialogTags = PixieDialogTags(
    pauseDialog = "super_pixie_pause_dialog",
    soundSwitch = "switch_sound",
    hapticSwitch = "switch_haptic",
    resumeButton = "button_resume",
    restartButton = "button_restart",
    exitButton = "button_exit_menu",
    gameOverDialog = "super_pixie_game_over_dialog",
    gameOverRestartButton = "button_retry",
    gameOverExitButton = "button_game_over_exit",
    victoryDialog = "super_pixie_victory_dialog",
    victoryNextButton = "button_victory_next",
    victoryReplayButton = "button_victory_replay",
    victoryExitButton = "button_victory_exit"
)

private val SuperPixiePausePalette = PixieDialogPalette(
    containerColor = Color(0xFA12151E),
    borderColor = Color(0xFF5C94FC),
    accentColor = Color(0xFFFFD54F),
    secondaryAccentColor = Color(0xFFFFD54F),
    titleColor = Color(0xFF5C94FC),
    primaryButtonColor = Color(0xFF5C94FC),
    primaryButtonTextColor = Color.White
)

private val SuperPixieGameOverPalette = PixieDialogPalette.GameOverDefault.copy(
    containerColor = Color(0xFA1A0E12)
)

private val SuperPixieVictoryPalette = PixieDialogPalette.VictoryDefault.copy(
    containerColor = Color(0xFA101A14),
    borderColor = Color(0xFFFFD700),
    titleColor = Color(0xFFFFD700),
    subtitleColor = Color(0xFF81C784),
    dividerColor = Color(0x33FFD700)
)

/**
 * Encapsulated dialog overlays for active Super Pixie sessions,
 * delegating rendering to standard `:pixie-android` retro dialogs.
 */
@Composable
fun SuperPixieModals(
    state: SuperPixieUiState,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onExitToMenu: () -> Unit,
    isSoundEnabled: Boolean = state.isSoundEnabled,
    isHapticEnabled: Boolean = state.isHapticEnabled,
    onToggleSound: (Boolean) -> Unit = {},
    onToggleHaptic: (Boolean) -> Unit = {},
    onNextLevel: () -> Unit = onRestart
) {
    if (state.isPaused) {
        SuperPixiePauseDialog(
            isSoundEnabled = isSoundEnabled,
            isHapticEnabled = isHapticEnabled,
            onResume = onResume,
            onRestart = onRestart,
            onExitToMenu = onExitToMenu,
            onToggleSound = onToggleSound,
            onToggleHaptic = onToggleHaptic
        )
    }
    if (state.isGameOver) {
        SuperPixieGameOverDialog(
            score = state.score,
            highScore = state.highScore,
            coins = state.coins,
            onRestart = onRestart,
            onExitToMenu = onExitToMenu
        )
    }
    if (state.isVictory) {
        val bonus = if (state.timeBonus > 0) state.timeBonus else state.timeRemaining * 50
        val total = if (state.finalScore > 0L) state.finalScore else (state.score + bonus)
        SuperPixieVictoryDialog(
            score = state.score,
            timeRemaining = state.timeRemaining,
            coins = state.coins,
            timeBonus = bonus,
            totalScore = total,
            world = state.world,
            hasNextLevel = state.hasNextLevel,
            onNextLevel = onNextLevel,
            onRestart = onRestart,
            onExitToMenu = onExitToMenu
        )
    }
}

@Composable
fun SuperPixiePauseDialog(
    isSoundEnabled: Boolean = true,
    isHapticEnabled: Boolean = true,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onExitToMenu: () -> Unit,
    onToggleSound: (Boolean) -> Unit = {},
    onToggleHaptic: (Boolean) -> Unit = {}
) {
    PixiePauseDialog(
        title = "GAME PAUSED",
        subtitle = "World 1-1 • Super Pixie",
        soundLabel = "8-BIT AUDIO",
        soundSubtitleEnabled = "Retro SFX & Chiptune enabled",
        hapticLabel = "TACTILE HAPTICS",
        hapticSubtitleEnabled = "Jump & impact feedback enabled",
        isSoundEnabled = isSoundEnabled,
        isHapticEnabled = isHapticEnabled,
        onToggleSound = onToggleSound,
        onToggleHaptic = onToggleHaptic,
        onResume = onResume,
        onRestart = onRestart,
        onExitToMenu = onExitToMenu,
        resumeLabel = "CONTINUE",
        restartLabel = "RETRY STAGE",
        exitLabel = "ARCADE HUB",
        palette = SuperPixiePausePalette,
        tags = SuperPixieDialogTags
    )
}

@Composable
fun SuperPixieGameOverDialog(
    score: Long,
    highScore: Long,
    coins: Int = 0,
    onRestart: () -> Unit,
    onExitToMenu: () -> Unit
) {
    val clampedScore = score.coerceAtLeast(0L)
    val clampedBest = highScore.coerceAtLeast(clampedScore)
    PixieGameOverDialog(
        title = "GAME OVER",
        subtitle = "Time Ran Out or Pixie Lost",
        stats = listOf(
            PixieStatItem("FINAL SCORE", "%06d".format(clampedScore), isHighlighted = true, testTag = "game_over_score"),
            PixieStatItem("BEST", "%06d".format(clampedBest), valueColor = Color(0xFFFFD54F), testTag = "game_over_high_score"),
            PixieStatItem("COINS", "x%02d".format(coins), valueColor = Color(0xFFFFD700))
        ),
        onRestart = onRestart,
        onExitToMenu = onExitToMenu,
        restartLabel = "CONTINUE (1-1)",
        exitLabel = "ARCADE HUB",
        palette = SuperPixieGameOverPalette,
        tags = SuperPixieDialogTags
    )
}

@Composable
fun SuperPixieVictoryDialog(
    score: Long,
    timeRemaining: Int,
    coins: Int = 0,
    timeBonus: Int = timeRemaining * 50,
    totalScore: Long = score + timeBonus,
    world: String = "1-1",
    hasNextLevel: Boolean = false,
    onNextLevel: () -> Unit,
    onRestart: () -> Unit = onNextLevel,
    onExitToMenu: () -> Unit
) {
    PixieVictoryDialog(
        title = "COURSE CLEAR!",
        subtitle = "World $world Flagpole Conquered",
        stats = listOf(
            PixieStatItem("STAGE SCORE", "%06d".format(score), testTag = "victory_stage_score"),
            PixieStatItem("TIME REMAINING", "${timeRemaining.coerceAtLeast(0)} SEC", testTag = "victory_time_remaining"),
            PixieStatItem("TIME BONUS", "+%04d".format(timeBonus), valueColor = Color(0xFFFFD54F), testTag = "victory_time_bonus"),
            PixieStatItem("COINS COLLECTED", "x%02d".format(coins), valueColor = Color(0xFFFFD700), testTag = "victory_coins"),
            PixieStatItem(
                label = "TOTAL SCORE",
                value = "%06d".format(totalScore),
                valueColor = Color(0xFF00E676),
                isHighlighted = true,
                showDividerAbove = true,
                testTag = "victory_total_score"
            )
        ),
        hasNextLevel = hasNextLevel,
        onNextLevel = onNextLevel,
        onRestart = onRestart,
        onExitToMenu = onExitToMenu,
        nextLevelLabel = "CONTINUE ADVENTURE",
        replayLabel = "REPLAY WORLD $world",
        exitLabel = "ARCADE HUB",
        palette = SuperPixieVictoryPalette,
        tags = SuperPixieDialogTags
    )
}
