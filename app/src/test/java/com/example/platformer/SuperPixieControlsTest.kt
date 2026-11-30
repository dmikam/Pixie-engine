package com.example.platformer

import com.example.platformer.ui.SuperPixieControls
import com.example.platformer.ui.createActionButton
import com.example.platformer.ui.createDpadDuckButton
import com.example.platformer.ui.createDpadLeftButton
import com.example.platformer.ui.createDpadRightButton
import com.example.platformer.ui.createFloatingButtons
import com.example.platformer.ui.createJumpButton
import com.example.platformer.ui.createPauseButton
import com.pixie.android.input.ArcadeActionType
import com.pixie.android.input.ArcadeButtonShape
import com.pixie.android.input.DualModeInputAdapter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SuperPixieControlsTest {

    @Test
    fun `dpad left button config has move left action and sets moveX on press and release`() {
        val adapter = DualModeInputAdapter()
        val btn = SuperPixieControls.createDpadLeftButton(adapter)

        assertEquals("dpad_left", btn.id)
        assertEquals("◀", btn.label)
        assertEquals(ArcadeButtonShape.ROUNDED_RECT, btn.shape)
        assertEquals(ArcadeActionType.MOVE_LEFT, btn.actionType)

        btn.onPressDown()
        assertEquals(-1f, adapter.moveX, 0.001f)

        btn.onPressUp()
        assertEquals(0f, adapter.moveX, 0.001f)
    }

    @Test
    fun `dpad right button config has move right action and sets moveX on press and release`() {
        val adapter = DualModeInputAdapter()
        val btn = SuperPixieControls.createDpadRightButton(adapter)

        assertEquals("dpad_right", btn.id)
        assertEquals("▶", btn.label)
        assertEquals(ArcadeButtonShape.ROUNDED_RECT, btn.shape)
        assertEquals(ArcadeActionType.MOVE_RIGHT, btn.actionType)

        btn.onPressDown()
        assertEquals(1f, adapter.moveX, 0.001f)

        btn.onPressUp()
        assertEquals(0f, adapter.moveX, 0.001f)
    }

    @Test
    fun `dpad duck button config has duck action and sets duck state`() {
        val adapter = DualModeInputAdapter()
        val btn = SuperPixieControls.createDpadDuckButton(adapter)

        assertEquals("dpad_duck", btn.id)
        assertEquals("▼", btn.label)
        assertEquals(ArcadeButtonShape.ROUNDED_RECT, btn.shape)
        assertEquals(ArcadeActionType.DUCK, btn.actionType)

        btn.onPressDown()
        assertTrue(adapter.isDuckPressed)

        btn.onPressUp()
        assertFalse(adapter.isDuckPressed)
    }

    @Test
    fun `jump button config has jump action and circle shape`() {
        val adapter = DualModeInputAdapter()
        val btn = SuperPixieControls.createJumpButton(adapter)

        assertEquals("button_jump", btn.id)
        assertEquals("A", btn.label)
        assertEquals(ArcadeButtonShape.CIRCLE, btn.shape)
        assertEquals(ArcadeActionType.JUMP, btn.actionType)

        btn.onPressDown()
        assertTrue(adapter.isJumpPressed)

        btn.onPressUp()
        assertFalse(adapter.isJumpPressed)
    }

    @Test
    fun `action button config has primary action and circle shape`() {
        val adapter = DualModeInputAdapter()
        val btn = SuperPixieControls.createActionButton(adapter)

        assertEquals("button_action", btn.id)
        assertEquals("B", btn.label)
        assertEquals(ArcadeButtonShape.CIRCLE, btn.shape)
        assertEquals(ArcadeActionType.ACTION_PRIMARY, btn.actionType)

        btn.onPressDown()
        assertTrue(adapter.isActionPressed)

        btn.onPressUp()
        assertFalse(adapter.isActionPressed)
    }

    @Test
    fun `pause button with onPause lambda triggers callback`() {
        var paused = false
        val btn = SuperPixieControls.createPauseButton(onPause = { paused = true })

        assertEquals("button_pause", btn.id)
        assertEquals("PAUSE", btn.label)
        assertEquals(ArcadeButtonShape.PILL, btn.shape)
        assertEquals(ArcadeActionType.PAUSE, btn.actionType)

        btn.onPressDown()
        assertTrue(paused)
    }

    @Test
    fun `top-level pause button lambda invokes callback directly`() {
        var toggled = false
        val btn = createPauseButton { toggled = true }
        btn.onPressDown()
        assertTrue(toggled)
    }

    @Test
    fun `createFloatingButtons returns positioned buttons with custom ids and offsets`() {
        val adapter = DualModeInputAdapter()
        val left = SuperPixieControls.createDpadLeftButton(adapter)
        val right = SuperPixieControls.createDpadRightButton(adapter)
        val duck = SuperPixieControls.createDpadDuckButton(adapter)
        val action = SuperPixieControls.createActionButton(adapter)
        val jump = SuperPixieControls.createJumpButton(adapter)
        val pause = SuperPixieControls.createPauseButton {}

        val floatingList = SuperPixieControls.createFloatingButtons(
            dpadLeft = left,
            dpadRight = right,
            dpadDuck = duck,
            actionBtn = action,
            jumpBtn = jump,
            pauseBtn = pause
        )

        assertEquals(6, floatingList.size)
        assertEquals("fl_dpad_left", floatingList[0].id)
        assertEquals("fl_dpad_right", floatingList[1].id)
        assertEquals("fl_dpad_duck", floatingList[2].id)
        assertEquals("fl_action", floatingList[3].id)
        assertEquals("fl_jump", floatingList[4].id)
        assertEquals("fl_pause", floatingList[5].id)

        floatingList.forEach { config ->
            assertTrue(config.floatingOffset.x > 0f && config.floatingOffset.y > 0f)
        }
    }

    @Test
    fun `top-level alias functions match object factory behavior`() {
        val adapter = DualModeInputAdapter()
        val left = createDpadLeftButton(adapter)
        val right = createDpadRightButton(adapter)
        val duck = createDpadDuckButton(adapter)
        val jump = createJumpButton(adapter)
        val action = createActionButton(adapter)
        var paused = false
        val pause = createPauseButton { paused = true }

        assertNotNull(left)
        assertNotNull(right)
        assertNotNull(duck)
        assertNotNull(jump)
        assertNotNull(action)
        assertNotNull(pause)

        val floating = createFloatingButtons(left, right, duck, action, jump, pause)
        assertEquals(6, floating.size)
    }
}
