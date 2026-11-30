package com.example.raptor.ui

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pixie.android.ui.PixieDialogPalette
import com.pixie.android.ui.PixieDialogTags
import com.pixie.android.ui.PixieGameOverDialog
import com.pixie.android.ui.PixieStatItem
import com.pixie.engine.core.context.DifficultyPreset

private val RaptorGameOverPalette = PixieDialogPalette.GameOverDefault.copy(
    containerColor = Color(0xFF1A1215),
    panelColor = Color(0xFF0F0A0C),
    primaryButtonColor = Color(0xFF37474F)
)

private val RaptorGameOverTags = PixieDialogTags(
    gameOverRestartButton = "game_over_retry_button"
)

/**
 * Game Over Dialog when Raptor Interceptor is destroyed, powered by [PixieGameOverDialog].
 */
@Composable
fun RaptorGameOverDialog(
    score: Long,
    levelName: String,
    difficulty: DifficultyPreset,
    onRestart: () -> Unit,
    onGoToHangar: () -> Unit,
    onExit: () -> Unit
) {
    PixieGameOverDialog(
        title = "INTERCEPTOR DESTROYED",
        subtitle = levelName,
        stats = listOf(
            PixieStatItem("FINAL SCORE", "$score", valueColor = Color(0xFFFFD54F), isHighlighted = true),
            PixieStatItem("DIFFICULTY", "${difficulty.name} (${difficulty.difficultyValue})", valueColor = Color(0xFF00E5FF))
        ),
        onRestart = onRestart,
        onExitToMenu = onExit,
        restartLabel = "DEPLOY REPLACEMENT INTERCEPTOR",
        exitLabel = "RETURN TO ARCADE HUB",
        palette = RaptorGameOverPalette,
        tags = RaptorGameOverTags,
        primaryCustomActionSlot = {
            Button(
                onClick = onGoToHangar,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1565C0)),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("game_over_hangar_button")
            ) {
                Icon(Icons.Filled.MonetizationOn, contentDescription = null, tint = Color(0xFFFFD54F))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "RETURN TO BASE HANGAR & SHOP",
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    )
}
