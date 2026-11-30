package com.example.platformer

import com.example.platformer.entities.GoombaEnemy
import com.example.platformer.entities.crate.CrateState
import com.example.platformer.world.VictoryPhase
import com.example.platformer.world.World11LevelDefinition
import com.pixie.android.input.DualModeInputAdapter
import com.pixie.engine.core.math.Vec2
import com.pixie.engine.core.platformer.PlatformerEnemyState
import com.pixie.engine.core.platformer.PlayerFacing
import com.pixie.engine.core.platformer.PlayerTier
import com.pixie.engine.core.ports.AudioEvent
import com.pixie.engine.core.ports.AudioPort
import com.pixie.engine.core.ports.HapticFeedbackType
import com.pixie.engine.core.ports.HapticPort
import com.pixie.engine.core.tilemap.TileType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SuperPixieGameCoordinatorTest {

    private class TestAudioPort : AudioPort {
        val playedEvents = mutableListOf<AudioEvent>()
        val startedTracks = mutableListOf<com.pixie.engine.core.ports.MusicTrack>()
        var pauseCount = 0
        var resumeCount = 0
        var stopCount = 0
        override var isMuted: Boolean = false
        override fun playSound(event: AudioEvent) {
            playedEvents.add(event)
        }
        override fun startMusic(track: com.pixie.engine.core.ports.MusicTrack) {
            startedTracks.add(track)
        }
        override fun pauseMusic() {
            pauseCount++
        }
        override fun resumeMusic() {
            resumeCount++
        }
        override fun stopMusic() {
            stopCount++
        }
    }

    private class TestHapticPort : HapticPort {
        val triggeredTypes = mutableListOf<HapticFeedbackType>()
        override var isEnabled: Boolean = true
        override fun trigger(type: HapticFeedbackType) {
            triggeredTypes.add(type)
        }
    }

    private data class TestHarness(
        val coordinator: SuperPixieGameCoordinator,
        val audio: TestAudioPort,
        val haptic: TestHapticPort,
        val input: DualModeInputAdapter
    )

    private fun createHarness(): TestHarness {
        val audio = TestAudioPort()
        val haptic = TestHapticPort()
        val input = DualModeInputAdapter()
        val coordinator = SuperPixieGameCoordinator(
            audioPort = audio,
            hapticPort = haptic,
            inputPort = input
        )
        return TestHarness(coordinator, audio, haptic, input)
    }

    @Test
    fun `initial setup configures world 1-1, grounded player, 3 lives and default metrics`() {
        val (coordinator, _, _, _) = createHarness()
        val state = coordinator.uiState.value

        assertEquals("1-1", state.world)
        assertEquals(3, coordinator.lives)
        assertEquals(3, state.lives)
        assertEquals(0L, coordinator.score)
        assertEquals(0, coordinator.coins)
        assertEquals(400, state.timeRemaining)
        assertEquals(World11LevelDefinition.DEFAULT_PLAYER_SPAWN, coordinator.player.position)
        assertTrue(coordinator.player.physics.isGrounded)
        assertEquals(PlayerTier.SMALL, coordinator.player.tier)
        assertFalse(state.isPaused)
        assertFalse(state.isGameOver)
        assertFalse(state.isVictory)
        assertFalse(coordinator.hasNextLevel)
        assertFalse(state.hasNextLevel)
        assertTrue(coordinator.activeGoombas.isNotEmpty())
        assertTrue(coordinator.activeKoopas.isNotEmpty())
        assertTrue(coordinator.activeCrates.isNotEmpty())
        assertNotNull(coordinator.stage.flagpole)
        assertNotNull(coordinator.stage.castle)
    }

    @Test
    fun `right directional input accelerates player forward with momentum`() {
        val (coordinator, _, _, input) = createHarness()
        val startX = coordinator.player.position.x

        input.setButtonMoveX(1f)
        repeat(15) { coordinator.update(1f / 60f) }

        val acceleratedVx = coordinator.player.velocityX
        assertTrue("Player velocity X should accelerate positively", acceleratedVx > 0f)
        assertTrue("Player X should advance rightward", coordinator.player.position.x > startX)
        assertEquals(PlayerFacing.RIGHT, coordinator.player.physics.facing)

        // Release input and verify horizontal momentum carries forward while decelerating
        input.setButtonMoveX(0f)
        coordinator.update(1f / 60f)
        assertTrue("Momentum should persist briefly after release", coordinator.player.velocityX > 0f)
        assertTrue("Friction should begin decelerating player", coordinator.player.velocityX < acceleratedVx)
    }

    @Test
    fun `jump input triggers vertical velocity and airborne state`() {
        val (coordinator, audio, haptic, input) = createHarness()
        val startY = coordinator.player.position.y

        input.setButtonJump(true)
        coordinator.update(1f / 60f)

        assertTrue("Jump must impart negative vertical velocity", coordinator.player.velocityY < 0f)
        assertFalse("Player should become airborne on jump", coordinator.player.physics.isGrounded)
        assertTrue("Player Y should ascend", coordinator.player.position.y < startY)
        assertTrue(audio.playedEvents.contains(AudioEvent.PLATFORMER_JUMP))
        assertTrue(haptic.triggeredTypes.contains(HapticFeedbackType.LIGHT))
    }

    @Test
    fun `jumping into question block triggers head bonk recoil, converts to used block and awards coin`() {
        val (coordinator, audio, _, input) = createHarness()
        // First '?' coin block in Zone 1 is at col 16, row 9 (x=256, y=144)
        val qCol = 16
        val qRow = 9
        assertEquals(TileType.QUESTION_BLOCK, coordinator.stage.tilemap.getTile(qCol, qRow)?.type)

        coordinator.player
            .withPosition(Vec2(qCol * 16f, 192f))
            .withVelocity(Vec2.ZERO)
        coordinator.player.physics.setGrounded(true)

        input.setButtonJump(true)
        var bonked = false
        for (frame in 0 until 40) {
            coordinator.update(1f / 60f)
            val tile = coordinator.stage.tilemap.getTile(qCol, qRow)
            if (tile?.type == TileType.USED_BLOCK) {
                bonked = true
                assertTrue(
                    "Block should exhibit head bonk recoil",
                    tile.bumpVelocityY < 0f || tile.bumpOffsetY < 0f
                )
                break
            }
        }

        assertTrue("Player jump should bonk the '?' block", bonked)
        assertEquals(1, coordinator.coins)
        assertEquals(200L, coordinator.score)
        assertTrue(audio.playedEvents.contains(AudioEvent.COIN_DING))
    }

    @Test
    fun `falling onto enemy top triggers stomp, squashes enemy, and bounces player upward`() {
        val (coordinator, audio, haptic, _) = createHarness()
        val goomba = coordinator.activeGoombas.first()
        goomba.withPosition(Vec2(160f, 192f))

        // Place falling player slightly above Goomba's top edge
        coordinator.player
            .withPosition(Vec2(160f, goomba.position.y - 14f))
            .withVelocity(Vec2(0f, 150f))
        coordinator.player.physics.setGrounded(false)

        coordinator.update(1f / 60f)

        assertEquals(PlatformerEnemyState.STOMPED, goomba.state)
        assertTrue("Stomp must bounce player upward", coordinator.player.velocityY < 0f)
        assertEquals(100L, coordinator.score)
        assertTrue(audio.playedEvents.contains(AudioEvent.ENEMY_STOMP))
        assertTrue(haptic.triggeredTypes.contains(HapticFeedbackType.MEDIUM))
    }

    @Test
    fun `lateral contact with enemy damages player and triggers invulnerability or life loss`() {
        val (coordinator, audio, _, _) = createHarness()
        val goomba = coordinator.activeGoombas.first()
        goomba.withPosition(Vec2(160f, 192f))

        // 1. Super tier lateral hit downgrades to SMALL and grants invulnerability without life loss
        coordinator.player
            .withPlayerTier(PlayerTier.SUPER)
            .withPosition(Vec2(154f, 184f))
            .withVelocity(Vec2.ZERO)
        coordinator.player.physics.setGrounded(true)
        coordinator.player.invulnerabilityTimer = 0f
        coordinator.player.isInvulnerable = false

        coordinator.update(1f / 60f)

        assertEquals(PlayerTier.SMALL, coordinator.player.tier)
        assertTrue("Super player hit must trigger invulnerability", coordinator.player.isInvulnerable)
        assertEquals(3, coordinator.lives)
        assertTrue(audio.playedEvents.contains(AudioEvent.HIT))

        // 2. Small tier lateral hit (without i-frames) costs a life and respawns with i-frames
        coordinator.player.invulnerabilityTimer = 0f
        coordinator.player.isInvulnerable = false
        coordinator.player
            .withPosition(Vec2(goomba.position.x - 4f, goomba.position.y))
            .withVelocity(Vec2.ZERO)

        coordinator.update(1f / 60f)

        assertEquals(2, coordinator.lives)
        assertTrue(coordinator.player.isInvulnerable)
        assertEquals(coordinator.stage.playerSpawnPosition, coordinator.player.position)
        assertTrue(audio.playedEvents.contains(AudioEvent.GAME_OVER))
    }

    @Test
    fun `action button adjacent to crate picks up crate and attaches above player head`() {
        val (coordinator, audio, _, input) = createHarness()
        // Select a standalone ground-level crate at row 12 (no stacked crate above)
        val crate = coordinator.activeCrates.first { candidate ->
            candidate.position.y >= 190f &&
                coordinator.activeCrates.none { other -> other !== candidate && other.position.x == candidate.position.x }
        }

        coordinator.player
            .withPosition(Vec2(crate.position.x - 14f, crate.position.y))
            .withVelocity(Vec2.ZERO)
            .withFacing(PlayerFacing.RIGHT)
        coordinator.player.physics.setGrounded(true)

        input.setButtonAction(true)
        coordinator.update(1f / 60f)

        assertTrue("Player should carry the crate", coordinator.player.isCarrying)
        assertEquals(crate, coordinator.player.carriedObject)
        assertEquals(CrateState.CARRIED, crate.state)
        assertTrue("Carried crate must attach overhead", crate.position.y < coordinator.player.position.y)
        assertTrue(coordinator.uiState.value.isCarryingCrate)
        assertTrue(audio.playedEvents.contains(AudioEvent.POWERUP_PICKUP))
    }

    @Test
    fun `throwing carried crate creates airborne projectile and smashes targets`() {
        val (coordinator, audio, _, input) = createHarness()
        val crate = coordinator.activeCrates.first { candidate ->
            candidate.position.y >= 190f &&
                coordinator.activeCrates.none { other -> other !== candidate && other.position.x == candidate.position.x }
        }

        // Pick up crate on frame 1
        coordinator.player
            .withPosition(Vec2(crate.position.x - 14f, crate.position.y))
            .withVelocity(Vec2.ZERO)
            .withFacing(PlayerFacing.RIGHT)
        coordinator.player.physics.setGrounded(true)
        input.setButtonAction(true)
        coordinator.update(1f / 60f)
        assertTrue(coordinator.player.isCarrying)

        // Release action button so edge-triggered throw fires on next press
        input.setButtonAction(false)
        coordinator.update(1f / 60f)

        // Place an enemy target directly in the forward throw trajectory arc
        val targetGoomba = GoombaEnemy(
            position = Vec2(coordinator.player.position.x + 96f, coordinator.player.position.y),
            direction = 0f,
            patrolSpeed = 0f,
            tilemap = coordinator.stage.tilemap
        )
        coordinator.activeGoombas.add(targetGoomba)

        // Press action button to throw
        input.setButtonAction(true)
        coordinator.update(1f / 60f)

        assertFalse(coordinator.player.isCarrying)
        assertEquals(CrateState.THROWN_AIRBORNE, crate.state)
        assertTrue(coordinator.throwController.activeAirborneCrates.contains(crate))
        assertTrue(audio.playedEvents.contains(AudioEvent.CRATE_THROW))

        // Advance simulation until thrown crate impacts target Goomba
        repeat(40) {
            if (!targetGoomba.isDefeated) {
                coordinator.update(1f / 60f)
            }
        }

        assertTrue("Thrown crate should defeat target Goomba", targetGoomba.isDefeated)
        assertEquals(CrateState.SHATTERED, crate.state)
        assertTrue("Smashing enemy should award points", coordinator.score >= 200L)
    }

    @Test
    fun `touching flagpole stops timer, slides player down, and triggers stage victory`() {
        val (coordinator, audio, _, _) = createHarness()
        val flagpole = coordinator.stage.flagpole!!
        val timeBeforeTouch = coordinator.timeRemaining

        coordinator.player
            .withPosition(Vec2(flagpole.poleBounds.left, flagpole.topBallY + 16f))
            .withVelocity(Vec2.ZERO)
        coordinator.player.physics.setGrounded(false)

        // First update triggers flagpole contact
        coordinator.update(1f / 60f)

        assertTrue(coordinator.victorySequence.isActive)
        assertEquals(VictoryPhase.FLAG_SLIDE, coordinator.victorySequence.phase)
        assertTrue(coordinator.victorySequence.isTimerFrozen)
        assertTrue(audio.playedEvents.contains(AudioEvent.STAGE_CLEAR))

        // Timer remains frozen during slide and march to castle
        val timeAfterTouch = coordinator.timeRemaining
        repeat(600) {
            if (!coordinator.isVictory) {
                coordinator.update(1f / 60f)
                assertEquals(timeAfterTouch, coordinator.timeRemaining, 0.001f)
            }
        }

        assertTrue(timeAfterTouch <= timeBeforeTouch)
        assertTrue("Victory modal state must trigger after castle entry", coordinator.isVictory)
        assertTrue(coordinator.uiState.value.isVictory)
        assertTrue(coordinator.victorySequence.isCompleted)
        assertTrue("Victory must award flagpole and time bonus points", coordinator.score > 0L)
    }

    @Test
    fun `running left stops at left screen edge and player never leaves viewport`() {
        val (coordinator, _, _, input) = createHarness()

        // First advance right to scroll camera forward, then run back left
        input.setButtonMoveX(1f)
        input.setButtonAction(true)
        repeat(150) { coordinator.update(1f / 60f) }

        val camXAfterRun = coordinator.engine.camera.position.x
        assertTrue("Camera should have scrolled forward during sprint", camXAfterRun > 20f)
        val screenXRight = coordinator.player.position.x - camXAfterRun
        assertTrue(
            "Player must stay inside established screen range while sprinting right (was $screenXRight)",
            screenXRight in 4f..164f
        )

        // Now run left continuously toward the locked left screen edge
        input.setButtonMoveX(-1f)
        repeat(180) { coordinator.update(1f / 60f) }

        val finalScreenX = coordinator.player.position.x - coordinator.engine.camera.position.x
        assertTrue("Player must not leave left screen boundary (screenX=$finalScreenX)", finalScreenX >= 3.9f)
        assertTrue("Player must remain inside viewport width", finalScreenX <= 240f)
    }

    @Test
    fun `player renders animated sprites across walk, jump, facing, and super tiers`() {
        val (coordinator, _, _, input) = createHarness()

        val idleSprite = coordinator.player.getCurrentSprite()
        assertEquals(16, idleSprite.width)
        assertEquals(16, idleSprite.height)

        // Walk right across multiple frames and confirm sprite animation advances frames
        input.setButtonMoveX(1f)
        val observedWalkSprites = mutableSetOf<com.pixie.engine.core.sprite.PixelSprite>()
        repeat(24) {
            coordinator.update(1f / 60f)
            observedWalkSprites.add(coordinator.player.getCurrentSprite())
        }
        assertTrue("Walking must cycle through multiple animated sprite frames", observedWalkSprites.size >= 2)

        // Facing left produces a horizontally flipped sprite distinct from right-facing
        val rightWalkSprite = coordinator.player.getCurrentSprite()
        coordinator.player.withFacing(PlayerFacing.LEFT)
        val leftWalkSprite = coordinator.player.getCurrentSprite()
        assertFalse("Left-facing sprite must be flipped relative to right-facing", rightWalkSprite == leftWalkSprite)

        // Upgrade to SUPER tier switches to taller 16x24 sprite set
        coordinator.player.upgradeTier()
        assertEquals(PlayerTier.SUPER, coordinator.player.tier)
        val superSprite = coordinator.player.getCurrentSprite()
        assertEquals(16, superSprite.width)
        assertEquals(24, superSprite.height)

        // Render passes animated sprite rather than a flat rectangle
        var drewSprite = false
        var drewRect = false
        val recordingBatch = object : com.pixie.engine.core.ports.RenderBatchPort {
            override val resolution = coordinator.engine.camera.viewport
            override var pixelsGap: Int = 0
            override var isCurrentLayerGridEnabled: Boolean = false
            override fun fillBackground(color: Int) {}
            override fun drawPixelRect(x: Float, y: Float, width: Float, height: Float, color: Int, saturation: Float, alpha: Float) {
                drewRect = true
            }
            override fun drawSprite(sprite: com.pixie.engine.core.sprite.PixelSprite, x: Float, y: Float, saturation: Float, alpha: Float) {
                drewSprite = true
            }
            override fun drawMotionBlur(sprite: com.pixie.engine.core.sprite.PixelSprite, trail: List<Vec2>, strength: Float, saturation: Float) {}
            override fun drawText(text: String, x: Float, y: Float, color: Int, sizePx: Float) {}
        }
        coordinator.player.render(recordingBatch, coordinator.engine.camera)
        assertTrue("Player render must draw an animated sprite", drewSprite)
        assertFalse("Player render must no longer draw a static rectangle", drewRect)
    }

    @Test
    fun `eating super mushroom grows player upward and keeps feet aligned with ground`() {
        val (coordinator, audio, _, _) = createHarness()
        // Ground in Zone 1 starts at row 13 (top = 13 * 16 = 208f).
        val groundTopY = 13 * 16f
        assertEquals(192f, coordinator.player.position.y, 0.001f)
        assertEquals(groundTopY, coordinator.player.bounds.bottom, 0.001f)

        // Spawn an active moving mushroom right at the player's position
        val mushroom = com.pixie.engine.core.platformer.SuperMushroom(
            position = Vec2(coordinator.player.position.x, groundTopY - 16f),
            state = com.pixie.engine.core.platformer.MushroomState.MOVING,
            tilemap = coordinator.stage.tilemap
        )
        coordinator.activeMushrooms.add(mushroom)

        // Step multiple frames after eating the mushroom
        repeat(15) {
            coordinator.update(1f / 60f)
        }

        assertEquals(PlayerTier.SUPER, coordinator.player.tier)
        assertEquals(24f, coordinator.player.size.y, 0.001f)
        assertTrue(coordinator.player.physics.isGrounded)
        assertEquals("Super player Y should be 184f (8px taller above ground)", groundTopY - 24f, coordinator.player.position.y, 0.001f)
        assertEquals("Super player feet must stay flush on ground level", groundTopY, coordinator.player.bounds.bottom, 0.001f)
        assertTrue(audio.playedEvents.contains(AudioEvent.POWERUP_COLLECT))
    }

    @Test
    fun `double jump clears 4-tile tall pipe and spawns air-jump effects`() {
        val (coordinator, audio, haptic, input) = createHarness()
        val groundTopY = 13 * 16f // 208f
        val fourTilePipeTopY = 9 * 16f // 144f (64px above ground)

        // First jump from ground
        input.setButtonJump(true)
        coordinator.update(1f / 60f)
        assertFalse(coordinator.player.physics.isGrounded)
        assertEquals(1, coordinator.player.physics.airJumpsRemaining)

        // Hold jump toward single-jump apex
        var minSingleJumpY = coordinator.player.position.y
        repeat(18) {
            coordinator.update(1f / 60f)
            if (coordinator.player.position.y < minSingleJumpY) {
                minSingleJumpY = coordinator.player.position.y
            }
        }
        val singleJumpFeetHeight = groundTopY - (minSingleJumpY + coordinator.player.size.y)
        assertTrue("Single jump alone should be under 64px (was $singleJumpFeetHeight)", singleJumpFeetHeight < 64f)

        // Release and press jump again in mid-air for double jump
        input.setButtonJump(false)
        coordinator.update(1f / 60f)
        input.setButtonJump(true)
        coordinator.update(1f / 60f)

        assertEquals(0, coordinator.player.physics.airJumpsRemaining)
        assertTrue("Air jump should spawn puff particles", coordinator.engine.particleLayer.activeParticles.isNotEmpty())
        assertTrue(audio.playedEvents.contains(AudioEvent.PLATFORMER_JUMP_SUPER))
        assertTrue(haptic.triggeredTypes.contains(HapticFeedbackType.DOUBLE_TAP))

        // Track double-jump apex and confirm feet rise cleanly above 4-tile pipe top (144f)
        var minDoubleJumpY = coordinator.player.position.y
        repeat(25) {
            coordinator.update(1f / 60f)
            if (coordinator.player.position.y < minDoubleJumpY) {
                minDoubleJumpY = coordinator.player.position.y
            }
        }
        val doubleJumpFeetY = minDoubleJumpY + coordinator.player.size.y
        assertTrue(
            "Double jump feet ($doubleJumpFeetY) must clear 4-tile pipe top ($fourTilePipeTopY)",
            doubleJumpFeetY < fourTilePipeTopY
        )
    }

    @Test
    fun `background chiptune music starts on launch, pauses on pause, and restarts on replay`() {
        val (coordinator, audio, _, _) = createHarness()

        assertEquals(
            listOf(com.pixie.engine.core.ports.MusicTrack.PLATFORMER_OVERWORLD),
            audio.startedTracks
        )

        coordinator.togglePause()
        assertEquals(1, audio.pauseCount)

        coordinator.togglePause()
        assertEquals(1, audio.resumeCount)

        coordinator.restartGame()
        assertEquals(2, audio.startedTracks.size)
    }
}
