package com.example.platformer.entities

import com.pixie.engine.core.platformer.PlayerAnimationState
import com.pixie.engine.core.sprite.PixelSprite

/**
 * Powered-up [PlayerTier.SUPER] (16x24, with 16x16 crouch) sprite sheet for [PlatformerPlayer].
 * Action/carry/flagpole frames live in [PlatformerSuperPlayerActionSprites].
 */
internal object PlatformerSuperPlayerSprites {

    internal val SUPER_PALETTE = mapOf(
        '.' to 0x00000000,
        'R' to 0xFFFF3B2F.toInt(), // Powered-up Hero Scarlet
        'D' to 0xFFB71C1C.toInt(), // Deep Scarlet Trim
        'S' to 0xFFFFD5AE.toInt(), // Warm Peach Skin
        'H' to 0xFF5D2E0C.toInt(), // Dark Chestnut Hair & Boots
        'B' to 0xFF1565C0.toInt(), // Vivid Royal Overalls
        'N' to 0xFF0D47A1.toInt(), // Deep Royal Shadow
        'Y' to 0xFFFFD600.toInt(), // Gleaming Gold Emblem & Buttons
        'W' to 0xFFFFFFFF.toInt(), // Crisp White Gloves & Cuffs
        'K' to 0xFF000000.toInt()  // Black Eyes & Accents
    )

    private val SUPER_IDLE_1 = sprite(
        ".....RRRRRR.....",
        "....RRRRRRRR....",
        "...RRRRYYRRRR...",
        "...DRRRRRRRRRR..",
        "....HHHSSSKSS...",
        "...HHSHSSSKSSS..",
        "...HHSHHSSSSSS..",
        "...HHHSSSSSSS...",
        "....HHSSSSSS....",
        ".....RRRRRR.....",
        "...RRRRRRRRRR...",
        "..RRRRBRRYBRRRR.",
        "..RR.BBBBBBBB.RR",
        "..WW.BBBBBBBB.WW",
        "..WW.BYYBBYYB.WW",
        ".....BBBBBBBB...",
        ".....BBBBBBBB...",
        "....BBBB..BBBB..",
        "....NNNN..NNNN..",
        "....NNN....NNN..",
        "....NNN....NNN..",
        "...HHHH....HHHH.",
        "..HHHHH....HHHHH",
        "..HHHHH....HHHHH"
    )

    private val SUPER_IDLE_BLINK = sprite(
        ".....RRRRRR.....",
        "....RRRRRRRR....",
        "...RRRRYYRRRR...",
        "...DRRRRRRRRRR..",
        "....HHHSSSSSS...",
        "...HHSHSSSKSSS..",
        "...HHSHHSSSSSS..",
        "...HHHSSSSSSS...",
        "....HHSSSSSS....",
        ".....RRRRRR.....",
        "...RRRRRRRRRR...",
        "..RRRRBRRYBRRRR.",
        "..RR.BBBBBBBB.RR",
        "..WW.BBBBBBBB.WW",
        "..WW.BYYBBYYB.WW",
        ".....BBBBBBBB...",
        ".....BBBBBBBB...",
        "....BBBB..BBBB..",
        "....NNNN..NNNN..",
        "....NNN....NNN..",
        "....NNN....NNN..",
        "...HHHH....HHHH.",
        "..HHHHH....HHHHH",
        "..HHHHH....HHHHH"
    )

    private val SUPER_WALK_1 = sprite(
        ".....RRRRRR.....",
        "....RRRRRRRR....",
        "...RRRRYYRRRR...",
        "...DRRRRRRRRRR..",
        "....HHHSSSKSS...",
        "...HHSHSSSKSSS..",
        "...HHSHHSSSSSS..",
        "...HHHSSSSSSS...",
        "....HHSSSSSS....",
        ".....RRRRRR.....",
        "...RRRRRRRRRR...",
        "..RRR.BRRYB.RRR.",
        "..WW..BBBBBB..WW",
        "..W...BBBBBB..WW",
        "......BYYBYY....",
        ".....BBBBBBBB...",
        "....BBBB..BBBB..",
        "...BBBB....BBBB.",
        "..NNNN......NNNN",
        "..NNN........NNN",
        ".HHHH........HHH",
        ".HHHHH.......HHH",
        ".HHHHH.......HHH",
        "................"
    )

