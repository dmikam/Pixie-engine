package com.pixie.engine.core.platformer

import com.pixie.engine.core.camera.PixieCamera
import com.pixie.engine.core.ports.RenderBatchPort

/**
 * Dedicated pixel-art renderer for transient interactive block items
 * ([PoppingCoin] spinning arcs and [RisingMushroom] emergence sprites).
 */
object PlatformerItemsRenderer {

    private const val COIN_GOLD = 0xFFFFD700.toInt()
    private const val COIN_SHINE = 0xFFFFF080.toInt()
    private const val COIN_BORDER = 0xFFB8860B.toInt()

    private const val MUSHROOM_RED = 0xFFE52521.toInt()
    private const val MUSHROOM_WHITE = 0xFFFFFFFF.toInt()
    private const val MUSHROOM_BEIGE = 0xFFFFECC3.toInt()
    private const val MUSHROOM_BLACK = 0xFF000000.toInt()

    fun renderCoins(
        batch: RenderBatchPort,
        camera: PixieCamera,
        coins: List<PoppingCoin>
    ) {
        if (coins.isEmpty()) return
        for (i in 0 until coins.size) {
            val coin = coins[i]
            val screenX = coin.position.x - camera.position.x
            val screenY = coin.position.y - camera.position.y
            renderCoinSprite(batch, screenX, screenY, coin.animFrame)
        }
    }

    fun renderCoinSprite(batch: RenderBatchPort, x: Float, y: Float, frame: Int) {
        when (frame) {
            0 -> { // Full width face (8x14)
                batch.drawPixelRect(x, y + 1f, 8f, 12f, COIN_GOLD)
                batch.drawPixelRect(x + 1f, y, 6f, 14f, COIN_GOLD)
                batch.drawPixelRect(x + 2f, y + 2f, 2f, 10f, COIN_SHINE)
                batch.drawPixelRect(x + 5f, y + 2f, 1f, 10f, COIN_BORDER)
            }
            1, 3 -> { // Angled face (5x14)
                val ox = x + 1.5f
                batch.drawPixelRect(ox, y + 1f, 5f, 12f, COIN_GOLD)
                batch.drawPixelRect(ox + 1f, y, 3f, 14f, COIN_GOLD)
                batch.drawPixelRect(ox + 1f, y + 2f, 1f, 10f, COIN_SHINE)
                batch.drawPixelRect(ox + 3f, y + 2f, 1f, 10f, COIN_BORDER)
            }
            2 -> { // Thin edge-on (2x14)
                val ox = x + 3f
                batch.drawPixelRect(ox, y, 2f, 14f, COIN_GOLD)
                batch.drawPixelRect(ox, y + 2f, 1f, 10f, COIN_SHINE)
            }
        }
    }

    fun renderMushrooms(
        batch: RenderBatchPort,
        camera: PixieCamera,
        mushrooms: List<RisingMushroom>
    ) {
        if (mushrooms.isEmpty()) return
        for (i in 0 until mushrooms.size) {
            val mush = mushrooms[i]
            val screenX = mush.x - camera.position.x
            val screenY = mush.currentY - camera.position.y
            renderMushroomSprite(batch, screenX, screenY)
        }
    }

    fun renderMushroomSprite(batch: RenderBatchPort, x: Float, y: Float) {
        // Red Mushroom Cap (16x10)
        batch.drawPixelRect(x + 2f, y, 12f, 10f, MUSHROOM_RED)
        batch.drawPixelRect(x, y + 4f, 16f, 6f, MUSHROOM_RED)
        // White Spots
        batch.drawPixelRect(x + 6f, y + 1f, 4f, 4f, MUSHROOM_WHITE)
        batch.drawPixelRect(x + 1f, y + 5f, 3f, 4f, MUSHROOM_WHITE)
        batch.drawPixelRect(x + 12f, y + 5f, 3f, 4f, MUSHROOM_WHITE)
        // Beige Stalk (10x6)
        batch.drawPixelRect(x + 3f, y + 10f, 10f, 6f, MUSHROOM_BEIGE)
        // Black eyes
        batch.drawPixelRect(x + 4f, y + 11f, 1f, 3f, MUSHROOM_BLACK)
        batch.drawPixelRect(x + 11f, y + 11f, 1f, 3f, MUSHROOM_BLACK)
    }
}
