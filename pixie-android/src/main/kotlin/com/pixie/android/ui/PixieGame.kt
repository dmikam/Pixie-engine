package com.pixie.android.ui

import android.content.res.Configuration
import android.view.KeyEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.pixie.android.input.DualModeInputAdapter
import com.pixie.android.input.InputPreference
import com.pixie.android.input.InputSourceType
import com.pixie.android.render.AndroidCanvasRenderer
import com.pixie.engine.core.PixieEngine
import com.pixie.engine.core.ports.HapticPort
import kotlin.math.min

data class PortraitBreakpoint(val maxWidth: Dp, val layout: PixieScreenLayout)
data class LandscapeBreakpoint(val maxHeight: Dp, val layout: PixieScreenLayout)

/**
 * Fluent, chainable builder for composing game layouts, controller bindings,
 * and responsive breakpoints.
 */
class PixieGame(val engine: PixieEngine) {

    private var inputAdapter: DualModeInputAdapter? = null
    private var hapticPort: HapticPort? = null
    private var renderer: AndroidCanvasRenderer? = null
    private val portraitBreakpoints = mutableListOf<PortraitBreakpoint>()
    private val landscapeBreakpoints = mutableListOf<LandscapeBreakpoint>()
    private var overlaysContent: (@Composable () -> Unit)? = null
    private val canvasOverlays = mutableListOf<@Composable BoxScope.() -> Unit>()
    private var isTuneInspectorEnabled: Boolean = false
    private var tunePixelsGapCallback: ((Int) -> Unit)? = null

    private var tapHandler: ((Offset) -> Unit)? = null
    private var dragDeltaHandler: ((Float, Float) -> Unit)? = null
    private var dragRawHandler: ((PointerInputChange, Offset) -> Unit)? = null
    private var virtualDragDeltaHandler: ((dx: Float, dy: Float) -> Unit)? = null
    private var virtualDragStartHandler: ((virtualX: Float, virtualY: Float) -> Unit)? = null
    private var frameTickHandler: ((Float) -> Unit)? = null

    fun input(inputAdapter: DualModeInputAdapter) = apply {
        this.inputAdapter = inputAdapter
    }

    fun haptic(hapticPort: HapticPort) = apply {
        this.hapticPort = hapticPort
    }

    /**
     * Binds both input and haptic adapters from a managed [PixieGameSession].
     */
    fun session(session: PixieGameSession<*>) = apply {
        this.inputAdapter = session.inputAdapter
        this.hapticPort = session.hapticAdapter
    }

    fun renderer(renderer: AndroidCanvasRenderer) = apply {
        this.renderer = renderer
    }

    /**
     * Enables an optional runtime Tune & Inspector sheet for toggling docked-vs-floating
     * controls, pixel-grid rendering, and input routing.
     */
    fun tuneInspector(
        enabled: Boolean = true,
        onPixelsGapChanged: ((Int) -> Unit)? = null
    ) = apply {
        this.isTuneInspectorEnabled = enabled
        this.tunePixelsGapCallback = onPixelsGapChanged
    }

    /**
     * Registers a tap gesture on the game canvas.
     */
    fun onTap(action: () -> Unit) = apply {
        this.tapHandler = { _ -> action() }
    }

    fun onTapAt(action: (Offset) -> Unit) = apply {
        this.tapHandler = action
    }

    /**
     * Registers drag movement delta (dx, dy) on the game canvas.
     */
    fun onDragDelta(action: (dx: Float, dy: Float) -> Unit) = apply {
        this.dragDeltaHandler = action
    }

    /**
     * Registers full drag gestures with change and drag amount.
     */
    fun onDrag(action: (PointerInputChange, Offset) -> Unit) = apply {
        this.dragRawHandler = action
    }

    /**
     * Registers drag movement delta scaled into engine virtual resolution units,
     * encapsulating letterbox scaling and canvas resolution disparities.
     */
    fun onVirtualDragDelta(action: (dx: Float, dy: Float) -> Unit) = apply {
        this.virtualDragDeltaHandler = action
    }

    /**
     * Registers drag start position scaled into engine virtual resolution coordinates.
     */
    fun onVirtualDragStart(action: (virtualX: Float, virtualY: Float) -> Unit) = apply {
        this.virtualDragStartHandler = action
    }

