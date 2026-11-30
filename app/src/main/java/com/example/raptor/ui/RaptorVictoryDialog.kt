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
import com.pixie.android.ui.PixieStatItem
import com.pixie.android.ui.PixieVictoryDialog

private val RaptorVictoryPalette = PixieDialogPalette.VictoryDefault.copy(
    containerColor = Color(0xFF101B17),
    panelColor = Color(0xFF09120F)
)

private val RaptorVictoryTags = PixieDialogTags(
    victoryNextButton = "next_mission_button"
)

/**
 * Victory Dialog when a Raptor level/sector is accomplished, powered by [PixieVictoryDialog].
 */
@Composable
fun RaptorVictoryDialog(
    score: Long,
    levelName: String,
    hasNextLevel: Boolean,
    onNextLevel: () -> Unit,
    onGoToHangar: () -> Unit,
    onRestart: () -> Unit,
    onExit: () -> Unit
) {
    PixieVictoryDialog(
        title = "MISSION ACCOMPLISHED!",
        subtitle = "$levelName Cleared",
        stats = listOf(
            PixieStatItem("MISSION SCORE", "$score", valueColor = Color(0xFF00E5FF), isHighlighted = true)
        ),
        hasNextLevel = hasNextLevel,
        onNextLevel = onNextLevel,
        onRestart = onRestart,
        onExitToMenu = onExit,
        nextLevelLabel = "NEXT CAMPAIGN SECTOR",
        replayLabel = "REPLAY SECTOR",
        exitLabel = "RETURN TO ARCADE HUB",
        palette = RaptorVictoryPalette,
        tags = RaptorVictoryTags,
        topActionSlot = {
            Button(
                onClick = onGoToHangar,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF9100)),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("victory_hangar_button")
            ) {
                Icon(Icons.Filled.MonetizationOn, contentDescription = null, tint = Color.Black)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "SUPPLY DEPOT & WEAPON SHOP",
                    color = Color.Black,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
        }
    )
}
