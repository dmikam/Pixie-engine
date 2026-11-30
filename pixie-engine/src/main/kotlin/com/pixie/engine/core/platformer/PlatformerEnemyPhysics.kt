package com.pixie.engine.core.platformer

import com.pixie.engine.core.math.RectF
import com.pixie.engine.core.math.Vec2
import com.pixie.engine.core.tilemap.CollisionContactSide
import com.pixie.engine.core.tilemap.TilemapChunkLayer
import com.pixie.engine.core.tilemap.TilemapCollisionQuery

/**
 * State lifecycle machine for classic NES platformer enemies (Goombas, Koopas, beetles, etc.).
 */
enum class PlatformerEnemyState {
    /** Autonomous horizontal patrol on the floor, bouncing off walls and ledges. */
    PATROL,

    /** Flattened/squashed from a vertical player stomp; counting down until despawn. */
    STOMPED,

    /** Retracted into an idle, stationary shell waiting to be kicked or picked up. */
    SHELL_STATIONARY,

    /** Fast sliding shell moving across terrain, rebounding off walls and defeating obstacles. */
    SHELL_SLIDING,

    /** Defeated via projectile, star power, or shell hit; upside-down hop falling off-screen. */
    DEFEATED_FALL
}

/**
 * Decoupled 2-axis swept AABB tilemap collision and ground-support solver for [PlatformerEnemy].
 */
internal object PlatformerEnemyPhysics {

    fun updatePhysics(enemy: PlatformerEnemy, dt: Float, layer: TilemapChunkLayer) {
        if (dt <= 0f || !enemy.isAlive ||
            enemy.state == PlatformerEnemyState.STOMPED ||
            enemy.state == PlatformerEnemyState.DEFEATED_FALL
        ) {
            return
        }

        resolveHorizontalMovement(enemy, dt, layer)
        checkLedgeSupport(enemy, layer)
        resolveVerticalMovement(enemy, dt, layer)
        checkStagePit(enemy, layer)
    }

    private fun resolveHorizontalMovement(
        enemy: PlatformerEnemy,
        dt: Float,
        layer: TilemapChunkLayer
    ) {
        val currentVx = when (enemy.state) {
            PlatformerEnemyState.PATROL -> enemy.direction * enemy.patrolSpeed
            PlatformerEnemyState.SHELL_SLIDING -> enemy.direction * enemy.shellSlideSpeed
            else -> 0f
        }
        if (currentVx == 0f) {
            enemy.velocity = Vec2(0f, enemy.velocity.y)
            return
        }

        val targetX = enemy.position.x + currentVx * dt
        val hBox = RectF.fromTopLeft(
            targetX + enemy.hitboxOffsetX,
            enemy.position.y + enemy.hitboxOffsetY,
            enemy.hitboxWidth,
            enemy.hitboxHeight
        )
        val hHits = TilemapCollisionQuery.queryHorizontal(layer, hBox, currentVx)

        if (hHits.isNotEmpty()) {
            val newX = if (currentVx > 0f) {
                hHits.minOf { it.bounds.left } - enemy.hitboxWidth - enemy.hitboxOffsetX
            } else {
                hHits.maxOf { it.bounds.right } - enemy.hitboxOffsetX
            }
            enemy.position = Vec2(newX, enemy.position.y)
            enemy.reverseDirection()
            val firstHit = hHits.first()
            enemy.onWallBounce?.invoke(firstHit.col, firstHit.row)
            return
        }

        applyHorizontalStageBounds(enemy, targetX, layer.cols * layer.tileSize)
    }

    private fun applyHorizontalStageBounds(
        enemy: PlatformerEnemy,
        targetX: Float,
        maxStageX: Float
    ) {
        val minStageX = 0f
        when {
            targetX + enemy.hitboxOffsetX <= minStageX -> {
                enemy.position = Vec2(minStageX - enemy.hitboxOffsetX, enemy.position.y)
                enemy.reverseDirection()
            }
            targetX + enemy.hitboxOffsetX + enemy.hitboxWidth >= maxStageX -> {
                enemy.position = Vec2(maxStageX - enemy.hitboxOffsetX - enemy.hitboxWidth, enemy.position.y)
                enemy.reverseDirection()
            }
            else -> enemy.position = Vec2(targetX, enemy.position.y)
        }
    }

    private fun checkLedgeSupport(enemy: PlatformerEnemy, layer: TilemapChunkLayer) {
        if (enemy.isGrounded) {
            enemy.isGrounded = queryGroundSupport(enemy, layer)
        }
    }

    private fun resolveVerticalMovement(
        enemy: PlatformerEnemy,
        dt: Float,
        layer: TilemapChunkLayer
    ) {
        val newVy = if (!enemy.isGrounded) {
            (enemy.velocity.y + enemy.gravity * dt).coerceAtMost(enemy.maxFallSpeed)
        } else {
            0f
        }
        enemy.velocity = Vec2(enemy.velocity.x, newVy)

        val targetY = enemy.position.y + enemy.velocity.y * dt
        val currentBox = enemy.effectiveHitbox
        val vBox = RectF.fromTopLeft(
            currentBox.left,
            targetY + enemy.hitboxOffsetY,
            enemy.hitboxWidth,
            enemy.hitboxHeight
        )
        val vHits = TilemapCollisionQuery.queryVertical(layer, vBox, enemy.velocity.y, currentBox.bottom)
        val groundHits = vHits.filter { it.side == CollisionContactSide.GROUND }

        if (groundHits.isNotEmpty() && enemy.velocity.y >= 0f) {
            val highestGroundTop = groundHits.minOf { it.bounds.top }
            enemy.position = Vec2(enemy.position.x, highestGroundTop - enemy.hitboxHeight - enemy.hitboxOffsetY)
            enemy.velocity = Vec2(enemy.velocity.x, 0f)
            enemy.isGrounded = true
        } else {
            enemy.position = Vec2(enemy.position.x, targetY)
            if (enemy.velocity.y != 0f) {
                enemy.isGrounded = false
            }
        }
    }

    private fun queryGroundSupport(enemy: PlatformerEnemy, layer: TilemapChunkLayer): Boolean {
        if (layer.cols <= 0 || layer.rows <= 0) return false
        val box = enemy.effectiveHitbox
        val inset = 2f
        val probeBox = RectF.fromTopLeft(
            box.left + inset,
            box.bottom - 0.5f,
            box.width - (inset * 2f),
            2f
        )
        val range = TilemapCollisionQuery.computeGridRange(probeBox, layer.tileSize, layer.cols, layer.rows)
        if (!range.isValid) return false

        var supported = false
        range.forEachCell { col, row ->
            val tile = layer.getTile(col, row) ?: return@forEachCell
            val tileBounds = layer.getTileBounds(col, row)
            if (tile.isSolid && probeBox.intersects(tileBounds)) {
                supported = true
            } else if (tile.isOneWay && probeBox.intersects(tileBounds)) {
                if (box.bottom <= tileBounds.top + TilemapCollisionQuery.ONE_WAY_LEDGE_TOLERANCE) {
                    supported = true
                }
            }
        }
        return supported
    }

    private fun checkStagePit(enemy: PlatformerEnemy, layer: TilemapChunkLayer) {
        val pitY = layer.rows * layer.tileSize + 32f
        if (enemy.position.y > pitY) {
            enemy.isAlive = false
            enemy.isDefeated = true
        }
    }
}
