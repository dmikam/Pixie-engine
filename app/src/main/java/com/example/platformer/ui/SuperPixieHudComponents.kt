package com.example.platformer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pixie.engine.core.platformer.PlayerTier

/**
 * UI State for the Super Pixie NES Platformer.
 * Holds classic status metrics, player tier, carried objects, and session flow flags.
 */
data class SuperPixieUiState(
    val score: Long = 0L,
    val highScore: Long = 0L,
    val coins: Int = 0,
    val world: String = "1-1",
    val timeRemaining: Int = 400,
    val lives: Int = 3,
    val tier: PlayerTier = PlayerTier.SMALL,
    val isCarryingCrate: Boolean = false,
    val isPaused: Boolean = false,
    val isGameOver: Boolean = false,
    val isVictory: Boolean = false,
    val isFlagpoleActive: Boolean = false,
    val isSoundEnabled: Boolean = true,
    val isHapticEnabled: Boolean = true,
    val timeBonus: Int = 0,
    val finalScore: Long = 0L,
    val hasNextLevel: Boolean = false
)

/**
 * Navigation and status row hosting Back Button, 5-Column NES HUD, and Pause Button.
 */
@Composable
internal fun StatusNavigationRow(
    state: SuperPixieUiState,
    onExitToMenu: () -> Unit,
    onPause: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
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
                contentDescription = "Exit to Menu",
                tint = Color(0xFFB0BEC5),
                modifier = Modifier.size(18.dp)
            )
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 6.dp)
        ) {
            SuperPixieNesStatusBarRow(state = state)
        }
        IconButton(
            onClick = onPause,
            modifier = Modifier
                .size(28.dp)
                .testTag("super_pixie_pause_button")
        ) {
            Icon(
                imageVector = Icons.Default.Pause,
                contentDescription = "Pause Game",
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/**
 * Column 1: PIXIE / Score (024500).
 */
@Composable
fun PixieScoreColumn(
    score: Long,
    label: String = "PIXIE",
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.testTag("hud_column_score")
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
        Text(
            text = "%06d".format(score.coerceAtLeast(0L)),
            color = Color(0xFFFFD54F),
            fontSize = 13.sp,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.testTag("hud_score_value")
        )
    }
}

/**
 * Column 2: Coin icon + x04.
 */
@Composable
fun PixieCoinsColumn(
    coins: Int,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        modifier = modifier.testTag("hud_column_coins")
    ) {
        SuperPixieCoinIcon()
        Text(
            text = "x%02d".format(coins.coerceIn(0, 99)),
            color = Color(0xFFFFD700),
            fontSize = 12.sp,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.testTag("hud_coins_value")
        )
    }
}

/**
 * Pixelated 8-bit gold coin visual icon.
 */
@Composable
fun SuperPixieCoinIcon(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(10.dp, 12.dp)
            .background(Color(0xFFFFD700), RoundedCornerShape(2.dp))
            .border(1.dp, Color(0xFFB78103), RoundedCornerShape(2.dp))
            .testTag("hud_coin_icon"),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(2.dp, 6.dp)
                .background(Color(0xFFFFF9C4), RoundedCornerShape(1.dp))
        )
    }
}

/**
 * Column 3: WORLD / 1-1.
 */
@Composable
fun PixieWorldColumn(
    world: String = "1-1",
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.testTag("hud_column_world")
    ) {
        Text(
            text = "WORLD",
            color = Color(0xFFCFD8DC),
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
        Text(
            text = world,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.testTag("hud_world_value")
        )
    }
}

/**
 * Column 4: TIME / countdown (342).
 * Turns urgency red when <= 60 seconds.
 */
@Composable
fun PixieTimeColumn(
    timeRemaining: Int,
    modifier: Modifier = Modifier
) {
    val isUrgent = timeRemaining in 1..60
    val timeColor = if (isUrgent) Color(0xFFFF5252) else Color.White
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier.testTag("hud_column_time")
    ) {
        Text(
            text = "TIME",
            color = if (isUrgent) Color(0xFFFF8A80) else Color(0xFFCFD8DC),
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
        Text(
            text = "%03d".format(timeRemaining.coerceAtLeast(0)),
            color = timeColor,
            fontSize = 13.sp,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.testTag("hud_time_value")
        )
    }
}

/**
 * Column 5: Lives count (x3).
 */
@Composable
fun PixieLivesColumn(
    lives: Int,
    modifier: Modifier = Modifier
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        modifier = modifier.testTag("hud_column_lives")
    ) {
        Icon(
            imageVector = Icons.Default.Favorite,
            contentDescription = "Lives",
            tint = Color(0xFFFF1744),
            modifier = Modifier.size(12.dp)
        )
        Text(
            text = "x$lives",
            color = Color(0xFFFFCDD2),
            fontSize = 12.sp,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.testTag("hud_lives_value")
        )
    }
}

/**
 * Power-up badge displaying SUPER tier or CRATE carrying status.
 */
@Composable
fun PixiePowerTierBadge(
    tier: PlayerTier,
    isCarryingCrate: Boolean,
    modifier: Modifier = Modifier
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.testTag("hud_tier_badge")
    ) {
        if (tier.isPoweredUp) {
            Surface(
                shape = RoundedCornerShape(3.dp),
                color = Color(0xFF2E7D32)
            ) {
                Text(
                    text = "SUPER",
                    color = Color(0xFFE8F5E9),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                )
            }
        }
        if (isCarryingCrate) {
            Surface(
                shape = RoundedCornerShape(3.dp),
                color = Color(0xFFE65100)
            ) {
                Text(
                    text = "CRATE",
                    color = Color(0xFFFFF3E0),
                    fontSize = 8.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                )
            }
        }
    }
}
