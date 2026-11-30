package com.example.platformer

import com.example.platformer.entities.GoombaEnemy
import com.example.platformer.entities.KoopaEnemy
import com.example.platformer.entities.PlatformerPlayer
import com.example.platformer.entities.crate.CrateImpactResolver
import com.example.platformer.entities.crate.CrateThrowController
import com.example.platformer.entities.crate.ThrowableCrate
import com.example.platformer.ui.SuperPixieUiState
import com.example.platformer.world.ParsedPlatformerStage
import com.example.platformer.world.PlatformerParallaxBackdrop
import com.example.platformer.world.PlatformerVictorySequence
import com.example.platformer.world.SuperPixieEntityOrchestrator
import com.example.platformer.world.SuperPixiePlayfieldRenderer
import com.example.platformer.world.SuperPixieWorldInitializer
import com.example.platformer.world.World11LevelDefinition
import com.pixie.engine.core.PixieEngine
import com.pixie.engine.core.camera.PlatformerFollowViewMode
import com.pixie.engine.core.math.Vec2
import com.pixie.engine.core.platformer.PlatformerCombatSystem
import com.pixie.engine.core.platformer.PlayerTier
import com.pixie.engine.core.platformer.SuperMushroom
import com.pixie.engine.core.ports.AudioEvent
import com.pixie.engine.core.ports.AudioPort
import com.pixie.engine.core.ports.HapticFeedbackType
import com.pixie.engine.core.ports.HapticPort
import com.pixie.engine.core.ports.InputPort
import com.pixie.engine.core.ports.MusicTrack
import com.pixie.engine.core.ports.VirtualResolution
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.max

/**
 * Master gameplay coordinator orchestrating the authentic NES Super Pixie platformer session.
 *
 * Delegates layer/callback wiring to [SuperPixieWorldInitializer], simulation updates to
 * [SuperPixieEntityOrchestrator], and playfield rendering to [SuperPixiePlayfieldRenderer].
 */
