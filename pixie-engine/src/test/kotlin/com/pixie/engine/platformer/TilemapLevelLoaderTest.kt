package com.pixie.engine.platformer

import com.pixie.engine.core.entity.PixieObject
import com.pixie.engine.core.math.Vec2
import com.pixie.engine.core.platformer.BlockContent
import com.pixie.engine.core.platformer.TileToken
import com.pixie.engine.core.platformer.TilemapLevelLoader
import com.pixie.engine.core.tilemap.TileType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TilemapLevelLoaderTest {

    @Test
    fun testStandardPlatformerTokensAndCustomEntityRegistry() {
        val ascii = """
            ..........
            ..?.M.B...
            .P..E..F..
            ##########
        """.trimIndent()

        val loader = TilemapLevelLoader<PixieObject>()
            .withTileSize(16f)
            .registerSpawnToken('E', tokenId = "slime") { ctx ->
                PixieObject(id = "slime_${ctx.col}_${ctx.row}", position = ctx.position)
            }

        val level = loader.load(ascii)

        assertEquals(10, level.cols)
        assertEquals(4, level.rows)
        assertEquals(160f, level.stageWidthPx, 0.001f)
        assertEquals(64f, level.stageHeightPx, 0.001f)
        assertEquals(Vec2(16f, 32f), level.playerSpawnPosition)

        assertEquals(TileType.QUESTION_BLOCK, level.tilemap.getTile(2, 1)?.type)
        assertEquals(BlockContent.Coin, level.blockController.getBlockContent(2, 1))
        assertEquals(TileType.QUESTION_BLOCK, level.tilemap.getTile(4, 1)?.type)
        assertEquals(BlockContent.SuperMushroom, level.blockController.getBlockContent(4, 1))
        assertEquals(TileType.BRICK, level.tilemap.getTile(6, 1)?.type)
        assertEquals(TileType.FLAG_POLE, level.tilemap.getTile(7, 2)?.type)

        assertEquals(1, level.entities.size)
        assertEquals("slime_4_2", level.entities.first().id)
        assertEquals(Vec2(64f, 32f), level.entities.first().position)

        assertEquals(2, level.spawnPoints.size)
        assertEquals(listOf(7 to 2), level.markers[TileToken.MARKER_FLAGPOLE])
    }

    @Test
    fun testBlankRegistryAndCustomTokensOverrideDefaults() {
        val loader = TilemapLevelLoader<String>(tileSize = 24f, registerDefaults = false)
            .withDefaultPlayerSpawn(Vec2(12f, 24f))
            .registerTileToken('#', TileType.GROUND)
            .registerTileToken('^', TileType.SPIKE_HAZARD, markerTag = "spikes")
            .registerMarkerToken('@', "checkpoint")
            .registerSpawnToken('X', tokenId = "crate") { ctx -> "crate@${ctx.col},${ctx.row}" }

        val level = loader.load(
            listOf(
                "..^.@.",
                "..X...",
                "######"
            )
        )

        assertEquals(Vec2(12f, 24f), level.playerSpawnPosition)
        assertEquals(TileType.SPIKE_HAZARD, level.tilemap.getTile(2, 0)?.type)
        assertNull(level.tilemap.getTile(4, 0))
        assertEquals(listOf(2 to 0), level.markers["spikes"])
        assertEquals(listOf(4 to 0), level.markers["checkpoint"])
        assertEquals(listOf("crate@2,1"), level.entities)
        assertEquals(Vec2(48f, 24f), level.spawnPoints.single().position)
    }

    @Test
    fun testRespawnEntitiesProducesFreshInstances() {
        val loader = TilemapLevelLoader<PixieObject>()
            .registerSpawnTokens('E', 'e', tokenId = "enemy") { ctx ->
                PixieObject(id = "enemy_${ctx.col}_${ctx.row}", position = ctx.position)
            }

        val level = loader.load(
            listOf(
                ".E..e.",
                "######"
            )
        )

        assertEquals(2, level.entities.size)
        val respawned = level.respawnEntities()
        assertEquals(2, respawned.size)
        assertNotSame(level.entities[0], respawned[0])
        assertEquals(level.entities[0].position, respawned[0].position)
        assertTrue(respawned.all { it.id.startsWith("enemy_") })
    }
}
