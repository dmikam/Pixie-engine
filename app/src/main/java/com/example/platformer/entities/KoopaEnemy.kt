package com.example.platformer.entities

import com.pixie.engine.core.camera.PixieCamera
import com.pixie.engine.core.context.GameContext
import com.pixie.engine.core.entity.PixieObject
import com.pixie.engine.core.math.Vec2
import com.pixie.engine.core.platformer.InteractiveBlockController
import com.pixie.engine.core.platformer.PlatformerEnemy
import com.pixie.engine.core.platformer.PlatformerEnemyState
import com.pixie.engine.core.ports.RenderBatchPort
import com.pixie.engine.core.sprite.PixelSprite
import com.pixie.engine.core.tilemap.TileType
import com.pixie.engine.core.tilemap.TilemapChunkLayer

/**
 * Authentic NES Koopa Troopa turtle entity.
 *
 * Implements classic platformer mechanics:
 * - 2-frame walking turtle animation (16x24 pixel sprites).
 * - First stomp: retracts into stationary shell (16x16, halts movement, harmless).
 * - Lateral kick: kicked into high-speed sliding shell (speed = 180f, awards 400 pts).
 * - Sliding shell rebounds off solid walls, shatters BRICK blocks, and defeats enemies.
 * - Second stomp: halts sliding shell back into stationary idle.
 * - Fluent, chainable builders conforming to AGENTS.md.
 */
