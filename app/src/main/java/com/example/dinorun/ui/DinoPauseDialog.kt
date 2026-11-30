package com.example.dinorun.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import com.example.dinorun.world.PrehistoricWorldDefinition
import com.example.dinorun.world.VolcanicCraterWorldDefinition
import com.pixie.android.ui.PixieDialogPalette
import com.pixie.android.ui.PixieDialogTags
import com.pixie.android.ui.PixiePauseDialog
import com.pixie.engine.core.layer.LayerStack
import com.pixie.engine.core.world.WorldDefinition

private val DinoPausePalette = PixieDialogPalette(
    containerColor = Color(0xFF1E1E1E),
    borderColor = Color(0xFF00E5FF),
    accentColor = Color(0xFF00E5FF),
    secondaryAccentColor = Color(0xFFFFD54F),
    titleColor = Color(0xFFFFD54F),
    panelColor = Color(0xFF121212),
    dividerColor = Color(0xFF263238),
    primaryButtonColor = Color(0xFF2E7D32),
    primaryButtonTextColor = Color.White,
    secondaryButtonBorderColor = Color(0x6600E5FF),
    secondaryButtonTextColor = Color.White
)

private val DinoDialogTags = PixieDialogTags(
    soundSwitch = "dino_sound_switch",
    hapticSwitch = "dino_haptic_switch",
    resumeButton = "pause_resume_button",
    restartButton = "pause_restart_button",
    exitButton = "pause_menu_button"
)

/**
 * Pause dialog coordinator for DinoRun using [PixiePauseDialog] with custom
 * World Definition selector and Layer Stack Inspector slots.
 */
@Composable
fun DinoPauseDialog(
    layerStack: LayerStack,
    currentWorld: WorldDefinition,
    isSoundEnabled: Boolean,
    isHapticEnabled: Boolean,
    onToggleSound: (Boolean) -> Unit,
    onToggleHaptic: (Boolean) -> Unit,
    onSelectWorld: (WorldDefinition) -> Unit,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onExitToMenu: () -> Unit
) {
    val layers = layerStack.allLayers()
    val layerStates = remember {
        mutableStateMapOf<String, Boolean>().apply { layers.forEach { put(it.name, it.isEnabled) } }
    }
    val layerGridStates = remember {
        mutableStateMapOf<String, Boolean>().apply { layers.forEach { put(it.name, it.isGridEnabled) } }
    }
    val availableWorlds = remember {
        listOf(PrehistoricWorldDefinition(), VolcanicCraterWorldDefinition())
    }

    PixiePauseDialog(
        title = "GAME PAUSED",
        subtitle = currentWorld.displayName,
        soundSubtitleDisabled = "Muted",
        hapticSubtitleEnabled = "Enabled (Jump & impact vibrations)",
        isSoundEnabled = isSoundEnabled,
        isHapticEnabled = isHapticEnabled,
        onToggleSound = onToggleSound,
        onToggleHaptic = onToggleHaptic,
        onResume = onResume,
        onRestart = onRestart,
        onExitToMenu = onExitToMenu,
        resumeLabel = "Resume",
        restartLabel = "Restart",
        exitLabel = "Exit to Menu",
        palette = DinoPausePalette,
        tags = DinoDialogTags,
        topCustomSlot = {
            DinoWorldSelector(
                currentWorld = currentWorld,
                availableWorlds = availableWorlds,
                onSelectWorld = onSelectWorld
            )
        },
        bottomCustomSlot = {
            DinoLayerInspector(
                layers = layers,
                layerStates = layerStates,
                layerGridStates = layerGridStates,
                onToggleLayer = { name, enabled ->
                    layerStates[name] = enabled
                    layerStack.setLayerEnabled(name, enabled)
                },
                onToggleGrid = { name, isGrid ->
                    layerGridStates[name] = isGrid
                    layerStack.setLayerGridEnabled(name, isGrid)
                }
            )
        }
    )
}