    private val SUPER_WALK_2 = sprite(
        "................",
        ".....RRRRRR.....",
        "....RRRRRRRR....",
        "...RRRRYYRRRR...",
        "...DRRRRRRRRRR..",
        "....HHHSSSKSS...",
        "...HHSHSSSKSSS..",
        "...HHSHHSSSSSS..",
        "...HHHSSSSSSS...",
        "....HHSSSSSS....",
        ".....RRRRRR.....",
        "...RRRRRRRRRR...",
        "....RRBRRYBRR...",
        ".....BBBBBBBB...",
        ".....BWWBBWWB...",
        ".....BYYBBYYB...",
        ".....BBBBBBBB...",
        ".....BBBBBBBB...",
        ".....NNNNNNNN...",
        "......NNNNNN....",
        "......HHHHHH....",
        ".....HHHHHHH....",
        ".....HHHHHHHH...",
        ".....HHHHHHHH..."
    )

    private val SUPER_WALK_3 = sprite(
        ".....RRRRRR.....",
        "....RRRRRRRR....",
        "...RRRRYYRRRR...",
        "...DRRRRRRRRRR..",
        "....HHHSSSKSS...",
        "...HHSHSSSKSSS..",
        "...HHSHHSSSSSS..",
        "...HHHSSSSSSS...",
        "....HHSSSSSS....",
        ".....RRRRRR.....",
        "...RRRRRRRRRR...",
        "..RRR.BRRYB.RRR.",
        "..WW..BBBBBB..W.",
        "..WW..BBBBBB....",
        "......BYYBYY....",
        ".....BBBBBBBB...",
        "....BBBB..BBBB..",
        "...BBBB....BBBB.",
        "...NNNN....NNNN.",
        "...NNN......NNN.",
        "..HHHH......HHHH",
        "..HHHHH.....HHHH",
        "..HHHHH.....HHHH",
        "................"
    )

    private val SUPER_SKID = sprite(
        "....RRRRRR......",
        "...RRRRRRRR.....",
        "..RRRRYYRRRR....",
        "..DRRRRRRRRRR...",
        "...HHHSSSKSS....",
        "..HHSHSSSKSSS...",
        "..HHSHHSSSSSS...",
        "..HHHSSSSSSS....",
        "...HHSSSSSS.....",
        "....RRRRRR......",
        "..RRRRRRRRRR....",
        ".RRR.BRRYB.RRWW.",
        ".WW..BBBBBB..WW.",
        ".....BBBBBB.....",
        ".....BYYBYY.....",
        "....BBBBBBBB....",
        "...BBBB..BBBB...",
        "..NNNN....BBBB..",
        "..NNN......NNNN.",
        ".HHHH......HHHH.",
        ".HHHH.......HHHH",
        ".HHHH.......HHHH",
        "................",
        "................"
    )

    private val SUPER_JUMP = sprite(
        ".............WW.",
        ".....RRRRRR..WW.",
        "....RRRRRRRR.RR.",
        "...RRRRYYRRRRRR.",
        "...DRRRRRRRRRR..",
        "....HHHSSSKSS...",
        "...HHSHSSSKSSS..",
        "...HHSHHSSSSSS..",
        "...HHHSSSSSSS...",
        "....HHSSSSSS....",
        "....RRRRRRRR....",
        "...RRRBRRYBR....",
        "..WW..BBBBBB....",
        "..W...BBBBBB....",
        "......BYYBYY....",
        ".....BBBBBBBB...",
        "....BBBB..BBBB..",
        "...NNNN....BBBB.",
        "..HHHH......NNNN",
        "..HHHH......HHHH",
        "............HHHH",
        "................",
        "................",
        "................"
    )

    private val SUPER_FALL = sprite(
        ".....RRRRRR.....",
        "....RRRRRRRR....",
        "...RRRRYYRRRR...",
        "...DRRRRRRRRRR..",
        "....HHHSSSKSS...",
        "...HHSHSSSKSSS..",
        "...HHSHHSSSSSS..",
        "...HHHSSSSSSS...",
        "....HHSSSSSS....",
        ".WW..RRRRRR..WW.",
        ".WW.RRRRRRRR.WW.",
        "..RRRRBRRYBRRRR.",
        ".....BBBBBBBB...",
        ".....BBBBBBBB...",
        ".....BYYBBYYB...",
        ".....BBBBBBBB...",
        "....BBBB..BBBB..",
        "...NNNN....NNNN.",
        "..HHHH......HHHH",
        "..HHHH......HHHH",
        "................",
        "................",
        "................",
        "................"
    )

