package com.example.platformer.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pixie.android.input.ArcadeActionType
import com.pixie.android.input.ArcadeButtonConfig
import com.pixie.android.input.ArcadeButtonShape
import com.pixie.android.input.DualModeInputAdapter
import com.pixie.android.input.TactileArcadeButton

/**
 * NES Gamepad arcade controls configuration and composable deck builders for Super Pixie.
 * Adheres strictly to AGENTS.md modularity, sub-50-line functions, and test tag guidelines.
 */
object SuperPixieControls {

    private val NesDarkCharcoal = Color(0xFF1E2124)
    private val NesDpadPressed = Color(0xFF3E444A)
    private val NesDpadRim = Color(0xFF5A626A)

    private val NesCrimsonRed = Color(0xFFD32F2F)
    private val NesRedPressed = Color(0xFFFF5252)
    private val NesRedRim = Color(0xFFFF8A80)

    private val NesDarkRed = Color(0xFFB71C1C)
    private val NesDarkRedPressed = Color(0xFFE53935)

    fun createDpadLeftButton(inputAdapter: DualModeInputAdapter): ArcadeButtonConfig {
        return ArcadeButtonConfig(
            id = "dpad_left",
            label = "◀",
            shape = ArcadeButtonShape.ROUNDED_RECT,
            sizeDp = 52.dp,
            widthDp = 52.dp,
            heightDp = 48.dp,
            baseColor = NesDarkCharcoal,
            pressedColor = NesDpadPressed,
            rimColor = NesDpadRim,
            actionType = ArcadeActionType.MOVE_LEFT,
            onPressDown = { inputAdapter.setButtonMoveX(-1f) },
            onPressUp = { if (inputAdapter.moveX < 0f) inputAdapter.setButtonMoveX(0f) }
        )
    }

    fun createDpadRightButton(inputAdapter: DualModeInputAdapter): ArcadeButtonConfig {
        return ArcadeButtonConfig(
            id = "dpad_right",
            label = "▶",
            shape = ArcadeButtonShape.ROUNDED_RECT,
            sizeDp = 52.dp,
            widthDp = 52.dp,
            heightDp = 48.dp,
            baseColor = NesDarkCharcoal,
            pressedColor = NesDpadPressed,
            rimColor = NesDpadRim,
            actionType = ArcadeActionType.MOVE_RIGHT,
            onPressDown = { inputAdapter.setButtonMoveX(1f) },
            onPressUp = { if (inputAdapter.moveX > 0f) inputAdapter.setButtonMoveX(0f) }
        )
    }

    fun createDpadDuckButton(inputAdapter: DualModeInputAdapter): ArcadeButtonConfig {
        return ArcadeButtonConfig(
            id = "dpad_duck",
            label = "▼",
            shape = ArcadeButtonShape.ROUNDED_RECT,
            sizeDp = 52.dp,
            widthDp = 52.dp,
            heightDp = 48.dp,
            baseColor = NesDarkCharcoal,
            pressedColor = NesDpadPressed,
            rimColor = NesDpadRim,
            actionType = ArcadeActionType.DUCK,
            onPressDown = { inputAdapter.setButtonDuck(true) },
            onPressUp = { inputAdapter.setButtonDuck(false) }
        )
    }

    fun createJumpButton(inputAdapter: DualModeInputAdapter): ArcadeButtonConfig {
        return ArcadeButtonConfig(
            id = "button_jump",
            label = "A",
            shape = ArcadeButtonShape.CIRCLE,
            sizeDp = 64.dp,
            baseColor = NesCrimsonRed,
            pressedColor = NesRedPressed,
            rimColor = NesRedRim,
            actionType = ArcadeActionType.JUMP,
            onPressDown = { inputAdapter.setButtonJump(true) },
            onPressUp = { inputAdapter.setButtonJump(false) }
        )
    }

    fun createActionButton(inputAdapter: DualModeInputAdapter): ArcadeButtonConfig {
        return ArcadeButtonConfig(
            id = "button_action",
            label = "B",
            shape = ArcadeButtonShape.CIRCLE,
            sizeDp = 64.dp,
            baseColor = NesDarkRed,
            pressedColor = NesDarkRedPressed,
            rimColor = NesRedRim,
            actionType = ArcadeActionType.ACTION_PRIMARY,
            onPressDown = { inputAdapter.setButtonAction(true) },
            onPressUp = { inputAdapter.setButtonAction(false) }
        )
    }

    fun createPauseButton(onPause: () -> Unit): ArcadeButtonConfig {
        return ArcadeButtonConfig(
            id = "button_pause",
            label = "PAUSE",
            iconVector = Icons.Filled.Pause,
            shape = ArcadeButtonShape.PILL,
            sizeDp = 44.dp,
            widthDp = 62.dp,
            heightDp = 36.dp,
            baseColor = Color(0xFF263238),
            pressedColor = Color(0xFF455A64),
            rimColor = Color(0xFF90A4AE),
            actionType = ArcadeActionType.PAUSE,
            onPressDown = onPause
        )
    }

