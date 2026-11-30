package com.example.platformer.entities

import com.pixie.engine.core.platformer.PlayerAnimationState
import com.pixie.engine.core.platformer.PlayerFacing
import com.pixie.engine.core.platformer.PlayerTier
import com.pixie.engine.core.sprite.AnimationFrame
import com.pixie.engine.core.sprite.AnimationSequence
import com.pixie.engine.core.sprite.PixelSprite

/**
 * Pre-flipped directional animation sequence eliminating per-frame sprite allocations.
 */
data class DirectionalAnimation(
    val right: AnimationSequence,
    val left: AnimationSequence
) {
    fun frameFor(facing: PlayerFacing, elapsedTime: Float): PixelSprite {
        val sequence = if (facing == PlayerFacing.RIGHT) right else left
        return sequence.getFrameAt(elapsedTime)
    }

    companion object {
        fun fromRightFacing(
            name: String,
            frames: List<Pair<PixelSprite, Float>>,
            isLooping: Boolean = true
        ): DirectionalAnimation {
            val rightFrames = frames.map { (sprite, dur) -> AnimationFrame(sprite, dur) }
            val leftFrames = frames.map { (sprite, dur) -> AnimationFrame(sprite.flipHorizontal(), dur) }
            return DirectionalAnimation(
                right = AnimationSequence(name = "${name}_right", frames = rightFrames, isLooping = isLooping),
                left = AnimationSequence(name = "${name}_left", frames = leftFrames, isLooping = isLooping)
            )
        }
    }
}

/**
 * Authentic 8-bit NES hero sprite sheets and animation resolver for [PlatformerPlayer].
 *
 * Provides full state-driven animations for [PlayerTier.SMALL] (16x16) and delegates
 * [PlayerTier.SUPER] (16x24) to [PlatformerSuperPlayerSprites].
 */
object PlatformerPlayerSprites {

    private val SMALL_PALETTE = mapOf(
        '.' to 0x00000000,
        'R' to 0xFFE52521.toInt(), // NES Hero Crimson Cap & Tunic
        'D' to 0xFF9C1310.toInt(), // Deep Crimson Shading
        'S' to 0xFFFFCCA0.toInt(), // Warm Peach Skin
        'H' to 0xFF6B3710.toInt(), // Chestnut Hair & Boots
        'B' to 0xFF1E56D8.toInt(), // Cobalt Blue Overalls
        'N' to 0xFF103088.toInt(), // Navy Overalls Shadow
        'Y' to 0xFFFBD000.toInt(), // Gold Buttons & Emblem
        'W' to 0xFFFFFFFF.toInt(), // Crisp White Gloves
        'K' to 0xFF000000.toInt()  // Black Eyes & Accents
    )

    private val SMALL_IDLE_1 = sprite(
        ".....RRRRRR.....",
        "....RRRRRRRRR...",
        "....RRRYRRRR....",
        "....HHSSSKSS....",
        "...HSHSSSKSSS...",
        "...HSHHSSSSSS...",
        "....HHSSSSSS....",
        "....RRRRRRRR....",
        "...RRBRRYBBRR...",
        "..WW.BBBBBB.WW..",
        "..WW.BBBBBB.WW..",
        ".....BYYYYB.....",
        "....BBBBBBBB....",
        "....NNN..NNN....",
        "...HHHH..HHHH...",
        "..HHHHH..HHHHH.."
    )

    private val SMALL_IDLE_BLINK = sprite(
        ".....RRRRRR.....",
        "....RRRRRRRRR...",
        "....RRRYRRRR....",
        "....HHSSSSSS....",
        "...HSHSSSKSSS...",
        "...HSHHSSSSSS...",
        "....HHSSSSSS....",
        "....RRRRRRRR....",
        "...RRBRRYBBRR...",
        "..WW.BBBBBB.WW..",
        "..WW.BBBBBB.WW..",
        ".....BYYYYB.....",
        "....BBBBBBBB....",
        "....NNN..NNN....",
        "...HHHH..HHHH...",
        "..HHHHH..HHHHH.."
    )

