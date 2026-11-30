package com.example.platformer.world

import com.example.platformer.entities.GoombaEnemy
import com.example.platformer.entities.KoopaEnemy
import com.example.platformer.entities.PlatformerPlayer
import com.example.platformer.entities.crate.CrateImpactResolver
import com.example.platformer.entities.crate.CrateState
import com.example.platformer.entities.crate.CrateThrowController
import com.example.platformer.entities.crate.ThrowableCrate
import com.pixie.engine.core.camera.PixieCamera
import com.pixie.engine.core.camera.PlatformerFollowViewMode
import com.pixie.engine.core.context.GameContext
import com.pixie.engine.core.math.Vec2
import com.pixie.engine.core.platformer.MushroomState
import com.pixie.engine.core.platformer.PlatformerCombatSystem
import com.pixie.engine.core.platformer.PlatformerEnemy
import com.pixie.engine.core.platformer.PlayerAnimationState
import com.pixie.engine.core.platformer.SuperMushroom
import com.pixie.engine.core.ports.AudioEvent
import com.pixie.engine.core.ports.AudioPort
import com.pixie.engine.core.ports.HapticFeedbackType
import com.pixie.engine.core.ports.HapticPort
import com.pixie.engine.core.tilemap.TilemapChunkLayer

/**
 * Orchestrates active platformer entities (Goombas, Koopas, Crates, Super Mushrooms),
 * combat/impact updates, player playable-bounds clamping, and victory sequence stepping.
 */
class SuperPixieEntityOrchestrator(
    private val audioPort: AudioPort,
    private val hapticPort: HapticPort,
    private val combatSystem: PlatformerCombatSystem,
    private val throwController: CrateThrowController,
    private val impactResolver: CrateImpactResolver,
    private val victorySequence: PlatformerVictorySequence
) {
    val activeGoombas = mutableListOf<GoombaEnemy>()
    val activeKoopas = mutableListOf<KoopaEnemy>()
    val activeCrates = mutableListOf<ThrowableCrate>()
    val activeMushrooms = mutableListOf<SuperMushroom>()

    private var onScoreAdded: ((Long) -> Unit)? = null

    fun onScoreAdded(callback: (Long) -> Unit): SuperPixieEntityOrchestrator = apply {
        onScoreAdded = callback
    }

    fun loadStageEntities(stage: ParsedPlatformerStage) {
        activeGoombas.clear()
        activeKoopas.clear()
        activeCrates.clear()
        activeMushrooms.clear()

        val bundle = stage.respawnEntities()
        activeGoombas.addAll(bundle.goombas)
        activeKoopas.addAll(bundle.koopas)
        activeCrates.addAll(bundle.crates)
    }

    fun spawnSuperMushroom(position: Vec2, tilemap: TilemapChunkLayer) {
        val mushroom = SuperMushroom(
            position = position,
            state = MushroomState.EMERGING,
            tilemap = tilemap
        )
        activeMushrooms.add(mushroom)
        audioPort.playSound(AudioEvent.POWERUP_SPAWN)
    }

    fun updateInteractiveEntities(
        dt: Float,
        player: PlatformerPlayer,
        stage: ParsedPlatformerStage,
        context: GameContext
    ) {
        val allEnemies: List<PlatformerEnemy> = activeGoombas + activeKoopas

        for (goomba in activeGoombas) {
            goomba.update(dt, context)
        }
        for (koopa in activeKoopas) {
            koopa.update(dt, context)
        }

        combatSystem.update(dt, player, allEnemies, context)
        updateCrates(dt, allEnemies, stage.tilemap, context)
        updateMushrooms(dt, player, context)
    }

    private fun updateCrates(
        dt: Float,
        allEnemies: List<PlatformerEnemy>,
        tilemap: TilemapChunkLayer,
        context: GameContext
    ) {
        for (crate in activeCrates) {
            if (crate.state != CrateState.THROWN_AIRBORNE) {
                crate.update(dt, context)
            }
        }
        throwController.update(dt, context)
        impactResolver.update(
            crates = throwController.activeAirborneCrates,
            enemies = allEnemies,
            tilemap = tilemap,
            context = context
        )
    }

    private fun updateMushrooms(
        dt: Float,
        player: PlatformerPlayer,
        context: GameContext
    ) {
        val iterator = activeMushrooms.iterator()
        while (iterator.hasNext()) {
            val mushroom = iterator.next()
            mushroom.update(dt, context)
            if (mushroom.state == MushroomState.MOVING &&
                mushroom.checkAndCollect(player, context, player.physics)
            ) {
                player.upgradeTier()
                onScoreAdded?.invoke(mushroom.pointsAwarded)
                audioPort.playSound(AudioEvent.POWERUP_COLLECT)
                hapticPort.trigger(HapticFeedbackType.MEDIUM)
                iterator.remove()
            } else if (!mushroom.isAlive) {
                iterator.remove()
            }
        }
    }

    fun updateVictorySequence(
        dt: Float,
        player: PlatformerPlayer,
        stage: ParsedPlatformerStage,
        timeRemainingSeconds: Int,
        camera: PixieCamera,
        context: GameContext
    ) {
        victorySequence.update(
            dt = dt,
            player = player,
            flagpole = stage.flagpole,
            castle = stage.castle,
            remainingTimeSeconds = timeRemainingSeconds
        )
        player.animationTimeSeconds += dt
        player.overrideAnimationState = when (victorySequence.phase) {
            VictoryPhase.FLAG_SLIDE, VictoryPhase.DISMOUNT_PAUSE -> PlayerAnimationState.VICTORY_FLAG
            VictoryPhase.WALK_TO_CASTLE -> {
                player.physics.updateStateFromResolution()
                null
            }
            else -> null
        }
        camera.update(dt, context)
    }

    fun clampPlayerToPlayableBounds(
        player: PlatformerPlayer,
        cameraFollowMode: PlatformerFollowViewMode,
        camera: PixieCamera
    ) {
        if (!player.isAlive || player.isDefeated) return

        val xRange = cameraFollowMode.getPlayableTargetXRange(
            camera = camera,
            entityWidth = PLAYER_SPRITE_WIDTH,
            leftPadding = SCREEN_EDGE_MARGIN,
            rightPadding = SCREEN_EDGE_MARGIN
        )
        val clampedX = player.position.x.coerceIn(xRange.start, xRange.endInclusive)
        if (clampedX != player.position.x) {
            val hittingLeftWall = clampedX > player.position.x && player.velocityX < 0f
            val hittingRightWall = clampedX < player.position.x && player.velocityX > 0f
            player.withPosition(Vec2(clampedX, player.position.y))
            if (hittingLeftWall || hittingRightWall) {
                player.physics.stopHorizontal()
                player.velocity = player.physics.velocity
            }
        }

        if (player.position.y < 0f) {
            player.withPosition(Vec2(player.position.x, 0f))
            if (player.velocityY < 0f) {
                player.withVelocity(Vec2(player.velocityX, 0f))
            }
        }

        player.syncCarriedCratePosition()
    }

    companion object {
        private const val PLAYER_SPRITE_WIDTH = 16f
        private const val SCREEN_EDGE_MARGIN = 4f
    }
}
