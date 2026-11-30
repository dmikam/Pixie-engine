package com.pixie.engine.core.platformer

import com.pixie.engine.core.context.GameContext
import com.pixie.engine.core.entity.PixieObject

/**
 * Capability contract for platformer entities that can be stomped from above.
 */
interface Stompable {
    val isStompable: Boolean get() = true

    fun onStomped(stompSource: PixieObject? = null, context: GameContext? = null)
}

/**
 * Capability contract for platformer enemies with retract-and-kick shell mechanics.
 */
interface ShellKickable {
    val canBeKicked: Boolean
    val isShellSliding: Boolean
    val kickSafetyTimer: Float
    val lastKicker: Any?

    fun shouldIgnoreKickerContact(kicker: Any?): Boolean =
        kickSafetyTimer > 0f && kicker != null && lastKicker === kicker

    fun kickShell(kickDirection: Float, kicker: Any? = null, context: GameContext? = null)

    fun stopShell()

    fun handleEnemyContact(other: PlatformerEnemy, context: GameContext? = null)
}
