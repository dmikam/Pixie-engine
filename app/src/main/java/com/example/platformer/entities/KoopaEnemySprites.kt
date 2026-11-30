package com.example.platformer.entities

import com.pixie.engine.core.sprite.AnimationFrame
import com.pixie.engine.core.sprite.AnimationSequence
import com.pixie.engine.core.sprite.PixelSprite

/**
 * Authentic 8-bit NES Koopa Troopa sprite sheets and animation sequences for [KoopaEnemy].
 */
object KoopaEnemySprites {

    const val ANIM_WALK = "walk"
    const val ANIM_SHELL_IDLE = "shell_idle"
    const val ANIM_SHELL_SLIDE = "shell_slide"
    const val ANIM_DEFEATED_FALL = "defeated_fall"

    private val PALETTE = mapOf(
        '.' to 0x00000000,
        'G' to 0xFF00A800.toInt(), // NES Emerald Green Shell
        'D' to 0xFF005800.toInt(), // Dark Green Shell Grooves
        'Y' to 0xFFFCBC3C.toInt(), // Warm Yellow / Orange Skin & Feet
        'W' to 0xFFFCFCFC.toInt(), // White Eye Sclera & Shell Rim
        'K' to 0xFF000000.toInt()  // Black Pupils & Border
    )

    // 16x24 Walking Frame 1 (Facing Left)
    val WALK_FRAME_1: PixelSprite = sprite(
        "......YYYY......",
        "....YYYYYYYY....",
        "...YYWKKYYYY....",
        "...YYWWKYYYY....",
        "..YYYYYYYYYY....",
        "..YYYYYYYY......",
        "...YYYYYY.......",
        "....YYYY.GG.....",
        "...GGGGGGGGG....",
        "..GGGGGGGGGGGG..",
        ".GGDDGGDDGGGGW..",
        ".GGDDGGDDGGGGW..",
        "GGGGGGGGGGGGGW..",
        "GGGGGGGGGGGGGW..",
        "GGDDGGDDGGGGGW..",
        "GGDDGGDDGGGGGW..",
        ".WWWWWWWWWWWWW..",
        "..YYYYYYYYYY....",
        "...YYYYYYYY.....",
        "....YY....YY....",
        "....YY....YY....",
        "...YYY...YYYY...",
        "..YYYY..YYYYYY..",
        "..YYYY..YYYYYY.."
    )

    // 16x24 Walking Frame 2 (Stride Stance)
    val WALK_FRAME_2: PixelSprite = sprite(
        "......YYYY......",
        "....YYYYYYYY....",
        "...YYWKKYYYY....",
        "...YYWWKYYYY....",
        "..YYYYYYYYYY....",
        "..YYYYYYYY......",
        "...YYYYYY.......",
        "....YYYY.GG.....",
        "...GGGGGGGGG....",
        "..GGGGGGGGGGGG..",
        ".GGDDGGDDGGGGW..",
        ".GGDDGGDDGGGGW..",
        "GGGGGGGGGGGGGW..",
        "GGGGGGGGGGGGGW..",
        "GGDDGGDDGGGGGW..",
        "GGDDGGDDGGGGGW..",
        ".WWWWWWWWWWWWW..",
        "..YYYYYYYYYY....",
        "...YYYYYYYY.....",
        "....YY....YY....",
        "....YY....YY....",
        "...YYYY...YYY...",
        "..YYYYYY..YYYY..",
        "..YYYYYY..YYYY.."
    )

    // 16x16 Stationary Shell
    val SHELL_IDLE_SPRITE: PixelSprite = sprite(
        "......GGGG......",
        "....GGGGGGGG....",
        "...GGGGGGGGGG...",
        "..GGDDGGDDGGGG..",
        "..GGDDGGDDGGGG..",
        ".GGGGGGGGGGGGGW.",
        ".GGGGGGGGGGGGGW.",
        "GGDDGGDDGGGGGGW.",
        "GGDDGGDDGGGGGGW.",
        "GGGGGGGGGGGGGGW.",
        ".GGDDGGDDGGGGW..",
        ".GGDDGGDDGGGGW..",
        "..WWWWWWWWWWWW..",
        "...YYYYYYYYYY...",
        "....YYYYYYYY....",
        "......YYYY......"
    )

