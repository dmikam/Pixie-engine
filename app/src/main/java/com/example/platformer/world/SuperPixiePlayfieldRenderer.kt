package com.example.platformer.world

import com.example.platformer.entities.GoombaEnemy
import com.example.platformer.entities.KoopaEnemy
import com.example.platformer.entities.PlatformerPlayer
import com.example.platformer.entities.crate.CrateThrowController
import com.example.platformer.entities.crate.ThrowableCrate
import com.pixie.engine.core.camera.PixieCamera
import com.pixie.engine.core.context.GameContext
import com.pixie.engine.core.layer.PixieLayer
import com.pixie.engine.core.particle.ParticleLayer
import com.pixie.engine.core.platformer.SuperMushroom
import com.pixie.engine.core.ports.RenderBatchPort

/**
 * Dedicated rendering layer for the Super Pixie playfield entities, crates, enemies,
 * items, flagpole goal, hero sprite, and particle effects.
 */
class SuperPixiePlayfieldRenderer(
    override val order: Int = 300,
    private val player: PlatformerPlayer,
    private val victorySequence: PlatformerVictorySequence,
    private val throwController: CrateThrowController,
    private val particleLayer: ParticleLayer,
    private val activeCrates: List<ThrowableCrate>,
    private val activeGoombas: List<GoombaEnemy>,
    private val activeKoopas: List<KoopaEnemy>,
    private val activeMushrooms: List<SuperMushroom>,
    private var flagpoleProvider: () -> FlagpoleInfo? = { null }
) : PixieLayer {

    override val name: String = "Platformer_PlayfieldLayer"
    override var isEnabled: Boolean = true
    override var isGridEnabled: Boolean = false

    fun withFlagpoleProvider(provider: () -> FlagpoleInfo?): SuperPixiePlayfieldRenderer = apply {
        flagpoleProvider = provider
    }

    override fun update(dt: Float, context: GameContext) {
        // Simulation updates are orchestrated explicitly by SuperPixieEntityOrchestrator.
    }

    override fun render(batch: RenderBatchPort, camera: PixieCamera, context: GameContext) {
        flagpoleProvider()?.let { pole ->
            victorySequence.renderFlag(batch, camera, pole)
        }

        renderCrates(batch, camera)
        renderEnemies(batch, camera)
        renderCollectibles(batch, camera)

        player.render(batch, camera)
        particleLayer.render(batch, camera, context)
    }

    private fun renderCrates(batch: RenderBatchPort, camera: PixieCamera) {
        for (crate in activeCrates) {
            crate.render(batch, camera)
        }
        for (airborneCrate in throwController.activeAirborneCrates) {
            airborneCrate.render(batch, camera)
        }
    }

    private fun renderEnemies(batch: RenderBatchPort, camera: PixieCamera) {
        for (goomba in activeGoombas) {
            goomba.render(batch, camera)
        }
        for (koopa in activeKoopas) {
            koopa.render(batch, camera)
        }
    }

    private fun renderCollectibles(batch: RenderBatchPort, camera: PixieCamera) {
        for (mushroom in activeMushrooms) {
            mushroom.render(batch, camera)
        }
    }
}
