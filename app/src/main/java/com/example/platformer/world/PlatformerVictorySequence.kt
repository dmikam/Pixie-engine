package com.example.platformer.world

import com.example.platformer.entities.PlatformerPlayer
import com.pixie.engine.core.camera.PixieCamera
import com.pixie.engine.core.math.RectF
import com.pixie.engine.core.math.Vec2
import com.pixie.engine.core.platformer.PlayerAnimationState
import com.pixie.engine.core.platformer.PlayerFacing
import com.pixie.engine.core.ports.AudioEvent
import com.pixie.engine.core.ports.AudioPort
import com.pixie.engine.core.ports.HapticFeedbackType
import com.pixie.engine.core.ports.HapticPort
import com.pixie.engine.core.ports.RenderBatchPort

/**
 * Sequential phases of the classic NES flagpole goal and victory routine.
 */
enum class VictoryPhase {
    INACTIVE,
    FLAG_SLIDE,
    DISMOUNT_PAUSE,
    WALK_TO_CASTLE,
    CASTLE_ENTERED,
    COMPLETED
}

/**
 * Score tally breakdown awarded upon completing the stage flagpole sequence.
 */
data class VictoryScoreSummary(
    val touchY: Float,
    val flagpoleScore: Long,
    val remainingTimeSeconds: Int,
    val timeBonusScore: Long,
    val totalScore: Long
)

/**
 * Orchestrator for the authentic NES World 1-1 Flagpole Slide and Victory Sequence.
 *
 * Execution Cycle:
 * 1. [VictoryPhase.FLAG_SLIDE]: Input is locked, stage timer is frozen, score bonus is calculated,
 *    `AudioEvent.STAGE_CLEAR` fanfare plays, and player/flag slide down the pole to the ground.
 * 2. [VictoryPhase.DISMOUNT_PAUSE]: Player flips to the right side of the pole for a brief pause.
 * 3. [VictoryPhase.WALK_TO_CASTLE]: Player automatically marches rightward into the castle entrance.
 * 4. [VictoryPhase.CASTLE_ENTERED]: Player disappears into the castle doorway; brief fanfare settle.
 * 5. [VictoryPhase.COMPLETED]: Signals victory modal presentation with complete score summary.
 */
