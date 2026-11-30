package com.example.platformer.world

import com.pixie.engine.core.camera.PixieCamera
import com.pixie.engine.core.context.GameContext
import com.pixie.engine.core.layer.PixieLayer
import com.pixie.engine.core.ports.RenderBatchPort

/**
 * Authentic 3-Layer NES Sky & Parallax Backdrop for Super Pixie World 1-1.
 *
 * Implements the iconic 8-bit platformer aesthetic:
 * - **Layer 1 (Sky):** Authentic NES sky blue (`#5C94FC`).
 * - **Layer 2 (Clouds):** Fluffy white pixel clouds scrolling at `scrollFactor = 0.25f` with subtle wind drift.
 * - **Layer 3 (Hills & Bushes):** Distant rolling green hills with rounded tops, polka-dot texture,
 *   and foreground bushes scrolling at `scrollFactor = 0.50f`.
 *
 * Adheres strictly to AGENTS.md fluent builder patterns and clean sub-composable modularity.
 */
class PlatformerParallaxBackdrop(
    override val order: Int = 100,
    override var isEnabled: Boolean = true,
    override var isGridEnabled: Boolean = false,
    var skyColor: Int = NES_SKY_BLUE,
    var cloudScrollFactor: Float = DEFAULT_CLOUD_PARALLAX,
    var hillsScrollFactor: Float = DEFAULT_HILLS_PARALLAX,
    var groundBaselineY: Float = DEFAULT_GROUND_BASELINE_Y,
    var windVelocity: Float = DEFAULT_WIND_VELOCITY,
    var stageWidth: Float = DEFAULT_STAGE_WIDTH
) : PixieLayer {

    override val name: String = "Platformer_ParallaxBackdrop"

    var windOffset: Float = 0f
        private set

    val clouds = mutableListOf<CloudDef>()
    val hills = mutableListOf<HillDef>()
    val bushes = mutableListOf<BushDef>()

    init {
        populateDefaultFormations()
    }

    // --- Fluent Builders ---

    fun skyColor(color: Int): PlatformerParallaxBackdrop = apply {
        this.skyColor = color
    }

    fun cloudScrollFactor(factor: Float): PlatformerParallaxBackdrop = apply {
        this.cloudScrollFactor = factor
    }

    fun hillsScrollFactor(factor: Float): PlatformerParallaxBackdrop = apply {
        this.hillsScrollFactor = factor
    }

    fun groundBaseline(baselineY: Float): PlatformerParallaxBackdrop = apply {
        this.groundBaselineY = baselineY
    }

    fun windVelocity(velocity: Float): PlatformerParallaxBackdrop = apply {
        this.windVelocity = velocity
    }

    fun stageWidth(width: Float): PlatformerParallaxBackdrop = apply {
        this.stageWidth = width
    }

    fun addCloud(x: Float, y: Float, type: CloudType): PlatformerParallaxBackdrop = apply {
        clouds.add(CloudDef(x, y, type))
    }

    fun addHill(x: Float, type: HillType): PlatformerParallaxBackdrop = apply {
        hills.add(HillDef(x, type))
    }

    fun addBush(x: Float, type: BushType): PlatformerParallaxBackdrop = apply {
        bushes.add(BushDef(x, type))
    }

    fun clearFormations(): PlatformerParallaxBackdrop = apply {
        clouds.clear()
        hills.clear()
        bushes.clear()
    }

    fun resetDefaults(): PlatformerParallaxBackdrop = apply {
        clearFormations()
        populateDefaultFormations()
    }

    // --- Lifecycle Methods ---

    override fun update(dt: Float, context: GameContext) {
        if (!isEnabled || dt <= 0f) return
        windOffset += windVelocity * dt
    }

    override fun render(batch: RenderBatchPort, camera: PixieCamera, context: GameContext) {
        if (!isEnabled) return

        renderSky(batch, camera)
        renderClouds(batch, camera, context)
        renderHills(batch, camera, context)
        renderBushes(batch, camera, context)
    }

    // --- Sub-Layer Extraction Helpers ---

    fun createSkyLayer(layerOrder: Int = 80): PixieLayer = object : PixieLayer {
        override val name: String = "Platformer_SkyLayer"
        override val order: Int = layerOrder
        override var isEnabled: Boolean = true
        override var isGridEnabled: Boolean = false

        override fun update(dt: Float, context: GameContext) {}
        override fun render(batch: RenderBatchPort, camera: PixieCamera, context: GameContext) {
            if (isEnabled) renderSky(batch, camera)
        }
    }

    fun createCloudLayer(layerOrder: Int = 120): PixieLayer = object : PixieLayer {
        override val name: String = "Platformer_CloudLayer"
        override val order: Int = layerOrder
        override var isEnabled: Boolean = true
        override var isGridEnabled: Boolean = false

        override fun update(dt: Float, context: GameContext) {
            if (isEnabled) this@PlatformerParallaxBackdrop.update(dt, context)
        }

        override fun render(batch: RenderBatchPort, camera: PixieCamera, context: GameContext) {
            if (isEnabled) renderClouds(batch, camera, context)
        }
    }

    fun createHillsLayer(layerOrder: Int = 160): PixieLayer = object : PixieLayer {
        override val name: String = "Platformer_HillsLayer"
        override val order: Int = layerOrder
        override var isEnabled: Boolean = true
        override var isGridEnabled: Boolean = false

        override fun update(dt: Float, context: GameContext) {}
        override fun render(batch: RenderBatchPort, camera: PixieCamera, context: GameContext) {
            if (!isEnabled) return
            renderHills(batch, camera, context)
            renderBushes(batch, camera, context)
        }
    }

    // --- Private Rendering Passes ---

    private fun renderSky(batch: RenderBatchPort, camera: PixieCamera) {
        batch.fillBackground(skyColor)
    }

    private fun renderClouds(batch: RenderBatchPort, camera: PixieCamera, context: GameContext) {
        val viewportW = camera.viewport.width.toFloat()
        val effectiveCamX = camera.position.x * cloudScrollFactor - windOffset

        for (cloud in clouds) {
            val screenX = cloud.x - effectiveCamX
            val w = cloud.type.width
            val h = cloud.type.height
            if (screenX + w >= 0f && screenX <= viewportW) {
                drawCloudFormation(batch, screenX, cloud.y, cloud.type, context)
            }
        }
    }

    private fun drawCloudFormation(
        batch: RenderBatchPort,
        x: Float,
        y: Float,
        type: CloudType,
        context: GameContext
    ) {
        val sat = context.colorRecoveryProgress
        val w = type.width
        val h = type.height

        // Bottom cloud body
        batch.drawPixelRect(x + 4f, y + 6f, w - 8f, h - 6f, NES_CLOUD_WHITE, sat)
        batch.drawPixelRect(x, y + 10f, w, h - 10f, NES_CLOUD_WHITE, sat)

        // Top cloud puffs based on formation width
        when (type) {
            CloudType.SINGLE -> {
                batch.drawPixelRect(x + 8f, y + 2f, 16f, 6f, NES_CLOUD_WHITE, sat)
            }
            CloudType.DOUBLE -> {
                batch.drawPixelRect(x + 6f, y + 2f, 14f, 6f, NES_CLOUD_WHITE, sat)
                batch.drawPixelRect(x + 24f, y, 16f, 8f, NES_CLOUD_WHITE, sat)
            }
            CloudType.TRIPLE -> {
                batch.drawPixelRect(x + 6f, y + 3f, 14f, 5f, NES_CLOUD_WHITE, sat)
                batch.drawPixelRect(x + 22f, y, 20f, 8f, NES_CLOUD_WHITE, sat)
                batch.drawPixelRect(x + 44f, y + 3f, 14f, 5f, NES_CLOUD_WHITE, sat)
            }
        }

        // Lower rim shadow
        batch.drawPixelRect(x + 4f, y + h - 2f, w - 8f, 2f, NES_CLOUD_SHADOW, sat)
    }

    private fun renderHills(batch: RenderBatchPort, camera: PixieCamera, context: GameContext) {
        val viewportW = camera.viewport.width.toFloat()
        val effectiveCamX = camera.position.x * hillsScrollFactor

        for (hill in hills) {
            val screenX = hill.x - effectiveCamX
            val w = hill.type.width
            if (screenX + w >= 0f && screenX <= viewportW) {
                drawHillFormation(batch, screenX, groundBaselineY, hill.type, context)
            }
        }
    }

    private fun drawHillFormation(
        batch: RenderBatchPort,
        x: Float,
        baselineY: Float,
        type: HillType,
        context: GameContext
    ) {
        val sat = context.colorRecoveryProgress
        val w = type.width
        val h = type.height
        val topY = baselineY - h

        // Stepped triangular hill silhouette
        val steps = type.steps
        val stepH = h / steps
        for (i in 0 until steps) {
            val stepInset = (steps - 1 - i) * (w / (steps * 2f))
            val curY = topY + i * stepH
            val curW = w - (stepInset * 2f)
            batch.drawPixelRect(x + stepInset, curY, curW, stepH + 1f, NES_HILL_GREEN, sat)
        }

        // Lighter crest highlight on peak
        val peakInset = (w * 0.35f)
        batch.drawPixelRect(x + peakInset, topY, w - (peakInset * 2f), 3f, NES_HILL_HIGHLIGHT, sat)

        // Iconic dark green decorative spots
        drawHillSpots(batch, x, topY, w, h, sat)
    }

    private fun drawHillSpots(
        batch: RenderBatchPort,
        x: Float,
        topY: Float,
        w: Float,
        h: Float,
        sat: Float
    ) {
        val spotSize = 3f
        batch.drawPixelRect(x + w * 0.3f, topY + h * 0.45f, spotSize, spotSize, NES_HILL_DOT, sat)
        batch.drawPixelRect(x + w * 0.5f, topY + h * 0.30f, spotSize, spotSize, NES_HILL_DOT, sat)
        batch.drawPixelRect(x + w * 0.7f, topY + h * 0.55f, spotSize, spotSize, NES_HILL_DOT, sat)
    }

    private fun renderBushes(batch: RenderBatchPort, camera: PixieCamera, context: GameContext) {
        val viewportW = camera.viewport.width.toFloat()
        val effectiveCamX = camera.position.x * hillsScrollFactor

        for (bush in bushes) {
            val screenX = bush.x - effectiveCamX
            val w = bush.type.width
            if (screenX + w >= 0f && screenX <= viewportW) {
                drawBushFormation(batch, screenX, groundBaselineY, bush.type, context)
            }
        }
    }

    private fun drawBushFormation(
        batch: RenderBatchPort,
        x: Float,
        baselineY: Float,
        type: BushType,
        context: GameContext
    ) {
        val sat = context.colorRecoveryProgress
        val w = type.width
        val h = type.height
        val topY = baselineY - h

        // Bush body (matching NES cloud silhouette in green)
        batch.drawPixelRect(x + 3f, topY + 4f, w - 6f, h - 4f, NES_BUSH_GREEN, sat)
        batch.drawPixelRect(x, topY + 6f, w, h - 6f, NES_BUSH_GREEN, sat)

        // Upper leaf crests
        when (type) {
            BushType.SINGLE -> {
                batch.drawPixelRect(x + 6f, topY, w - 12f, 4f, NES_BUSH_HIGHLIGHT, sat)
            }
            BushType.DOUBLE -> {
                batch.drawPixelRect(x + 4f, topY + 1f, 12f, 4f, NES_BUSH_HIGHLIGHT, sat)
                batch.drawPixelRect(x + 20f, topY, 14f, 5f, NES_BUSH_HIGHLIGHT, sat)
            }
            BushType.TRIPLE -> {
                batch.drawPixelRect(x + 4f, topY + 2f, 12f, 3f, NES_BUSH_HIGHLIGHT, sat)
                batch.drawPixelRect(x + 18f, topY, 18f, 5f, NES_BUSH_HIGHLIGHT, sat)
                batch.drawPixelRect(x + 38f, topY + 2f, 12f, 3f, NES_BUSH_HIGHLIGHT, sat)
            }
        }
    }

    private fun populateDefaultFormations() {
        populateDefaultClouds()
        populateDefaultHills()
        populateDefaultBushes()
    }

    private fun populateDefaultClouds() {
        val pattern = listOf(
            Triple(120f, 36f, CloudType.SINGLE),
            Triple(300f, 24f, CloudType.DOUBLE),
            Triple(560f, 44f, CloudType.TRIPLE),
            Triple(780f, 28f, CloudType.SINGLE)
        )
        var offset = 0f
        while (offset < stageWidth + 300f) {
            for ((x, y, type) in pattern) {
                val worldX = offset + x
                if (worldX <= stageWidth + 200f) {
                    clouds.add(CloudDef(worldX, y, type))
                }
            }
            offset += 960f
        }
    }

    private fun populateDefaultHills() {
        val pattern = listOf(
            Pair(40f, HillType.LARGE),
            Pair(260f, HillType.SMALL),
            Pair(520f, HillType.LARGE),
            Pair(740f, HillType.SMALL)
        )
        var offset = 0f
        while (offset < stageWidth + 200f) {
            for ((x, type) in pattern) {
                val worldX = offset + x
                if (worldX <= stageWidth + 100f) {
                    hills.add(HillDef(worldX, type))
                }
            }
            offset += 800f
        }
    }

    private fun populateDefaultBushes() {
        val pattern = listOf(
            Pair(160f, BushType.TRIPLE),
            Pair(380f, BushType.SINGLE),
            Pair(640f, BushType.DOUBLE)
        )
        var offset = 0f
        while (offset < stageWidth + 200f) {
            for ((x, type) in pattern) {
                val worldX = offset + x
                if (worldX <= stageWidth + 100f) {
                    bushes.add(BushDef(worldX, type))
                }
            }
            offset += 800f
        }
    }

    companion object {
        // Authentic NES Super Mario Bros Color Constants
        val NES_SKY_BLUE: Int = 0xFF5C94FC.toInt()
        val NES_CLOUD_WHITE: Int = 0xFFFFFFFF.toInt()
        val NES_CLOUD_SHADOW: Int = 0xFFD0E0FC.toInt()

        val NES_HILL_GREEN: Int = 0xFF00A800.toInt()
        val NES_HILL_HIGHLIGHT: Int = 0xFF80D010.toInt()
        val NES_HILL_DOT: Int = 0xFF005000.toInt()

        val NES_BUSH_GREEN: Int = 0xFF00A800.toInt()
        val NES_BUSH_HIGHLIGHT: Int = 0xFF80D010.toInt()

        const val DEFAULT_CLOUD_PARALLAX: Float = 0.25f
        const val DEFAULT_HILLS_PARALLAX: Float = 0.50f
        const val DEFAULT_GROUND_BASELINE_Y: Float = 208f
        const val DEFAULT_WIND_VELOCITY: Float = 3.0f
        const val DEFAULT_STAGE_WIDTH: Float = 3360f
    }
}

// --- Data Models & Enums ---

data class CloudDef(
    val x: Float,
    val y: Float,
    val type: CloudType
)

data class HillDef(
    val x: Float,
    val type: HillType
)

data class BushDef(
    val x: Float,
    val type: BushType
)

enum class CloudType(val width: Float, val height: Float) {
    SINGLE(32f, 16f),
    DOUBLE(48f, 18f),
    TRIPLE(64f, 20f)
}

enum class HillType(val width: Float, val height: Float, val steps: Int) {
    SMALL(48f, 22f, 3),
    LARGE(80f, 38f, 4)
}

enum class BushType(val width: Float, val height: Float) {
    SINGLE(32f, 14f),
    DOUBLE(48f, 16f),
    TRIPLE(64f, 16f)
}
