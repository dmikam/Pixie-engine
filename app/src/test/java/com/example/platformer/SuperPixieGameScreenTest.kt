package com.example.platformer

import com.example.platformer.ui.SuperPixieControls
import com.example.platformer.ui.createActionButton
import com.example.platformer.ui.createDpadDuckButton
import com.example.platformer.ui.createDpadLeftButton
import com.example.platformer.ui.createDpadRightButton
import com.example.platformer.ui.createFloatingButtons
import com.example.platformer.ui.createJumpButton
import com.example.platformer.ui.createPauseButton
import com.pixie.android.input.DualModeInputAdapter
import com.pixie.engine.core.ports.AudioEvent
import com.pixie.engine.core.ports.AudioPort
import com.pixie.engine.core.ports.HapticFeedbackType
import com.pixie.engine.core.ports.HapticPort
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SuperPixieGameScreenTest {

    private class TestAudioPort : AudioPort {
        val playedEvents = mutableListOf<AudioEvent>()
        override var isMuted: Boolean = false
        override fun playSound(event: AudioEvent) {
            playedEvents.add(event)
        }
    }

    private class TestHapticPort : HapticPort {
        val triggeredTypes = mutableListOf<HapticFeedbackType>()
        override var isEnabled: Boolean = true
        override fun trigger(type: HapticFeedbackType) {
            triggeredTypes.add(type)
        }
    }

    @Test
    fun `coordinator initializes with authentic World 1-1 default state`() {
        val audio = TestAudioPort()
        val haptic = TestHapticPort()
        val input = DualModeInputAdapter()

        val coordinator = SuperPixieGameCoordinator(
            audioPort = audio,
            hapticPort = haptic,
            inputPort = input
        )

        val state = coordinator.uiState.value
        assertEquals(3, state.lives)
        assertEquals(400, state.timeRemaining)
        assertEquals(0L, state.score)
        assertEquals(0, state.coins)
        assertEquals("1-1", state.world)
        assertFalse(state.isPaused)
        assertFalse(state.isGameOver)
        assertFalse(state.isVictory)
        assertFalse(state.isCarryingCrate)
    }

    @Test
    fun `coordinator togglePause toggles pause state and reflects in uiState`() {
        val audio = TestAudioPort()
        val haptic = TestHapticPort()
        val input = DualModeInputAdapter()

        val coordinator = SuperPixieGameCoordinator(
            audioPort = audio,
            hapticPort = haptic,
            inputPort = input
        )

        assertFalse(coordinator.isPaused)
        assertFalse(coordinator.uiState.value.isPaused)

        coordinator.togglePause()
        assertTrue(coordinator.isPaused)
        assertTrue(coordinator.uiState.value.isPaused)

        coordinator.togglePause()
        assertFalse(coordinator.isPaused)
        assertFalse(coordinator.uiState.value.isPaused)
    }

    @Test
    fun `controls creation integrates with dual mode input adapter for game screen`() {
        val input = DualModeInputAdapter()
        val dpadLeft = createDpadLeftButton(input)
        val dpadRight = createDpadRightButton(input)
        val dpadDuck = createDpadDuckButton(input)
        val actionBtn = createActionButton(input)
        val jumpBtn = createJumpButton(input)
        val pauseBtn = createPauseButton({})
        val floating = createFloatingButtons(dpadLeft, dpadRight, dpadDuck, actionBtn, jumpBtn, pauseBtn)

        assertNotNull(dpadLeft)
        assertNotNull(dpadRight)
        assertNotNull(dpadDuck)
        assertNotNull(actionBtn)
        assertNotNull(jumpBtn)
        assertNotNull(pauseBtn)
        assertEquals(6, floating.size)
    }

    @Test
    fun `coordinator toggleSound updates audioPort mute state and uiState`() {
        val audio = TestAudioPort()
        val haptic = TestHapticPort()
        val input = DualModeInputAdapter()

        val coordinator = SuperPixieGameCoordinator(
            audioPort = audio,
            hapticPort = haptic,
            inputPort = input
        )

        assertTrue(coordinator.isSoundEnabled)
        assertTrue(coordinator.uiState.value.isSoundEnabled)
        assertFalse(audio.isMuted)

        coordinator.toggleSound(false)
        assertFalse(coordinator.isSoundEnabled)
        assertFalse(coordinator.uiState.value.isSoundEnabled)
        assertTrue(audio.isMuted)

        coordinator.toggleSound()
        assertTrue(coordinator.isSoundEnabled)
        assertTrue(coordinator.uiState.value.isSoundEnabled)
        assertFalse(audio.isMuted)
        assertTrue(audio.playedEvents.contains(AudioEvent.BUTTON_CLICK))
    }

    @Test
    fun `coordinator toggleHaptic updates hapticPort enabled state and uiState`() {
        val audio = TestAudioPort()
        val haptic = TestHapticPort()
        val input = DualModeInputAdapter()

        val coordinator = SuperPixieGameCoordinator(
            audioPort = audio,
            hapticPort = haptic,
            inputPort = input
        )

        assertTrue(coordinator.isHapticEnabled)
        assertTrue(coordinator.uiState.value.isHapticEnabled)
        assertTrue(haptic.isEnabled)

        coordinator.toggleHaptic(false)
        assertFalse(coordinator.isHapticEnabled)
        assertFalse(coordinator.uiState.value.isHapticEnabled)
        assertFalse(haptic.isEnabled)

        coordinator.toggleHaptic()
        assertTrue(coordinator.isHapticEnabled)
        assertTrue(coordinator.uiState.value.isHapticEnabled)
        assertTrue(haptic.isEnabled)
        assertTrue(haptic.triggeredTypes.contains(HapticFeedbackType.LIGHT))
    }
}
