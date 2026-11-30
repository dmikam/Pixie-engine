package com.example.platformer.world

import com.example.platformer.entities.GoombaEnemy
import com.example.platformer.entities.KoopaEnemy
import com.example.platformer.entities.crate.ThrowableCrate
import com.pixie.engine.core.entity.PixieObject
import com.pixie.engine.core.math.RectF
import com.pixie.engine.core.math.Vec2
import com.pixie.engine.core.platformer.BlockContent
import com.pixie.engine.core.platformer.EntitySpawnPoint
import com.pixie.engine.core.platformer.InteractiveBlockController
import com.pixie.engine.core.tilemap.TilemapChunkLayer

/**
 * Entity spawn type categorization for stage authoring.
 */
enum class SpawnType(val tokenId: String) {
    GOOMBA("goomba"),
    KOOPA("koopa"),
    CRATE("crate"),
    PLAYER("player")
}

/**
 * Flagpole geometric bounds, touch coordinates, and score bonus calculator.
 */
data class FlagpoleInfo(
    val col: Int,
    val topRow: Int,
    val bottomRow: Int,
    val topBallY: Float,
    val baseGroundY: Float,
    val poleBounds: RectF
) {
    /**
     * Calculates NES authentic score bonus awarded based on flagpole contact height.
     * Higher contacts yield larger scores (up to 5000 pts).
     */
    fun calculateScore(touchY: Float): Long {
        val totalHeight = baseGroundY - topBallY
        if (totalHeight <= 0f) return 100L
        val normalizedClimb = ((baseGroundY - touchY) / totalHeight).coerceIn(0f, 1f)
        return when {
            normalizedClimb >= 0.85f -> 5000L
            normalizedClimb >= 0.65f -> 2000L
            normalizedClimb >= 0.45f -> 1000L
            normalizedClimb >= 0.25f -> 400L
            else -> 100L
        }
    }
}

/**
 * End-of-stage castle fortress bounds and entrance doorway coordinates.
 */
data class CastleInfo(
    val minCol: Int,
    val maxCol: Int,
    val minRow: Int,
    val maxRow: Int,
    val bounds: RectF,
    val entrancePosition: Vec2
)

/**
 * Bundle of spawned interactive stage entities.
 */
data class StageEntityBundle(
    val goombas: List<GoombaEnemy>,
    val koopas: List<KoopaEnemy>,
    val crates: List<ThrowableCrate>
) {
    val allEntities: List<PixieObject> by lazy {
        goombas + koopas + crates
    }
}

/**
 * Fully parsed static stage model containing populated tile layers,
 * interactive block controllers, entities, and stage objective metadata.
 */
data class ParsedPlatformerStage(
    val cols: Int,
    val rows: Int,
    val tileSize: Float,
    val tilemap: TilemapChunkLayer,
    val blockController: InteractiveBlockController,
    val goombas: List<GoombaEnemy>,
    val koopas: List<KoopaEnemy>,
    val crates: List<ThrowableCrate>,
    val playerSpawnPosition: Vec2,
    val flagpole: FlagpoleInfo?,
    val castle: CastleInfo?,
    val spawnPoints: List<EntitySpawnPoint> = emptyList(),
    val blockContents: Map<Pair<Int, Int>, BlockContent> = emptyMap()
) {
    val stageWidthPx: Float get() = cols * tileSize
    val stageHeightPx: Float get() = rows * tileSize

    val allEntities: List<PixieObject> get() = goombas + koopas + crates

    /**
     * Re-instantiates a fresh set of entities from original spawn points.
     * Used for stage restarts and checkpoints without re-parsing ASCII data.
     */
    fun respawnEntities(
        customTilemap: TilemapChunkLayer? = null,
        customBlockController: InteractiveBlockController? = null
    ): StageEntityBundle {
        val targetTilemap = customTilemap ?: tilemap
        val targetBlockController = customBlockController ?: blockController
        val newGoombas = mutableListOf<GoombaEnemy>()
        val newKoopas = mutableListOf<KoopaEnemy>()
        val newCrates = mutableListOf<ThrowableCrate>()

        for (spawn in spawnPoints) {
            respawnSingleEntity(spawn, targetTilemap, targetBlockController, newGoombas, newKoopas, newCrates)
        }
        return StageEntityBundle(newGoombas, newKoopas, newCrates)
    }

    private fun respawnSingleEntity(
        spawn: EntitySpawnPoint,
        targetTilemap: TilemapChunkLayer,
        targetBlockController: InteractiveBlockController,
        goombas: MutableList<GoombaEnemy>,
        koopas: MutableList<KoopaEnemy>,
        crates: MutableList<ThrowableCrate>
    ) {
        when (spawn.tokenId) {
            SpawnType.GOOMBA.tokenId -> goombas.add(
                GoombaEnemy.spawn(spawn.col, spawn.row, tileSize, direction = -1f, tilemap = targetTilemap)
            )
            SpawnType.KOOPA.tokenId -> koopas.add(
                KoopaEnemy.spawn(spawn.col, spawn.row, tileSize, -1f, targetTilemap, targetBlockController)
            )
            SpawnType.CRATE.tokenId -> crates.add(
                ThrowableCrate.spawn(spawn.col, spawn.row, tileSize, targetTilemap)
            )
            else -> Unit
        }
    }
}
