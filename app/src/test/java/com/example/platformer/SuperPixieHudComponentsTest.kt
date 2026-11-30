package com.example.platformer

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import com.example.platformer.ui.SuperPixieControls
import com.example.platformer.ui.SuperPixieLandscapeLeftWing
import com.example.platformer.ui.SuperPixieLandscapeRightWing
import com.example.platformer.ui.SuperPixieUiState
import com.pixie.android.input.DualModeInputAdapter
import com.pixie.engine.core.platformer.PlayerTier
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
class SuperPixieHudComponentsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `default SuperPixieUiState adheres to authentic NES World 1-1 rules`() {
        val state = SuperPixieUiState()

        assertEquals(0L, state.score)
        assertEquals(0L, state.highScore)
        assertEquals(0, state.coins)
        assertEquals("1-1", state.world)
        assertEquals(400, state.timeRemaining)
        assertEquals(3, state.lives)
        assertEquals(PlayerTier.SMALL, state.tier)
        assertFalse(state.tier.isPoweredUp)
        assertFalse(state.isCarryingCrate)
        assertFalse(state.isPaused)
        assertFalse(state.isGameOver)
        assertFalse(state.isVictory)
        assertFalse(state.isFlagpoleActive)
        assertEquals(0, state.timeBonus)
        assertEquals(0L, state.finalScore)
    }

    @Test
    fun `copying state with updated metrics reflects accurately`() {
        val initial = SuperPixieUiState()
        val updated = initial.copy(
            score = 24500L,
            coins = 4,
            world = "1-2",
            timeRemaining = 342,
            lives = 5,
            tier = PlayerTier.SUPER,
            isCarryingCrate = true,
            isPaused = true
        )

        assertEquals(24500L, updated.score)
        assertEquals(4, updated.coins)
        assertEquals("1-2", updated.world)
        assertEquals(342, updated.timeRemaining)
        assertEquals(5, updated.lives)
        assertEquals(PlayerTier.SUPER, updated.tier)
        assertTrue(updated.tier.isPoweredUp)
        assertTrue(updated.isCarryingCrate)
        assertTrue(updated.isPaused)
    }

    @Test
    fun `score string formatting produces 6-digit padded string`() {
        val score = 24500L
        val formatted = "%06d".format(score.coerceAtLeast(0L))
        assertEquals("024500", formatted)

        val smallScore = 50L
        assertEquals("000050", "%06d".format(smallScore.coerceAtLeast(0L)))

        val negativeScore = -10L
        assertEquals("000000", "%06d".format(negativeScore.coerceAtLeast(0L)))
    }

    @Test
    fun `coin count string formatting produces 2-digit padded string`() {
        val coins = 4
        val formatted = "x%02d".format(coins.coerceIn(0, 99))
        assertEquals("x04", formatted)

        val maxCoins = 99
        assertEquals("x99", "x%02d".format(maxCoins.coerceIn(0, 99)))

        val overMax = 120
        assertEquals("x99", "x%02d".format(overMax.coerceIn(0, 99)))
    }

    @Test
    fun `time countdown string formatting produces 3-digit padded string`() {
        val timeRemaining = 342
        val formatted = "%03d".format(timeRemaining.coerceAtLeast(0))
        assertEquals("342", formatted)

        val singleDigitTime = 8
        assertEquals("008", "%03d".format(singleDigitTime.coerceAtLeast(0)))

        val zeroTime = 0
        assertEquals("000", "%03d".format(zeroTime.coerceAtLeast(0)))
    }

    @Test
    fun `urgency status activates when time remaining is 60 seconds or less`() {
        val safeTime = 120
        val isSafeUrgent = safeTime in 1..60
        assertFalse(isSafeUrgent)

        val urgentTime = 59
        val isUrgent = urgentTime in 1..60
        assertTrue(isUrgent)

        val criticalTime = 1
        assertTrue(criticalTime in 1..60)

        val zeroTime = 0
        assertFalse(zeroTime in 1..60)
    }

    @Test
    fun `landscape left wing renders HUD metrics, dpad cluster, and exit action`() {
        val input = DualModeInputAdapter()
        var exited = false
        val state = SuperPixieUiState(
            score = 2450L,
            coins = 7,
            lives = 4
        )

        composeTestRule.setContent {
            SuperPixieLandscapeLeftWing(
                state = state,
                onExitToMenu = { exited = true },
                dpadLeft = SuperPixieControls.createDpadLeftButton(input),
                dpadRight = SuperPixieControls.createDpadRightButton(input),
                dpadDuck = SuperPixieControls.createDpadDuckButton(input)
            )
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("landscape_left_hud").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hud_score_value").assertTextEquals("002450")
        composeTestRule.onNodeWithTag("hud_coins_value").assertTextEquals("x07")
        composeTestRule.onNodeWithTag("hud_lives_value").assertTextEquals("x4")
        composeTestRule.onNodeWithTag("dpad_cluster").assertIsDisplayed()

        composeTestRule.onNodeWithTag("super_pixie_exit_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(exited)
    }

    @Test
    fun `landscape right wing renders HUD metrics, action cluster, single pause button, and triggers pause`() {
        val input = DualModeInputAdapter()
        var paused = false
        val state = SuperPixieUiState(
            world = "1-1",
            timeRemaining = 315,
            tier = PlayerTier.SUPER,
            isCarryingCrate = true
        )

        composeTestRule.setContent {
            SuperPixieLandscapeRightWing(
                state = state,
                onPause = { paused = true },
                actionBtn = SuperPixieControls.createActionButton(input),
                jumpBtn = SuperPixieControls.createJumpButton(input)
            )
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("landscape_right_hud").assertIsDisplayed()
        composeTestRule.onNodeWithTag("hud_world_value").assertTextEquals("1-1")
        composeTestRule.onNodeWithTag("hud_time_value").assertTextEquals("315")
        composeTestRule.onNodeWithTag("hud_tier_badge").assertIsDisplayed()
        composeTestRule.onNodeWithTag("action_cluster").assertIsDisplayed()
        composeTestRule.onNodeWithTag("button_pause").assertDoesNotExist()

        composeTestRule.onNodeWithTag("super_pixie_pause_button").performClick()
        composeTestRule.waitForIdle()
        assertTrue(paused)
    }
}
