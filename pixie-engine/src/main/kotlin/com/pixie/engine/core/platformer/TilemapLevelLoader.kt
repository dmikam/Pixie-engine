package com.pixie.engine.core.platformer

import com.pixie.engine.core.math.Vec2
import com.pixie.engine.core.tilemap.TileType
import com.pixie.engine.core.tilemap.TilemapChunkLayer

/**
 * Generic tilemap level payload produced by [TilemapLevelLoader].
 */
data class LoadedTilemapLevel<T>(
    val cols: Int,
    val rows: Int,
    val tileSize: Float,
    val tilemap: TilemapChunkLayer,
    val blockController: InteractiveBlockController,
    val entities: List<T>,
    val playerSpawnPosition: Vec2,
    val spawnPoints: List<EntitySpawnPoint> = emptyList(),
    val blockContents: Map<Pair<Int, Int>, BlockContent> = emptyMap(),
    val markers: Map<String, List<Pair<Int, Int>>> = emptyMap(),
    private val entityRespawner: ((EntitySpawnPoint, TilemapChunkLayer, InteractiveBlockController) -> T?)? = null
) {
    val stageWidthPx: Float get() = cols * tileSize
    val stageHeightPx: Float get() = rows * tileSize

    fun respawnEntities(
        customTilemap: TilemapChunkLayer? = null,
        customBlockController: InteractiveBlockController? = null
    ): List<T> {
        val respawner = entityRespawner ?: return emptyList()
        val targetTilemap = customTilemap ?: tilemap
        val targetBlockController = customBlockController ?: blockController
        return spawnPoints.mapNotNull { point ->
            respawner(point, targetTilemap, targetBlockController)
        }
    }
}

/**
 * Generalized ASCII tilemap level loader with a configurable character-token registry.
 *
 * Translates multi-line ASCII level definitions into [LoadedTilemapLevel] instances containing
 * terrain tiles, interactive blocks, named region markers, player spawn positions, and
 * generic spawned entities of type [T].
 */
