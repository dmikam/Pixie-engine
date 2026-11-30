package com.pixie.android.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pixie.android.input.FloatingAdjustableDeck
import com.pixie.android.input.InputSourceType

/**
 * Shared playfield container composing the game canvas, canvas overlays,
 * floating HUD/deck overlays, draggable floating buttons, and modal overlays.
 */
@Composable
internal fun PixiePlayfieldBox(
    activeLayout: PixieScreenLayout,
    canvasOverlays: List<@Composable BoxScope.() -> Unit>,
    overlaysContent: (@Composable () -> Unit)?,
    showFloatingControls: Boolean = false,
    modifier: Modifier = Modifier,
    gameCanvas: @Composable (canvasModifier: Modifier) -> Unit
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        gameCanvas(Modifier.fillMaxSize())

        canvasOverlays.forEach { overlay ->
            overlay()
        }

        activeLayout.canvasOverlays.forEach { overlay ->
            overlay()
        }

        activeLayout.topOverlayStatusBar?.let { topOverlay ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
            ) {
                topOverlay()
            }
        }

        if (!showFloatingControls) {
            activeLayout.bottomOverlayDeck?.let { bottomOverlay ->
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                ) {
                    bottomOverlay()
                }
            }
        }

        if (showFloatingControls && activeLayout.floatingButtons.isNotEmpty()) {
            FloatingAdjustableDeck(buttons = activeLayout.floatingButtons)
        }

        overlaysContent?.invoke()
    }
}

/**
 * Lateral-wings layout architecture for landscape/wide screens, flanking the
 * aspect-ratio-constrained center playfield with left and right control/HUD pillars.
 */
@Composable
internal fun PixieWingedLayout(
    activeLayout: PixieScreenLayout,
    virtualAspectRatio: Float,
    canvasOverlays: List<@Composable BoxScope.() -> Unit>,
    overlaysContent: (@Composable () -> Unit)?,
    showFloatingControls: Boolean = false,
    gameCanvas: @Composable (canvasModifier: Modifier) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        activeLayout.leftWing?.invoke()

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            activeLayout.topStatusBar?.invoke()

            PixiePlayfieldBox(
                activeLayout = activeLayout,
                canvasOverlays = canvasOverlays,
                overlaysContent = overlaysContent,
                showFloatingControls = showFloatingControls,
                modifier = Modifier
                    .weight(1f)
                    .aspectRatio(virtualAspectRatio)
                    .border(1.dp, Color(0x2200E5FF), RoundedCornerShape(6.dp))
                    .clip(RoundedCornerShape(6.dp)),
                gameCanvas = gameCanvas
            )

            if (!showFloatingControls) {
                activeLayout.bottomDeck?.invoke()
            }
        }

        activeLayout.rightWing?.invoke()
    }
}

/**
 * Stacked column layout architecture for portrait/compact screens with docked
 * top status bar, center playfield, and docked bottom deck.
 */
@Composable
internal fun PixieColumnLayout(
    activeLayout: PixieScreenLayout,
    canvasOverlays: List<@Composable BoxScope.() -> Unit>,
    overlaysContent: (@Composable () -> Unit)?,
    showFloatingControls: Boolean = false,
    gameCanvas: @Composable (canvasModifier: Modifier) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .safeDrawingPadding()
    ) {
        activeLayout.topStatusBar?.invoke()

        PixiePlayfieldBox(
            activeLayout = activeLayout,
            canvasOverlays = canvasOverlays,
            overlaysContent = overlaysContent,
            showFloatingControls = showFloatingControls,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            gameCanvas = gameCanvas
        )

        if (!showFloatingControls) {
            activeLayout.bottomDeck?.invoke()
        }
    }
}

/**
 * Compact pill indicator showing the currently active input source (Touch, Gamepad, or Keyboard).
 */
@Composable
internal fun PixieInputSourceBadge(
    inputSource: InputSourceType,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .safeDrawingPadding()
            .padding(end = 8.dp, bottom = 8.dp),
        shape = CircleShape,
        color = Color(0xD910141C),
        border = BorderStroke(1.dp, Color(0x3300E5FF))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = when (inputSource) {
                    InputSourceType.TOUCH -> Icons.Default.TouchApp
                    InputSourceType.GAMEPAD -> Icons.Default.Gamepad
                    InputSourceType.KEYBOARD -> Icons.Default.Keyboard
                },
                contentDescription = "Active Input Device",
                tint = Color(0xFF00E5FF),
                modifier = Modifier.size(11.dp)
            )
            Text(
                text = when (inputSource) {
                    InputSourceType.TOUCH -> "TOUCH"
                    InputSourceType.GAMEPAD -> "GAMEPAD"
                    InputSourceType.KEYBOARD -> "KEYS"
                },
                color = Color(0xFFE0F7FA),
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}