    /**
     * Registers a display frame update tick callback.
     */
    fun onFrameTick(action: (Float) -> Unit) = apply {
        this.frameTickHandler = action
    }

    /**
     * Attaches an in-game HUD or hint overlay directly inside the game canvas bounds.
     */
    fun canvasOverlay(content: @Composable BoxScope.() -> Unit) = apply {
        this.canvasOverlays.add(content)
    }

    /**
     * Registers a portrait layout definition matching screens up to [maxWidth].
     */
    fun portrait(maxWidth: Dp = Dp.Infinity, layout: PixieScreenLayout) = apply {
        portraitBreakpoints.add(PortraitBreakpoint(maxWidth, layout))
    }

    fun portrait(maxWidth: Dp = Dp.Infinity, builder: PixieScreenLayout.() -> Unit) = apply {
        val layout = PixieScreenLayout().apply(builder)
        portraitBreakpoints.add(PortraitBreakpoint(maxWidth, layout))
    }

    /**
     * Registers a landscape layout definition matching screens up to [maxHeight].
     */
    fun landscape(maxHeight: Dp = Dp.Infinity, layout: PixieScreenLayout) = apply {
        landscapeBreakpoints.add(LandscapeBreakpoint(maxHeight, layout))
    }

    fun landscape(maxHeight: Dp = Dp.Infinity, builder: PixieScreenLayout.() -> Unit) = apply {
        val layout = PixieScreenLayout().apply(builder)
        landscapeBreakpoints.add(LandscapeBreakpoint(maxHeight, layout))
    }

    /**
     * Modals, pause dialogs, and game over overlays.
     */
    fun overlays(content: @Composable () -> Unit) = apply {
        this.overlaysContent = content
    }

    /**
     * Default zero-boilerplate render call using parameterized engine canvas.
     */
    @Composable
    fun Render(modifier: Modifier = Modifier) {
        Render(modifier = modifier) { canvasModifier ->
            PixieGameCanvas(
                engine = engine,
                renderer = renderer ?: remember(engine) {
                    AndroidCanvasRenderer(
                        resolution = engine.virtualResolution,
                        pixelsGap = engine.pixelsGap
                    )
                },
                inputAdapter = inputAdapter,
                modifier = attachCanvasGestures(canvasModifier),
                onFrameTick = frameTickHandler
            )
        }
    }

    private fun attachCanvasGestures(baseModifier: Modifier): Modifier {
        var result = baseModifier
        if (tapHandler != null) {
            result = result.pointerInput(tapHandler) {
                detectTapGestures(onPress = { offset -> tapHandler?.invoke(offset) })
            }
        }
        val hasDragHandlers = dragDeltaHandler != null || dragRawHandler != null ||
            virtualDragDeltaHandler != null || virtualDragStartHandler != null
        if (hasDragHandlers) {
            result = result.pointerInput(
                dragDeltaHandler, dragRawHandler, virtualDragDeltaHandler, virtualDragStartHandler
            ) {
                detectDragGestures(
                    onDragStart = { offset -> dispatchVirtualDragStart(size, offset) },
                    onDrag = { change, dragAmount -> dispatchDrag(size, change, dragAmount) }
                )
            }
        }
        return result
    }

    private fun dispatchVirtualDragStart(canvasSize: IntSize, offset: Offset) {
        val startHandler = virtualDragStartHandler ?: return
        val scale = computeLetterboxScale(canvasSize)
        val offsetX = (canvasSize.width - engine.virtualResolution.width * scale) * 0.5f
        val offsetY = (canvasSize.height - engine.virtualResolution.height * scale) * 0.5f
        startHandler((offset.x - offsetX) / scale, (offset.y - offsetY) / scale)
    }

    private fun dispatchDrag(canvasSize: IntSize, change: PointerInputChange, dragAmount: Offset) {
        change.consume()
        dragDeltaHandler?.invoke(dragAmount.x, dragAmount.y)
        dragRawHandler?.invoke(change, dragAmount)
        virtualDragDeltaHandler?.let { handler ->
            val scale = computeLetterboxScale(canvasSize)
            handler(dragAmount.x / scale, dragAmount.y / scale)
        }
    }

