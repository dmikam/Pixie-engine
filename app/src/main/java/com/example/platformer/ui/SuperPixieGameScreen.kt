package com.example.platformer.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.platformer.SuperPixieGameCoordinator
import com.pixie.android.ui.PixieGame
import com.pixie.android.ui.rememberPixieGameSession

/**
 * Super Pixie NES Platformer Game Screen built with [rememberPixieGameSession]
 * and the [PixieGame] fluent builder DSL.
 *
 * Responsively isolates Viewport and HUD across Portrait and Landscape:
 * - Portrait: Docked 5-column NES status bar + letterboxed canvas + NES gamepad deck.
 * - Landscape: 0px vertical space wasted! Status & D-Pad/Action buttons flank
 *   the center viewport in dedicated lateral wings.
 */
@Composable
fun SuperPixieGameScreen(
    onExitToMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    val session = rememberPixieGameSession(
        engine = { it.engine },
        isGameplayActive = { !it.isPaused && !it.isGameOver && !it.isVictory },
        onPause = { it.togglePause() },
        onExitToMenu = onExitToMenu
    ) { audio, haptic, input ->
        SuperPixieGameCoordinator(
            audioPort = audio,
            hapticPort = haptic,
            inputPort = input
        )
    }
    val coordinator = session.coordinator
    val inputAdapter = session.inputAdapter
    val state by coordinator.uiState.collectAsState()

    val dpadLeft = remember { createDpadLeftButton(inputAdapter) }
    val dpadRight = remember { createDpadRightButton(inputAdapter) }
    val dpadDuck = remember { createDpadDuckButton(inputAdapter) }
    val actionBtn = remember { createActionButton(inputAdapter) }
    val jumpBtn = remember { createJumpButton(inputAdapter) }
    val pauseBtn = remember { createPauseButton { coordinator.togglePause() } }
    val floatingBtns = remember {
        createFloatingButtons(dpadLeft, dpadRight, dpadDuck, actionBtn, jumpBtn, pauseBtn)
    }

    PixieGame(coordinator.engine)
        .session(session)
        .onFrameTick { dt -> coordinator.update(dt) }
        .portrait(maxWidth = 600.dp) {
            arcadeCabinet(
                topBar = {
                    SuperPixiePortraitStatusBar(
                        state = state,
                        onExitToMenu = onExitToMenu,
                        onPause = { coordinator.togglePause() }
                    )
                },
                buttons = listOf(dpadLeft, dpadRight, dpadDuck, actionBtn, jumpBtn, pauseBtn),
                floatingButtons = floatingBtns
            )
        }
        .landscape(maxHeight = 600.dp) {
            splitWings(
                leftWing = {
                    SuperPixieLandscapeLeftWing(
                        state = state,
                        onExitToMenu = onExitToMenu,
                        dpadLeft = dpadLeft,
                        dpadRight = dpadRight,
                        dpadDuck = dpadDuck
                    )
                },
                rightWing = {
                    SuperPixieLandscapeRightWing(
                        state = state,
                        onPause = { coordinator.togglePause() },
                        actionBtn = actionBtn,
                        jumpBtn = jumpBtn
                    )
                },
                floatingButtons = floatingBtns
            )
        }
        .overlays {
            SuperPixieModals(
                state = state,
                onResume = { coordinator.togglePause() },
                onRestart = { coordinator.restartGame() },
                onExitToMenu = onExitToMenu,
                isSoundEnabled = session.isSoundEnabled,
                isHapticEnabled = session.isHapticEnabled,
                onToggleSound = { enabled ->
                    session.setSoundEnabled(enabled, playFeedback = false)
                    coordinator.toggleSound(enabled)
                },
                onToggleHaptic = { enabled ->
                    session.setHapticEnabled(enabled, playFeedback = false)
                    coordinator.toggleHaptic(enabled)
                },
                onNextLevel = { coordinator.nextLevel() }
            )
        }
        .Render(modifier = modifier)
}
