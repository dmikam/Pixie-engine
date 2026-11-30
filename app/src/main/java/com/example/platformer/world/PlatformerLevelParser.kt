package com.example.platformer.world

import com.example.platformer.entities.GoombaEnemy
import com.example.platformer.entities.KoopaEnemy
import com.example.platformer.entities.crate.ThrowableCrate
import com.pixie.engine.core.entity.PixieObject
import com.pixie.engine.core.math.RectF
import com.pixie.engine.core.math.Vec2
import com.pixie.engine.core.platformer.TileToken
import com.pixie.engine.core.platformer.TilemapLevelLoader

/**
 * Showcase stage parser that configures [TilemapLevelLoader] with Super Pixie's
 * character tokens (`G` Goomba, `K` Koopa, `C` ThrowableCrate) and builds a
 * [ParsedPlatformerStage] including flagpole and castle geometry.
 */
class PlatformerLevelParser(
    var tileSize: Float = DEFAULT_TILE_SIZE,
    var defaultPlayerSpawn: Vec2 = DEFAULT_PLAYER_SPAWN,
    var goombaPatrolSpeed: Float = DEFAULT_GOOMBA_SPEED,
    var koopaPatrolSpeed: Float = DEFAULT_KOOPA_SPEED,
    var koopaShellSpeed: Float = DEFAULT_KOOPA_SHELL_SPEED
) {
    fun withTileSize(size: Float): PlatformerLevelParser = apply {
        this.tileSize = size
    }

    fun withDefaultPlayerSpawn(pos: Vec2): PlatformerLevelParser = apply {
        this.defaultPlayerSpawn = pos
    }

    fun withGoombaPatrolSpeed(speed: Float): PlatformerLevelParser = apply {
        this.goombaPatrolSpeed = speed
    }

    fun withKoopaPatrolSpeed(speed: Float): PlatformerLevelParser = apply {
        this.koopaPatrolSpeed = speed
    }

    fun withKoopaShellSpeed(speed: Float): PlatformerLevelParser = apply {
        this.koopaShellSpeed = speed
    }

    fun parse(ascii: String): ParsedPlatformerStage {
        val lines = ascii.trimIndent().lines().filter { it.isNotEmpty() }
        return parse(lines)
    }

    fun parse(lines: List<String>): ParsedPlatformerStage {
        val loaded = createLevelLoader().load(lines)
        val flagpoleCells = loaded.markers[TileToken.MARKER_FLAGPOLE].orEmpty()
        val castleCells = loaded.markers[TileToken.MARKER_CASTLE].orEmpty()

        return ParsedPlatformerStage(
            cols = loaded.cols,
            rows = loaded.rows,
            tileSize = loaded.tileSize,
            tilemap = loaded.tilemap,
            blockController = loaded.blockController,
            goombas = loaded.entities.filterIsInstance<GoombaEnemy>(),
            koopas = loaded.entities.filterIsInstance<KoopaEnemy>(),
            crates = loaded.entities.filterIsInstance<ThrowableCrate>(),
            playerSpawnPosition = loaded.playerSpawnPosition,
            flagpole = buildFlagpoleInfo(flagpoleCells),
            castle = buildCastleInfo(castleCells),
            spawnPoints = loaded.spawnPoints,
            blockContents = loaded.blockContents
        )
    }

    private fun createLevelLoader(): TilemapLevelLoader<PixieObject> {
        return TilemapLevelLoader<PixieObject>(
            tileSize = tileSize,
            defaultPlayerSpawn = defaultPlayerSpawn
        ).registerSpawnTokens('G', 'g', tokenId = SpawnType.GOOMBA.tokenId) { ctx ->
            GoombaEnemy.spawn(ctx.col, ctx.row, ctx.tileSize, direction = -1f, tilemap = ctx.tilemap)
                .withSpeed(goombaPatrolSpeed)
        }.registerSpawnTokens('K', 'k', tokenId = SpawnType.KOOPA.tokenId) { ctx ->
            KoopaEnemy.spawn(ctx.col, ctx.row, ctx.tileSize, -1f, ctx.tilemap, ctx.blockController)
                .withPatrolSpeedRate(koopaPatrolSpeed)
                .withShellSpeedRate(koopaShellSpeed)
        }.registerSpawnTokens('C', 'c', tokenId = SpawnType.CRATE.tokenId) { ctx ->
            ThrowableCrate.spawn(ctx.col, ctx.row, ctx.tileSize, tilemap = ctx.tilemap)
        }
    }

    private fun buildFlagpoleInfo(cells: List<Pair<Int, Int>>): FlagpoleInfo? {
        if (cells.isEmpty()) return null
        val col = cells.last().first
        val topRow = cells.minOf { it.second }
        val bottomRow = cells.maxOf { it.second }
        val topBallY = topRow * tileSize
        val baseGroundY = (bottomRow + 1) * tileSize
        val poleBounds = RectF.fromTopLeft(
            x = col * tileSize + 4f,
            y = topBallY,
            width = tileSize - 8f,
            height = baseGroundY - topBallY
        )
        return FlagpoleInfo(col, topRow, bottomRow, topBallY, baseGroundY, poleBounds)
    }

    private fun buildCastleInfo(cells: List<Pair<Int, Int>>): CastleInfo? {
        if (cells.isEmpty()) return null
        val minCol = cells.minOf { it.first }
        val maxCol = cells.maxOf { it.first }
        val minRow = cells.minOf { it.second }
        val maxRow = cells.maxOf { it.second }
        val bounds = RectF.fromTopLeft(
            minCol * tileSize,
            minRow * tileSize,
            (maxCol - minCol + 1) * tileSize,
            (maxRow - minRow + 1) * tileSize
        )
        val entrancePos = Vec2(bounds.centerX - 8f, bounds.bottom - tileSize)
        return CastleInfo(minCol, maxCol, minRow, maxRow, bounds, entrancePos)
    }

    companion object {
        const val DEFAULT_TILE_SIZE = TilemapLevelLoader.DEFAULT_TILE_SIZE
        val DEFAULT_PLAYER_SPAWN = TilemapLevelLoader.DEFAULT_PLAYER_SPAWN
        const val DEFAULT_GOOMBA_SPEED = 35f
        const val DEFAULT_KOOPA_SPEED = 30f
        const val DEFAULT_KOOPA_SHELL_SPEED = 180f

        fun parse(ascii: String, tileSize: Float = DEFAULT_TILE_SIZE): ParsedPlatformerStage {
            return PlatformerLevelParser(tileSize).parse(ascii)
        }

        fun parse(lines: List<String>, tileSize: Float = DEFAULT_TILE_SIZE): ParsedPlatformerStage {
            return PlatformerLevelParser(tileSize).parse(lines)
        }
    }
}