    private val SMALL_IDLE_BREATH = sprite(
        "................",
        ".....RRRRRR.....",
        "....RRRRRRRRR...",
        "....RRRYRRRR....",
        "....HHSSSKSS....",
        "...HSHSSSKSSS...",
        "...HSHHSSSSSS...",
        "....HHSSSSSS....",
        "...RRRRRRRRRR...",
        "..WW.BRRYBB.WW..",
        "..WW.BBBBBB.WW..",
        ".....BYYYYB.....",
        "....BBBBBBBB....",
        "....NNN..NNN....",
        "...HHHH..HHHH...",
        "..HHHHH..HHHHH.."
    )

    private val SMALL_WALK_1 = sprite(
        ".....RRRRRR.....",
        "....RRRRRRRRR...",
        "....RRRYRRRR....",
        "....HHSSSKSS....",
        "...HSHSSSKSSS...",
        "...HSHHSSSSSS...",
        "....HHSSSSSS....",
        "....RRRRRRRR....",
        "...RRBRRYBBRW...",
        "..WW.BBBBBB..W..",
        "..W..BBBBBB.....",
        "....BBYYYYBB....",
        "...BBBB..BBBB...",
        "..NNNN....NNN...",
        ".HHHH......HHHH.",
        ".HHHHH......HHHH"
    )

    private val SMALL_WALK_2 = sprite(
        "................",
        ".....RRRRRR.....",
        "....RRRRRRRRR...",
        "....RRRYRRRR....",
        "....HHSSSKSS....",
        "...HSHSSSKSSS...",
        "...HSHHSSSSSS...",
        "....HHSSSSSS....",
        "....RRRRRRRR....",
        "....RBRRYBBR....",
        "....BBBBBBBB....",
        ".....WWYYWW.....",
        ".....BBBBBB.....",
        ".....NNNNNN.....",
        ".....HHHHHH.....",
        ".....HHHHHHH...."
    )

    private val SMALL_WALK_3 = sprite(
        ".....RRRRRR.....",
        "....RRRRRRRRR...",
        "....RRRYRRRR....",
        "....HHSSSKSS....",
        "...HSHSSSKSSS...",
        "...HSHHSSSSSS...",
        "....HHSSSSSS....",
        "....RRRRRRRR....",
        "..WRRBRRYBBR....",
        "..W..BBBBBB.WW..",
        ".....BBBBBB..W..",
        "....BBYYYYBB....",
        "...BBBB..BBBB...",
        "...NNN....NNNN..",
        "..HHHH....HHHH..",
        "..HHHH....HHHHH."
    )

    private val SMALL_SKID = sprite(
        "....RRRRRR......",
        "...RRRRRRRRR....",
        "...RRRYRRRR.....",
        "...HHSSSKSS.....",
        "..HSHSSSKSSS....",
        "..HSHHSSSSSS....",
        "...HHSSSSSS.....",
        "...RRRRRRRR.....",
        "..RRBRRYBBRWW...",
        ".WW.BBBBBB.WW...",
        "....BBBBBB......",
        "....BYYYYB......",
        "...BBBB.BBBB....",
        "..NNNN...NNN....",
        ".HHHH....HHHHH..",
        ".HHHH.....HHHHH."
    )

    private val SMALL_JUMP = sprite(
        "............WW..",
        ".....RRRRRR.WW..",
        "....RRRRRRRRRR..",
        "....RRRYRRRRR...",
        "....HHSSSKSS....",
        "...HSHSSSKSSS...",
        "...HSHHSSSSSS...",
        "....HHSSSSSS....",
        "...RRRRRRRRR....",
        "..WW.BRRYBB.....",
        "..W..BBBBBB.....",
        ".....BYYYYBB....",
        "....BBBB.BBBB...",
        "...NNNN...NNNN..",
        "..HHHH.....HHHH.",
        "...........HHHH."
    )

    private val SMALL_FALL = sprite(
        ".....RRRRRR.....",
        "....RRRRRRRRR...",
        "....RRRYRRRR....",
        "....HHSSSKSS....",
        "...HSHSSSKSSS...",
        "...HSHHSSSSSS...",
        "....HHSSSSSS....",
        "..WRRRRRRRRRRW..",
        ".WW.RBRRYBBR.WW.",
        ".....BBBBBB.....",
        ".....BYYYYB.....",
        "....BBBBBBBB....",
        "...NNNN..NNNN...",
        "..HHHH....HHHH..",
        "..HHHH....HHHH..",
        "................"
    )

