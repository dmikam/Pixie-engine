package com.example.platformer.entities

import com.pixie.engine.core.sprite.PixelSprite

/**
 * Action, carrying, hurt, and flagpole sprite frames for [PlayerTier.SUPER] (16x24).
 */
internal object PlatformerSuperPlayerActionSprites {

    val SUPER_CARRY_1 = sprite(
        "..WW........WW..",
        "..WW.RRRRRR.WW..",
        "...RRRRRRRRRRR..",
        "...DRRRYYRRRRD..",
        "....HHHSSSKSS...",
        "...HHSHSSSKSSS..",
        "...HHSHHSSSSSS..",
        "...HHHSSSSSSS...",
        "....HHSSSSSS....",
        ".....RRRRRR.....",
        "....RRRRRRRR....",
        "....RRBRRYBR....",
        ".....BBBBBBBB...",
        ".....BBBBBBBB...",
        ".....BYYBBYYB...",
        ".....BBBBBBBB...",
        "....BBBB..BBBB..",
        "....NNNN..NNNN..",
        "....NNN....NNN..",
        "....NNN....NNN..",
        "...HHHH....HHHH.",
        "..HHHHH....HHHHH",
        "..HHHHH....HHHHH",
        "................"
    )

    val SUPER_CARRY_WALK = sprite(
        "..WW........WW..",
        "..WW.RRRRRR.WW..",
        "...RRRRRRRRRRR..",
        "...DRRRYYRRRRD..",
        "....HHHSSSKSS...",
        "...HHSHSSSKSSS..",
        "...HHSHHSSSSSS..",
        "...HHHSSSSSSS...",
        "....HHSSSSSS....",
        ".....RRRRRR.....",
        "....RRRRRRRR....",
        "....RRBRRYBR....",
        ".....BBBBBBBB...",
        ".....BBBBBBBB...",
        ".....BYYBBYYB...",
        "....BBBB..BBBB..",
        "...BBBB....BBBB.",
        "..NNNN......NNNN",
        "..NNN........NNN",
        ".HHHH........HHH",
        ".HHHHH......HHHH",
        ".HHHHH......HHHH",
        "................",
        "................"
    )

    val SUPER_CARRY_JUMP = sprite(
        "..WW........WW..",
        "..WW.RRRRRR.WW..",
        "...RRRRRRRRRRR..",
        "...DRRRYYRRRRD..",
        "....HHHSSSKSS...",
        "...HHSHSSSKSSS..",
        "...HHSHHSSSSSS..",
        "...HHHSSSSSSS...",
        "....HHSSSSSS....",
        ".....RRRRRR.....",
        "....RRRRRRRR....",
        "....RRBRRYBR....",
        ".....BBBBBBBB...",
        ".....BBBBBBBB...",
        ".....BYYBBYYB...",
        "....BBBB..BBBB..",
        "...NNNN....NNNN.",
        "..HHHH......HHHH",
        "..HHHH......HHHH",
        "................",
        "................",
        "................",
        "................",
        "................"
    )

    val SUPER_HURT = sprite(
        ".....RRRRRR.....",
        "....RRRRRRRR....",
        "...RRRRYYRRRR...",
        "...DRRRRRRRRRR..",
        "....HHHSSSWKSS..",
        "...HHSHSSSWKSSS.",
        "...HHSHHSSSSSS..",
        "...HHHSSSSSSS...",
        "....HHSSSSSS....",
        ".WW..RRRRRR..WW.",
        ".WW.RRRRRRRR.WW.",
        "....RRBRRYBR....",
        ".....BBBBBBBB...",
        ".....BYYBBYYB...",
        "....BBBB..BBBB..",
        "...NNNN....NNNN.",
        "..HHHH......HHHH",
        "..HHHH......HHHH",
        "................",
        "................",
        "................",
        "................",
        "................",
        "................"
    )

    val SUPER_FLAG_1 = sprite(
        ".....RRRRRR.....",
        "....RRRRRRRR....",
        "...RRRRYYRRRR...",
        "...DRRRRRRRRRR..",
        "....HHHSSSKSS...",
        "...HHSHSSSKSSS..",
        "...HHSHHSSSSSS..",
        "...HHHSSSSSSS...",
        "....HHSSSSSS....",
        ".....RRRRRRRRWW.",
        "....RRRRRRRRRWW.",
        ".....RBRRYBR....",
        ".....BBBBBBBB...",
        ".....BYYBBYYB...",
        ".....BBBBBBBB...",
        "....BBBB..BBBB..",
        "....NNNN..NNNN..",
        "....NNN...NNN...",
        "....HHHH..HHHH..",
        "....HHHH..HHHH..",
        "................",
        "................",
        "................",
        "................"
    )

    val SUPER_FLAG_2 = sprite(
        ".....RRRRRR.....",
        "....RRRRRRRR....",
        "...RRRRYYRRRR...",
        "...DRRRRRRRRRR..",
        "....HHHSSSKSS...",
        "...HHSHSSSKSSS..",
        "...HHSHHSSSSSS..",
        "...HHHSSSSSSS...",
        "....HHSSSSSS....",
        ".....RRRRRRRR.WW",
        "....RRRRRRRRR.WW",
        ".....RBRRYBR....",
        ".....BBBBBBBB...",
        ".....BYYBBYYB...",
        ".....BBBBBBBB...",
        "....BBBB..BBBB..",
        "....NNNN.NNNN...",
        "....NNN..NNN....",
        "....HHHH.HHHH...",
        "....HHHH.HHHH...",
        "................",
        "................",
        "................",
        "................"
    )

    private fun sprite(vararg rows: String): PixelSprite {
        return PixelSprite.fromAscii(rows.toList(), PlatformerSuperPlayerSprites.SUPER_PALETTE)
    }
}
