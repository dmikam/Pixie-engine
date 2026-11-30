package com.pixie.engine.core.platformer

import com.pixie.engine.core.camera.PixieCamera
import com.pixie.engine.core.context.GameContext
import com.pixie.engine.core.layer.PixieLayer
import com.pixie.engine.core.math.Vec2
import com.pixie.engine.core.particle.ExplosionType
import com.pixie.engine.core.particle.ParticleLayer
import com.pixie.engine.core.ports.RenderBatchPort
import com.pixie.engine.core.tilemap.TileData
import com.pixie.engine.core.tilemap.TileType
import com.pixie.engine.core.tilemap.TilemapChunkLayer

/**
 * Controller and renderer for interactive NES-style block interactions and item emergence.
 *
 * Manages Question Mark blocks, popping coin physics/rendering, rising powerups,
 * and brick shattering mechanics.
 */
class InteractiveBlockController(
    val tilemap: TilemapChunkLayer,
    override val order: Int = 210,
    override val name: String = "Layer_InteractiveBlocks"
) : PixieLayer {

    override var isEnabled: Boolean = true
    override var isGridEnabled: Boolean = false

    private val contents = mutableMapOf<Pair<Int, Int>, BlockContent>()
    val activeCoins = mutableListOf<PoppingCoin>()
    val activeMushrooms = mutableListOf<RisingMushroom>()

    var defaultQuestionBlockContent: BlockContent = BlockContent.Coin
    var particleLayer: ParticleLayer? = null

    var coinsAwardedTotal: Int = 0
        private set
    var scoreAwardedTotal: Long = 0L
        private set
    var brickShatteredTotal: Int = 0
        private set

    // Event hooks
    var onCoinPopped: ((col: Int, row: Int, points: Long, coins: Int) -> Unit)? = null
    var onMushroomSpawned: ((col: Int, row: Int, position: Vec2) -> Unit)? = null
    var onMushroomEmerged: ((col: Int, row: Int, position: Vec2) -> Unit)? = null
    var onBrickBumped: ((col: Int, row: Int) -> Unit)? = null
    var onBrickShattered: ((col: Int, row: Int) -> Unit)? = null
    var onPlaySound: ((soundKey: String) -> Unit)? = null

    // --- Fluent Configuration Builders ---

    fun withDefaultContent(content: BlockContent): InteractiveBlockController = apply {
        this.defaultQuestionBlockContent = content
    }

    fun withContent(col: Int, row: Int, content: BlockContent): InteractiveBlockController = apply {
        contents[col to row] = content
    }

    fun withCoinBlock(col: Int, row: Int): InteractiveBlockController = withContent(col, row, BlockContent.Coin)

    fun withMushroomBlock(col: Int, row: Int): InteractiveBlockController = withContent(col, row, BlockContent.SuperMushroom)

    fun withParticleLayer(layer: ParticleLayer): InteractiveBlockController = apply {
        this.particleLayer = layer
    }

    fun onCoinPopped(listener: (col: Int, row: Int, points: Long, coins: Int) -> Unit): InteractiveBlockController = apply {
        this.onCoinPopped = listener
    }

    fun onMushroomSpawned(listener: (col: Int, row: Int, position: Vec2) -> Unit): InteractiveBlockController = apply {
        this.onMushroomSpawned = listener
    }

    fun onMushroomEmerged(listener: (col: Int, row: Int, position: Vec2) -> Unit): InteractiveBlockController = apply {
        this.onMushroomEmerged = listener
    }

    fun onBrickBumped(listener: (col: Int, row: Int) -> Unit): InteractiveBlockController = apply {
        this.onBrickBumped = listener
    }

    fun onBrickShattered(listener: (col: Int, row: Int) -> Unit): InteractiveBlockController = apply {
        this.onBrickShattered = listener
    }

    fun onPlaySound(listener: (soundKey: String) -> Unit): InteractiveBlockController = apply {
        this.onPlaySound = listener
    }

    fun attachToCollisionResolver(
        resolver: PlatformerCollisionResolver,
        playerTierProvider: () -> PlayerTier = { PlayerTier.SMALL },
        contextProvider: () -> GameContext? = { null }
    ): InteractiveBlockController = apply {
        resolver.onHeadBonk { tileX, tileY ->
            handleBlockHit(tileX, tileY, playerTierProvider(), contextProvider())
        }
    }

    fun getBlockContent(col: Int, row: Int): BlockContent {
        return contents[col to row] ?: defaultQuestionBlockContent
    }

    // --- Block Hit Processing Pipeline ---

    fun handleBlockHit(
        col: Int,
        row: Int,
        playerTier: PlayerTier = PlayerTier.SMALL,
        context: GameContext? = null,
        forceBreak: Boolean = false
    ): BlockHitResult {
        val tile = tilemap.getTile(col, row) ?: return BlockHitResult.None
        if (!tile.isBumpable && tile.type != TileType.BRICK) return BlockHitResult.None

        return when (tile.type) {
            TileType.QUESTION_BLOCK -> processQuestionBlockHit(col, row, tile, context)
            TileType.BRICK -> processBrickHit(col, row, tile, playerTier, context, forceBreak)
            else -> processGenericBump(col, row, tile)
        }
    }

    private fun processQuestionBlockHit(
        col: Int,
        row: Int,
        tile: TileData,
        context: GameContext?
    ): BlockHitResult {
        tilemap.triggerBlockBonk(col, row)
        tile.mutateTo(TileType.USED_BLOCK)

        val content = contents.remove(col to row) ?: defaultQuestionBlockContent
        return when (content) {
            is BlockContent.Coin -> {
                spawnPoppingCoin(col, row, context)
                BlockHitResult.QuestionCoin(col, row)
            }
            is BlockContent.SuperMushroom -> {
                spawnRisingMushroom(col, row)
                BlockHitResult.QuestionMushroom(col, row)
            }
            is BlockContent.MultiCoin -> {
                spawnPoppingCoin(col, row, context)
                content.remainingCoins--
                if (content.remainingCoins > 0) {
                    contents[col to row] = content
                    tile.mutateTo(TileType.QUESTION_BLOCK)
                }
                BlockHitResult.QuestionCoin(col, row)
            }
            is BlockContent.Empty -> {
                onPlaySound?.invoke("bump")
                BlockHitResult.GenericBump(col, row)
            }
        }
    }

    private fun processBrickHit(
        col: Int,
        row: Int,
        tile: TileData,
        playerTier: PlayerTier,
        context: GameContext?,
        forceBreak: Boolean = false
    ): BlockHitResult {
        return if (forceBreak || playerTier.canBreakBricks) {
            shatterBrick(col, row, context)
            BlockHitResult.BrickShattered(col, row)
        } else {
            tilemap.triggerBlockBonk(col, row)
            onBrickBumped?.invoke(col, row)
            onPlaySound?.invoke("bump")
            BlockHitResult.BrickBumped(col, row)
        }
    }

    /**
     * Shatters a breakable brick tile into 4 spinning debris shards,
     * clears the tile to EMPTY, spawns collision sparks, awards 50 points,
     * and triggers event hooks and audio.
     *
     * @return true if the tile at [col], [row] was a breakable brick and shattered, false otherwise.
     */
    fun shatterBrick(
        col: Int,
        row: Int,
        context: GameContext? = null
    ): Boolean {
        val tile = tilemap.getTile(col, row) ?: return false
        if (tile.type != TileType.BRICK) return false

        tilemap.setTile(col, row, TileType.EMPTY)
        spawnBrickShards(col, row)
        particleLayer?.spawnExplosion(
            ExplosionType.SPARK_HIT,
            Vec2(col * tilemap.tileSize + 8f, row * tilemap.tileSize + 8f)
        )

        brickShatteredTotal += 1
        scoreAwardedTotal += 50L
        context?.let { ctx ->
            ctx.score += 50L
        }

        onBrickShattered?.invoke(col, row)
        onPlaySound?.invoke("break_block")
        return true
    }

    /**
     * Spawns 4 spinning brick shards into [particleLayer] launching diagonally outward with gravity.
     */
    fun spawnBrickShards(
        col: Int,
        row: Int,
        gravity: Float = 600f,
        color: Int = 0xFFB84418.toInt()
    ) {
        val layer = particleLayer ?: return
        val size = tilemap.tileSize
        val center = Vec2(col * size + size * 0.5f, row * size + size * 0.5f)
        layer.spawnBrickShards(center, gravity, color)
    }

    private fun processGenericBump(col: Int, row: Int, tile: TileData): BlockHitResult {
        tilemap.triggerBlockBonk(col, row)
        onPlaySound?.invoke("bump")
        return BlockHitResult.GenericBump(col, row)
    }

    // --- Entity Spawning Helpers ---

    private fun spawnPoppingCoin(col: Int, row: Int, context: GameContext?) {
        val size = tilemap.tileSize
        val startX = col * size + (size - 8f) * 0.5f
        val startY = row * size - 2f

        val coin = PoppingCoin(
            id = "coin_${col}_${row}_${System.nanoTime()}",
            position = Vec2(startX, startY),
            startY = startY
        )
        activeCoins.add(coin)

        coinsAwardedTotal += 1
        scoreAwardedTotal += 200L

        context?.let { ctx ->
            ctx.score += 200L
            val currentCoins = ctx.getAttribute("coins", 0)
            ctx.setAttribute("coins", currentCoins + 1)
        }

        onCoinPopped?.invoke(col, row, 200L, 1)
        onPlaySound?.invoke("coin")
    }

    private fun spawnRisingMushroom(col: Int, row: Int) {
        val size = tilemap.tileSize
        val startY = row * size
        val targetY = (row - 1) * size

        val mushroom = RisingMushroom(
            id = "mushroom_${col}_${row}_${System.nanoTime()}",
            col = col,
            row = row,
            startY = startY,
            currentY = startY,
            targetY = targetY
        )
        activeMushrooms.add(mushroom)

        val spawnPos = Vec2(col * size, targetY)
        onMushroomSpawned?.invoke(col, row, spawnPos)
        onPlaySound?.invoke("powerup_appears")
    }

    /**
     * Spawns a physical crawling [SuperMushroom] entity emerging from the given tile position.
     */
    fun spawnMushroomEntity(col: Int, row: Int, direction: Float = 1f): SuperMushroom {
        return SuperMushroom.spawnEmerging(col, row, tilemap.tileSize, direction, tilemap = tilemap)
    }

    // --- PixieLayer Lifecycle & Rendering ---

    override fun update(dt: Float, context: GameContext) {
        if (!isEnabled) return
        updateCoins(dt)
        updateMushrooms(dt)
    }

    private fun updateCoins(dt: Float) {
        val coinIter = activeCoins.iterator()
        while (coinIter.hasNext()) {
            val coin = coinIter.next()
            if (!coin.update(dt)) {
                coinIter.remove()
            }
        }
    }

    private fun updateMushrooms(dt: Float) {
        val mushIter = activeMushrooms.iterator()
        while (mushIter.hasNext()) {
            val mush = mushIter.next()
            if (!mush.update(dt)) {
                onMushroomEmerged?.invoke(mush.col, mush.row, Vec2(mush.x, mush.targetY))
                mushIter.remove()
            }
        }
    }

    override fun render(batch: RenderBatchPort, camera: PixieCamera, context: GameContext) {
        if (!isEnabled) return
        PlatformerItemsRenderer.renderMushrooms(batch, camera, activeMushrooms)
        PlatformerItemsRenderer.renderCoins(batch, camera, activeCoins)
    }

    fun clear(): InteractiveBlockController = apply {
        contents.clear()
        activeCoins.clear()
        activeMushrooms.clear()
        coinsAwardedTotal = 0
        scoreAwardedTotal = 0L
        brickShatteredTotal = 0
    }
}
