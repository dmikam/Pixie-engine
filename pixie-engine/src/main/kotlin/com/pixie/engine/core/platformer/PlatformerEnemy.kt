package com.pixie.engine.core.platformer

import com.pixie.engine.core.context.GameContext
import com.pixie.engine.core.entity.PixieEnemy
import com.pixie.engine.core.entity.PixieObject
import com.pixie.engine.core.entity.PixiePlayer
import com.pixie.engine.core.math.RectF
import com.pixie.engine.core.math.Vec2
import com.pixie.engine.core.tilemap.TilemapChunkLayer

/**
 * Core platformer enemy entity for the Pixie Engine.
 *
 * Encapsulates authentic NES platformer AI and physics:
 * - Autonomous horizontal patrol velocity (`direction = -1f or 1f`)
 * - Decoupled 2-axis swept AABB tilemap collision with floor snapping and wall bounce
 * - Stage boundary detection and pit fall despawning
 * - State machine supporting walking, stomping, stationary shell, sliding shell, and defeat hops
 * - Fluent, chainable builders conforming to AGENTS.md
 */
open class PlatformerEnemy(
    id: String = "platformer_enemy_${System.nanoTime()}",
    position: Vec2 = Vec2.ZERO,
    size: Vec2 = Vec2(16f, 16f),
    initialHealth: Float = 1f,
    scoreAward: Long = DEFAULT_SCORE_AWARD,
    contactDamage: Float = 10f,
    var state: PlatformerEnemyState = PlatformerEnemyState.PATROL,
    var direction: Float = -1f,
    var patrolSpeed: Float = DEFAULT_PATROL_SPEED,
    var shellSlideSpeed: Float = DEFAULT_SHELL_SLIDE_SPEED,
    var gravity: Float = DEFAULT_GRAVITY,
    var maxFallSpeed: Float = DEFAULT_MAX_FALL_SPEED,
    var stompedDuration: Float = DEFAULT_STOMPED_DURATION,
    var tilemap: TilemapChunkLayer? = null,
    initialClasses: Set<String> = emptySet(),
    initialGroups: Set<String> = emptySet()
) : PixieEnemy(
    id = id,
    position = position,
    size = size,
    initialHealth = initialHealth,
    scoreAward = scoreAward,
    contactDamage = contactDamage,
    initialClasses = initialClasses + setOf("platformer_enemy"),
    initialGroups = initialGroups
), Stompable, ShellKickable {
    var isGrounded: Boolean = false
        internal set

    var stompedTimer: Float = 0f
        internal set

    var shellKickScoreAward: Long = DEFAULT_SHELL_KICK_SCORE_AWARD
    override var lastKicker: Any? = null
    override var kickSafetyTimer: Float = 0f
    var enemiesDefeatedByShell: Int = 0
    protected var lastContext: GameContext? = null

    var hitboxOffsetX: Float = 0f
    var hitboxOffsetY: Float = 0f
    var hitboxWidth: Float = size.x
    var hitboxHeight: Float = size.y

    // Event listeners
    var onStateChanged: ((oldState: PlatformerEnemyState, newState: PlatformerEnemyState) -> Unit)? = null
    var onDirectionChanged: ((Float) -> Unit)? = null
    var onWallBounce: ((col: Int, row: Int) -> Unit)? = null
    var onStompedListener: ((PlatformerEnemy) -> Unit)? = null
    var onShellKicked: ((PlatformerEnemy, Float) -> Unit)? = null
    var onEnemyDefeatedByShell: ((enemy: PlatformerEnemy, points: Long) -> Unit)? = null
    var onPlaySound: ((String) -> Unit)? = null

    val effectiveHitbox: RectF
        get() = RectF.fromTopLeft(
            position.x + hitboxOffsetX,
            position.y + hitboxOffsetY,
            hitboxWidth,
            hitboxHeight
        )

    val isPatrolling: Boolean get() = state == PlatformerEnemyState.PATROL
    val isStomped: Boolean get() = state == PlatformerEnemyState.STOMPED
    val isShellStationary: Boolean get() = state == PlatformerEnemyState.SHELL_STATIONARY
    override val isShellSliding: Boolean get() = state == PlatformerEnemyState.SHELL_SLIDING
    val isDefeatedFall: Boolean get() = state == PlatformerEnemyState.DEFEATED_FALL

    val isHazardToEnemies: Boolean get() = state == PlatformerEnemyState.SHELL_SLIDING
    override val canBeKicked: Boolean get() = state == PlatformerEnemyState.SHELL_STATIONARY
    val dealsContactDamage: Boolean
        get() = isAlive && !isDefeated && (state == PlatformerEnemyState.PATROL || state == PlatformerEnemyState.SHELL_SLIDING)

    init {
        updateHorizontalVelocity()
    }

    // --- Fluent Builders ---

    fun withState(newState: PlatformerEnemyState): PlatformerEnemy = apply {
        transitionTo(newState)
    }

    fun withDirection(dir: Float): PlatformerEnemy = apply {
        this.direction = if (dir >= 0f) 1f else -1f
        updateHorizontalVelocity()
    }

    fun withPatrolSpeed(speed: Float): PlatformerEnemy = apply {
        this.patrolSpeed = speed
        updateHorizontalVelocity()
    }

    fun withShellSlideSpeed(speed: Float): PlatformerEnemy = apply {
        this.shellSlideSpeed = speed
        updateHorizontalVelocity()
    }

    fun withGravity(gravity: Float): PlatformerEnemy = apply {
        this.gravity = gravity
    }

    fun withTilemap(layer: TilemapChunkLayer): PlatformerEnemy = apply {
        this.tilemap = layer
    }

    fun withHitbox(
        width: Float,
        height: Float,
        offsetX: Float = 0f,
        offsetY: Float = 0f
    ): PlatformerEnemy = apply {
        this.hitboxWidth = width
        this.hitboxHeight = height
        this.hitboxOffsetX = offsetX
        this.hitboxOffsetY = offsetY
    }

    fun onStateChanged(listener: (old: PlatformerEnemyState, new: PlatformerEnemyState) -> Unit): PlatformerEnemy = apply {
        this.onStateChanged = listener
    }

    fun onDirectionChanged(listener: (Float) -> Unit): PlatformerEnemy = apply {
        this.onDirectionChanged = listener
    }

    fun onWallBounce(listener: (col: Int, row: Int) -> Unit): PlatformerEnemy = apply {
        this.onWallBounce = listener
    }

    fun onStomped(listener: (PlatformerEnemy) -> Unit): PlatformerEnemy = apply {
        this.onStompedListener = listener
    }

    fun onShellKicked(listener: (PlatformerEnemy, Float) -> Unit): PlatformerEnemy = apply {
        this.onShellKicked = listener
    }

    fun withShellKickScoreAward(points: Long): PlatformerEnemy = apply {
        this.shellKickScoreAward = points
    }

    open fun onEnemyDefeated(listener: (PlatformerEnemy, Long) -> Unit): PlatformerEnemy = apply {
        this.onEnemyDefeatedByShell = listener
    }

    fun onPlaySound(listener: (String) -> Unit): PlatformerEnemy = apply {
        this.onPlaySound = listener
    }

    // --- State Machine Transitions ---

    fun transitionTo(newState: PlatformerEnemyState) {
        if (state == newState) return
        val oldState = state
        state = newState

        when (newState) {
            PlatformerEnemyState.PATROL -> updateHorizontalVelocity()
            PlatformerEnemyState.STOMPED -> {
                stompedTimer = stompedDuration
                velocity = Vec2(0f, velocity.y)
            }
            PlatformerEnemyState.SHELL_STATIONARY -> {
                velocity = Vec2(0f, velocity.y)
            }
            PlatformerEnemyState.SHELL_SLIDING -> {
                velocity = Vec2(direction * shellSlideSpeed, velocity.y)
            }
            PlatformerEnemyState.DEFEATED_FALL -> {
                velocity = Vec2(direction * 40f, -160f)
                isGrounded = false
                isDefeated = true
            }
        }

        onStateTransition(oldState, newState)
        onStateChanged?.invoke(oldState, newState)
    }

    open fun onStateTransition(oldState: PlatformerEnemyState, newState: PlatformerEnemyState) {
        // Subclasses may hook into state transitions
    }

    fun reverseDirection() {
        direction = -direction
        updateHorizontalVelocity()
        onDirectionChanged?.invoke(direction)
    }

    private fun updateHorizontalVelocity() {
        val vx = when (state) {
            PlatformerEnemyState.PATROL -> direction * patrolSpeed
            PlatformerEnemyState.SHELL_SLIDING -> direction * shellSlideSpeed
            else -> 0f
        }
        velocity = Vec2(vx, velocity.y)
    }

    // --- Combat & Interaction Hooks ---

    /**
     * Invoked when a player lands directly on top of this enemy.
     */
    override fun onStomped(stompSource: PixieObject?, context: GameContext?) {
        if (!isAlive || isDefeated) return

        when (state) {
            PlatformerEnemyState.PATROL -> {
                transitionTo(PlatformerEnemyState.STOMPED)
                if (scoreAward > 0L && context != null) {
                    context.score += scoreAward
                }
            }
            PlatformerEnemyState.SHELL_SLIDING -> {
                transitionTo(PlatformerEnemyState.SHELL_STATIONARY)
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

    /**
     * Kicks a stationary or caught shell into sliding motion.
     */
    override fun kickShell(kickDirection: Float, kicker: Any?, context: GameContext?) {
        if (!isAlive || state != PlatformerEnemyState.SHELL_STATIONARY) return
        this.direction = if (kickDirection >= 0f) 1f else -1f
        this.lastKicker = kicker
        this.kickSafetyTimer = KICK_SAFETY_WINDOW
        this.enemiesDefeatedByShell = 0
        transitionTo(PlatformerEnemyState.SHELL_SLIDING)
        if (shellKickScoreAward > 0L && context != null) {
            context.score += shellKickScoreAward
        }
        onShellKicked?.invoke(this, this.direction)
        onPlaySound?.invoke("kick")
    }

    /**
     * Stops a sliding shell back into stationary idle state.
     */
    override fun stopShell() {
        if (state == PlatformerEnemyState.SHELL_SLIDING) {
            transitionTo(PlatformerEnemyState.SHELL_STATIONARY)
        }
    }

    /**
     * Resolves contact between this enemy (when sliding as a shell) and another enemy.
     */
    override fun handleEnemyContact(other: PlatformerEnemy, context: GameContext?) {
        if (other === this || !other.isAlive || other.isDefeated) return

        if (state == PlatformerEnemyState.SHELL_SLIDING) {
            other.defeatWithFall(hitDirection = this.direction)
            enemiesDefeatedByShell++
            val points = calculateChainScore(enemiesDefeatedByShell)
            val ctx = context ?: lastContext
            ctx?.let { it.score += points }
            onEnemyDefeatedByShell?.invoke(other, points)
            onPlaySound?.invoke("kick")
        }
    }

    /**
     * Knocks the enemy into an upside-down defeat fall off the screen (e.g., hit by shell/crate/star).
     */
    open fun defeatWithFall(hitDirection: Float = 0f, verticalImpulse: Float = -160f) {
        if (!isAlive) return
        if (hitDirection != 0f) {
            this.direction = if (hitDirection >= 0f) 1f else -1f
        }
        transitionTo(PlatformerEnemyState.DEFEATED_FALL)
        velocity = Vec2(direction * 40f, verticalImpulse)
        onPlaySound?.invoke("kick")
    }

    // --- Lifecycle & Simulation Updates ---

    override fun update(dt: Float, context: GameContext) {
        if (!isAlive) return
        lastContext = context
        if (kickSafetyTimer > 0f) {
            kickSafetyTimer = (kickSafetyTimer - dt).coerceAtLeast(0f)
        }
        animationTimeSeconds += dt
        previousPosition = position
        onContextChanged(context)

        when (state) {
            PlatformerEnemyState.STOMPED -> {
                stompedTimer -= dt
                if (stompedTimer <= 0f) {
                    isAlive = false
                    isDefeated = true
                    onDefeated(context)
                }
            }
            PlatformerEnemyState.DEFEATED_FALL -> updateDefeatFall(dt, context)
            PlatformerEnemyState.PATROL,
            PlatformerEnemyState.SHELL_SLIDING,
            PlatformerEnemyState.SHELL_STATIONARY -> {
                val layer = tilemap
                if (layer != null) {
                    updatePhysics(dt, layer)
                } else {
                    position += velocity * dt
                }
            }
        }
    }

    fun updateWithTilemap(dt: Float, layer: TilemapChunkLayer): PlatformerEnemy = apply {
        this.tilemap = layer
        update(dt, GameContext())
    }

    private fun updateDefeatFall(dt: Float, context: GameContext) {
        val newVy = (velocity.y + gravity * dt).coerceAtMost(maxFallSpeed)
        velocity = Vec2(velocity.x, newVy)
        position += velocity * dt

        val pitY = tilemap?.let { it.rows * it.tileSize + 64f } ?: 300f
        if (position.y > pitY) {
            isAlive = false
            onDefeated(context)
        }
    }

    // --- Decoupled 2-Axis Physics Resolution ---

    fun updatePhysics(dt: Float, layer: TilemapChunkLayer) {
        PlatformerEnemyPhysics.updatePhysics(this, dt, layer)
    }

    // --- Collision Damage Handling ---

    override fun onCollision(other: PixieObject, context: GameContext) {
        if (!isAlive || isDefeated) return

        when (other) {
            is PixiePlayer -> handlePlayerCollision(other, context)
            is PlatformerEnemy -> if (isShellSliding) handleEnemyContact(other, context)
        }
    }

    private fun handlePlayerCollision(player: PixiePlayer, context: GameContext) {
        if (canBeKicked) {
            val kickDir = if (player.position.x <= position.x) 1f else -1f
            kickShell(kickDir, kicker = player, context = context)
            return
        }
        if (shouldIgnoreKickerContact(player)) return
        if (dealsContactDamage && player.isAlive && !player.isInvulnerable) {
            player.takeDamage(contactDamage, context)
        }
    }

    companion object {
        const val DEFAULT_PATROL_SPEED = 35f
        const val DEFAULT_SHELL_SLIDE_SPEED = 180f
        const val DEFAULT_GRAVITY = 500f
        const val DEFAULT_MAX_FALL_SPEED = 240f
        const val DEFAULT_STOMPED_DURATION = 0.4f
        const val DEFAULT_SCORE_AWARD = 100L
        const val DEFAULT_SHELL_KICK_SCORE_AWARD = 400L
        const val KICK_SAFETY_WINDOW = 0.25f

        fun calculateChainScore(chainCount: Int): Long = when (chainCount) {
            1 -> 500L
            2 -> 800L
            3 -> 1000L
            4 -> 2000L
            5 -> 4000L
            6 -> 8000L
            else -> 10000L
        }
    }
}
