package com.example.platformer.world

import com.example.platformer.entities.PlatformerPlayer
import com.example.platformer.entities.crate.CrateImpactResolver
import com.pixie.engine.core.PixieEngine
import com.pixie.engine.core.camera.PlatformerFollowViewMode
import com.pixie.engine.core.layer.PixieLayer
import com.pixie.engine.core.math.Vec2
import com.pixie.engine.core.platformer.PlatformerCombatSystem
import com.pixie.engine.core.ports.AudioEvent
import com.pixie.engine.core.ports.AudioPort
import com.pixie.engine.core.ports.HapticFeedbackType
import com.pixie.engine.core.ports.HapticPort

/**
 * Configures camera follow mode, PixieEngine layer stack, and cross-subsystem
 * event callbacks for a Super Pixie platformer session.
 */
class SuperPixieWorldInitializer(
    private val engine: PixieEngine,
    private val audioPort: AudioPort,
    private val hapticPort: HapticPort
) {
    private var stageProvider: (() -> ParsedPlatformerStage)? = null
    private var onScore: ((Long) -> Unit)? = null
    private var onCoins: ((Int) -> Unit)? = null
    private var onSpawnMushroom: ((Vec2) -> Unit)? = null
    private var onPlayerDefeated: (() -> Unit)? = null
    private var onVictoryCompleted: ((VictoryScoreSummary) -> Unit)? = null

    fun withStageProvider(provider: () -> ParsedPlatformerStage): SuperPixieWorldInitializer = apply {
        stageProvider = provider
    }

    fun onScore(callback: (Long) -> Unit): SuperPixieWorldInitializer = apply {
        onScore = callback
    }

    fun onCoins(callback: (Int) -> Unit): SuperPixieWorldInitializer = apply {
        onCoins = callback
    }

    fun onSpawnMushroom(callback: (Vec2) -> Unit): SuperPixieWorldInitializer = apply {
        onSpawnMushroom = callback
    }

    fun onPlayerDefeated(callback: () -> Unit): SuperPixieWorldInitializer = apply {
        onPlayerDefeated = callback
    }

    fun onVictoryCompleted(callback: (VictoryScoreSummary) -> Unit): SuperPixieWorldInitializer = apply {
        onVictoryCompleted = callback
    }

    fun createCameraFollowMode(
        stageWidth: Float,
        player: PlatformerPlayer
    ): PlatformerFollowViewMode {
        val followMode = PlatformerFollowViewMode(
            deadzoneWidth = 40f,
            leadOffset = 24f,
            stageWidth = stageWidth,
            smoothing = 12f
        ).horizonLock(baselineY = 0f, locked = true)
            .allowBackwardsScroll(false)
            .keepTargetInRange(leftMargin = 8f, rightMargin = 96f)
            .facing { player.physics.facing.sign }
            .target { player.position }

        engine.camera.viewMode = followMode
        followMode.snapToTarget(engine.camera, player)
        return followMode
    }

    fun configureEngineLayers(
        parallaxBackdrop: PlatformerParallaxBackdrop,
        stage: ParsedPlatformerStage,
        playfieldLayer: PixieLayer
    ) {
        engine.skyLayer.isEnabled = false
        engine.cloudLayer.isEnabled = false
        engine.backgroundLayer.isEnabled = false
        engine.groundLayer.isEnabled = false
        engine.itemsLayer.isEnabled = false
        engine.foregroundLayer.isEnabled = false

        engine.layerStack.addLayer(parallaxBackdrop)
        engine.layerStack.addLayer(stage.tilemap)
        engine.layerStack.addLayer(stage.blockController)
        engine.layerStack.addLayer(playfieldLayer)
    }

    fun rebindStageLayers(stage: ParsedPlatformerStage) {
        engine.layerStack.removeLayer(stage.tilemap.name)
        engine.layerStack.removeLayer(stage.blockController.name)
        engine.layerStack.addLayer(stage.tilemap)
        engine.layerStack.addLayer(stage.blockController)
        wireBlockHooks(stage)
    }

    fun wireAllSubsystems(
        player: PlatformerPlayer,
        stage: ParsedPlatformerStage,
        combatSystem: PlatformerCombatSystem,
        impactResolver: CrateImpactResolver,
        victorySequence: PlatformerVictorySequence
    ) {
        wirePlayerHooks(player)
        wireBlockHooks(stage)
        wireCombatHooks(combatSystem)
        wireCrateHooks(impactResolver)
        wireVictoryHooks(victorySequence)
    }

    private fun wirePlayerHooks(player: PlatformerPlayer) {
        player.physics.onHeadBonk = { tx, ty ->
            stageProvider?.invoke()?.blockController?.handleBlockHit(tx, ty, player.tier, engine.context)
        }
        player.physics.onJump = {
            val sfx = if (player.tier.isPoweredUp) {
                AudioEvent.PLATFORMER_JUMP_SUPER
            } else {
                AudioEvent.PLATFORMER_JUMP
            }
            audioPort.playSound(sfx)
            hapticPort.trigger(HapticFeedbackType.LIGHT)
        }
        player.physics.onAirJump = {
            audioPort.playSound(AudioEvent.PLATFORMER_JUMP_SUPER)
            hapticPort.trigger(HapticFeedbackType.DOUBLE_TAP)
            engine.particleLayer.spawnSparks(
                position = Vec2(player.position.x + player.size.x * 0.5f, player.position.y + player.size.y),
                count = 6,
                color = 0xFFFFFFFF.toInt()
            )
        }
        player.physics.onSkidStart = {
            audioPort.playSound(AudioEvent.DUCK)
            hapticPort.trigger(HapticFeedbackType.TICK)
        }
    }

    fun wireBlockHooks(stage: ParsedPlatformerStage) {
        stage.blockController.particleLayer = engine.particleLayer
        stage.blockController.onCoinPopped { _, _, pts, count ->
            onScore?.invoke(pts)
            onCoins?.invoke(count)
            audioPort.playSound(AudioEvent.COIN_DING)
            hapticPort.trigger(HapticFeedbackType.LIGHT)
        }
        stage.blockController.onMushroomEmerged { _, _, pos ->
            onSpawnMushroom?.invoke(pos)
        }
        stage.blockController.onBrickBumped { _, _ ->
            audioPort.playSound(AudioEvent.BLOCK_BUMP)
        }
        stage.blockController.onBrickShattered { _, _ ->
            onScore?.invoke(50L)
            audioPort.playSound(AudioEvent.BRICK_BREAK)
            hapticPort.trigger(HapticFeedbackType.MEDIUM)
        }
    }

    private fun wireCombatHooks(combatSystem: PlatformerCombatSystem) {
        combatSystem.onStomp { _, _, _ ->
            onScore?.invoke(100L)
            audioPort.playSound(AudioEvent.ENEMY_STOMP)
            hapticPort.trigger(HapticFeedbackType.MEDIUM)
        }
        combatSystem.onShellKicked { _, _ ->
            onScore?.invoke(400L)
            audioPort.playSound(AudioEvent.HIT)
            hapticPort.trigger(HapticFeedbackType.MEDIUM)
        }
        combatSystem.onPlayerHurt { _, _, _ ->
            audioPort.playSound(AudioEvent.HIT)
            hapticPort.trigger(HapticFeedbackType.HEAVY)
        }
        combatSystem.onPlayerDefeated { _ ->
            onPlayerDefeated?.invoke()
        }
    }

    private fun wireCrateHooks(impactResolver: CrateImpactResolver) {
        impactResolver.onEnemySmashed = { _, _, pts ->
            onScore?.invoke(pts)
            audioPort.playSound(AudioEvent.HIT)
            hapticPort.trigger(HapticFeedbackType.HEAVY)
        }
        impactResolver.onBrickSmashed = { _, _, _, pts ->
            onScore?.invoke(pts)
            audioPort.playSound(AudioEvent.BRICK_BREAK)
            hapticPort.trigger(HapticFeedbackType.MEDIUM)
        }
    }

    private fun wireVictoryHooks(victorySequence: PlatformerVictorySequence) {
        victorySequence.onVictoryCompleted { summary ->
            onVictoryCompleted?.invoke(summary)
        }
    }
}
