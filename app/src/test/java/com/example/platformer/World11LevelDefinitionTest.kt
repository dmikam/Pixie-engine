package com.example.platformer

import com.example.platformer.entities.crate.CrateState
import com.example.platformer.world.SpawnType
import com.example.platformer.world.World11LevelDefinition
import com.pixie.engine.core.math.Vec2
import com.pixie.engine.core.platformer.BlockContent
import com.pixie.engine.core.tilemap.TileType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class World11LevelDefinitionTest {

    @Test
    fun testZoneDimensionsAndRowIntegrity() {
        assertEquals(41, World11LevelDefinition.Zone.TRAINING_RUN.widthCols)
        assertEquals(50, World11LevelDefinition.Zone.PIPES_AND_PITS.widthCols)
        assertEquals(60, World11LevelDefinition.Zone.BRICK_PYRAMIDS.widthCols)
        assertEquals(59, World11LevelDefinition.Zone.FLAGPOLE_CASTLE.widthCols)

        val totalZoneCols = World11LevelDefinition.Zone.values().sumOf { it.widthCols }
        assertEquals(World11LevelDefinition.TOTAL_COLS, totalZoneCols)
        assertEquals(210, totalZoneCols)

        // Verify each zone has exactly 15 rows of correct character length
        assertEquals(15, World11LevelDefinition.ZONE_1_LINES.size)
        assertTrue(World11LevelDefinition.ZONE_1_LINES.all { it.length == 41 })

        assertEquals(15, World11LevelDefinition.ZONE_2_LINES.size)
        assertTrue(World11LevelDefinition.ZONE_2_LINES.all { it.length == 50 })

        assertEquals(15, World11LevelDefinition.ZONE_3_LINES.size)
        assertTrue(World11LevelDefinition.ZONE_3_LINES.all { it.length == 60 })

        assertEquals(15, World11LevelDefinition.ZONE_4_LINES.size)
        assertTrue(World11LevelDefinition.ZONE_4_LINES.all { it.length == 59 })

        val stageLines = World11LevelDefinition.getStageLines()
        assertEquals(15, stageLines.size)
        assertTrue(stageLines.all { it.length == 210 })
    }

    @Test
    fun testStageDimensionsAndScale() {
        val stage = World11LevelDefinition.createStage()

        assertEquals(210, stage.cols)
        assertEquals(15, stage.rows)
        assertEquals(16f, stage.tileSize, 0.001f)
        assertEquals(3360f, stage.stageWidthPx, 0.001f)
        assertEquals(240f, stage.stageHeightPx, 0.001f)
    }

    @Test
    fun testPlayerSpawnPosition() {
        val stage = World11LevelDefinition.createStage()

        // Col 3, Row 12 (3 * 16 = 48f, 12 * 16 = 192f)
        assertEquals(Vec2(48f, 192f), stage.playerSpawnPosition)
    }

    @Test
    fun testZone1Features() {
        val stage = World11LevelDefinition.createStage()

        // Flat ground in Zone 1 (cols 0..40)
        for (col in 0..40) {
            assertEquals("Col $col should be ground", TileType.GROUND, stage.tilemap.getTile(col, 13)?.type)
            assertEquals("Col $col should be bedrock", TileType.GROUND, stage.tilemap.getTile(col, 14)?.type)
        }

        // First ? coin block at col 16, row 9
        assertEquals(TileType.QUESTION_BLOCK, stage.tilemap.getTile(16, 9)?.type)
        assertEquals(BlockContent.Coin, stage.blockController.getBlockContent(16, 9))

        // Floating blocks at cols 21, 22, 23, row 9: ? (coin), B (brick), M (super mushroom)
        assertEquals(TileType.QUESTION_BLOCK, stage.tilemap.getTile(21, 9)?.type)
        assertEquals(BlockContent.Coin, stage.blockController.getBlockContent(21, 9))

        assertEquals(TileType.BRICK, stage.tilemap.getTile(22, 9)?.type)

        assertEquals(TileType.QUESTION_BLOCK, stage.tilemap.getTile(23, 9)?.type)
        assertEquals(BlockContent.SuperMushroom, stage.blockController.getBlockContent(23, 9))

        // First short 2-tile pipe at cols 28, 29 (row 11 top, row 12 body)
        assertEquals(TileType.PIPE_TOP_LEFT, stage.tilemap.getTile(28, 11)?.type)
        assertEquals(TileType.PIPE_TOP_RIGHT, stage.tilemap.getTile(29, 11)?.type)
        assertEquals(TileType.PIPE_BODY_LEFT, stage.tilemap.getTile(28, 12)?.type)
        assertEquals(TileType.PIPE_BODY_RIGHT, stage.tilemap.getTile(29, 12)?.type)

        // Introductory Goomba in Zone 1 at col 22, row 12
        val zone1Goombas = stage.goombas.filter { it.position.x < 41 * 16f }
        assertEquals(1, zone1Goombas.size)
        assertEquals(22 * 16f, zone1Goombas.first().position.x, 0.001f)
    }

    @Test
    fun testZone2FeaturesPipesPitsAndCrateStack() {
        val stage = World11LevelDefinition.createStage()

        // 3-tile pipe at cols 46, 47 (Zone 2 relative cols 5, 6): rows 10 (top), 11 (body), 12 (body)
        assertEquals(TileType.PIPE_TOP_LEFT, stage.tilemap.getTile(46, 10)?.type)
        assertEquals(TileType.PIPE_TOP_RIGHT, stage.tilemap.getTile(47, 10)?.type)
        assertEquals(TileType.PIPE_BODY_LEFT, stage.tilemap.getTile(46, 11)?.type)
        assertEquals(TileType.PIPE_BODY_LEFT, stage.tilemap.getTile(46, 12)?.type)

        // 4-tile pipe at cols 59, 60 (Zone 2 relative cols 18, 19): rows 9 (top), 10, 11, 12 (body)
        assertEquals(TileType.PIPE_TOP_LEFT, stage.tilemap.getTile(59, 9)?.type)
        assertEquals(TileType.PIPE_TOP_RIGHT, stage.tilemap.getTile(60, 9)?.type)
        assertEquals(TileType.PIPE_BODY_LEFT, stage.tilemap.getTile(59, 10)?.type)
        assertEquals(TileType.PIPE_BODY_LEFT, stage.tilemap.getTile(59, 11)?.type)
        assertEquals(TileType.PIPE_BODY_LEFT, stage.tilemap.getTile(59, 12)?.type)

        // Koopa patrolling between pipes at col 53
        val zone2Koopas = stage.koopas.filter { it.position.x in (41 * 16f)..(90 * 16f) }
        assertEquals(1, zone2Koopas.size)
        assertEquals(53 * 16f, zone2Koopas.first().position.x, 0.001f)

        // Stack of 3 crates at col 65 (Zone 2 relative col 24): rows 10, 11, 12
        val col65Crates = stage.crates.filter { (it.position.x - 65 * 16f) in -0.1f..0.1f }
        assertEquals(3, col65Crates.size)
        val sortedY = col65Crates.map { it.position.y }.sorted()
        assertEquals(10 * 16f, sortedY[0], 0.001f)
        assertEquals(11 * 16f, sortedY[1], 0.001f)
        assertEquals(12 * 16f, sortedY[2], 0.001f)

        // Pit gap at cols 74..75 (Zone 2 relative cols 33..34): rows 13 and 14 should have no ground
        for (pitCol in 74..75) {
            val groundTile = stage.tilemap.getTile(pitCol, 13)
            assertTrue("Tile at col $pitCol row 13 should be empty/null", groundTile == null || groundTile.type == TileType.EMPTY)
        }
    }

    @Test
    fun testZone3FeaturesPyramidsAndElevatedTargets() {
        val stage = World11LevelDefinition.createStage()

        // Stepped brick pyramid around cols 99..106 (Zone 3 relative 8..15)
        // Step 1: row 12 is BRICK
        assertEquals(TileType.BRICK, stage.tilemap.getTile(99, 12)?.type)
        // Step 2: rows 11..12 are BRICK
        assertEquals(TileType.BRICK, stage.tilemap.getTile(100, 11)?.type)
        assertEquals(TileType.BRICK, stage.tilemap.getTile(100, 12)?.type)
        // Peak: rows 9..12 are BRICK
        assertEquals(TileType.BRICK, stage.tilemap.getTile(102, 9)?.type)

        // High 1-Up mushroom block at col 102, row 6
        assertEquals(TileType.QUESTION_BLOCK, stage.tilemap.getTile(102, 6)?.type)
        assertEquals(BlockContent.SuperMushroom, stage.blockController.getBlockContent(102, 6))

        // Elevated Goomba at col 116, row 8 (Zone 3 relative col 25)
        val elevatedGoomba = stage.goombas.find { (it.position.x - 116 * 16f) in -0.1f..0.1f }
        assertNotNull("Should have elevated Goomba target", elevatedGoomba)
        assertEquals(8 * 16f, elevatedGoomba!!.position.y, 0.001f)
    }

    @Test
    fun testZone4FeaturesStaircaseFlagpoleAndCastle() {
        val stage = World11LevelDefinition.createStage()

        // 8-step staircase at cols 159..166 (Zone 4 relative cols 8..15):
        // Col 159 (Step 1): row 12 is GROUND (#)
        assertEquals(TileType.GROUND, stage.tilemap.getTile(159, 12)?.type)
        // Col 166 (Step 8): rows 5..12 are GROUND (#)
        for (r in 5..12) {
            assertEquals("Staircase step 8 at row $r should be solid", TileType.GROUND, stage.tilemap.getTile(166, r)?.type)
        }

        // Flagpole at col 175 (Zone 4 relative col 24):
        val flagpole = stage.flagpole
        assertNotNull("Flagpole must be present", flagpole)
        flagpole!!
        assertEquals(175, flagpole.col)
        assertEquals(3, flagpole.topRow)
        assertEquals(12, flagpole.bottomRow)
        assertEquals(3 * 16f, flagpole.topBallY, 0.001f)
        assertEquals(13 * 16f, flagpole.baseGroundY, 0.001f)

        // Flagpole score calculation
        assertEquals(5000L, flagpole.calculateScore(3 * 16f))
        assertEquals(100L, flagpole.calculateScore(12 * 16f))

        // Castle fortress at cols 191..197 (Zone 4 relative cols 40..46):
        val castle = stage.castle
        assertNotNull("Castle must be present", castle)
        castle!!
        assertEquals(191, castle.minCol)
        assertEquals(197, castle.maxCol)
        assertEquals(8, castle.minRow)
        assertEquals(12, castle.maxRow)
        assertEquals(191 * 16f, castle.bounds.left, 0.001f)
        assertEquals(8 * 16f, castle.bounds.top, 0.001f)
    }

    @Test
    fun testFluentBuilderConfiguration() {
        val customSpawn = Vec2(100f, 150f)
        val stage = World11LevelDefinition.builder()
            .withTileSize(32f)
            .withGoombaSpeed(42f)
            .withKoopaSpeed(36f)
            .withKoopaShellSpeed(210f)
            .withPlayerSpawn(customSpawn)
            .build()

        assertEquals(32f, stage.tileSize, 0.001f)
        assertEquals(6720f, stage.stageWidthPx, 0.001f) // 210 * 32
        assertEquals(480f, stage.stageHeightPx, 0.001f)  // 15 * 32
        assertEquals(customSpawn, stage.playerSpawnPosition)
        assertEquals(42f, stage.goombas.first().patrolSpeed, 0.001f)
    }

    @Test
    fun testRespawnEntitiesIntegrity() {
        val stage = World11LevelDefinition.createStage()
        val originalGoombaCount = stage.goombas.size
        val originalKoopaCount = stage.koopas.size
        val originalCrateCount = stage.crates.size

        assertTrue(originalGoombaCount >= 5)
        assertTrue(originalKoopaCount >= 2)
        assertTrue(originalCrateCount >= 5)

        val freshBundle = stage.respawnEntities()
        assertEquals(originalGoombaCount, freshBundle.goombas.size)
        assertEquals(originalKoopaCount, freshBundle.koopas.size)
        assertEquals(originalCrateCount, freshBundle.crates.size)
    }
}
