package com.example.platformer

import com.example.platformer.entities.PlatformerPlayer
import com.example.platformer.entities.crate.ThrowableCrate
import com.example.platformer.world.CastleInfo
import com.example.platformer.world.FlagpoleInfo
import com.example.platformer.world.PlatformerVictorySequence
import com.example.platformer.world.VictoryPhase
import com.example.platformer.world.VictoryScoreSummary
import com.pixie.engine.core.math.RectF
import com.pixie.engine.core.math.Vec2
import com.pixie.engine.core.platformer.PlayerFacing
import com.pixie.engine.core.ports.AudioEvent
import com.pixie.engine.core.ports.AudioPort
import com.pixie.engine.core.ports.HapticFeedbackType
import com.pixie.engine.core.ports.HapticPort
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlatformerVictorySequenceTest {

    private class RecordingAudioPort : AudioPort {
        val playedEvents = mutableListOf<AudioEvent>()
        override var isMuted: Boolean = false
        override fun playSound(event: AudioEvent) {
            playedEvents.add(event)
        }
    }

    private class RecordingHapticPort : HapticPort {
        val triggeredTypes = mutableListOf<HapticFeedbackType>()
        override var isEnabled: Boolean = true
        override fun trigger(type: HapticFeedbackType) {
            triggeredTypes.add(type)
        }
    }

    private fun createTestFlagpole(
        poleX: Float = 2400f,
        topBallY: Float = 48f,
        baseGroundY: Float = 208f
    ): FlagpoleInfo {
        return FlagpoleInfo(
            col = (poleX / 16f).toInt(),
            topRow = (topBallY / 16f).toInt(),
            bottomRow = ((baseGroundY / 16f) - 1).toInt(),
            topBallY = topBallY,
            baseGroundY = baseGroundY,
            poleBounds = RectF.fromTopLeft(poleX + 4f, topBallY, 8f, baseGroundY - topBallY)
        )
    }

    private fun createTestCastle(entranceX: Float = 2500f, entranceY: Float = 192f): CastleInfo {
        return CastleInfo(
            minCol = 155,
            maxCol = 162,
            minRow = 8,
            maxRow = 12,
            bounds = RectF.fromTopLeft(entranceX - 40f, 128f, 80f, 80f),
            entrancePosition = Vec2(entranceX, entranceY)
        )
    }

    @Test
    fun testCheckFlagpoleContactReturnsTrueOnOverlap() {
        val sequence = PlatformerVictorySequence()
        val flagpole = createTestFlagpole(poleX = 100f, topBallY = 48f, baseGroundY = 208f)

        // Player overlapping flagpole bounds (pole is 104f to 112f, top 48f to 208f)
        val playerInside = PlatformerPlayer(position = Vec2(100f, 80f))
        assertTrue(sequence.checkFlagpoleContact(playerInside, flagpole))

        // Player far away
        val playerFar = PlatformerPlayer(position = Vec2(50f, 80f))
        assertFalse(sequence.checkFlagpoleContact(playerFar, flagpole))

        // Defeated player should not contact
        playerInside.defeat()
        assertFalse(sequence.checkFlagpoleContact(playerInside, flagpole))
    }

    @Test
    fun testTriggerVictoryLocksInputFreezesTimerAndPlaysStageClearAudio() {
        val audio = RecordingAudioPort()
        val haptic = RecordingHapticPort()
        val sequence = PlatformerVictorySequence()
            .withAudioPort(audio)
            .withHapticPort(haptic)

        val flagpole = createTestFlagpole(poleX = 100f, topBallY = 48f, baseGroundY = 208f)
        val castle = createTestCastle(entranceX = 200f)
        val player = PlatformerPlayer(position = Vec2(102f, 60f)) // High touch: ~5000 pts

        var slideStartedScore: Long = 0L
        sequence.onSlideStarted { score -> slideStartedScore = score }

        val triggered = sequence.triggerVictory(player, flagpole, castle, remainingTimeSeconds = 300)

        assertTrue(triggered)
        assertTrue(sequence.isActive)
        assertTrue(sequence.isInputLocked)
        assertTrue(sequence.isTimerFrozen)
        assertEquals(VictoryPhase.FLAG_SLIDE, sequence.phase)

        // Audio and haptics triggered
        assertTrue(audio.playedEvents.contains(AudioEvent.STAGE_CLEAR))
        assertTrue(haptic.triggeredTypes.contains(HapticFeedbackType.PULSE))

        // Score calculated: top height gives 5000 pts, 300s * 50 pts/s = 15000 pts
        assertEquals(5000L, sequence.flagpoleScore)
        assertEquals(5000L, slideStartedScore)
        assertEquals(15000L, sequence.timeBonusScore)
        assertEquals(20000L, sequence.totalScore)
        assertNotNull(sequence.scoreSummary)
    }

    @Test
    fun testTriggerVictoryDropsCarriedCrate() {
        val sequence = PlatformerVictorySequence()
        val flagpole = createTestFlagpole(poleX = 100f)
        val player = PlatformerPlayer(position = Vec2(102f, 80f))
        val crate = ThrowableCrate(position = Vec2(100f, 70f))

        player.pickUpCrate(crate)
        assertTrue(player.isCarrying)

        sequence.triggerVictory(player, flagpole, null, remainingTimeSeconds = 0)

        assertFalse("Player must drop carried crate upon grabbing flagpole", player.isCarrying)
        assertNull(player.carriedObject)
    }

    @Test
    fun testFlagSlideMovesPlayerAndFlagDownToGround() {
        val sequence = PlatformerVictorySequence(slideSpeed = 100f)
        val flagpole = createTestFlagpole(poleX = 100f, topBallY = 50f, baseGroundY = 200f)
        val player = PlatformerPlayer(position = Vec2(102f, 60f)) // size 16x16, ground Y = 200 - 16 = 184f

        var slideCompleted = false
        sequence.onSlideComplete { slideCompleted = true }

        sequence.triggerVictory(player, flagpole, null)
        assertEquals(VictoryPhase.FLAG_SLIDE, sequence.phase)

        // Tick 0.5s: moves 50px downward from 60f -> 110f
        sequence.update(0.5f, player, flagpole, null)
        assertEquals(110f, player.position.y, 0.001f)
        assertEquals(VictoryPhase.FLAG_SLIDE, sequence.phase)
        assertFalse(slideCompleted)

        // Tick 1.0s: moves down past 184f -> clamped at ground 184f, transitions to DISMOUNT_PAUSE
        sequence.update(1.0f, player, flagpole, null)
        assertEquals(184f, player.position.y, 0.001f)
        assertTrue("Slide complete listener should fire", slideCompleted)
        assertEquals(VictoryPhase.DISMOUNT_PAUSE, sequence.phase)
    }

    @Test
    fun testDismountPhaseFlipsPlayerRightAndTransitionsToWalk() {
        val sequence = PlatformerVictorySequence(dismountDuration = 0.2f)
        val flagpole = createTestFlagpole(poleX = 100f, topBallY = 50f, baseGroundY = 200f)
        val player = PlatformerPlayer(position = Vec2(100f, 184f))

        sequence.triggerVictory(player, flagpole, null)
        // Advance into DISMOUNT_PAUSE
        sequence.update(2.0f, player, flagpole, null)
        assertEquals(VictoryPhase.DISMOUNT_PAUSE, sequence.phase)

        // Player flipped to right of flagpole
        assertTrue(player.position.x > flagpole.poleBounds.right)
        assertEquals(PlayerFacing.RIGHT, player.physics.facing)

        // Tick remaining dismount duration (0.25s > 0.2f)
        sequence.update(0.25f, player, flagpole, null)
        assertEquals(VictoryPhase.WALK_TO_CASTLE, sequence.phase)
    }

    @Test
    fun testWalkToCastleMovesPlayerIntoDoorwayAndCompletesVictory() {
        val sequence = PlatformerVictorySequence(
            slideSpeed = 200f,
            walkSpeed = 50f,
            dismountDuration = 0.1f,
            castleFadeDuration = 0.2f
        )
        val flagpole = createTestFlagpole(poleX = 100f, topBallY = 50f, baseGroundY = 200f)
        val castle = createTestCastle(entranceX = 150f)
        val player = PlatformerPlayer(position = Vec2(100f, 184f))

        var castleEnteredNotified = false
        var victoryCompletedSummary: VictoryScoreSummary? = null

        sequence.onCastleEntered { castleEnteredNotified = true }
        sequence.onVictoryCompleted { summary -> victoryCompletedSummary = summary }

        // Trigger and slide down
        sequence.triggerVictory(player, flagpole, castle, remainingTimeSeconds = 120)
        sequence.update(1.0f, player, flagpole, castle) // Finishes slide
        assertEquals(VictoryPhase.DISMOUNT_PAUSE, sequence.phase)

        sequence.update(0.15f, player, flagpole, castle) // Finishes dismount
        assertEquals(VictoryPhase.WALK_TO_CASTLE, sequence.phase)

        // Walking: from ~114f towards 150f. Need ~36px / 50px/s = ~0.72s
        sequence.update(0.8f, player, flagpole, castle)
        assertTrue("Player entered castle entrance", castleEnteredNotified)
        assertFalse("Player becomes invisible inside castle archway", player.isVisible)
        assertEquals(VictoryPhase.CASTLE_ENTERED, sequence.phase)

        // Fade duration (0.2s)
        sequence.update(0.25f, player, flagpole, castle)
        assertEquals(VictoryPhase.COMPLETED, sequence.phase)
        assertTrue(sequence.isCompleted)
        assertFalse(sequence.isActive)
        assertNotNull(victoryCompletedSummary)
        assertEquals(120, victoryCompletedSummary?.remainingTimeSeconds)
    }

    @Test
    fun testResetRestoresInitialState() {
        val sequence = PlatformerVictorySequence()
        val flagpole = createTestFlagpole(poleX = 100f)
        val player = PlatformerPlayer(position = Vec2(100f, 60f))

        sequence.triggerVictory(player, flagpole, null, remainingTimeSeconds = 50)
        assertTrue(sequence.isActive)

        sequence.reset()
        assertEquals(VictoryPhase.INACTIVE, sequence.phase)
        assertFalse(sequence.isActive)
        assertFalse(sequence.isInputLocked)
        assertFalse(sequence.isTimerFrozen)
        assertNull(sequence.scoreSummary)
        assertEquals(0L, sequence.totalScore)
    }
}