class SuperPixieGameCoordinator(
    val audioPort: AudioPort,
    val hapticPort: HapticPort,
    val inputPort: InputPort? = null
) {
    val engine: PixieEngine = PixieEngine(
        virtualResolution = VirtualResolution(256, 240)
    )

    var stage: ParsedPlatformerStage = World11LevelDefinition.createStage()
        private set

    val player: PlatformerPlayer = PlatformerPlayer(
        position = stage.playerSpawnPosition,
        initialTier = PlayerTier.SMALL,
        initialLives = 3
    )

    val combatSystem: PlatformerCombatSystem = PlatformerCombatSystem(
        particleLayer = engine.particleLayer,
        audioPort = audioPort
    )

    val throwController: CrateThrowController = CrateThrowController(
        audioPort = audioPort
    )

    val impactResolver: CrateImpactResolver = CrateImpactResolver(
        particleLayer = engine.particleLayer,
        audioPort = audioPort
    )

    val victorySequence: PlatformerVictorySequence = PlatformerVictorySequence(
        audioPort = audioPort,
        hapticPort = hapticPort
    )

    val parallaxBackdrop: PlatformerParallaxBackdrop = PlatformerParallaxBackdrop(
        order = 100,
        stageWidth = stage.stageWidthPx
    )

    private val entityOrchestrator = SuperPixieEntityOrchestrator(
        audioPort = audioPort,
        hapticPort = hapticPort,
        combatSystem = combatSystem,
        throwController = throwController,
        impactResolver = impactResolver,
        victorySequence = victorySequence
    ).onScoreAdded { pts -> addScore(pts) }

    val activeGoombas: MutableList<GoombaEnemy> get() = entityOrchestrator.activeGoombas
    val activeKoopas: MutableList<KoopaEnemy> get() = entityOrchestrator.activeKoopas
    val activeCrates: MutableList<ThrowableCrate> get() = entityOrchestrator.activeCrates
    val activeMushrooms: MutableList<SuperMushroom> get() = entityOrchestrator.activeMushrooms

    private val playfieldRenderer = SuperPixiePlayfieldRenderer(
        order = 300,
        player = player,
        victorySequence = victorySequence,
        throwController = throwController,
        particleLayer = engine.particleLayer,
        activeCrates = activeCrates,
        activeGoombas = activeGoombas,
        activeKoopas = activeKoopas,
        activeMushrooms = activeMushrooms
    ).withFlagpoleProvider { stage.flagpole }

    private val worldInitializer = SuperPixieWorldInitializer(
        engine = engine,
        audioPort = audioPort,
        hapticPort = hapticPort
    ).withStageProvider { stage }
        .onScore { pts -> addScore(pts) }
        .onCoins { count -> addCoins(count) }
        .onSpawnMushroom { pos -> entityOrchestrator.spawnSuperMushroom(pos, stage.tilemap) }
        .onPlayerDefeated { handlePlayerDefeat() }
        .onVictoryCompleted { summary ->
            isVictory = true
            addScore(summary.timeBonusScore)
            updateUiState()
        }

    var score: Long = 0L
        private set
    var highScore: Long = 0L
        private set
    var coins: Int = 0
        private set
    var lives: Int = 3
        private set
    var timeRemaining: Float = 400f
        private set

    var isPaused: Boolean = false
        private set
    var isGameOver: Boolean = false
        private set
    var isVictory: Boolean = false
        private set
    var isSoundEnabled: Boolean = !audioPort.isMuted
        private set
    var isHapticEnabled: Boolean = hapticPort.isEnabled
        private set
    val hasNextLevel: Boolean = false

    private var wasActionPressedLastFrame: Boolean = false
    private val cameraFollowMode: PlatformerFollowViewMode

    private val _uiState = MutableStateFlow(SuperPixieUiState())
    val uiState: StateFlow<SuperPixieUiState> = _uiState.asStateFlow()

    init {
        cameraFollowMode = worldInitializer.createCameraFollowMode(stage.stageWidthPx, player)
        player.withDoubleJump(enabled = true)

        worldInitializer.configureEngineLayers(parallaxBackdrop, stage, playfieldRenderer)
        worldInitializer.wireAllSubsystems(
            player = player,
            stage = stage,
            combatSystem = combatSystem,
            impactResolver = impactResolver,
            victorySequence = victorySequence
        )
        entityOrchestrator.loadStageEntities(stage)
        audioPort.startMusic(MusicTrack.PLATFORMER_OVERWORLD)
        updateUiState()
    }

    fun update(dt: Float) {
        if (isPaused || isGameOver || isVictory) return

        if (victorySequence.isActive) {
            entityOrchestrator.updateVictorySequence(
                dt = dt,
                player = player,
                stage = stage,
                timeRemainingSeconds = timeRemaining.toInt(),
                camera = engine.camera,
                context = engine.context
            )
            updateUiState()
            return
        }

        updateStageTimer(dt)
        processPlayerInputs()
        updatePlayerPhysics(dt)
        entityOrchestrator.updateInteractiveEntities(dt, player, stage, engine.context)
        checkFlagpoleObjective()

        engine.particleLayer.update(dt, engine.context)
        engine.camera.update(dt, engine.context)
        entityOrchestrator.clampPlayerToPlayableBounds(player, cameraFollowMode, engine.camera)
        updateUiState()
    }

    private fun updateStageTimer(dt: Float) {
        if (timeRemaining > 0f) {
            timeRemaining = (timeRemaining - dt * 2.5f).coerceAtLeast(0f)
            if (timeRemaining <= 0f && player.isAlive) {
                handlePlayerDefeat()
            }
        }
    }

    private fun processPlayerInputs() {
        val input = inputPort ?: return
        val actionPressed = input.isActionPressed

        if (actionPressed && !wasActionPressedLastFrame) {
            handleActionPress(isAimingUp = input.isDuckPressed)
        }
        wasActionPressedLastFrame = actionPressed

        player.physics.setInput(
            moveX = input.moveX,
            run = input.isActionPressed,
            jump = input.isJumpPressed
        )
        player.physics.withDuck(input.isDuckPressed)
    }

    private fun handleActionPress(isAimingUp: Boolean) {
        if (player.isCarrying) {
            val thrown = player.throwCrateWithAim(isAimingUp, throwController)
            thrown?.let {
                audioPort.playSound(AudioEvent.CRATE_THROW)
                hapticPort.trigger(HapticFeedbackType.LIGHT)
            }
        } else {
            val picked = player.tryPickUpAdjacentCrate(activeCrates)
            if (picked != null) {
                audioPort.playSound(AudioEvent.POWERUP_PICKUP)
                hapticPort.trigger(HapticFeedbackType.LIGHT)
            }
        }
    }

    private fun updatePlayerPhysics(dt: Float) {
        player.physics.update(dt, stage.tilemap)
        player.update(dt, engine.context)

        if (player.position.y > stage.stageHeightPx + 16f && player.isAlive) {
            handlePlayerDefeat()
        }
    }

    private fun checkFlagpoleObjective() {
        val flagpole = stage.flagpole ?: return
        if (victorySequence.checkFlagpoleContact(player, flagpole)) {
            audioPort.stopMusic()
            victorySequence.triggerVictory(
                player = player,
                flagpole = flagpole,
                castle = stage.castle,
                remainingTimeSeconds = timeRemaining.toInt()
            )
        }
    }

    private fun handlePlayerDefeat() {
        player.defeat(engine.context)
        lives--
        audioPort.playSound(AudioEvent.GAME_OVER)
        hapticPort.trigger(HapticFeedbackType.HEAVY)
        if (lives <= 0) {
            isGameOver = true
            audioPort.stopMusic()
        } else {
            respawnPlayerAtStart()
        }
        updateUiState()
    }

    fun respawnPlayerAtStart() {
        player.isAlive = true
        player.isDefeated = false
        player.isVisible = true
        player.overrideAnimationState = null
        player.tier = PlayerTier.SMALL
        player.withPosition(stage.playerSpawnPosition)
        player.withVelocity(Vec2.ZERO)
        player.physics.setGrounded(true)
        player.grantInvulnerability(2.0f)
        cameraFollowMode.snapToTarget(engine.camera, player)
    }

    fun togglePause() {
        isPaused = !isPaused
        if (isPaused) {
            audioPort.pauseMusic()
        } else if (!isGameOver && !isVictory) {
            audioPort.resumeMusic()
        }
        updateUiState()
    }

    fun toggleSound(enabled: Boolean = !isSoundEnabled) {
        isSoundEnabled = enabled
        audioPort.isMuted = !enabled
        if (enabled) {
            audioPort.playSound(AudioEvent.BUTTON_CLICK)
        }
        updateUiState()
    }

    fun toggleHaptic(enabled: Boolean = !isHapticEnabled) {
        isHapticEnabled = enabled
        hapticPort.isEnabled = enabled
        if (enabled) {
            hapticPort.trigger(HapticFeedbackType.LIGHT)
        }
        updateUiState()
    }

    fun restartGame() {
        lives = 3
        score = 0L
        coins = 0
        timeRemaining = 400f
        isPaused = false
        isGameOver = false
        isVictory = false

        stage = World11LevelDefinition.createStage()
        worldInitializer.rebindStageLayers(stage)
        entityOrchestrator.loadStageEntities(stage)
        respawnPlayerAtStart()
        audioPort.startMusic(MusicTrack.PLATFORMER_OVERWORLD)
        updateUiState()
    }

    fun nextLevel() {
        restartGame()
    }

    fun addScore(amount: Long) {
        score += amount
        highScore = max(highScore, score)
    }

    fun addCoins(count: Int) {
        coins += count
        if (coins >= 100) {
            coins -= 100
            lives++
            audioPort.playSound(AudioEvent.SCORE_MILESTONE)
        }
    }

    private fun updateUiState() {
        _uiState.value = SuperPixieUiState(
            score = score,
            highScore = highScore,
            coins = coins,
            world = World11LevelDefinition.STAGE_NAME.removePrefix("WORLD "),
            timeRemaining = timeRemaining.toInt(),
            lives = lives,
            tier = player.tier,
            isCarryingCrate = player.isCarrying,
            isPaused = isPaused,
            isGameOver = isGameOver,
            isVictory = isVictory,
            isFlagpoleActive = victorySequence.isActive,
            isSoundEnabled = isSoundEnabled,
            isHapticEnabled = isHapticEnabled,
            timeBonus = victorySequence.timeBonusScore.toInt(),
            finalScore = score + victorySequence.timeBonusScore,
            hasNextLevel = hasNextLevel
        )
    }
}
