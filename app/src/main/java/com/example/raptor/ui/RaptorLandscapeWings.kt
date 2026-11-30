package com.example.raptor.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pixie.android.input.ArcadeButtonConfig
import com.pixie.android.input.ArcadeWingPillar
import com.pixie.android.input.TactileArcadeButton

/**
 * Left Lateral Wing in Landscape mode:
 * Houses Back button, Difficulty chip, Sector progress, Shield/Hull gauges, Auto-Fire, and Weapon switch.
 */
@Composable
fun RaptorLandscapeLeftWing(
    uiState: RaptorCombatUiState,
    onBackClick: () -> Unit,
    autoFireBtn: ArcadeButtonConfig,
    weaponBtn: ArcadeButtonConfig? = null,
    modifier: Modifier = Modifier
) {
    val buttonList = buildList {
        add(autoFireBtn.copy(widthDp = 108.dp, weight = null))
        weaponBtn?.let { add(it.copy(widthDp = 108.dp, weight = null)) }
    }

    ArcadeWingPillar(
        width = 128.dp,
        title = "SYSTEMS",
        titleColor = Color(0xFF80DEEA),
        borderColor = Color(0x3300E5FF),
        header = {
            RaptorLandscapeLeftHeader(uiState = uiState, onBackClick = onBackClick)
        },
        buttons = buttonList,
        modifier = modifier
    )
}

@Composable
private fun RaptorLandscapeLeftHeader(
    uiState: RaptorCombatUiState,
    onBackClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            RaptorHudBackButton(onClick = onBackClick)
            RaptorDifficultyChip(difficulty = uiState.selectedDifficulty, compact = true)
        }
        RaptorLevelProgress(
            levelName = uiState.levelName,
            distance = uiState.levelDistance,
            targetDistance = uiState.targetDistance,
            barWidth = 108.dp
        )
        RaptorCompactIntegrityRow(shieldHp = uiState.shieldHp, hullHp = uiState.hullHp)
    }
}

/**
 * Right Lateral Wing in Landscape mode:
 * Houses Pause action, Score display, Active Weapon badge, Missiles, and Mega-Bomb.
 */
@Composable
fun RaptorLandscapeRightWing(
    uiState: RaptorCombatUiState,
    missileBtn: ArcadeButtonConfig,
    bombBtn: ArcadeButtonConfig,
    pauseBtn: ArcadeButtonConfig,
    modifier: Modifier = Modifier
) {
    ArcadeWingPillar(
        width = 128.dp,
        title = "TACTICAL",
        titleColor = Color(0xFFFF80AB),
        borderColor = Color(0x33FF4081),
        header = {
            RaptorLandscapeRightHeader(uiState = uiState, pauseBtn = pauseBtn)
        },
        buttons = listOf(
            missileBtn.copy(widthDp = 108.dp, weight = null),
            bombBtn.copy(widthDp = 108.dp, weight = null)
        ),
        modifier = modifier
    )
}

@Composable
private fun RaptorLandscapeRightHeader(
    uiState: RaptorCombatUiState,
    pauseBtn: ArcadeButtonConfig
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 2.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "TACTICAL",
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = Color(0xFFFF80AB)
            )
            TactileArcadeButton(config = pauseBtn)
        }
        RaptorScoreDisplay(
            score = uiState.score,
            horizontalAlignment = Alignment.CenterHorizontally
        )
        RaptorActiveWeaponBadge(
            activeWeaponId = uiState.activeWeaponId,
            weaponTier = uiState.weaponTier
        )
    }
}

/**
 * Full Split Wings Arcade Deck for Landscape mode.
 */
@Composable
fun RaptorSplitWingsDeck(
    uiState: RaptorCombatUiState,
    onBackClick: () -> Unit,
    autoFireBtn: ArcadeButtonConfig,
    missileBtn: ArcadeButtonConfig,
    bombBtn: ArcadeButtonConfig,
    pauseBtn: ArcadeButtonConfig,
    weaponBtn: ArcadeButtonConfig? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        RaptorLandscapeLeftWing(
            uiState = uiState,
            onBackClick = onBackClick,
            autoFireBtn = autoFireBtn,
            weaponBtn = weaponBtn
        )

        Spacer(modifier = Modifier.weight(1f))

        RaptorLandscapeRightWing(
            uiState = uiState,
            missileBtn = missileBtn,
            bombBtn = bombBtn,
            pauseBtn = pauseBtn
        )
    }
}