class TilemapLevelLoader<T>(
    var tileSize: Float = DEFAULT_TILE_SIZE,
    var defaultPlayerSpawn: Vec2 = DEFAULT_PLAYER_SPAWN,
    registerDefaults: Boolean = true
) {
    private val tokenRegistry = mutableMapOf<Char, TileToken<T>>()

    private class LoadAccumulator<T>(tileSize: Float) {
        val tilemap = TilemapChunkLayer(tileSize = tileSize)
        val blockController = InteractiveBlockController(tilemap)
        val entities = mutableListOf<T>()
        val spawnPoints = mutableListOf<EntitySpawnPoint>()
        val blockContents = mutableMapOf<Pair<Int, Int>, BlockContent>()
        val markers = mutableMapOf<String, MutableList<Pair<Int, Int>>>()
        var parsedPlayerSpawn: Vec2? = null
    }

    init {
        if (registerDefaults) {
            registerStandardPlatformerTokens()
        }
    }

    fun withTileSize(size: Float): TilemapLevelLoader<T> = apply {
        this.tileSize = size
    }

    fun withDefaultPlayerSpawn(pos: Vec2): TilemapLevelLoader<T> = apply {
        this.defaultPlayerSpawn = pos
    }

    fun registerToken(char: Char, token: TileToken<T>): TilemapLevelLoader<T> = apply {
        tokenRegistry[char] = token
    }

    fun registerTileToken(
        char: Char,
        tileType: TileType,
        markerTag: String? = null
    ): TilemapLevelLoader<T> = registerToken(char, TileToken.Terrain(tileType, markerTag))

    fun registerTileTokens(
        vararg chars: Char,
        tileType: TileType,
        markerTag: String? = null
    ): TilemapLevelLoader<T> = apply {
        val token = TileToken.Terrain(tileType, markerTag)
        chars.forEach { tokenRegistry[it] = token }
    }

    fun registerBlockToken(
        char: Char,
        content: BlockContent,
        tileType: TileType = TileType.QUESTION_BLOCK
    ): TilemapLevelLoader<T> = registerToken(char, TileToken.InteractiveBlock(content, tileType))

    fun registerMarkerToken(char: Char, markerTag: String): TilemapLevelLoader<T> =
        registerToken(char, TileToken.Marker(markerTag))

    fun registerPlayerSpawnTokens(
        vararg chars: Char,
        tokenId: String = TileToken.DEFAULT_PLAYER_TOKEN_ID
    ): TilemapLevelLoader<T> = apply {
        val token = TileToken.PlayerSpawn(tokenId)
        chars.forEach { tokenRegistry[it] = token }
    }

    fun registerSpawnToken(
        char: Char,
        tokenId: String,
        factory: (TilemapSpawnContext) -> T?
    ): TilemapLevelLoader<T> = registerToken(char, TileToken.EntitySpawn(tokenId, factory))

    fun registerSpawnTokens(
        vararg chars: Char,
        tokenId: String,
        factory: (TilemapSpawnContext) -> T?
    ): TilemapLevelLoader<T> = apply {
        val token = TileToken.EntitySpawn(tokenId, factory)
        chars.forEach { tokenRegistry[it] = token }
    }

    fun registerStandardPlatformerTokens(): TilemapLevelLoader<T> = apply {
        registerToken('.', TileToken.Empty)
        registerTileToken('#', TileType.GROUND)
        registerTileTokens('B', 'b', tileType = TileType.BRICK)
        registerTileToken('[', TileType.PIPE_TOP_LEFT)
        registerTileToken(']', TileType.PIPE_TOP_RIGHT)
        registerTileToken('|', TileType.PIPE_BODY_LEFT)
        registerTileToken('/', TileType.PIPE_BODY_RIGHT)
        registerTileTokens('-', '_', tileType = TileType.ONE_WAY_LEDGE)
        registerTileTokens('U', 'u', tileType = TileType.USED_BLOCK)
        registerBlockToken('?', BlockContent.Coin)
        registerBlockToken('M', BlockContent.SuperMushroom)
        registerTileTokens('F', 'f', tileType = TileType.FLAG_POLE, markerTag = TileToken.MARKER_FLAGPOLE)
        registerTileToken('^', TileType.FLAG_TOP, markerTag = TileToken.MARKER_FLAGPOLE)
        registerTileToken('*', TileType.CASTLE_BRICK, markerTag = TileToken.MARKER_CASTLE)
        registerPlayerSpawnTokens('P', 'p', 'S', 's')
    }

    fun load(ascii: String): LoadedTilemapLevel<T> {
        val lines = ascii.trimIndent().lines().filter { it.isNotEmpty() }
        return load(lines)
    }

    fun load(lines: List<String>): LoadedTilemapLevel<T> {
        val rows = lines.size
        val cols = lines.maxOfOrNull { it.length } ?: 0
        val acc = LoadAccumulator<T>(tileSize)
        acc.tilemap.loadAscii(List(rows) { ".".repeat(cols) })
        populateGrid(lines, rows, cols, acc)

        val tokenSnapshot = tokenRegistry.toMap()
        return LoadedTilemapLevel(
            cols = cols,
            rows = rows,
            tileSize = tileSize,
            tilemap = acc.tilemap,
            blockController = acc.blockController,
            entities = acc.entities,
            playerSpawnPosition = acc.parsedPlayerSpawn ?: defaultPlayerSpawn,
            spawnPoints = acc.spawnPoints,
            blockContents = acc.blockContents,
            markers = acc.markers,
            entityRespawner = { point, targetTilemap, targetBlocks ->
                respawnFromTokenSnapshot(point, targetTilemap, targetBlocks, tokenSnapshot)
            }
        )
    }

    private fun populateGrid(
        lines: List<String>,
        rows: Int,
        cols: Int,
        acc: LoadAccumulator<T>
    ) {
        for (row in 0 until rows) {
            val line = lines.getOrNull(row) ?: ""
            for (col in 0 until cols) {
                processCell(line.getOrNull(col) ?: '.', col, row, acc)
            }
        }
    }

    private fun processCell(char: Char, col: Int, row: Int, acc: LoadAccumulator<T>) {
        val token = tokenRegistry[char] ?: return
        when (token) {
            TileToken.Empty -> Unit
            is TileToken.Terrain -> applyTerrain(token, col, row, acc)
            is TileToken.InteractiveBlock -> applyInteractiveBlock(token, col, row, acc)
            is TileToken.PlayerSpawn -> applyPlayerSpawn(char, token, col, row, acc)
            is TileToken.Marker -> recordMarker(token.markerTag, col, row, acc)
            is TileToken.EntitySpawn<T> -> applyEntitySpawn(char, token, col, row, acc)
        }
    }

    private fun applyTerrain(
        token: TileToken.Terrain,
        col: Int,
        row: Int,
        acc: LoadAccumulator<T>
    ) {
        acc.tilemap.setTile(col, row, token.tileType)
        token.markerTag?.let { recordMarker(it, col, row, acc) }
    }

    private fun applyInteractiveBlock(
        token: TileToken.InteractiveBlock,
        col: Int,
        row: Int,
        acc: LoadAccumulator<T>
    ) {
        acc.tilemap.setTile(col, row, token.tileType)
        acc.blockController.withContent(col, row, token.content)
        acc.blockContents[col to row] = token.content
    }

    private fun applyPlayerSpawn(
        char: Char,
        token: TileToken.PlayerSpawn,
        col: Int,
        row: Int,
        acc: LoadAccumulator<T>
    ) {
        val pos = Vec2(col * tileSize, row * tileSize)
        acc.spawnPoints.add(EntitySpawnPoint(col, row, token.tokenId, pos, char))
        acc.parsedPlayerSpawn = pos
    }

    private fun applyEntitySpawn(
        char: Char,
        token: TileToken.EntitySpawn<T>,
        col: Int,
        row: Int,
        acc: LoadAccumulator<T>
    ) {
        val context = TilemapSpawnContext(
            col = col,
            row = row,
            char = char,
            tileSize = tileSize,
            position = Vec2(col * tileSize, row * tileSize),
            tilemap = acc.tilemap,
            blockController = acc.blockController
        )
        val spawned = token.factory(context)
        if (spawned != null) {
            acc.entities.add(spawned)
        }
        acc.spawnPoints.add(EntitySpawnPoint(col, row, token.tokenId, context.position, char))
    }

    private fun respawnFromTokenSnapshot(
        point: EntitySpawnPoint,
        tilemap: TilemapChunkLayer,
        blockController: InteractiveBlockController,
        snapshot: Map<Char, TileToken<T>>
    ): T? {
        val token = snapshot[point.char] as? TileToken.EntitySpawn<T> ?: return null
        val context = TilemapSpawnContext(
            col = point.col,
            row = point.row,
            char = point.char,
            tileSize = tileSize,
            position = point.position,
            tilemap = tilemap,
            blockController = blockController
        )
        return token.factory(context)
    }

    private fun recordMarker(
        tag: String,
        col: Int,
        row: Int,
        acc: LoadAccumulator<T>
    ) {
        acc.markers.getOrPut(tag) { mutableListOf() }.add(col to row)
    }

    companion object {
        const val DEFAULT_TILE_SIZE = 16f
        val DEFAULT_PLAYER_SPAWN = Vec2(32f, 192f)
    }
}