    // 16x16 Sliding Shell Frame 2 (Angled Spin)
    val SHELL_SLIDE_FRAME_2: PixelSprite = sprite(
        ".....GGGGGG.....",
        "...GGGGGGGGGG...",
        "..GGGGGGGGGGGG..",
        ".GGDDGGGGDDGGGG.",
        ".GGDDGGGGDDGGGG.",
        "GGGGGGGGGGGGGGGW",
        "GGDDGGGGDDGGGGGW",
        "GGDDGGGGDDGGGGGW",
        "GGGGGGGGGGGGGGGW",
        ".GGDDGGGGDDGGGW.",
        ".GGDDGGGGDDGGGW.",
        "..GGGGGGGGGGGG..",
        "...WWWWWWWWWW...",
        "....YYYYYYYY....",
        ".....YYYYYY.....",
        "......YYYY......"
    )

    // 16x16 Sliding Shell Frame 3 (Flat Spin)
    val SHELL_SLIDE_FRAME_3: PixelSprite = sprite(
        "....GGGGGGGG....",
        "..GGGGGGGGGGGG..",
        ".GGGGGGGGGGGGGG.",
        "GGDDGGDDDDGGDDGG",
        "GGDDGGDDDDGGDDGG",
        "GGGGGGGGGGGGGGGG",
        "GGDDGGDDDDGGDDGG",
        "GGDDGGDDDDGGDDGG",
        "GGGGGGGGGGGGGGGG",
        "GGDDGGDDDDGGDDGG",
        "GGDDGGDDDDGGDDGG",
        ".WWWWWWWWWWWWWW.",
        "..YYYYYYYYYYYY..",
        "...YYYYYYYYYY...",
        "....YYYYYYYY....",
        ".....YYYYYY....."
    )

    val SHELL_SLIDE_FRAME_4: PixelSprite = SHELL_SLIDE_FRAME_2.flipHorizontal()

    // 16x16 Upside Down Shell for Defeated Fall
    val UPSIDE_DOWN_SHELL_SPRITE: PixelSprite = SHELL_IDLE_SPRITE.flipVertical()

    val WALK_ANIMATION = AnimationSequence(
        name = ANIM_WALK,
        frames = listOf(
            AnimationFrame(WALK_FRAME_1, 0.2f),
            AnimationFrame(WALK_FRAME_2, 0.2f)
        )
    )

    val SHELL_IDLE_ANIMATION = AnimationSequence(
        name = ANIM_SHELL_IDLE,
        frames = listOf(
            AnimationFrame(SHELL_IDLE_SPRITE, 1.0f)
        ),
        isLooping = true
    )

    val SHELL_SLIDE_ANIMATION = AnimationSequence(
        name = ANIM_SHELL_SLIDE,
        frames = listOf(
            AnimationFrame(SHELL_IDLE_SPRITE, 0.06f),
            AnimationFrame(SHELL_SLIDE_FRAME_2, 0.06f),
            AnimationFrame(SHELL_SLIDE_FRAME_3, 0.06f),
            AnimationFrame(SHELL_SLIDE_FRAME_4, 0.06f)
        ),
        isLooping = true
    )

    val DEFEATED_FALL_ANIMATION = AnimationSequence(
        name = ANIM_DEFEATED_FALL,
        frames = listOf(
            AnimationFrame(UPSIDE_DOWN_SHELL_SPRITE, 1.0f)
        ),
        isLooping = false
    )

    private fun sprite(vararg rows: String): PixelSprite {
        return PixelSprite.fromAscii(rows.toList(), PALETTE)
    }
}