    fun createFloatingButtons(
        dpadLeft: ArcadeButtonConfig,
        dpadRight: ArcadeButtonConfig,
        dpadDuck: ArcadeButtonConfig,
        actionBtn: ArcadeButtonConfig,
        jumpBtn: ArcadeButtonConfig,
        pauseBtn: ArcadeButtonConfig? = null
    ): List<ArcadeButtonConfig> {
        val list = mutableListOf(
            dpadLeft.copy(id = "fl_dpad_left", floatingOffset = Offset(16f, 440f)),
            dpadRight.copy(id = "fl_dpad_right", floatingOffset = Offset(84f, 440f)),
            dpadDuck.copy(id = "fl_dpad_duck", floatingOffset = Offset(50f, 496f)),
            actionBtn.copy(id = "fl_action", floatingOffset = Offset(218f, 456f)),
            jumpBtn.copy(id = "fl_jump", floatingOffset = Offset(286f, 420f))
        )
        pauseBtn?.let {
            list.add(it.copy(id = "fl_pause", floatingOffset = Offset(154f, 16f)))
        }
        return list
    }
}

// Top-level aliases for direct, fluent accessibility
fun createDpadLeftButton(inputAdapter: DualModeInputAdapter): ArcadeButtonConfig =
    SuperPixieControls.createDpadLeftButton(inputAdapter)

fun createDpadRightButton(inputAdapter: DualModeInputAdapter): ArcadeButtonConfig =
    SuperPixieControls.createDpadRightButton(inputAdapter)

fun createDpadDuckButton(inputAdapter: DualModeInputAdapter): ArcadeButtonConfig =
    SuperPixieControls.createDpadDuckButton(inputAdapter)

fun createJumpButton(inputAdapter: DualModeInputAdapter): ArcadeButtonConfig =
    SuperPixieControls.createJumpButton(inputAdapter)

fun createActionButton(inputAdapter: DualModeInputAdapter): ArcadeButtonConfig =
    SuperPixieControls.createActionButton(inputAdapter)

fun createPauseButton(onPause: () -> Unit): ArcadeButtonConfig =
    SuperPixieControls.createPauseButton(onPause)

fun createFloatingButtons(
    dpadLeft: ArcadeButtonConfig,
    dpadRight: ArcadeButtonConfig,
    dpadDuck: ArcadeButtonConfig,
    actionBtn: ArcadeButtonConfig,
    jumpBtn: ArcadeButtonConfig,
    pauseBtn: ArcadeButtonConfig? = null
): List<ArcadeButtonConfig> = SuperPixieControls.createFloatingButtons(
    dpadLeft, dpadRight, dpadDuck, actionBtn, jumpBtn, pauseBtn
)

/**
 * NES D-Pad cluster layout supporting Left, Right, and Duck/Down buttons.
 */
@Composable
fun SuperPixieDpadCluster(
    dpadLeft: ArcadeButtonConfig,
    dpadRight: ArcadeButtonConfig,
    dpadDuck: ArcadeButtonConfig,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.testTag("dpad_cluster"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TactileArcadeButton(config = dpadLeft, modifier = Modifier.testTag("dpad_left"))
            TactileArcadeButton(config = dpadRight, modifier = Modifier.testTag("dpad_right"))
        }
        TactileArcadeButton(config = dpadDuck, modifier = Modifier.testTag("dpad_duck"))
    }
}

/**
 * Classic angled NES Action/Jump button cluster (B Run/Throw on left, A Jump on right and raised).
 */
@Composable
fun SuperPixieActionCluster(
    actionBtn: ArcadeButtonConfig,
    jumpBtn: ArcadeButtonConfig,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.testTag("action_cluster"),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(bottom = 8.dp)
        ) {
            TactileArcadeButton(config = actionBtn, modifier = Modifier.testTag("button_action"))
            Text(
                text = "B • RUN",
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = Color(0xFFEF9A9A),
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(bottom = 24.dp)
        ) {
            TactileArcadeButton(config = jumpBtn, modifier = Modifier.testTag("button_jump"))
            Text(
                text = "A • JUMP",
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace,
                color = Color(0xFFFFCDD2),
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

/**
 * Left lateral wing pillar for Landscape mode.
 * Houses the Left HUD header (Back, Lives, Score, Coins) and NES D-Pad cluster.
 */
@Composable
fun SuperPixieLandscapeLeftWing(
    state: SuperPixieUiState,
    onExitToMenu: () -> Unit,
    dpadLeft: ArcadeButtonConfig,
    dpadRight: ArcadeButtonConfig,
    dpadDuck: ArcadeButtonConfig,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxHeight()
            .width(136.dp)
            .testTag("super_pixie_landscape_left_wing"),
        color = Color(0xD910141D),
        border = BorderStroke(1.dp, Color(0x3300E5FF))
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(vertical = 8.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            SuperPixieLandscapeLeftHeader(
                state = state,
                onExitToMenu = onExitToMenu
            )
            SuperPixieDpadCluster(
                dpadLeft = dpadLeft,
                dpadRight = dpadRight,
                dpadDuck = dpadDuck
            )
        }
    }
}

/**
 * Right lateral wing pillar for Landscape mode.
 * Houses the Right HUD header (Power/Carry badges, Pause, World, Time) and NES Action/Jump cluster.
 */
@Composable
fun SuperPixieLandscapeRightWing(
    state: SuperPixieUiState,
    onPause: () -> Unit,
    actionBtn: ArcadeButtonConfig,
    jumpBtn: ArcadeButtonConfig,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxHeight()
            .width(150.dp)
            .testTag("super_pixie_landscape_right_wing"),
        color = Color(0xD910141D),
        border = BorderStroke(1.dp, Color(0x3300E5FF))
    ) {
        Column(
            modifier = Modifier
                .fillMaxHeight()
                .padding(vertical = 8.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            SuperPixieLandscapeRightHeader(
                state = state,
                onPause = onPause
            )
            SuperPixieActionCluster(
                actionBtn = actionBtn,
                jumpBtn = jumpBtn
            )
        }
    }
}
