package com.pixie.engine.platformer

import com.pixie.engine.core.context.GameContext
import com.pixie.engine.core.math.Vec2
import com.pixie.engine.core.particle.ParticleLayer
import com.pixie.engine.core.platformer.CombatCollisionResult
import com.pixie.engine.core.platformer.PlatformerCombatPlayer
import com.pixie.engine.core.platformer.PlatformerCombatSystem
import com.pixie.engine.core.platformer.PlatformerEnemy
import com.pixie.engine.core.platformer.PlatformerEnemyState
import com.pixie.engine.core.platformer.PlayerTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PlatformerCombatSystemTest {

    private class FakeCombatPlayer(
        override val id: String = "hero",
        override var position: Vec2 = Vec2.ZERO,
        override var velocity: Vec2 = Vec2.ZERO,
        override var size: Vec2 = Vec2(16f, 16f),
        override var tier: PlayerTier = PlayerTier.SMALL,
        override var isJumpHeld: Boolean = false,
        override val isCrateShielded: Boolean = false
    ) : PlatformerCombatPlayer {
        override var isInvulnerable: Boolean = false
        override var invulnerabilityTimer: Float = 0f
        override var isAlive: Boolean = true
        override var isDefeated: Boolean = false

        override fun applyStompRebound(reboundVelocityY: Float) {
            velocity = Vec2(velocity.x, reboundVelocityY)
        }

        override fun downgradeTier(): PlayerTier {
            tier = tier.downgrade()
            return tier
        }

        override fun grantInvulnerability(duration: Float) {
            isInvulnerable = true
            invulnerabilityTimer = duration
        }

        override fun defeat(context: GameContext?) {
            isAlive = false
            isDefeated = true
            velocity = Vec2(0f, PlatformerCombatSystem.DEATH_HOP_VELOCITY_Y)
        }
    }

    @Test
    fun testStompReboundAndShellKickSafetyWindow() {
        val particles = ParticleLayer()
        val combat = PlatformerCombatSystem().withParticleLayer(particles)
        val context = GameContext()

        val shellEnemy = PlatformerEnemy(
            position = Vec2(100f, 64f),
            state = PlatformerEnemyState.SHELL_STATIONARY
        )
        val player = FakeCombatPlayer(
            position = Vec2(90f, 64f),
            velocity = Vec2(60f, 0f)
        )

        val kickResult = combat.resolvePlayerEnemyCollision(player, shellEnemy, context)
        assertTrue(kickResult is CombatCollisionResult.ShellKicked)
        assertEquals(PlatformerEnemyState.SHELL_SLIDING, shellEnemy.state)
        assertEquals(400L, context.score)
        assertTrue(shellEnemy.shouldIgnoreKickerContact(player))

        // Immediately touching the sliding shell again during safety window causes no damage
        val followUp = combat.resolvePlayerEnemyCollision(player, shellEnemy, context)
        assertEquals(CombatCollisionResult.None, followUp)
        assertTrue(player.isAlive)

        // Advance past safety window -> kicker is now vulnerable to sliding shell
        shellEnemy.update(PlatformerEnemy.KICK_SAFETY_WINDOW + 0.05f, context)
        assertFalse(shellEnemy.shouldIgnoreKickerContact(player))

        player.position = shellEnemy.position
        val hurtResult = combat.resolvePlayerEnemyCollision(player, shellEnemy, context)
        assertTrue(hurtResult is CombatCollisionResult.PlayerDefeated)
    }

    @Test
    fun testSlidingShellChainComboAndCrateDefense() {
        val combat = PlatformerCombatSystem()
        val context = GameContext()

        val slidingShell = PlatformerEnemy(
            position = Vec2(40f, 64f),
            state = PlatformerEnemyState.SHELL_SLIDING,
            direction = 1f
        )
        val walker1 = PlatformerEnemy(position = Vec2(44f, 64f), direction = -1f)
        val walker2 = PlatformerEnemy(position = Vec2(48f, 64f), direction = -1f)

        combat.resolveEnemyCollisions(listOf(slidingShell, walker1, walker2), context)
        assertTrue(walker1.isDefeatedFall)
        assertTrue(walker2.isDefeatedFall)
        assertEquals(1300L, context.score)

        val shieldedPlayer = FakeCombatPlayer(
            position = Vec2(100f, 64f),
            isCrateShielded = true
        )
        val patrolling = PlatformerEnemy(position = Vec2(108f, 64f), direction = -1f)
        val defended = combat.resolvePlayerEnemyCollision(shieldedPlayer, patrolling, context)
        assertEquals(CombatCollisionResult.None, defended)
        assertEquals(1f, patrolling.direction, 0.001f)
    }

    @Test
    fun testBoostedStompAndSuperPlayerDowngrade() {
        val combat = PlatformerCombatSystem()
        val context = GameContext()

        val enemy = PlatformerEnemy(position = Vec2(100f, 64f))
        val player = FakeCombatPlayer(
            position = Vec2(100f, 52f),
            velocity = Vec2(0f, 120f),
            tier = PlayerTier.SUPER,
            isJumpHeld = true
        )

        val stomp = combat.resolvePlayerEnemyCollision(player, enemy, context)
        assertTrue(stomp is CombatCollisionResult.Stomp)
        assertEquals(PlatformerCombatSystem.STOMP_REBOUND_BOOSTED_VY, player.velocityY, 0.001f)
        assertEquals(PlatformerEnemyState.STOMPED, enemy.state)

        val secondEnemy = PlatformerEnemy(position = Vec2(200f, 64f))
        player.position = Vec2(194f, 64f)
        player.velocity = Vec2(40f, 0f)

        val damage = combat.resolvePlayerEnemyCollision(player, secondEnemy, context)
        assertTrue(damage is CombatCollisionResult.PlayerDamaged)
        assertEquals(PlayerTier.SMALL, player.tier)
        assertTrue(player.isInvulnerable)
    }
}
