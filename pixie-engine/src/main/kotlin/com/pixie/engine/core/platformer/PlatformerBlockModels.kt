package com.pixie.engine.core.platformer

import com.pixie.engine.core.math.Vec2

/**
 * Item or reward concealed inside an interactive platformer block.
 */
sealed class BlockContent {
    /** Awards 200 points, 1 coin, and plays the popping coin arc animation. */
    data object Coin : BlockContent()

    /** Spawns a Super Mushroom rising smoothly out of the top of the block. */
    data object SuperMushroom : BlockContent()

    /** Multi-coin block (e.g. 10-coin brick in SMB). */
    data class MultiCoin(val initialCoins: Int = 10, var remainingCoins: Int = 10) : BlockContent()

    /** Inert block that yields no items upon being struck. */
    data object Empty : BlockContent()
}

/**
 * Result data contract returned when an interactive block is struck from underneath.
 */
sealed class BlockHitResult {
    data object None : BlockHitResult()
    data class QuestionCoin(val col: Int, val row: Int, val points: Long = 200L, val coins: Int = 1) : BlockHitResult()
    data class QuestionMushroom(val col: Int, val row: Int) : BlockHitResult()
    data class BrickBumped(val col: Int, val row: Int) : BlockHitResult()
    data class BrickShattered(val col: Int, val row: Int) : BlockHitResult()
    data class GenericBump(val col: Int, val row: Int) : BlockHitResult()
}

/**
 * Visual popping coin emerging from a bonked block.
 *
 * Launches upward along a parabolic arc with initial velocity -180f and gravity 675f,
 * achieving an authentic 24-pixel vertical crest before descending and despawning in ~0.53s.
 */
data class PoppingCoin(
    val id: String,
    var position: Vec2,
    val startY: Float,
    var velocityY: Float = -180f,
    val gravity: Float = 675f,
    var timeElapsed: Float = 0f,
    var isFinished: Boolean = false,
    val pointsAwarded: Long = 200L
) {
    var animFrame: Int = 0

    fun update(dt: Float): Boolean {
        if (isFinished) return false
        timeElapsed += dt
        val nextVy = velocityY + gravity * dt
        position = Vec2(position.x, position.y + (velocityY + nextVy) * 0.5f * dt)
        velocityY = nextVy
        animFrame = ((timeElapsed / 0.066f).toInt()) % 4

        if (velocityY > 0f && position.y >= startY) {
            isFinished = true
            return false
        }
        return true
    }
}

/**
 * Emerging Super Mushroom rising smoothly from within a struck question block.
 */
data class RisingMushroom(
    val id: String,
    val col: Int,
    val row: Int,
    val startY: Float,
    var currentY: Float,
    val targetY: Float,
    val riseSpeed: Float = 24f,
    var isEmerged: Boolean = false
) {
    val x: Float = col * 16f

    fun update(dt: Float): Boolean {
        if (isEmerged) return false
        currentY -= riseSpeed * dt
        if (currentY <= targetY) {
            currentY = targetY
            isEmerged = true
            return false
        }
        return true
    }
}
