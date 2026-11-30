package com.example.platformer.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/**
 * Top Status Bar docked above game canvas in Portrait mode.
 */
@Composable
fun SuperPixiePortraitStatusBar(
    state: SuperPixieUiState,
    onExitToMenu: () -> Unit,
    onPause: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp)
            .testTag("super_pixie_status_bar"),
        color = Color(0xEA10141D),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, Color(0x335C94FC))
    ) {
        Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
            StatusNavigationRow(state = state, onExitToMenu = onExitToMenu, onPause = onPause)
            if (state.tier.isPoweredUp || state.isCarryingCrate) {
                PixiePowerTierBadge(
                    tier = state.tier,
                    isCarryingCrate = state.isCarryingCrate,
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 2.dp)
                )
            }
        }
    }
}

/**
 * The iconic 5-column NES status bar layout:
 * Column 1: PIXIE / Score (024500)
 * Column 2: Coin icon + x04
 * Column 3: WORLD / 1-1
 * Column 4: TIME / 342
 * Column 5: Lives count (x3)
 */
@Composable
fun SuperPixieNesStatusBarRow(
    state: SuperPixieUiState,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("nes_status_bar_row"),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        PixieScoreColumn(score = state.score)
        PixieCoinsColumn(coins = state.coins)
        PixieWorldColumn(world = state.world)
        PixieTimeColumn(timeRemaining = state.timeRemaining)
        PixieLivesColumn(lives = state.lives)
    }
}
