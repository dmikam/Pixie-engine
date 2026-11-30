package com.example.platformer.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp

/**
 * Streamlined horizontal status bar for Landscape mode.
 */
@Composable
fun SuperPixieLandscapeStatusBar(
    state: SuperPixieUiState,
    onExitToMenu: () -> Unit,
    onPause: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .testTag("super_pixie_landscape_status_bar"),
        color = Color(0xCC10141D),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, Color(0x335C94FC))
    ) {
        StatusNavigationRow(state = state, onExitToMenu = onExitToMenu, onPause = onPause)
    }
}

/**
 * Left wing HUD header for Landscape Split-Wings mode.
 */
@Composable
fun SuperPixieLandscapeLeftHeader(
    state: SuperPixieUiState,
    onExitToMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("landscape_left_hud")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onExitToMenu,
                modifier = Modifier
                    .size(28.dp)
                    .testTag("super_pixie_exit_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Exit",
                    tint = Color(0xFFB0BEC5),
                    modifier = Modifier.size(18.dp)
                )
            }
            PixieLivesColumn(lives = state.lives)
        }
        PixieScoreColumn(score = state.score)
        PixieCoinsColumn(coins = state.coins)
    }
}

/**
 * Right wing HUD header for Landscape Split-Wings mode.
 */
@Composable
fun SuperPixieLandscapeRightHeader(
    state: SuperPixieUiState,
    onPause: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("landscape_right_hud")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PixiePowerTierBadge(tier = state.tier, isCarryingCrate = state.isCarryingCrate)
            IconButton(
                onClick = onPause,
                modifier = Modifier
                    .size(28.dp)
                    .testTag("super_pixie_pause_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Pause,
                    contentDescription = "Pause",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        PixieWorldColumn(world = state.world)
        PixieTimeColumn(timeRemaining = state.timeRemaining)
    }
}
