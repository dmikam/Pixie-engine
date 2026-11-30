package com.example.raptor.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pixie.android.ui.PixieDialogPalette
import com.pixie.android.ui.PixieDialogTags
import com.pixie.android.ui.PixiePauseDialog
import com.pixie.engine.core.context.DifficultyPreset

private val RaptorPausePalette = PixieDialogPalette(
    containerColor = Color(0xFF161A22),
    borderColor = Color(0xFFFF9100),
    accentColor = Color(0xFFFF9100),
    secondaryAccentColor = Color(0xFF00E5FF),
    titleColor = Color(0xFFFF9100),
    panelColor = Color(0xFF0F131C),
    dividerColor = Color(0xFF263238),
    primaryButtonColor = Color(0xFF2E7D32),
    primaryButtonTextColor = Color.White,
    secondaryButtonBorderColor = Color(0x6690A4AE),
    secondaryButtonTextColor = Color.White,
    exitButtonColor = Color(0xFF263238),
    exitButtonTextColor = Color(0xFFFF5252)
)

private val RaptorPauseTags = PixieDialogTags(
    soundSwitch = "raptor_sound_switch",
    hapticSwitch = "raptor_haptic_switch",
    resumeButton = "resume_button",
    restartButton = "raptor_restart_button",
    exitButton = "raptor_exit_button"
)

/**
 * Tactical Pause Dialog for Raptor game sessions using [PixiePauseDialog]
 * with Difficulty/Sector selection and Hangar action slots.
 */
@Composable
fun RaptorPauseDialog(
    selectedDifficulty: DifficultyPreset,
    isSoundEnabled: Boolean,
    isHapticEnabled: Boolean,
    currentLevel: Int,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onGoToHangar: () -> Unit,
    onToggleSound: (Boolean) -> Unit,
    onToggleHaptic: (Boolean) -> Unit,
    onSelectDifficulty: (DifficultyPreset) -> Unit,
    onSelectLevel: (Int) -> Unit,
    onExit: () -> Unit
) {
    PixiePauseDialog(
        title = "TACTICAL PAUSE",
        subtitle = "Sector $currentLevel • ${selectedDifficulty.name}",
        soundSubtitleEnabled = "Cannons, missiles, explosions",
        soundSubtitleDisabled = "Audio Muted",
        hapticSubtitleEnabled = "Vibrations on impacts & weapons",
        hapticSubtitleDisabled = "Haptics Disabled",
        isSoundEnabled = isSoundEnabled,
        isHapticEnabled = isHapticEnabled,
        onToggleSound = onToggleSound,
        onToggleHaptic = onToggleHaptic,
        onResume = onResume,
        onRestart = onRestart,
        onExitToMenu = onExit,
        resumeLabel = "RESUME COMBAT",
        restartLabel = "RESTART",
        exitLabel = "EXIT TO ARCADE HUB",
        palette = RaptorPausePalette,
        tags = RaptorPauseTags,
        topCustomSlot = {
            Column(modifier = Modifier.fillMaxWidth()) {
                RaptorDifficultySelector(selectedDifficulty, onSelectDifficulty)
                Spacer(modifier = Modifier.height(14.dp))
                RaptorLevelSelector(currentLevel, onSelectLevel)
            }
        },
        extraActionSlot = {
            RaptorPauseHangarButton(onGoToHangar = onGoToHangar)
        }
    )
}

@Composable
private fun RaptorPauseHangarButton(onGoToHangar: () -> Unit) {
    OutlinedButton(
        onClick = onGoToHangar,
        border = BorderStroke(1.dp, Color(0x66FF9100)),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .testTag("raptor_hangar_button")
    ) {
        Icon(
            imageVector = Icons.Filled.MonetizationOn,
            contentDescription = null,
            tint = Color(0xFFFF9100),
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "HANGAR & SUPPLY DEPOT",
            color = Color(0xFFFF9100),
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
private fun RaptorDifficultySelector(
    selectedDifficulty: DifficultyPreset,
    onSelectDifficulty: (DifficultyPreset) -> Unit
) {
    Text(text = "DIFFICULTY PRESET (0..100)", color = Color(0xFF90A4AE), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
    Spacer(modifier = Modifier.height(6.dp))
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        DifficultyPreset.DEFAULT_PRESETS.forEach { preset ->
            val isSelected = preset == selectedDifficulty
            Button(
                onClick = { onSelectDifficulty(preset) },
                colors = ButtonDefaults.buttonColors(containerColor = if (isSelected) Color(0xFFFF9100) else Color(0xFF263238)),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.weight(1f).padding(horizontal = 2.dp).height(36.dp)
            ) {
                Text(
                    text = "${preset.difficultyValue}", fontSize = 11.sp, fontWeight = FontWeight.Bold,
                    color = if (isSelected) Color.Black else Color.White
                )
            }
        }
    }
}

@Composable
private fun RaptorLevelSelector(currentLevel: Int, onSelectLevel: (Int) -> Unit) {
    Text(text = "CAMPAIGN LEVEL", color = Color(0xFF90A4AE), fontSize = 11.sp, fontFamily = FontFamily.Monospace)
    Spacer(modifier = Modifier.height(6.dp))
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        (1..3).forEach { lvl ->
            val isSelected = lvl == currentLevel
            Button(
                onClick = { onSelectLevel(lvl) },
                colors = ButtonDefaults.buttonColors(containerColor = if (isSelected) Color(0xFF00E5FF) else Color(0xFF263238)),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.weight(1f).padding(horizontal = 2.dp).height(36.dp)
            ) {
                Text(
                    text = "LVL $lvl", fontSize = 11.sp, fontWeight = FontWeight.Bold,
                    color = if (isSelected) Color.Black else Color.White
                )
            }
        }
    }
}
