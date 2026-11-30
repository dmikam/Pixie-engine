package com.pixie.android.ui

import com.pixie.engine.core.PixieEngine
import com.pixie.engine.core.ports.AudioEvent
import com.pixie.engine.core.ports.AudioPort
import com.pixie.engine.core.ports.HapticFeedbackType
import com.pixie.engine.core.ports.HapticPort
import com.pixie.engine.core.ports.VirtualResolution
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Unit tests for [PixieSessionPortsState] verifying audio/haptic port synchronization
 * and standard back-navigation pause/exit handling.
 */
class PixieGameSessionTest {

    private class FakeAudioPort : AudioPort {
        override var isMuted: Boolean = false
        val playedEvents = mutableListOf<AudioEvent>()
        override fun playSound(event: AudioEvent) {
            playedEvents.add(event)
        }
    }

    private class FakeHapticPort : HapticPort {
        override var isEnabled: Boolean = true
        val triggeredTypes = mutableListOf<HapticFeedbackType>()
        override fun trigger(type: HapticFeedbackType) {
            triggeredTypes.add(type)
        }
    }

    private lateinit var audio: FakeAudioPort
    private lateinit var haptic: FakeHapticPort
    private lateinit var engine: PixieEngine
    private lateinit var state: PixieSessionPortsState

    @Before
    fun setUp() {
        audio = FakeAudioPort()
        haptic = FakeHapticPort()
        engine = PixieEngine(virtualResolution = VirtualResolution(320, 240))
        state = PixieSessionPortsState(audioPort = audio, hapticPort = haptic, engine = engine)
    }

    @Test
    fun `initial sound and haptic states reflect port defaults`() {
        assertTrue(state.isSoundEnabled)
        assertTrue(state.isHapticEnabled)

        val mutedAudio = FakeAudioPort().apply { isMuted = true }
        val disabledHaptic = FakeHapticPort().apply { isEnabled = false }
        val customState = PixieSessionPortsState(mutedAudio, disabledHaptic, engine)

        assertFalse(customState.isSoundEnabled)
        assertFalse(customState.isHapticEnabled)
    }

    @Test
    fun `toggleSound synchronizes audioPort mute state and optional feedback`() {
        val disabled = state.toggleSound()
        assertFalse(disabled)
        assertFalse(state.isSoundEnabled)
        assertTrue(audio.isMuted)
        assertTrue(audio.playedEvents.isEmpty())

        val enabled = state.toggleSound()
        assertTrue(enabled)
        assertTrue(state.isSoundEnabled)
        assertFalse(audio.isMuted)
        assertEquals(listOf(AudioEvent.BUTTON_CLICK), audio.playedEvents)

        state.setSoundEnabled(false)
        state.setSoundEnabled(true, playFeedback = false)
        assertEquals(1, audio.playedEvents.size)
    }

    @Test
    fun `toggleHaptic synchronizes hapticPort enabled state and optional feedback`() {
        val disabled = state.toggleHaptic()
        assertFalse(disabled)
        assertFalse(state.isHapticEnabled)
        assertFalse(haptic.isEnabled)
        assertTrue(haptic.triggeredTypes.isEmpty())

        val enabled = state.toggleHaptic()
        assertTrue(enabled)
        assertTrue(state.isHapticEnabled)
        assertTrue(haptic.isEnabled)
        assertEquals(listOf(HapticFeedbackType.LIGHT), haptic.triggeredTypes)

        state.setHapticEnabled(false)
        state.setHapticEnabled(true, playFeedback = false)
        assertEquals(1, haptic.triggeredTypes.size)
    }

    @Test
    fun `handleBack pauses active gameplay without exiting`() {
        var pausedCount = 0
        var exitedCount = 0

        state.handleBack(
            isGameplayActive = true,
            onPause = { pausedCount++ },
            onExit = { exitedCount++ }
        )

        assertEquals(1, pausedCount)
        assertEquals(0, exitedCount)
    }

    @Test
    fun `handleBack pauses engine and exits when gameplay is paused or ended`() {
        engine.start()
        var pausedCount = 0
        var exitedCount = 0

        state.handleBack(
            isGameplayActive = false,
            onPause = { pausedCount++ },
            onExit = { exitedCount++ }
        )
        val updatesBeforeTick = engine.loop.totalUpdates
        engine.tick(0.05f)

        assertEquals(0, pausedCount)
        assertEquals(1, exitedCount)
        assertEquals(updatesBeforeTick, engine.loop.totalUpdates)
    }
}
