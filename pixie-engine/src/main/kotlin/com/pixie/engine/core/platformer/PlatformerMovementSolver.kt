package com.pixie.engine.core.platformer

import com.pixie.engine.core.math.Vec2
import kotlin.math.abs

/**
 * Pure NES-style movement, skidding, friction, gravity, and jump-execution math
 * extracted from [PlatformerPhysicsController] to keep controller files modular.
 */
internal object PlatformerMovementSolver {

    fun calculateHorizontalVelocity(controller: PlatformerPhysicsController, dt: Float): Float {
        val input = controller.moveInputX
        return if (abs(input) > PlatformerPhysicsController.INPUT_DEADZONE) {
            val inputSign = if (input > 0f) 1f else -1f
            if (shouldTriggerSkid(controller, inputSign)) {
                applySkidDeceleration(controller, inputSign, dt)
            } else {
                applyNormalAcceleration(controller, inputSign, dt)
            }
        } else {
            applyGroundFriction(controller, dt)
        }
    }

    private fun shouldTriggerSkid(controller: PlatformerPhysicsController, inputSign: Float): Boolean {
        if (!controller.isGrounded) return false
        val movingOpposite = (controller.velocity.x * inputSign) < 0f
        return movingOpposite && abs(controller.velocity.x) >= controller.config.minSkidSpeedThreshold
    }

    private fun applySkidDeceleration(
        controller: PlatformerPhysicsController,
        inputSign: Float,
        dt: Float
    ): Float {
        val wasSkidding = controller.isSkidding
        controller.isSkidding = true
        if (!wasSkidding) controller.onSkidStart?.invoke()

        val skidDecel = controller.config.skidDeceleration * dt
        val currentVx = controller.velocity.x

        return if (currentVx > 0f) {
            val nextVx = currentVx - skidDecel
            if (nextVx <= 0f) endSkid(controller, inputSign) else nextVx
        } else {
            val nextVx = currentVx + skidDecel
            if (nextVx >= 0f) endSkid(controller, inputSign) else nextVx
        }
    }

    private fun endSkid(controller: PlatformerPhysicsController, inputSign: Float): Float {
        val wasSkidding = controller.isSkidding
        controller.isSkidding = false
        if (wasSkidding) controller.onSkidEnd?.invoke()
        controller.facing = if (inputSign > 0f) PlayerFacing.RIGHT else PlayerFacing.LEFT
        return 0f
    }

    private fun applyNormalAcceleration(
        controller: PlatformerPhysicsController,
        inputSign: Float,
        dt: Float
    ): Float {
        if (controller.isSkidding) {
            controller.isSkidding = false
            controller.onSkidEnd?.invoke()
        }

        val config = controller.config
        controller.facing = if (inputSign > 0f) PlayerFacing.RIGHT else PlayerFacing.LEFT
        val targetMaxSpeed = if (controller.runHeld) config.maxRunSpeed else config.maxWalkSpeed
        val baseAccel = if (controller.runHeld) config.runAcceleration else config.walkAcceleration
        val effectiveAccel = if (controller.isGrounded) baseAccel else baseAccel * config.airAccelerationMultiplier

        val currentVx = controller.velocity.x
        return if (inputSign > 0f) {
            when {
                currentVx < targetMaxSpeed -> (currentVx + effectiveAccel * dt).coerceAtMost(targetMaxSpeed)
                currentVx > targetMaxSpeed && controller.isGrounded ->
                    (currentVx - config.groundFriction * dt).coerceAtLeast(targetMaxSpeed)
                else -> currentVx
            }
        } else {
            when {
                currentVx > -targetMaxSpeed -> (currentVx - effectiveAccel * dt).coerceAtLeast(-targetMaxSpeed)
                currentVx < -targetMaxSpeed && controller.isGrounded ->
                    (currentVx + config.groundFriction * dt).coerceAtMost(-targetMaxSpeed)
                else -> currentVx
            }
        }
    }

