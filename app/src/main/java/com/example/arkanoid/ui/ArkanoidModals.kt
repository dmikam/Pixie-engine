package com.example.arkanoid.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.example.arkanoid.ArkanoidGameCoordinator
import com.example.arkanoid.ArkanoidUiState
import com.pixie.android.ui.PixieDialogPalette
import com.pixie.android.ui.PixieGameOverDialog
import com.pixie.android.ui.PixiePauseDialog
import com.pixie.android.ui.PixieStatItem
import com.pixie.android.ui.PixieVictoryDialog

private val ArkanoidPausePalette = PixieDialogPalette(
    containerColor = Color(0xFF161920),
    borderColor = Color(0xFF00E5FF),
    accentColor = Color(0xFF00E5FF),
    secondaryAccentColor = Color(0xFFFFD54F),
    titleColor = Color.White,
    primaryButtonColor = Color(0xFF00B0FF),
    primaryButtonTextColor = Color.White
)

private val ArkanoidGameOverPalette = PixieDialogPalette.GameOverDefault.copy(
    containerColor = Color(0xFF161920),
    borderColor = Color(0xFFFF1744)
)

private val ArkanoidVictoryPalette = PixieDialogPalette.VictoryDefault.copy(
    containerColor = Color(0xFF161920)
)

/**
 * Modals and Dialogs for Arkanoid Game States powered by standard `:pixie-android` dialogs.
 */
@Composable
fun ArkanoidModals(
    state: ArkanoidUiState,
    coordinator: ArkanoidGameCoordinator,
    isSoundEnabled: Boolean = true,
    isHapticEnabled: Boolean = true,
    onToggleSound: (Boolean) -> Unit = {},
    onToggleHaptic: (Boolean) -> Unit = {},
    onExitToMenu: () -> Unit
) {
    if (state.isPaused) {
        PixiePauseDialog(
            title = "GAME PAUSED",
            subtitle = "Level ${state.levelNumber} • ${state.levelName}",
            isSoundEnabled = isSoundEnabled,
            isHapticEnabled = isHapticEnabled,
            onToggleSound = onToggleSound,
            onToggleHaptic = onToggleHaptic,
            onResume = { coordinator.togglePause() },
            onRestart = { coordinator.restartGame() },
            onExitToMenu = onExitToMenu,
            resumeLabel = "RESUME",
            restartLabel = "RESTART LEVEL",
            exitLabel = "EXIT TO MENU",
            palette = ArkanoidPausePalette
        )
    }

    if (state.isLevelCleared && !state.isVictory) {
        PixieVictoryDialog(
            title = "LEVEL ${state.levelNumber} CLEARED!",
            subtitle = "Matrix Completely Shattered",
            stats = listOf(
                PixieStatItem(
                    label = "CURRENT SCORE",
                    value = "${state.score}",
                    valueColor = Color.White,
                    isHighlighted = true
                )
            ),
            hasNextLevel = true,
            onNextLevel = { coordinator.nextLevel() },
            nextLevelLabel = "ADVANCE TO NEXT LEVEL",
            palette = ArkanoidVictoryPalette
        )
    }

    if (state.isGameOver) {
        PixieGameOverDialog(
            title = "BALL LOST — GAME OVER",
            stats = listOf(
                PixieStatItem(label = "FINAL SCORE", value = "${state.score}", isHighlighted = true),
                PixieStatItem(label = "HIGH SCORE", value = "${state.highScore}", valueColor = Color(0xFFFFD54F))
            ),
            onRestart = { coordinator.restartGame() },
            onExitToMenu = onExitToMenu,
            restartLabel = "TRY AGAIN",
            exitLabel = "RETURN TO MENU",
            palette = ArkanoidGameOverPalette
        )
    }

    if (state.isVictory) {
        PixieVictoryDialog(
            title = "CAMPAIGN VICTORY!",
            subtitle = "All 3 Cyber Defense Grids Demolished!",
            stats = listOf(
                PixieStatItem(label = "VICTORY SCORE", value = "${state.score}", isHighlighted = true)
            ),
            hasNextLevel = false,
            onRestart = { coordinator.restartGame() },
            onExitToMenu = onExitToMenu,
            replayLabel = "PLAY AGAIN",
            exitLabel = "EXIT TO MENU",
            palette = ArkanoidVictoryPalette.copy(
                borderColor = Color(0xFFFFD600),
                titleColor = Color(0xFFFFD600),
                primaryButtonColor = Color(0xFFFFD600)
            )
        )
    }
}