    private fun computeLetterboxScale(canvasSize: IntSize): Float {
        val scaleX = canvasSize.width / engine.virtualResolution.width.toFloat()
        val scaleY = canvasSize.height / engine.virtualResolution.height.toFloat()
        return min(scaleX, scaleY).coerceAtLeast(0.001f)
    }

    /**
     * Resolves the active layout matching orientation and breakpoint thresholds.
     */
    fun resolveActiveLayout(
        isLandscape: Boolean,
        screenWidthDp: Dp,
        screenHeightDp: Dp
    ): PixieScreenLayout {
        return if (!isLandscape) {
            portraitBreakpoints
                .sortedBy { it.maxWidth }
                .firstOrNull { screenWidthDp <= it.maxWidth }
                ?.layout
                ?: portraitBreakpoints.lastOrNull()?.layout
                ?: PixieScreenLayout()
        } else {
            landscapeBreakpoints
                .sortedBy { it.maxHeight }
                .firstOrNull { screenHeightDp <= it.maxHeight }
                ?.layout
                ?: landscapeBreakpoints.lastOrNull()?.layout
                ?: PixieScreenLayout()
        }
    }

    internal fun getPortraitBreakpoints(): List<PortraitBreakpoint> = portraitBreakpoints
    internal fun getLandscapeBreakpoints(): List<LandscapeBreakpoint> = landscapeBreakpoints
    internal fun getInputAdapter(): DualModeInputAdapter? = inputAdapter
    internal fun getHapticPort(): HapticPort? = hapticPort
    internal fun getRenderer(): AndroidCanvasRenderer? = renderer
    internal fun getTapHandler(): ((Offset) -> Unit)? = tapHandler
    internal fun getDragDeltaHandler(): ((Float, Float) -> Unit)? = dragDeltaHandler
    internal fun getVirtualDragDeltaHandler(): ((Float, Float) -> Unit)? = virtualDragDeltaHandler
    internal fun getVirtualDragStartHandler(): ((Float, Float) -> Unit)? = virtualDragStartHandler
    internal fun getFrameTickHandler(): ((Float) -> Unit)? = frameTickHandler
    internal fun getCanvasOverlays(): List<@Composable BoxScope.() -> Unit> = canvasOverlays
    internal fun getOverlaysContent(): (@Composable () -> Unit)? = overlaysContent
    internal fun isTuneInspectorEnabled(): Boolean = isTuneInspectorEnabled

    internal fun resolveShowFloatingControls(
        activeLayout: PixieScreenLayout,
        userFloatingEnabled: Boolean
    ): Boolean {
        if (activeLayout.floatingButtons.isEmpty()) return false
        val hasDockedControls = activeLayout.bottomDeck != null ||
            activeLayout.bottomOverlayDeck != null ||
            activeLayout.leftWing != null ||
            activeLayout.rightWing != null
        return userFloatingEnabled || !hasDockedControls
    }

