package com.example.arkanoid.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.arkanoid.ArkanoidGameCoordinator
import com.pixie.android.ui.PixieGame
import com.pixie.android.ui.rememberPixieGameSession

/**
 * Arkanoid Game Screen built with [rememberPixieGameSession] and the [PixieGame] fluent builder DSL.
 *
 * Responsively isolates Viewport and HUD across Portrait and Landscape:
 * - Portrait: Docked top HUD above game canvas + docked bottom flex arcade buttons.
 * - Landscape: 0px vertical space wasted! HUD is absorbed into lateral wings so the
 *   playscreen gets 100% of the screen height.
 */
@Composable
fun ArkanoidGameScreen(
    onExitToMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    val session = rememberPixieGameSession(
        engine = { it.engine },
        isGameplayActive = { coord ->
            val current = coord.uiState.value
            !current.isPaused && !current.isGameOver && !current.isVictory
        },
        onPause = { it.togglePause() },
        onExitToMenu = onExitToMenu
    ) { audio, haptic, input ->
        ArkanoidGameCoordinator(
            audioPort = audio,
            hapticPort = haptic,
            inputPort = input
        )
    }
    val coordinator = session.coordinator
    val inputAdapter = session.inputAdapter
    val state by coordinator.uiState.collectAsState()

    val steerLeftBtn = remember { ArkanoidControls.createSteerLeftButton(inputAdapter) }
    val steerRightBtn = remember { ArkanoidControls.createSteerRightButton(inputAdapter) }
    val actionBtn = ArkanoidControls.createActionButton(state, inputAdapter)
    val pauseBtn = remember { ArkanoidControls.createPauseButton(coordinator) }
    val floatingBtns = remember(state.isBallDocked, state.activePowerUp) {
        ArkanoidControls.createFloatingButtons(steerLeftBtn, actionBtn, steerRightBtn)
    }

    PixieGame(coordinator.engine)
        .session(session)
        .onTap { coordinator.onActionTriggered() }
        .onDragDelta { dx, _ -> coordinator.movePaddleByDelta(dx * 0.45f) }
        .onFrameTick { dt -> coordinator.update(dt) }
        .canvasOverlay {
            if (state.isBallDocked && !state.isPaused && !state.isGameOver) {
                ArkanoidServeHintOverlay()
            }
        }
        .portrait(maxWidth = 600.dp) {
            arcadeCabinet(
                topBar = {
                    ArkanoidPortraitStatusBar(
                        state = state,
                        onExitToMenu = onExitToMenu,
                        onPause = { coordinator.togglePause() }
                    )
                },
                buttons = listOf(steerLeftBtn, actionBtn, steerRightBtn, pauseBtn),
                floatingButtons = floatingBtns
            )
        }
        .landscape(maxHeight = 600.dp) {
            splitWings(
                leftWing = {
                    ArkanoidLandscapeLeftWing(
                        state = state,
                        onExitToMenu = onExitToMenu,
                        leftBtn = steerLeftBtn,
                        rightBtn = steerRightBtn
                    )
                },
                rightWing = {
                    ArkanoidLandscapeRightWing(
                        state = state,
                        onPause = { coordinator.togglePause() },
                        actionBtn = actionBtn
                    )
                },
                floatingButtons = floatingBtns
            )
        }
        .overlays {
            ArkanoidModals(
                state = state,
                coordinator = coordinator,
                isSoundEnabled = session.isSoundEnabled,
                isHapticEnabled = session.isHapticEnabled,
                onToggleSound = { session.setSoundEnabled(it) },
                onToggleHaptic = { session.setHapticEnabled(it) },
                onExitToMenu = onExitToMenu
            )
        }
        .Render(modifier = modifier)
}
