package com.pixie.android.render

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import com.pixie.engine.core.math.Vec2
import com.pixie.engine.core.ports.RenderBatchPort
import com.pixie.engine.core.ports.VirtualResolution
import com.pixie.engine.core.sprite.PixelSprite
import kotlin.math.min

/**
 * High-performance Android Canvas adapter for Pixie Engine.
 *
 * Implements nearest-neighbor integer or uniform aspect-ratio scaling from virtual pixel
 * coordinates (e.g. 320x180) to physical display pixels, with configurable [pixelsGap].
 */
class AndroidCanvasRenderer(
    override val resolution: VirtualResolution = VirtualResolution(320, 180),
    override var pixelsGap: Int = 0,
    override var isCurrentLayerGridEnabled: Boolean = false
) : RenderBatchPort {

    var targetCanvas: Canvas? = null
    var scale: Float = 1.0f
    var offsetX: Float = 0f
    var offsetY: Float = 0f

    val isGridActive: Boolean
        get() = pixelsGap > 0 && isCurrentLayerGridEnabled

    private val paint = Paint().apply {
        isAntiAlias = true
        isFilterBitmap = false
        isDither = false
        style = Paint.Style.FILL
    }

    private val textPaint = Paint().apply {
        isAntiAlias = true
        isFakeBoldText = true
        style = Paint.Style.FILL
    }

    private val colorFilterCache = mutableMapOf<Int, ColorMatrixColorFilter>()

    fun setupViewport(canvas: Canvas, screenWidth: Float, screenHeight: Float) {
        targetCanvas = canvas
        val scaleX = screenWidth / resolution.width
        val scaleY = screenHeight / resolution.height
        scale = min(scaleX, scaleY)
        offsetX = (screenWidth - resolution.width * scale) * 0.5f
        offsetY = (screenHeight - resolution.height * scale) * 0.5f

        // Apply global scale factor to magnify 1x1 virtual unit blocks into chunky retro pixels
        canvas.translate(offsetX, offsetY)
        canvas.scale(scale, scale)
    }

    override fun fillBackground(color: Int) {
        val canvas = targetCanvas ?: return
        paint.color = color
        canvas.drawRect(0f, 0f, resolution.width.toFloat(), resolution.height.toFloat(), paint)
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
        val canvas = targetCanvas ?: return
        paint.color = applySaturationToColor(color, saturation)
        val colorAlpha = (Color.alpha(color) / 255f) * alpha.coerceIn(0f, 1f)
        paint.alpha = (colorAlpha * 255).toInt()

        if (isGridActive && height >= 1f) {
            drawPixelRectGrid(canvas, x, y, width, height)
        } else {
            // Solid mode: +0.4f overlap seals sub-pixel rasterization seams for a gap-free fill.
            canvas.drawRect(x, y, x + width + 0.4f, y + height + 0.4f, paint)
        }
    }

    private fun drawPixelRectGrid(
        canvas: Canvas,
        x: Float,
        y: Float,
        width: Float,
        height: Float
    ) {
        if (pixelsGap >= 2 && width >= 1f) {
            drawFull2DGridRect(canvas, x, y, width, height)
        } else {
            drawRibbonGridRect(canvas, x, y, width, height)
        }
    }

    private fun drawFull2DGridRect(
        canvas: Canvas,
        x: Float,
        y: Float,
        width: Float,
        height: Float
    ) {
        val rows = height.toInt()
        val cols = width.toInt()
        for (r in 0 until rows) {
            val py = y + r
            for (c in 0 until cols) {
                val px = x + c
                canvas.drawRect(px, py, px + 1.0f, py + 1.0f, paint)
            }
        }
        val remH = height - rows
        if (remH > 0.01f) {
            val py = y + rows
            for (c in 0 until cols) {
                val px = x + c
                canvas.drawRect(px, py, px + 1.0f, py + remH, paint)
            }
        }
    }

    private fun drawRibbonGridRect(
        canvas: Canvas,
        x: Float,
        y: Float,
        width: Float,
        height: Float
    ) {
        val rows = height.toInt()
        for (r in 0 until rows) {
            val py = y + r
            canvas.drawRect(x, py, x + width, py + 1.0f, paint)
        }
        val remainder = height - rows
        if (remainder > 0.01f) {
            canvas.drawRect(x, y + rows, x + width, y + rows + remainder, paint)
        }
    }

    override fun drawSprite(
        sprite: PixelSprite,
        x: Float,
        y: Float,
        saturation: Float,
        alpha: Float
    ) {
        val canvas = targetCanvas ?: return
        if (sprite == PixelSprite.EMPTY) return

        paint.alpha = (alpha.coerceIn(0f, 1f) * 255).toInt()
        val full2DGrid = isGridActive && pixelsGap >= 2
        val overlap = if (isGridActive) 0f else 0.4f

        for (py in 0 until sprite.height) {
            val destY = y + py
            if (full2DGrid) {
                drawSpriteRow2DGrid(canvas, sprite, py, x, destY, saturation)
            } else {
                drawSpriteRowRuns(canvas, sprite, py, x, destY, saturation, overlap)
            }
        }
    }

    private fun drawSpriteRow2DGrid(
        canvas: Canvas,
        sprite: PixelSprite,
        py: Int,
        x: Float,
        destY: Float,
        saturation: Float
    ) {
        for (px in 0 until sprite.width) {
            val color = sprite.getPixel(px, py)
            if ((color ushr 24) == 0) continue
            paint.color = applySaturationToColor(color, saturation)
            val destX = x + px
            canvas.drawRect(destX, destY, destX + 1.0f, destY + 1.0f, paint)
        }
    }

    private fun drawSpriteRowRuns(
        canvas: Canvas,
        sprite: PixelSprite,
        py: Int,
        x: Float,
        destY: Float,
        saturation: Float,
        overlap: Float
    ) {
        var px = 0
        while (px < sprite.width) {
            val color = sprite.getPixel(px, py)
            if ((color ushr 24) == 0) {
                px++
                continue
            }
            var runLength = 1
            while (px + runLength < sprite.width && sprite.getPixel(px + runLength, py) == color) {
                runLength++
            }
            paint.color = applySaturationToColor(color, saturation)
            val destX = x + px
            canvas.drawRect(destX, destY, destX + runLength.toFloat() + overlap, destY + 1.0f + overlap, paint)
            px += runLength
        }
    }

    override fun drawMotionBlur(
        sprite: PixelSprite,
        trail: List<Vec2>,
        strength: Float,
        saturation: Float
    ) {
        val canvas = targetCanvas ?: return
        if (trail.isEmpty() || sprite == PixelSprite.EMPTY || strength <= 0.01f) return

        val total = trail.size
        for (i in trail.indices) {
            // Index 0 is the newest position (closest to entity), index (total - 1) is oldest (furthest)
            // Naturally fade to nothing along the trail with an exponential falloff curve:
            val distanceRatio = (i + 1).toFloat() / (total + 1.2f)
            val falloff = (1.0f - distanceRatio).coerceIn(0f, 1f)
            val falloffCurve = falloff * falloff
            val cloneAlpha = (falloffCurve * strength * 0.60f).coerceIn(0f, 1f)
            if (cloneAlpha < 0.015f) continue

            val pos = trail[i]

            // Render ethereal velocity afterimage rather than a duplicate clone
            renderMotionBlurGhost(
                canvas = canvas,
                sprite = sprite,
                x = pos.x,
                y = pos.y,
                ghostIndex = i,
                totalGhosts = total,
                saturation = saturation,
                alpha = cloneAlpha
            )
        }
    }

    private fun renderMotionBlurGhost(
        canvas: Canvas,
        sprite: PixelSprite,
        x: Float,
        y: Float,
        ghostIndex: Int,
        totalGhosts: Int,
        saturation: Float,
        alpha: Float
    ) {
        paint.alpha = (alpha.coerceIn(0f, 1f) * 255).toInt()
        val pixelSize = if (isGridActive) 1.0f else 1.4f

        for (py in 0 until sprite.height) {
            val destY = y + py
            for (px in 0 until sprite.width) {
                val color = sprite.getPixel(px, py)
                val pixelAlpha = (color ushr 24) and 0xFF
                if (pixelAlpha == 0 || shouldSkipGhostPixel(px, py, ghostIndex)) continue

                val ghostColor = computeGhostColor(color, pixelAlpha, ghostIndex, totalGhosts)
                paint.color = applySaturationToColor(ghostColor, saturation)
                val destX = x + px
                canvas.drawRect(destX, destY, destX + pixelSize, destY + pixelSize, paint)
            }
        }
    }

    private fun shouldSkipGhostPixel(px: Int, py: Int, ghostIndex: Int): Boolean {
        return when (ghostIndex) {
            0 -> false
            1 -> (px * 3 + py * 5) % 5 == 0
            2 -> (px + py) % 2 != 0
            else -> (px * 7 + py * 13) % 4 != 0
        }
    }

    private fun computeGhostColor(
        color: Int,
        pixelAlpha: Int,
        ghostIndex: Int,
        totalGhosts: Int
    ): Int {
        val r = (color ushr 16) and 0xFF
        val g = (color ushr 8) and 0xFF
        val b = color and 0xFF
        val luma = 0.299f * r + 0.587f * g + 0.114f * b

        val ghostR: Int
        val ghostG: Int
        val ghostB: Int

        if (luma > 220f) {
            ghostR = (r * 0.50f + 60f).toInt().coerceIn(0, 255)
            ghostG = (g * 0.65f + 90f).toInt().coerceIn(0, 255)
            ghostB = (b * 0.50f + 60f).toInt().coerceIn(0, 255)
        } else if (luma < 30f) {
            ghostR = (r + 45).coerceIn(0, 255)
            ghostG = (g + 80).coerceIn(0, 255)
            ghostB = (b + 55).coerceIn(0, 255)
        } else {
            val shift = (ghostIndex.toFloat() / totalGhosts.coerceAtLeast(1)).coerceIn(0f, 1f)
            ghostR = (r * (1f - shift * 0.2f) + 40f * shift * 0.2f).toInt().coerceIn(0, 255)
            ghostG = (g * (1f - shift * 0.1f) + 210f * shift * 0.1f).toInt().coerceIn(0, 255)
            ghostB = (b * (1f - shift * 0.3f) + 180f * shift * 0.3f).toInt().coerceIn(0, 255)
        }
        return Color.argb(pixelAlpha, ghostR, ghostG, ghostB)
    }

    override fun drawText(text: String, x: Float, y: Float, color: Int, sizePx: Float) {
        val canvas = targetCanvas ?: return
        textPaint.color = color
        textPaint.textSize = sizePx
        canvas.drawText(text, x, y, textPaint)
    }

    override fun endFrame() {
        // Pixel rendering and gaps are applied cleanly in virtual coordinate space
    }

    private fun applySaturationToColor(color: Int, saturation: Float): Int {
        if (saturation >= 0.99f) return color
        val a = Color.alpha(color)
        val r = Color.red(color)
        val g = Color.green(color)
        val b = Color.blue(color)

        // Standard ITU-R BT.601 luma weights
        val gray = (0.299f * r + 0.587f * g + 0.114f * b)

        val newR = (gray + (r - gray) * saturation).coerceIn(0f, 255f).toInt()
        val newG = (gray + (g - gray) * saturation).coerceIn(0f, 255f).toInt()
        val newB = (gray + (b - gray) * saturation).coerceIn(0f, 255f).toInt()

        return Color.argb(a, newR, newG, newB)
    }
}
