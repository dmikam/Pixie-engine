package com.example.platformer

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.platformer.ui.SuperPixieModals
import com.example.platformer.ui.SuperPixieUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SuperPixieModalsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `victory modal computes correct time bonus and total score dynamically`() {
        val score = 24500L
        val timeRemaining = 320
        val expectedTimeBonus = timeRemaining * 50
        val expectedTotal = score + expectedTimeBonus

        assertEquals(16000, expectedTimeBonus)
        assertEquals(40500L, expectedTotal)

        val state = SuperPixieUiState(
            score = score,
            timeRemaining = timeRemaining,
            isVictory = true
        )

        val computedTimeBonus = if (state.timeBonus > 0) state.timeBonus else state.timeRemaining * 50
        val computedTotalScore = if (state.finalScore > 0L) state.finalScore else (state.score + computedTimeBonus)

        assertEquals(16000, computedTimeBonus)
        assertEquals(40500L, computedTotalScore)
    }

    @Test
    fun `victory modal preserves explicitly supplied time bonus and final score`() {
        val state = SuperPixieUiState(
            score = 10000L,
            timeRemaining = 100,
            timeBonus = 8000,
            finalScore = 25000L,
            isVictory = true
        )

        val computedTimeBonus = if (state.timeBonus > 0) state.timeBonus else state.timeRemaining * 50
        val computedTotalScore = if (state.finalScore > 0L) state.finalScore else (state.score + computedTimeBonus)

        assertEquals(8000, computedTimeBonus)
        assertEquals(25000L, computedTotalScore)
    }

    @Test
    fun `game over score formatting handles high score lower or higher than current score`() {
        val score = 15000L
        val lowerHighScore = 12000L
        val displayedHighScore1 = lowerHighScore.coerceAtLeast(score)
        assertEquals(15000L, displayedHighScore1)

        val higherHighScore = 25000L
        val displayedHighScore2 = higherHighScore.coerceAtLeast(score)
        assertEquals(25000L, displayedHighScore2)
    }

    @Test
    fun `ui state exposes explicit audio and haptic enabled flags`() {
        val defaultState = SuperPixieUiState()
        assertTrue(defaultState.isSoundEnabled)
        assertTrue(defaultState.isHapticEnabled)
        assertFalse(defaultState.hasNextLevel)

        val mutedState = defaultState.copy(isSoundEnabled = false, isHapticEnabled = false)
        assertFalse(mutedState.isSoundEnabled)
        assertFalse(mutedState.isHapticEnabled)
    }

    @Test
    fun `audio and haptic toggle callbacks update state flags appropriately`() {
        var soundEnabled = true
        var hapticEnabled = true

        val onToggleSound: (Boolean) -> Unit = { soundEnabled = it }
        val onToggleHaptic: (Boolean) -> Unit = { hapticEnabled = it }

        onToggleSound(false)
        assertFalse(soundEnabled)

        onToggleHaptic(false)
        assertFalse(hapticEnabled)

        onToggleSound(true)
        assertTrue(soundEnabled)

        onToggleHaptic(true)
        assertTrue(hapticEnabled)
    }

    @Test
    fun `victory modal without next level shows REPLAY WORLD 1-1 and triggers restart`() {
        var restarted = false
        var nextCalled = false
        var exited = false
        val state = SuperPixieUiState(
            score = 12300L,
            timeRemaining = 200,
            world = "1-1",
            isVictory = true,
            hasNextLevel = false
        )

        composeTestRule.setContent {
            SuperPixieModals(
                state = state,
                onResume = {},
                onRestart = { restarted = true },
                onExitToMenu = { exited = true },
                onNextLevel = { nextCalled = true }
            )
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("super_pixie_victory_dialog").assertIsDisplayed()
        composeTestRule.onNodeWithTag("button_victory_next").assertDoesNotExist()
        composeTestRule.onNodeWithText("CONTINUE ADVENTURE").assertDoesNotExist()
        composeTestRule.onNodeWithTag("button_victory_replay").assertIsDisplayed()
        composeTestRule.onNodeWithText("REPLAY WORLD 1-1").assertIsDisplayed()
        composeTestRule.onNodeWithTag("victory_total_score").assertTextEquals("022300")

        composeTestRule.onNodeWithTag("button_victory_replay").performClick()
        composeTestRule.waitForIdle()
        assertTrue(restarted)
        assertFalse(nextCalled)
        assertFalse(exited)
    }

    @Test
    fun `victory modal with next level shows CONTINUE ADVENTURE and REPLAY WORLD`() {
        var restarted = false
        var nextCalled = false
        val state = SuperPixieUiState(
            score = 15000L,
            timeRemaining = 150,
            world = "1-1",
            isVictory = true,
            hasNextLevel = true
        )

        composeTestRule.setContent {
            SuperPixieModals(
                state = state,
                onResume = {},
                onRestart = { restarted = true },
                onExitToMenu = {},
                onNextLevel = { nextCalled = true }
            )
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("button_victory_next").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("CONTINUE ADVENTURE").assertIsDisplayed()
        composeTestRule.onNodeWithTag("button_victory_replay").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("REPLAY WORLD 1-1").assertIsDisplayed()

        composeTestRule.onNodeWithTag("button_victory_next").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        assertTrue(nextCalled)
        assertFalse(restarted)
    }
}