    private fun applyGroundFriction(controller: PlatformerPhysicsController, dt: Float): Float {
        if (controller.isSkidding) {
            controller.isSkidding = false
            controller.onSkidEnd?.invoke()
        }

        val currentVx = controller.velocity.x
        if (!controller.isGrounded || currentVx == 0f) return currentVx

        val friction = controller.config.groundFriction * dt
        return if (currentVx > 0f) {
            (currentVx - friction).coerceAtLeast(0f)
        } else {
            (currentVx + friction).coerceAtMost(0f)
        }
    }

    fun calculateVerticalVelocity(controller: PlatformerPhysicsController, dt: Float): Float {
        if (controller.isGrounded) return 0f

        val config = controller.config
        val currentVy = controller.velocity.y
        if (currentVy < 0f && !controller.jumpHeld) {
            controller.isJumpCut = true
        }
        if (currentVy >= 0f) {
            controller.isJumpCut = false
        }

        val effectiveGravity = if (currentVy < 0f && (controller.isJumpCut || !controller.jumpHeld)) {
            config.gravity * config.jumpCutGravityMultiplier
        } else {
            config.gravity
        }

        return (currentVy + effectiveGravity * dt).coerceAtMost(config.maxFallSpeed)
    }

    fun checkAndExecuteJump(controller: PlatformerPhysicsController): Boolean {
        val config = controller.config
        val canCoyoteJump = controller.isGrounded ||
            (!controller.hasJumpedThisAirtime && controller.timeSinceGrounded <= config.coyoteTimeDuration)

        if (controller.jumpBufferTimer > 0f && canCoyoteJump) {
            controller.jumpBufferTimer = 0f
            controller.timeSinceGrounded = config.coyoteTimeDuration + 1f
            controller.isGrounded = false
            controller.hasJumpedThisAirtime = true
            controller.isJumpCut = false
            controller.isSkidding = false
            controller.airJumpsRemaining = config.maxAirJumps
            controller.velocity = Vec2(controller.velocity.x, config.jumpImpulse)
            controller.onJump?.invoke()
            return true
        }

        if (controller.jumpBufferTimer > 0f && !controller.isGrounded && controller.airJumpsRemaining > 0) {
            controller.jumpBufferTimer = 0f
            controller.airJumpsRemaining--
            controller.hasJumpedThisAirtime = true
            controller.isJumpCut = false
            controller.isSkidding = false
            val impulse = config.airJumpImpulse ?: config.jumpImpulse
            controller.velocity = Vec2(controller.velocity.x, impulse)
            if (controller.onAirJump != null) {
                controller.onAirJump?.invoke()
            } else {
                controller.onJump?.invoke()
            }
            return true
        }
        return false
    }

    fun resolveAnimationState(controller: PlatformerPhysicsController): PlayerAnimationState {
        if (controller.isCarrying) {
            if (!controller.isGrounded) return PlayerAnimationState.CARRY_JUMP
            if (controller.isDucking) return PlayerAnimationState.DUCK
            return if (abs(controller.velocity.x) <= 1f) {
                PlayerAnimationState.CARRY_IDLE
            } else {
                PlayerAnimationState.CARRY_WALK
            }
        }
        if (!controller.isGrounded) {
            return if (controller.velocity.y < 0f) PlayerAnimationState.JUMP_ASCENT else PlayerAnimationState.FALL
        }
        if (controller.isSkidding) return PlayerAnimationState.SKID
        if (controller.isDucking) return PlayerAnimationState.DUCK

        val maxWalk = controller.config.maxWalkSpeed
        return when {
            abs(controller.velocity.x) <= 1f -> PlayerAnimationState.IDLE
            abs(controller.velocity.x) > maxWalk + 5f || (controller.runHeld && abs(controller.velocity.x) > maxWalk * 0.9f) ->
                PlayerAnimationState.RUN
            else -> PlayerAnimationState.WALK
        }
    }
}