class PlatformerVictorySequence(
    var slideSpeed: Float = DEFAULT_SLIDE_SPEED,
    var walkSpeed: Float = DEFAULT_WALK_SPEED,
    var dismountDuration: Float = DEFAULT_DISMOUNT_DURATION,
    var castleFadeDuration: Float = DEFAULT_CASTLE_FADE_DURATION,
    var pointsPerSecond: Int = DEFAULT_POINTS_PER_SECOND,
    var audioPort: AudioPort? = null,
    var hapticPort: HapticPort? = null
) {
    var phase: VictoryPhase = VictoryPhase.INACTIVE
        private set

    val isActive: Boolean get() = phase != VictoryPhase.INACTIVE && phase != VictoryPhase.COMPLETED
    val isInputLocked: Boolean get() = phase != VictoryPhase.INACTIVE
    val isTimerFrozen: Boolean get() = phase != VictoryPhase.INACTIVE
    val isCompleted: Boolean get() = phase == VictoryPhase.COMPLETED

    var touchY: Float = 0f
        private set
    var flagpoleScore: Long = 0L
        private set
    var timeBonusScore: Long = 0L
        private set
    var totalScore: Long = 0L
        private set
    var scoreSummary: VictoryScoreSummary? = null
        private set

    var flagPosition: Vec2 = Vec2.ZERO
        private set
    var flagProgress: Float = 0f
        private set

    var dismountTimer: Float = 0f
        private set
    var castleFadeTimer: Float = 0f
        private set

    // Event hooks
    var onSlideStarted: ((flagpoleScore: Long) -> Unit)? = null
    var onSlideComplete: (() -> Unit)? = null
    var onCastleEntered: (() -> Unit)? = null
    var onVictoryCompleted: ((summary: VictoryScoreSummary) -> Unit)? = null
    var onPhaseChanged: ((oldPhase: VictoryPhase, newPhase: VictoryPhase) -> Unit)? = null

    // --- Fluent Builders ---

    fun withSlideSpeed(speed: Float): PlatformerVictorySequence = apply { this.slideSpeed = speed }
    fun withWalkSpeed(speed: Float): PlatformerVictorySequence = apply { this.walkSpeed = speed }
    fun withDismountDuration(duration: Float): PlatformerVictorySequence = apply { this.dismountDuration = duration }
    fun withCastleFadeDuration(duration: Float): PlatformerVictorySequence = apply { this.castleFadeDuration = duration }
    fun withPointsPerSecond(points: Int): PlatformerVictorySequence = apply { this.pointsPerSecond = points }
    fun withAudioPort(port: AudioPort): PlatformerVictorySequence = apply { this.audioPort = port }
    fun withHapticPort(port: HapticPort): PlatformerVictorySequence = apply { this.hapticPort = port }

    fun onSlideStarted(listener: (Long) -> Unit): PlatformerVictorySequence = apply { this.onSlideStarted = listener }
    fun onSlideComplete(listener: () -> Unit): PlatformerVictorySequence = apply { this.onSlideComplete = listener }
    fun onCastleEntered(listener: () -> Unit): PlatformerVictorySequence = apply { this.onCastleEntered = listener }
    fun onVictoryCompleted(listener: (VictoryScoreSummary) -> Unit): PlatformerVictorySequence = apply {
        this.onVictoryCompleted = listener
    }

    // --- Core Operations ---

    /**
     * Determines whether player hitbox intersects the flagpole target bounds.
     */
    fun checkFlagpoleContact(player: PlatformerPlayer, flagpole: FlagpoleInfo): Boolean {
        if (!player.isAlive || player.isDefeated) return false
        return player.bounds.intersects(flagpole.poleBounds)
    }

    /**
     * Initiates the victory sequence upon contact with the flagpole.
     */
    fun triggerVictory(
        player: PlatformerPlayer,
        flagpole: FlagpoleInfo,
        castle: CastleInfo?,
        remainingTimeSeconds: Int = 0
    ): Boolean {
        if (phase != VictoryPhase.INACTIVE || !player.isAlive || player.isDefeated) {
            return false
        }

        // Drop carried crate if player is carrying one
        if (player.isCarrying) {
            player.dropCrate(placeOnGround = false)
        }

        touchY = player.position.y
        flagpoleScore = flagpole.calculateScore(touchY)
        timeBonusScore = (remainingTimeSeconds * pointsPerSecond).toLong().coerceAtLeast(0L)
        totalScore = flagpoleScore + timeBonusScore
        scoreSummary = VictoryScoreSummary(touchY, flagpoleScore, remainingTimeSeconds, timeBonusScore, totalScore)

        alignPlayerToPole(player, flagpole)
        initFlagPosition(flagpole)

        audioPort?.playSound(AudioEvent.STAGE_CLEAR)
        hapticPort?.trigger(HapticFeedbackType.PULSE)

        transitionTo(VictoryPhase.FLAG_SLIDE)
        onSlideStarted?.invoke(flagpoleScore)
        return true
    }

    private fun alignPlayerToPole(player: PlatformerPlayer, flagpole: FlagpoleInfo) {
        val poleX = flagpole.poleBounds.left
        val alignedX = poleX - (player.size.x * 0.4f)
        player.position = Vec2(alignedX, player.position.y)
        player.physics.withPosition(player.position)
        player.physics.withVelocity(0f, 0f)
        player.physics.withFacing(PlayerFacing.RIGHT)
        player.physics.setGrounded(false)
    }

    private fun initFlagPosition(flagpole: FlagpoleInfo) {
        flagPosition = Vec2(flagpole.poleBounds.right, flagpole.topBallY)
        flagProgress = 0f
    }

    /**
     * Ticks the victory sequence state machine forward.
     */
    fun update(
        dt: Float,
        player: PlatformerPlayer,
        flagpole: FlagpoleInfo?,
        castle: CastleInfo?,
        remainingTimeSeconds: Int = 0
    ): VictoryPhase {
        if (phase == VictoryPhase.INACTIVE && flagpole != null && checkFlagpoleContact(player, flagpole)) {
            triggerVictory(player, flagpole, castle, remainingTimeSeconds)
        }

        when (phase) {
            VictoryPhase.INACTIVE, VictoryPhase.COMPLETED -> Unit
            VictoryPhase.FLAG_SLIDE -> flagpole?.let { updateSlidePhase(dt, player, it) }
            VictoryPhase.DISMOUNT_PAUSE -> flagpole?.let { updateDismountPhase(dt, player, it) }
            VictoryPhase.WALK_TO_CASTLE -> updateWalkToCastlePhase(dt, player, castle, flagpole)
            VictoryPhase.CASTLE_ENTERED -> updateCastleEnteredPhase(dt)
        }
        return phase
    }

    private fun updateSlidePhase(dt: Float, player: PlatformerPlayer, flagpole: FlagpoleInfo) {
        val groundY = flagpole.baseGroundY - player.size.y
        val nextY = player.position.y + slideSpeed * dt

        updateFlagSlide(nextY, groundY, flagpole)

        if (nextY >= groundY) {
            val rightSideX = flagpole.poleBounds.right + 2f
            player.position = Vec2(rightSideX, groundY)
            player.physics.withPosition(player.position)
            player.physics.withVelocity(0f, 0f)
            player.physics.withFacing(PlayerFacing.RIGHT)
            player.physics.setGrounded(true)
            hapticPort?.trigger(HapticFeedbackType.TICK)

            dismountTimer = dismountDuration
            transitionTo(VictoryPhase.DISMOUNT_PAUSE)
            onSlideComplete?.invoke()
        } else {
            player.position = Vec2(player.position.x, nextY)
            player.physics.withPosition(player.position)
            player.physics.withVelocity(0f, slideSpeed)
        }
    }

    private fun updateFlagSlide(currentY: Float, groundY: Float, flagpole: FlagpoleInfo) {
        val travelDistance = (groundY - touchY).coerceAtLeast(1f)
        flagProgress = ((currentY - touchY) / travelDistance).coerceIn(0f, 1f)
        val maxFlagY = flagpole.baseGroundY - FLAG_HEIGHT
        val targetFlagY = flagpole.topBallY + ((maxFlagY - flagpole.topBallY) * flagProgress)
        flagPosition = Vec2(flagpole.poleBounds.right, targetFlagY)
    }

    private fun updateDismountPhase(dt: Float, player: PlatformerPlayer, flagpole: FlagpoleInfo) {
        val rightSideX = flagpole.poleBounds.right + 2f
        player.position = Vec2(rightSideX, flagpole.baseGroundY - player.size.y)
        player.physics.withPosition(player.position)
        player.physics.withFacing(PlayerFacing.RIGHT)
        player.physics.setGrounded(true)

        dismountTimer -= dt
        if (dismountTimer <= 0f) {
            transitionTo(VictoryPhase.WALK_TO_CASTLE)
        }
    }

    private fun updateWalkToCastlePhase(
        dt: Float,
        player: PlatformerPlayer,
        castle: CastleInfo?,
        flagpole: FlagpoleInfo?
    ) {
        val targetX = castle?.entrancePosition?.x ?: (flagpole?.poleBounds?.right?.plus(140f) ?: (player.position.x + 140f))
        val nextX = player.position.x + walkSpeed * dt

        player.position = Vec2(nextX, player.position.y)
        player.physics.withPosition(player.position)
        player.physics.withVelocity(walkSpeed, 0f)
        player.physics.withFacing(PlayerFacing.RIGHT)
        player.physics.setGrounded(true)

        if (player.position.x >= targetX) {
            player.position = Vec2(targetX, player.position.y)
            player.physics.withPosition(player.position)
            player.physics.withVelocity(0f, 0f)
            player.isVisible = false // Enters castle archway

            castleFadeTimer = castleFadeDuration
            hapticPort?.trigger(HapticFeedbackType.DOUBLE_PULSE)
            transitionTo(VictoryPhase.CASTLE_ENTERED)
            onCastleEntered?.invoke()
        }
    }

    private fun updateCastleEnteredPhase(dt: Float) {
        castleFadeTimer -= dt
        if (castleFadeTimer <= 0f) {
            transitionTo(VictoryPhase.COMPLETED)
            scoreSummary?.let { onVictoryCompleted?.invoke(it) }
        }
    }

    private fun transitionTo(newPhase: VictoryPhase) {
        val oldPhase = phase
        phase = newPhase
        onPhaseChanged?.invoke(oldPhase, newPhase)
    }

    /**
     * Renders the descending stage goal flag on the flagpole.
     */
    fun renderFlag(batch: RenderBatchPort, camera: PixieCamera, flagpole: FlagpoleInfo?) {
        val pole = flagpole ?: return
        val pos = if (phase == VictoryPhase.INACTIVE) {
            Vec2(pole.poleBounds.right, pole.topBallY)
        } else {
            flagPosition
        }
        val screenPos = camera.worldToScreen(pos)
        // Authentic NES white goal flag with green trim
        batch.drawPixelRect(
            x = screenPos.x,
            y = screenPos.y,
            width = FLAG_WIDTH,
            height = FLAG_HEIGHT,
            color = 0xFFFFFFFF.toInt()
        )
        batch.drawPixelRect(
            x = screenPos.x,
            y = screenPos.y,
            width = 4f,
            height = FLAG_HEIGHT,
            color = 0xFF00E676.toInt()
        )
    }

    /**
     * Resets sequence for level replay.
     */
    fun reset() {
        phase = VictoryPhase.INACTIVE
        touchY = 0f
        flagpoleScore = 0L
        timeBonusScore = 0L
        totalScore = 0L
        scoreSummary = null
        flagProgress = 0f
        flagPosition = Vec2.ZERO
        dismountTimer = 0f
        castleFadeTimer = 0f
    }

    companion object {
        const val DEFAULT_SLIDE_SPEED = 90f
        const val DEFAULT_WALK_SPEED = 55f
        const val DEFAULT_DISMOUNT_DURATION = 0.35f
        const val DEFAULT_CASTLE_FADE_DURATION = 0.6f
        const val DEFAULT_POINTS_PER_SECOND = 50
        const val FLAG_WIDTH = 16f
        const val FLAG_HEIGHT = 16f
    }
}
