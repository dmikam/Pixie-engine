package com.example.dinorun.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.pixie.android.ui.PixieDialogPalette
import com.pixie.android.ui.PixieDialogTags
import com.pixie.android.ui.PixieGameOverDialog
import com.pixie.android.ui.PixieStatItem

private val DinoGameOverPalette = PixieDialogPalette.GameOverDefault.copy(
    containerColor = Color(0xFF1E1E1E),
    borderColor = Color(0xFFFF5252),
    titleColor = Color(0xFFFF5252),
    subtitleColor = Color(0xFFB0BEC5),
    panelColor = Color(0xFF121212),
    primaryButtonColor = Color(0xFF2E7D32)
)

private val DinoGameOverTags = PixieDialogTags(
    gameOverRestartButton = "game_over_restart_button",
    gameOverExitButton = "game_over_menu_button"
)

@Composable
fun DinoGameOverDialog(
    score: Long,
    distanceMeters: Float,
    colorRecoveryPercent: Int,
    onRestart: () -> Unit,
    onExitToMenu: () -> Unit = {}
) {
    PixieGameOverDialog(
        title = "EXTINCTION!",
        subtitle = "Dino fell in the ash lands",
        stats = listOf(
            PixieStatItem("Distance", "${distanceMeters.toInt()} meters"),
            PixieStatItem("Total Score", "$score pts", isHighlighted = true),
            PixieStatItem("Color Recovered", "$colorRecoveryPercent%", valueColor = Color(0xFF80DEEA))
        ),
        onRestart = onRestart,
        onExitToMenu = onExitToMenu,
        restartLabel = "RUN AGAIN",
        exitLabel = "MAIN MENU",
        palette = DinoGameOverPalette,
        tags = DinoGameOverTags
    )
}