    private val SMALL_DUCK = sprite(
        "................",
        "................",
        "................",
        "................",
        "................",
        ".....RRRRRR.....",
        "....RRRRRRRRR...",
        "....RRRYRRRR....",
        "....HHSSSKSS....",
        "...HSHSSSKSSS...",
        "...RRRRRRRRRR...",
        "..WW.BYYYYB.WW..",
        "...BBBBBBBBBB...",
        "...NNNN..NNNN...",
        "..HHHHH..HHHHH..",
        "..HHHHH..HHHHH.."
    )

    private val SMALL_CARRY_1 = sprite(
        "..WW........WW..",
        "..WW.RRRRRR.WW..",
        "...RRRRRRRRRRR..",
        "...R.RRYRRRR.R..",
        "....HHSSSKSS....",
        "...HSHSSSKSSS...",
        "...HSHHSSSSSS...",
        "....HHSSSSSS....",
        "....RRRRRRRR....",
        "....RBRRYBBR....",
        ".....BBBBBB.....",
        ".....BYYYYB.....",
        "....BBBBBBBB....",
        "....NNN..NNN....",
        "...HHHH..HHHH...",
        "..HHHHH..HHHHH.."
    )

    private val SMALL_CARRY_WALK = sprite(
        "..WW........WW..",
        "..WW.RRRRRR.WW..",
        "...RRRRRRRRRRR..",
        "...R.RRYRRRR.R..",
        "....HHSSSKSS....",
        "...HSHSSSKSSS...",
        "...HSHHSSSSSS...",
        "....HHSSSSSS....",
        "....RRRRRRRR....",
        "....RBRRYBBR....",
        ".....BBBBBB.....",
        ".....BYYYYB.....",
        "...BBBB..BBBB...",
        "..NNNN....NNNN..",
        ".HHHH......HHHH.",
        ".HHHH......HHHH."
    )

    private val SMALL_CARRY_JUMP = sprite(
        "..WW........WW..",
        "..WW.RRRRRR.WW..",
        "...RRRRRRRRRRR..",
        "...R.RRYRRRR.R..",
        "....HHSSSKSS....",
        "...HSHSSSKSSS...",
        "...HSHHSSSSSS...",
        "....HHSSSSSS....",
        "....RRRRRRRR....",
        "....RBRRYBBR....",
        ".....BBBBBB.....",
        "....BBYYYYBB....",
        "...BBBB..BBBB...",
        "..NNNN....NNNN..",
        "..HHHH....HHHH..",
        "................"
    )

    private val SMALL_HURT = sprite(
        ".....RRRRRR.....",
        "....RRRRRRRRR...",
        "....RRRYRRRR....",
        "....HHSSWKSS....",
        "...HSHSSWKSSS...",
        "...HSHHSSSSSS...",
        "....HHSSSSSS....",
        ".WW.RRRRRRRR.WW.",
        ".WW..BRRYBB..WW.",
        ".....BBBBBB.....",
        ".....BYYYYB.....",
        "....BBBBBBBB....",
        "...NNNN..NNNN...",
        "..HHHH....HHHH..",
        "................",
        "................"
    )

    private val SMALL_FLAG_1 = sprite(
        ".....RRRRRR.....",
        "....RRRRRRRRR...",
        "....RRRYRRRR....",
        "....HHSSSKSS....",
        "...HSHSSSKSSS...",
        "...HSHHSSSSSS...",
        "....HHSSSSSS....",
        "....RRRRRRRRWW..",
        "....RBRRYBBRWW..",
        ".....BBBBBB.....",
        ".....BYYYYB.....",
        "....BBBBBBBB....",
        "....NNN..NNN....",
        "....HHHH.HHHH...",
        "....HHHH.HHHH...",
        "................"
    )