open class KoopaEnemy(
    id: String = "koopa_${System.nanoTime()}",
    position: Vec2 = Vec2.ZERO,
    direction: Float = -1f,
    patrolSpeed: Float = DEFAULT_PATROL_SPEED,
    shellSlideSpeed: Float = DEFAULT_SHELL_SLIDE_SPEED,
    gravity: Float = DEFAULT_GRAVITY,
    maxFallSpeed: Float = DEFAULT_MAX_FALL_SPEED,
    stompedDuration: Float = DEFAULT_STOMPED_DURATION,
    tilemap: TilemapChunkLayer? = null,
    var blockController: InteractiveBlockController? = null,
    initialClasses: Set<String> = emptySet()
) : PlatformerEnemy(
    id = id,
    position = position,
    size = Vec2(WALK_WIDTH, WALK_HEIGHT),
    initialHealth = 1f,
    scoreAward = DEFAULT_SCORE_AWARD,
    contactDamage = 10f,
    state = PlatformerEnemyState.PATROL,
    direction = direction,
    patrolSpeed = patrolSpeed,
    shellSlideSpeed = shellSlideSpeed,
    gravity = gravity,
    maxFallSpeed = maxFallSpeed,
    stompedDuration = stompedDuration,
    tilemap = tilemap,
    initialClasses = initialClasses + setOf("koopa", "turtle_enemy", "shell_enemy")
) {

    var onBrickShatteredByShell: ((col: Int, row: Int) -> Unit)? = null

    init {
        setAnimation(KoopaEnemySprites.ANIM_WALK, KoopaEnemySprites.WALK_ANIMATION)
        setAnimation(KoopaEnemySprites.ANIM_SHELL_IDLE, KoopaEnemySprites.SHELL_IDLE_ANIMATION)
        setAnimation(KoopaEnemySprites.ANIM_SHELL_SLIDE, KoopaEnemySprites.SHELL_SLIDE_ANIMATION)
        setAnimation(KoopaEnemySprites.ANIM_DEFEATED_FALL, KoopaEnemySprites.DEFEATED_FALL_ANIMATION)
        playAnimation(KoopaEnemySprites.ANIM_WALK)

        val previousBounce = onWallBounce
        onWallBounce = { col, row ->
            handleWallBounce(col, row)
            previousBounce?.invoke(col, row)
        }
    }

    override fun onStateTransition(oldState: PlatformerEnemyState, newState: PlatformerEnemyState) {
        when (newState) {
            PlatformerEnemyState.PATROL -> {
                if (oldState == PlatformerEnemyState.SHELL_STATIONARY || oldState == PlatformerEnemyState.SHELL_SLIDING) {
                    position = Vec2(position.x, position.y - (WALK_HEIGHT - SHELL_HEIGHT))
                    size = Vec2(WALK_WIDTH, WALK_HEIGHT)
                    hitboxHeight = WALK_HEIGHT
                }
                playAnimation(KoopaEnemySprites.ANIM_WALK)
            }
            PlatformerEnemyState.SHELL_STATIONARY -> {
                if (oldState == PlatformerEnemyState.PATROL) {
                    position = Vec2(position.x, position.y + (WALK_HEIGHT - SHELL_HEIGHT))
                    size = Vec2(SHELL_WIDTH, SHELL_HEIGHT)
                    hitboxHeight = SHELL_HEIGHT
                }
                enemiesDefeatedByShell = 0
                playAnimation(KoopaEnemySprites.ANIM_SHELL_IDLE, resetTime = true)
            }
            PlatformerEnemyState.SHELL_SLIDING -> {
                if (oldState == PlatformerEnemyState.PATROL) {
                    position = Vec2(position.x, position.y + (WALK_HEIGHT - SHELL_HEIGHT))
                    size = Vec2(SHELL_WIDTH, SHELL_HEIGHT)
                    hitboxHeight = SHELL_HEIGHT
                }
                playAnimation(KoopaEnemySprites.ANIM_SHELL_SLIDE, resetTime = true)
            }
            PlatformerEnemyState.DEFEATED_FALL -> {
                if (oldState == PlatformerEnemyState.PATROL) {
                    size = Vec2(SHELL_WIDTH, SHELL_HEIGHT)
                    hitboxHeight = SHELL_HEIGHT
                }
                playAnimation(KoopaEnemySprites.ANIM_DEFEATED_FALL, resetTime = true)
            }
            else -> {}
        }
    }

    override fun onStomped(stompSource: PixieObject?, context: GameContext?) {
        if (!isAlive || isDefeated) return

        when (state) {
            PlatformerEnemyState.PATROL -> {
                transitionTo(PlatformerEnemyState.SHELL_STATIONARY)
                if (scoreAward > 0L && context != null) {
                    context.score += scoreAward
                }
            }
            PlatformerEnemyState.SHELL_SLIDING -> {
                transitionTo(PlatformerEnemyState.SHELL_STATIONARY)
                context?.let { it.score += 100L }
            }
            PlatformerEnemyState.SHELL_STATIONARY -> {
                val kickDir = stompSource?.let { if (it.position.x <= position.x) 1f else -1f } ?: direction
                kickShell(kickDir, stompSource, context)
            }
            else -> {}
        }

        onStompedListener?.invoke(this)
        onPlaySound?.invoke("stomp")
    }

    private fun handleWallBounce(col: Int, row: Int) {
        if (state != PlatformerEnemyState.SHELL_SLIDING) return

        val controller = blockController
        val shattered = if (controller != null) {
            controller.shatterBrick(col, row, lastContext)
        } else {
            val tile = tilemap?.getTile(col, row)
            if (tile?.type == TileType.BRICK) {
                tilemap?.setTile(col, row, TileType.EMPTY)
                lastContext?.let { it.score += 50L }
                true
            } else {
                false
            }
        }

        if (shattered) {
            onBrickShatteredByShell?.invoke(col, row)
        }
        onPlaySound?.invoke("bump")
    }

    override fun getCurrentSprite(): PixelSprite {
        val base = when (state) {
            PlatformerEnemyState.SHELL_STATIONARY -> KoopaEnemySprites.SHELL_IDLE_SPRITE
            PlatformerEnemyState.SHELL_SLIDING -> super.getCurrentSprite()
            PlatformerEnemyState.DEFEATED_FALL -> KoopaEnemySprites.UPSIDE_DOWN_SHELL_SPRITE
            else -> super.getCurrentSprite()
        }
        return if (state == PlatformerEnemyState.PATROL && direction > 0f) {
            base.flipHorizontal()
        } else {
            base
        }
    }

    fun render(batch: RenderBatchPort, camera: PixieCamera) {
        if (!isVisible || !isAlive) return
        val sprite = getCurrentSprite()
        if (sprite != PixelSprite.EMPTY) {
            val screenX = position.x - camera.position.x
            val screenY = position.y - camera.position.y
            batch.drawSprite(sprite, screenX, screenY)
        }
    }

    // --- Fluent Builders ---

    fun withPosition(pos: Vec2): KoopaEnemy = apply {
        this.position = pos
    }

    fun withEnemyState(newState: PlatformerEnemyState): KoopaEnemy = apply {
        transitionTo(newState)
    }

    fun withSpawnDirection(dir: Float): KoopaEnemy = apply {
        super.withDirection(dir)
    }

    fun withPatrolSpeedRate(speed: Float): KoopaEnemy = apply {
        super.withPatrolSpeed(speed)
    }

    fun withShellSpeedRate(speed: Float): KoopaEnemy = apply {
        super.withShellSlideSpeed(speed)
    }

    fun withStageMap(layer: TilemapChunkLayer): KoopaEnemy = apply {
        super.withTilemap(layer)
    }

    fun withBlockController(controller: InteractiveBlockController): KoopaEnemy = apply {
        this.blockController = controller
    }

    override fun onEnemyDefeated(listener: (PlatformerEnemy, Long) -> Unit): KoopaEnemy = apply {
        this.onEnemyDefeatedByShell = listener
    }

    fun onBrickShattered(listener: (col: Int, row: Int) -> Unit): KoopaEnemy = apply {
        this.onBrickShatteredByShell = listener
    }

    companion object {
        const val WALK_WIDTH = 16f
        const val WALK_HEIGHT = 24f
        const val SHELL_WIDTH = 16f
        const val SHELL_HEIGHT = 16f

        const val KICK_SAFETY_WINDOW = PlatformerEnemy.KICK_SAFETY_WINDOW

        const val ANIM_WALK = KoopaEnemySprites.ANIM_WALK
        const val ANIM_SHELL_IDLE = KoopaEnemySprites.ANIM_SHELL_IDLE
        const val ANIM_SHELL_SLIDE = KoopaEnemySprites.ANIM_SHELL_SLIDE
        const val ANIM_DEFEATED_FALL = KoopaEnemySprites.ANIM_DEFEATED_FALL

        fun calculateChainScore(chainCount: Int): Long = PlatformerEnemy.calculateChainScore(chainCount)

        fun spawn(
            col: Int,
            row: Int,
            tileSize: Float = 16f,
            direction: Float = -1f,
            tilemap: TilemapChunkLayer? = null,
            blockController: InteractiveBlockController? = null
        ): KoopaEnemy {
            // Foot of 24px walker aligns with bottom of 16px tile row: row * tileSize - 8f
            val spawnY = (row * tileSize) - (WALK_HEIGHT - tileSize)
            return KoopaEnemy(
                position = Vec2(col * tileSize, spawnY),
                direction = direction,
                tilemap = tilemap,
                blockController = blockController
            )
        }
    }
}
