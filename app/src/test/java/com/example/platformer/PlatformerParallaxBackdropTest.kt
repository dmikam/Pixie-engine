package com.example.platformer

import com.example.platformer.world.BushType
import com.example.platformer.world.CloudType
import com.example.platformer.world.HillType
import com.example.platformer.world.PlatformerParallaxBackdrop
import com.pixie.engine.core.camera.PixieCamera
import com.pixie.engine.core.context.GameContext
import com.pixie.engine.core.math.Vec2
import com.pixie.engine.core.ports.RenderBatchPort
import com.pixie.engine.core.ports.VirtualResolution
import com.pixie.engine.core.sprite.PixelSprite
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlatformerParallaxBackdropTest {

    private class TestRenderBatch : RenderBatchPort {
        override val resolution: VirtualResolution = VirtualResolution(320, 240)
        override var pixelsGap: Int = 0
        override var isCurrentLayerGridEnabled: Boolean = false

        var lastBackgroundColor: Int? = null
        val rectDraws = mutableListOf<RectDraw>()

        data class RectDraw(
            val x: Float,
            val y: Float,
            val width: Float,
            val height: Float,
            val color: Int,
            val saturation: Float,
            val alpha: Float
        )

        override fun fillBackground(color: Int) {
            lastBackgroundColor = color
        }

        override fun drawPixelRect(
            x: Float,
            y: Float,
            width: Float,
            height: Float,
            color: Int,
            saturation: Float,
            alpha: Float
        ) {
            rectDraws.add(RectDraw(x, y, width, height, color, saturation, alpha))
        }

        override fun drawSprite(sprite: PixelSprite, x: Float, y: Float, saturation: Float, alpha: Float) {}
        override fun drawMotionBlur(sprite: PixelSprite, trail: List<Vec2>, strength: Float, saturation: Float) {}
        override fun drawText(text: String, x: Float, y: Float, color: Int, sizePx: Float) {}
    }

    @Test
    fun testDefaultAestheticsAndParallaxFactors() {
        val backdrop = PlatformerParallaxBackdrop()

        assertEquals("Platformer_ParallaxBackdrop", backdrop.name)
        assertEquals(100, backdrop.order)
        assertTrue(backdrop.isEnabled)
        assertFalse(backdrop.isGridEnabled)

        // Authentic NES palette and parallax constants
        assertEquals(0xFF5C94FC.toInt(), backdrop.skyColor)
        assertEquals(0.25f, backdrop.cloudScrollFactor, 0.001f)
        assertEquals(0.50f, backdrop.hillsScrollFactor, 0.001f)
        assertEquals(208f, backdrop.groundBaselineY, 0.001f)
        assertEquals(3.0f, backdrop.windVelocity, 0.001f)
    }

    @Test
    fun testDefaultFormationsPopulateStage() {
        val backdrop = PlatformerParallaxBackdrop(stageWidth = 3360f)

        assertTrue("Clouds should be populated across stage", backdrop.clouds.isNotEmpty())
        assertTrue("Hills should be populated across stage", backdrop.hills.isNotEmpty())
        assertTrue("Bushes should be populated across stage", backdrop.bushes.isNotEmpty())

        // Verify elements span across the stage
        val maxCloudX = backdrop.clouds.maxOf { it.x }
        val maxHillX = backdrop.hills.maxOf { it.x }
        val maxBushX = backdrop.bushes.maxOf { it.x }

        assertTrue(maxCloudX >= 2500f)
        assertTrue(maxHillX >= 2500f)
        assertTrue(maxBushX >= 2500f)
    }

    @Test
    fun testFluentBuilderChain() {
        val backdrop = PlatformerParallaxBackdrop()
            .skyColor(0xFF000000.toInt())
            .cloudScrollFactor(0.30f)
            .hillsScrollFactor(0.60f)
            .groundBaseline(220f)
            .windVelocity(5.0f)
            .stageWidth(2000f)
            .clearFormations()
            .addCloud(100f, 40f, CloudType.DOUBLE)
            .addHill(150f, HillType.LARGE)
            .addBush(80f, BushType.SINGLE)

        assertEquals(0xFF000000.toInt(), backdrop.skyColor)
        assertEquals(0.30f, backdrop.cloudScrollFactor, 0.001f)
        assertEquals(0.60f, backdrop.hillsScrollFactor, 0.001f)
        assertEquals(220f, backdrop.groundBaselineY, 0.001f)
        assertEquals(5.0f, backdrop.windVelocity, 0.001f)
        assertEquals(2000f, backdrop.stageWidth, 0.001f)

        assertEquals(1, backdrop.clouds.size)
        assertEquals(1, backdrop.hills.size)
        assertEquals(1, backdrop.bushes.size)
        assertEquals(CloudType.DOUBLE, backdrop.clouds[0].type)
        assertEquals(HillType.LARGE, backdrop.hills[0].type)
        assertEquals(BushType.SINGLE, backdrop.bushes[0].type)
    }

    @Test
    fun testWindDriftUpdate() {
        val backdrop = PlatformerParallaxBackdrop(windVelocity = 4.0f)
        val context = GameContext()

        assertEquals(0f, backdrop.windOffset, 0.001f)

        backdrop.update(1.0f, context)
        assertEquals(4.0f, backdrop.windOffset, 0.001f)

        backdrop.update(0.5f, context)
        assertEquals(6.0f, backdrop.windOffset, 0.001f)
    }

    @Test
    fun testRenderFillsSkyAndDrawsFormationsInViewport() {
        val backdrop = PlatformerParallaxBackdrop()
            .clearFormations()
            .addCloud(100f, 30f, CloudType.SINGLE)
            .addHill(80f, HillType.SMALL)
            .addBush(140f, BushType.SINGLE)

        val batch = TestRenderBatch()
        val camera = PixieCamera(viewport = VirtualResolution(320, 240))
        camera.setPositionImmediate(Vec2(0f, 0f))
        val context = GameContext()

        backdrop.render(batch, camera, context)

        // Sky background fill verified
        assertEquals(PlatformerParallaxBackdrop.NES_SKY_BLUE, batch.lastBackgroundColor)

        // Rect draws must contain clouds (white), hills (green), and bushes (green)
        assertTrue(batch.rectDraws.any { it.color == PlatformerParallaxBackdrop.NES_CLOUD_WHITE })
        assertTrue(batch.rectDraws.any { it.color == PlatformerParallaxBackdrop.NES_HILL_GREEN })
        assertTrue(batch.rectDraws.any { it.color == PlatformerParallaxBackdrop.NES_BUSH_GREEN })
    }

    @Test
    fun testOffscreenCulling() {
        val backdrop = PlatformerParallaxBackdrop()
            .clearFormations()
            .addCloud(2000f, 30f, CloudType.SINGLE) // Far off-screen
            .addHill(2000f, HillType.SMALL)
            .addBush(2000f, BushType.SINGLE)

        val batch = TestRenderBatch()
        val camera = PixieCamera(viewport = VirtualResolution(320, 240))
        camera.setPositionImmediate(Vec2(0f, 0f))
        val context = GameContext()

        backdrop.render(batch, camera, context)

        // Sky background fill was called, but zero formations drawn
        assertEquals(PlatformerParallaxBackdrop.NES_SKY_BLUE, batch.lastBackgroundColor)
        assertEquals(0, batch.rectDraws.size)
    }

    @Test
    fun testSubLayerSeparation() {
        val backdrop = PlatformerParallaxBackdrop()

        val skyLayer = backdrop.createSkyLayer(80)
        val cloudLayer = backdrop.createCloudLayer(120)
        val hillsLayer = backdrop.createHillsLayer(160)

        assertEquals("Platformer_SkyLayer", skyLayer.name)
        assertEquals(80, skyLayer.order)

        assertEquals("Platformer_CloudLayer", cloudLayer.name)
        assertEquals(120, cloudLayer.order)

        assertEquals("Platformer_HillsLayer", hillsLayer.name)
        assertEquals(160, hillsLayer.order)

        val batch = TestRenderBatch()
        val camera = PixieCamera(viewport = VirtualResolution(320, 240))
        val context = GameContext()

        skyLayer.render(batch, camera, context)
        assertEquals(PlatformerParallaxBackdrop.NES_SKY_BLUE, batch.lastBackgroundColor)
    }
}