    private val SUPER_DUCK = sprite(
        ".....RRRRRR.....",
        "....RRRRRRRR....",
        "...RRRRYYRRRR...",
        "...DRRRRRRRRRR..",
        "....HHHSSSKSS...",
        "...HHSHSSSKSSS..",
        "...HHSHHSSSSSS..",
        "....HHSSSSSS....",
        "...RRRRRRRRRR...",
        "..WW.BRRYBB.WW..",
        "..WW.BBBBBB.WW..",
        "....BBBBBBBB....",
        "...BBBB..BBBB...",
        "...NNNN..NNNN...",
        "..HHHHH..HHHHH..",
        "..HHHHH..HHHHH.."
    )

    val ANIMATIONS: Map<PlayerAnimationState, DirectionalAnimation> = mapOf(
        PlayerAnimationState.IDLE to DirectionalAnimation.fromRightFacing(
            "super_idle",
            listOf(SUPER_IDLE_1 to 1.4f, SUPER_IDLE_BLINK to 0.14f)
        ),
        PlayerAnimationState.WALK to DirectionalAnimation.fromRightFacing(
            "super_walk",
            listOf(SUPER_WALK_1 to 0.11f, SUPER_WALK_2 to 0.09f, SUPER_WALK_3 to 0.11f, SUPER_WALK_2 to 0.09f)
        ),
        PlayerAnimationState.RUN to DirectionalAnimation.fromRightFacing(
            "super_run",
            listOf(SUPER_WALK_1 to 0.06f, SUPER_WALK_2 to 0.05f, SUPER_WALK_3 to 0.06f, SUPER_WALK_2 to 0.05f)
        ),
        PlayerAnimationState.SKID to DirectionalAnimation.fromRightFacing("super_skid", listOf(SUPER_SKID to 1.0f)),
        PlayerAnimationState.JUMP_ASCENT to DirectionalAnimation.fromRightFacing("super_jump", listOf(SUPER_JUMP to 1.0f)),
        PlayerAnimationState.FALL to DirectionalAnimation.fromRightFacing("super_fall", listOf(SUPER_FALL to 1.0f)),
        PlayerAnimationState.DUCK to DirectionalAnimation.fromRightFacing("super_duck", listOf(SUPER_DUCK to 1.0f)),
        PlayerAnimationState.CARRY to DirectionalAnimation.fromRightFacing(
            "super_carry",
            listOf(PlatformerSuperPlayerActionSprites.SUPER_CARRY_1 to 1.0f)
        ),
        PlayerAnimationState.CARRY_IDLE to DirectionalAnimation.fromRightFacing(
            "super_carry_idle",
            listOf(PlatformerSuperPlayerActionSprites.SUPER_CARRY_1 to 1.0f)
        ),
        PlayerAnimationState.CARRY_WALK to DirectionalAnimation.fromRightFacing(
            "super_carry_walk",
            listOf(
                PlatformerSuperPlayerActionSprites.SUPER_CARRY_WALK to 0.11f,
                PlatformerSuperPlayerActionSprites.SUPER_CARRY_1 to 0.11f
            )
        ),
        PlayerAnimationState.CARRY_JUMP to DirectionalAnimation.fromRightFacing(
            "super_carry_jump",
            listOf(PlatformerSuperPlayerActionSprites.SUPER_CARRY_JUMP to 1.0f)
        ),
        PlayerAnimationState.THROW to DirectionalAnimation.fromRightFacing("super_throw", listOf(SUPER_WALK_1 to 1.0f)),
        PlayerAnimationState.HURT to DirectionalAnimation.fromRightFacing(
            "super_hurt",
            listOf(PlatformerSuperPlayerActionSprites.SUPER_HURT to 1.0f)
        ),
        PlayerAnimationState.VICTORY_FLAG to DirectionalAnimation.fromRightFacing(
            "super_flag",
            listOf(
                PlatformerSuperPlayerActionSprites.SUPER_FLAG_1 to 0.14f,
                PlatformerSuperPlayerActionSprites.SUPER_FLAG_2 to 0.14f
            )
        )
    )

    private fun sprite(vararg rows: String): PixelSprite {
        return PixelSprite.fromAscii(rows.toList(), SUPER_PALETTE)
    }
}
