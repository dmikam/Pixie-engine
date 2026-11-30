package com.pixie.engine.core.platformer

import com.pixie.engine.core.math.Vec2
import com.pixie.engine.core.tilemap.TileType
import com.pixie.engine.core.tilemap.TilemapChunkLayer

/**
 * Immutable metadata record for a parsed entity or player spawn point in a tilemap grid.
 */
data class EntitySpawnPoint(
    val col: Int,
    val row: Int,
    val tokenId: String,
    val position: Vec2,
    val char: Char = ' '
)

/**
 * Contextual inputs supplied to custom entity spawn factories during level loading.
 */
data class TilemapSpawnContext(
    val col: Int,
    val row: Int,
    val char: Char,
    val tileSize: Float,
    val position: Vec2,
    val tilemap: TilemapChunkLayer,
    val blockController: InteractiveBlockController
)

/**
 * Declarative character-token descriptor used by [TilemapLevelLoader] to translate
 * ASCII grid cells into terrain tiles, interactive blocks, markers, or spawned entities.
 */
sealed class TileToken<out T> {
    data object Empty : TileToken<Nothing>()

    data class Terrain(
        val tileType: TileType,
        val markerTag: String? = null
    ) : TileToken<Nothing>()

    data class InteractiveBlock(
        val content: BlockContent,
        val tileType: TileType = TileType.QUESTION_BLOCK
    ) : TileToken<Nothing>()

    data class PlayerSpawn(
        val tokenId: String = DEFAULT_PLAYER_TOKEN_ID
    ) : TileToken<Nothing>()

    data class Marker(
        val markerTag: String
    ) : TileToken<Nothing>()

    data class EntitySpawn<T>(
        val tokenId: String,
        val factory: (TilemapSpawnContext) -> T?
    ) : TileToken<T>()

    companion object {
        const val DEFAULT_PLAYER_TOKEN_ID = "player"
        const val MARKER_FLAGPOLE = "flagpole"
        const val MARKER_CASTLE = "castle"
    }
}