    private val SMALL_FLAG_2 = sprite(
        ".....RRRRRR.....",
        "....RRRRRRRRR...",
        "....RRRYRRRR....",
        "....HHSSSKSS....",
        "...HSHSSSKSSS...",
        "...HSHHSSSSSS...",
        "....HHSSSSSS....",
        "....RRRRRRRR.WW.",
        "....RBRRYBBR.WW.",
        ".....BBBBBB.....",
        ".....BYYYYB.....",
        "....BBBBBBBB....",
        "....NNN.NNN.....",
        "....HHHH.HHHH...",
        "....HHHH.HHHH...",
        "................"
    )

    private val SMALL_ANIMATIONS: Map<PlayerAnimationState, DirectionalAnimation> = mapOf(
        PlayerAnimationState.IDLE to DirectionalAnimation.fromRightFacing(
            "small_idle",
            listOf(SMALL_IDLE_1 to 1.4f, SMALL_IDLE_BLINK to 0.14f, SMALL_IDLE_BREATH to 0.38f)
        ),
        PlayerAnimationState.WALK to DirectionalAnimation.fromRightFacing(
            "small_walk",
            listOf(SMALL_WALK_1 to 0.11f, SMALL_WALK_2 to 0.09f, SMALL_WALK_3 to 0.11f, SMALL_WALK_2 to 0.09f)
        ),
        PlayerAnimationState.RUN to DirectionalAnimation.fromRightFacing(
            "small_run",
            listOf(SMALL_WALK_1 to 0.06f, SMALL_WALK_2 to 0.05f, SMALL_WALK_3 to 0.06f, SMALL_WALK_2 to 0.05f)
        ),
        PlayerAnimationState.SKID to DirectionalAnimation.fromRightFacing("small_skid", listOf(SMALL_SKID to 1.0f)),
        PlayerAnimationState.JUMP_ASCENT to DirectionalAnimation.fromRightFacing("small_jump", listOf(SMALL_JUMP to 1.0f)),
        PlayerAnimationState.FALL to DirectionalAnimation.fromRightFacing("small_fall", listOf(SMALL_FALL to 1.0f)),
        PlayerAnimationState.DUCK to DirectionalAnimation.fromRightFacing("small_duck", listOf(SMALL_DUCK to 1.0f)),
        PlayerAnimationState.CARRY to DirectionalAnimation.fromRightFacing("small_carry", listOf(SMALL_CARRY_1 to 1.0f)),
        PlayerAnimationState.CARRY_IDLE to DirectionalAnimation.fromRightFacing("small_carry_idle", listOf(SMALL_CARRY_1 to 1.0f)),
        PlayerAnimationState.CARRY_WALK to DirectionalAnimation.fromRightFacing(
            "small_carry_walk",
            listOf(SMALL_CARRY_WALK to 0.11f, SMALL_CARRY_1 to 0.11f)
        ),
        PlayerAnimationState.CARRY_JUMP to DirectionalAnimation.fromRightFacing("small_carry_jump", listOf(SMALL_CARRY_JUMP to 1.0f)),
        PlayerAnimationState.THROW to DirectionalAnimation.fromRightFacing("small_throw", listOf(SMALL_WALK_1 to 1.0f)),
        PlayerAnimationState.HURT to DirectionalAnimation.fromRightFacing("small_hurt", listOf(SMALL_HURT to 1.0f)),
        PlayerAnimationState.VICTORY_FLAG to DirectionalAnimation.fromRightFacing(
            "small_flag",
            listOf(SMALL_FLAG_1 to 0.14f, SMALL_FLAG_2 to 0.14f)
        )
    )

    fun resolveSprite(
        tier: PlayerTier,
        state: PlayerAnimationState,
        facing: PlayerFacing,
        elapsedTime: Float
    ): PixelSprite {
        val map = if (tier == PlayerTier.SUPER) PlatformerSuperPlayerSprites.ANIMATIONS else SMALL_ANIMATIONS
        val anim = map[state] ?: map.getValue(PlayerAnimationState.IDLE)
        return anim.frameFor(facing, elapsedTime)
    }

    private fun sprite(vararg rows: String): PixelSprite {
        return PixelSprite.fromAscii(rows.toList(), SMALL_PALETTE)
    }
}
