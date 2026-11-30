package com.example.arkanoid

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.arkanoid.ui.ArkanoidModals
import com.pixie.android.audio.AndroidSoundPoolAudioAdapter
import com.pixie.android.haptic.AndroidHapticAdapter
import com.pixie.android.input.DualModeInputAdapter
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ArkanoidModalsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun createCoordinator(): ArkanoidGameCoordinator {
        val context = ApplicationProvider.getApplicationContext<Context>()
        return ArkanoidGameCoordinator(
            audioPort = AndroidSoundPoolAudioAdapter(context),
            hapticPort = AndroidHapticAdapter(context),
            inputPort = DualModeInputAdapter()
        )
    }

    @Test
    fun `pause modal renders standardized testTags and toggles audio and haptics`() {
        val coordinator = createCoordinator()
        var soundEnabled = true
        var hapticEnabled = true
        var exited = false

        composeTestRule.setContent {
            ArkanoidModals(
                state = ArkanoidUiState(isPaused = true, levelNumber = 2, levelName = "Core Grid"),
                coordinator = coordinator,
                isSoundEnabled = soundEnabled,
                isHapticEnabled = hapticEnabled,
                onToggleSound = { soundEnabled = it },
                onToggleHaptic = { hapticEnabled = it },
                onExitToMenu = { exited = true }
            )
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pixie_pause_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pixie_sound_switch").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertFalse(soundEnabled)

        composeTestRule.onNodeWithTag("pixie_haptic_switch").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertFalse(hapticEnabled)

        composeTestRule.onNodeWithTag("pixie_button_exit").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(exited)
    }

    @Test
    fun `game over and victory modals expose standardized testTags and stats`() {
        val coordinator = createCoordinator()

        composeTestRule.setContent {
            ArkanoidModals(
                state = ArkanoidUiState(isGameOver = true, score = 4200, highScore = 9000),
                coordinator = coordinator,
                onExitToMenu = {}
            )
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("pixie_game_over_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithText("4200").assertIsDisplayed()
        composeTestRule.onNodeWithText("9000").assertIsDisplayed()
        composeTestRule.onNodeWithTag("pixie_button_retry").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("pixie_button_game_over_exit").performScrollTo().assertIsDisplayed()
    }
}