    /**
     * Resolves the active layout based on current orientation and screen dimensions,
     * coordinating safe insets, hardware key interceptors, and non-overlapping slots.
     */
    @Composable
    fun Render(
        modifier: Modifier = Modifier,
        gameCanvas: @Composable (canvasModifier: Modifier) -> Unit
    ) {
        val configuration = LocalConfiguration.current
        val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val activeLayout = remember(isLandscape, configuration.screenWidthDp, configuration.screenHeightDp) {
            resolveActiveLayout(isLandscape, configuration.screenWidthDp.dp, configuration.screenHeightDp.dp)
        }
        var useFloatingControls by remember { mutableStateOf(false) }
        var pixelsGapState by remember(engine) { mutableIntStateOf(engine.pixelsGap) }
        var inputPreference by remember { mutableStateOf(InputPreference.HYBRID_AUTO) }
        var showTuneSheet by remember { mutableStateOf(false) }

        val showFloatingControls = resolveShowFloatingControls(activeLayout, useFloatingControls)
        val focusRequester = remember { FocusRequester() }
        LaunchedEffect(Unit) { focusRequester.requestFocus() }

        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color(0xFF070A0F))
                .focusRequester(focusRequester)
                .focusable()
                .onPreviewKeyEvent { handleHardwareKeyEvent(it.nativeKeyEvent, inputPreference) }
        ) {
            RenderActiveLayout(activeLayout, showFloatingControls, gameCanvas)

            PixieCornerStatusRow(
                inputSource = inputAdapter?.activeInputSource ?: InputSourceType.TOUCH,
                showTuneButton = isTuneInspectorEnabled,
                onOpenTune = {
                    pixelsGapState = engine.pixelsGap
                    showTuneSheet = true
                },
                modifier = Modifier.align(Alignment.BottomEnd)
            )

            RenderTuneInspectorIfVisible(
                visible = isTuneInspectorEnabled && showTuneSheet,
                hasFloatingControls = activeLayout.floatingButtons.isNotEmpty(),
                showFloatingControls = showFloatingControls,
                onUseFloatingControlsChange = { useFloatingControls = it },
                pixelsGap = pixelsGapState,
                onPixelsGapChange = { nextGap ->
                    pixelsGapState = nextGap
                    engine.pixelsGap = nextGap
                    renderer?.pixelsGap = nextGap
                    tunePixelsGapCallback?.invoke(nextGap)
                },
                inputPreference = inputPreference,
                onInputPreferenceChange = { inputPreference = it },
                onDismiss = { showTuneSheet = false }
            )
        }
    }

    @Composable
    private fun RenderTuneInspectorIfVisible(
        visible: Boolean,
        hasFloatingControls: Boolean,
        showFloatingControls: Boolean,
        onUseFloatingControlsChange: (Boolean) -> Unit,
        pixelsGap: Int,
        onPixelsGapChange: (Int) -> Unit,
        inputPreference: InputPreference,
        onInputPreferenceChange: (InputPreference) -> Unit,
        onDismiss: () -> Unit
    ) {
        if (!visible) return
        PixieTuneInspectorDialog(
            hasFloatingControls = hasFloatingControls,
            useFloatingControls = showFloatingControls,
            onUseFloatingControlsChange = onUseFloatingControlsChange,
            pixelsGap = pixelsGap,
            onPixelsGapChange = onPixelsGapChange,
            hasInputAdapter = inputAdapter != null,
            inputPreference = inputPreference,
            onInputPreferenceChange = onInputPreferenceChange,
            virtualResolutionText = "${engine.virtualResolution.width}x${engine.virtualResolution.height}",
            layerCount = engine.layerStack.allLayers().size,
            activeInputSource = inputAdapter?.activeInputSource ?: InputSourceType.TOUCH,
            onDismiss = onDismiss
        )
    }

    @Composable
    private fun PixieCornerStatusRow(
        inputSource: InputSourceType,
        showTuneButton: Boolean,
        onOpenTune: () -> Unit,
        modifier: Modifier = Modifier
    ) {
        Row(
            modifier = modifier,
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            PixieInputSourceBadge(inputSource = inputSource)
            if (showTuneButton) {
                PixieTuneTriggerButton(onClick = onOpenTune)
            }
        }
    }

    @Composable
    private fun RenderActiveLayout(
        activeLayout: PixieScreenLayout,
        showFloatingControls: Boolean,
        gameCanvas: @Composable (canvasModifier: Modifier) -> Unit
    ) {
        val hasLateralWings = activeLayout.leftWing != null || activeLayout.rightWing != null
        if (hasLateralWings) {
            val aspectRatio = engine.virtualResolution.width.toFloat() /
                engine.virtualResolution.height.toFloat()
            PixieWingedLayout(
                activeLayout = activeLayout,
                virtualAspectRatio = aspectRatio,
                canvasOverlays = canvasOverlays,
                overlaysContent = overlaysContent,
                showFloatingControls = showFloatingControls,
                gameCanvas = gameCanvas
            )
        } else {
            PixieColumnLayout(
                activeLayout = activeLayout,
                canvasOverlays = canvasOverlays,
                overlaysContent = overlaysContent,
                showFloatingControls = showFloatingControls,
                gameCanvas = gameCanvas
            )
        }
    }

    private fun handleHardwareKeyEvent(
        nativeEvent: KeyEvent,
        inputPreference: InputPreference
    ): Boolean {
        if (inputPreference == InputPreference.TOUCH_ONLY) return false
        val adapter = inputAdapter ?: return false
        val isDown = nativeEvent.action == KeyEvent.ACTION_DOWN
        return adapter.handlePhysicalKeyEvent(nativeEvent.keyCode, isDown)
    }
}
