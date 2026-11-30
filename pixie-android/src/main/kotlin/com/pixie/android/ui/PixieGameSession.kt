package com.pixie.android.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.pixie.android.audio.AndroidSoundPoolAudioAdapter
import com.pixie.android.haptic.AndroidHapticAdapter
import com.pixie.android.input.DualModeInputAdapter
import com.pixie.engine.core.PixieEngine
import com.pixie.engine.core.ports.AudioEvent
import com.pixie.engine.core.ports.AudioPort
import com.pixie.engine.core.ports.HapticFeedbackType
import com.pixie.engine.core.ports.HapticPort

/**
 * Pure Compose-state & port synchronization controller for audio mute,
 * haptic enablement, and hardware back-button pause/exit routing.
 */
class PixieSessionPortsState(
    private val audioPort: AudioPort,
    private val hapticPort: HapticPort,
    private val engine: PixieEngine
) {
    var isSoundEnabled: Boolean by mutableStateOf(!audioPort.isMuted)
        private set

    var isHapticEnabled: Boolean by mutableStateOf(hapticPort.isEnabled)
        private set

    fun setSoundEnabled(enabled: Boolean, playFeedback: Boolean = true) {
        isSoundEnabled = enabled
        audioPort.isMuted = !enabled
        if (enabled && playFeedback) {
            audioPort.playSound(AudioEvent.BUTTON_CLICK)
        }
    }

    fun toggleSound(playFeedback: Boolean = true): Boolean {
        val next = !isSoundEnabled
        setSoundEnabled(next, playFeedback)
        return next
    }

    fun setHapticEnabled(enabled: Boolean, playFeedback: Boolean = true) {
        isHapticEnabled = enabled
        hapticPort.isEnabled = enabled
        if (enabled && playFeedback) {
            hapticPort.trigger(HapticFeedbackType.LIGHT)
        }
    }

    fun toggleHaptic(playFeedback: Boolean = true): Boolean {
        val next = !isHapticEnabled
        setHapticEnabled(next, playFeedback)
        return next
    }

    fun playClickIfEnabled() {
        if (isSoundEnabled) {
            audioPort.playSound(AudioEvent.BUTTON_CLICK)
        }
    }

    fun handleBack(
        isGameplayActive: Boolean,
        onPause: () -> Unit,
        onExit: () -> Unit
    ) {
        if (isGameplayActive) {
            onPause()
        } else {
            engine.pause()
            onExit()
        }
    }
}

/**
 * Managed Android gameplay session holding platform adapters, coordinator instance,
 * synchronized audio/haptic preferences, and back-navigation helpers.
 */
class PixieGameSession<T>(
    val coordinator: T,
    val engine: PixieEngine,
    val audioAdapter: AndroidSoundPoolAudioAdapter,
    val hapticAdapter: AndroidHapticAdapter,
    val inputAdapter: DualModeInputAdapter,
    val portsState: PixieSessionPortsState = PixieSessionPortsState(
        audioPort = audioAdapter,
        hapticPort = hapticAdapter,
        engine = engine
    )
) {
    val isSoundEnabled: Boolean get() = portsState.isSoundEnabled
    val isHapticEnabled: Boolean get() = portsState.isHapticEnabled

    fun setSoundEnabled(enabled: Boolean, playFeedback: Boolean = true) = apply {
        portsState.setSoundEnabled(enabled, playFeedback)
    }

    fun toggleSound(playFeedback: Boolean = true): Boolean =
        portsState.toggleSound(playFeedback)

    fun setHapticEnabled(enabled: Boolean, playFeedback: Boolean = true) = apply {
        portsState.setHapticEnabled(enabled, playFeedback)
    }

    fun toggleHaptic(playFeedback: Boolean = true): Boolean =
        portsState.toggleHaptic(playFeedback)

    fun playClickIfEnabled() {
        portsState.playClickIfEnabled()
    }

    fun handleBack(
        isGameplayActive: Boolean,
        onPause: () -> Unit,
        onExit: () -> Unit
    ) {
        portsState.handleBack(isGameplayActive, onPause, onExit)
    }

    @Composable
    fun BindBackHandler(
        enabled: Boolean = true,
        isGameplayActive: () -> Boolean,
        onPause: () -> Unit,
        onExit: () -> Unit
    ) {
        val currentIsActive by rememberUpdatedState(isGameplayActive)
        val currentOnPause by rememberUpdatedState(onPause)
        val currentOnExit by rememberUpdatedState(onExit)

        BackHandler(enabled = enabled) {
            handleBack(
                isGameplayActive = currentIsActive(),
                onPause = currentOnPause,
                onExit = currentOnExit
            )
        }
    }
}

/**
 * Creates and manages the full lifecycle of a Pixie gameplay session:
 * - Instantiates [AndroidSoundPoolAudioAdapter], [AndroidHapticAdapter], and [DualModeInputAdapter].
 * - Builds the game coordinator via [coordinatorFactory] and optionally starts [PixieEngine].
 * - Pauses/resumes chiptune background music with [LocalLifecycleOwner].
 * - Stops the engine, releases audio resources, and resets input state on dispose.
 * - Optionally binds a standard [BackHandler] when [onPause] and [onExitToMenu] are supplied.
 */
@Composable
fun <T> rememberPixieGameSession(
    engine: (T) -> PixieEngine,
    autoStartEngine: Boolean = true,
    isGameplayActive: (T) -> Boolean = { false },
    onPause: ((T) -> Unit)? = null,
    onExitToMenu: (() -> Unit)? = null,
    coordinatorFactory: (
        audioAdapter: AndroidSoundPoolAudioAdapter,
        hapticAdapter: AndroidHapticAdapter,
        inputAdapter: DualModeInputAdapter
    ) -> T
): PixieGameSession<T> {
    val context = LocalContext.current
    val session = remember {
        val audio = AndroidSoundPoolAudioAdapter(context)
        val haptic = AndroidHapticAdapter(context)
        val input = DualModeInputAdapter()
        val coordinator = coordinatorFactory(audio, haptic, input)
        val pixieEngine = engine(coordinator)
        if (autoStartEngine) {
            pixieEngine.start()
        }
        PixieGameSession(
            coordinator = coordinator,
            engine = pixieEngine,
            audioAdapter = audio,
            hapticAdapter = haptic,
            inputAdapter = input
        )
    }

    BindPixieSessionLifecycle(
        session = session,
        isGameplayActive = isGameplayActive
    )

    if (onPause != null && onExitToMenu != null) {
        val currentIsActive by rememberUpdatedState(isGameplayActive)
        val currentOnPause by rememberUpdatedState(onPause)
        val currentOnExit by rememberUpdatedState(onExitToMenu)
        session.BindBackHandler(
            isGameplayActive = { currentIsActive(session.coordinator) },
            onPause = { currentOnPause(session.coordinator) },
            onExit = { currentOnExit() }
        )
    }

    return session
}

@Composable
private fun <T> BindPixieSessionLifecycle(
    session: PixieGameSession<T>,
    isGameplayActive: (T) -> Boolean
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val currentIsGameplayActive by rememberUpdatedState(isGameplayActive)

    DisposableEffect(session, lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> session.audioAdapter.pauseMusic()
                Lifecycle.Event.ON_RESUME -> {
                    if (currentIsGameplayActive(session.coordinator)) {
                        session.audioAdapter.resumeMusic()
                    }
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            session.engine.stop()
            session.audioAdapter.release()
            session.inputAdapter.reset()
        }
    }
}
