package com.pixie.android.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.pixie.android.input.InputPreference
import com.pixie.android.input.InputSourceType

/**
 * Accessible trigger button opening the optional [PixieTuneInspectorDialog].
 */
@Composable
internal fun PixieTuneTriggerButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = CircleShape,
        color = Color(0xE600B0FF),
        shadowElevation = 4.dp,
        modifier = modifier
            .safeDrawingPadding()
            .padding(end = 8.dp, bottom = 8.dp)
            .size(48.dp)
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .size(48.dp)
                .testTag("pixie_tune_button")
        ) {
            Icon(
                imageVector = Icons.Default.Tune,
                contentDescription = "Engine Tune & Layout Inspector",
                tint = Color.Black,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

/**
 * Optional runtime tune and engine inspector dialog for [PixieGame].
 * Supports toggling docked-vs-floating controls, pixel-grid rendering, and input routing.
 */
@Composable
internal fun PixieTuneInspectorDialog(
    hasFloatingControls: Boolean,
    useFloatingControls: Boolean,
    onUseFloatingControlsChange: (Boolean) -> Unit,
    pixelsGap: Int,
    onPixelsGapChange: (Int) -> Unit,
    hasInputAdapter: Boolean,
    inputPreference: InputPreference,
    onInputPreferenceChange: (InputPreference) -> Unit,
    virtualResolutionText: String,
    layerCount: Int,
    activeInputSource: InputSourceType,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color(0xF210141E),
            border = BorderStroke(1.5.dp, Color(0xFF00E5FF)),
            modifier = modifier
                .fillMaxWidth(0.95f)
                .testTag("pixie_tune_dialog")
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TuneInspectorHeader(onDismiss = onDismiss)
                HorizontalDivider(color = Color(0x3300E5FF))
                TuneControlsPlacementSection(
                    hasFloatingControls = hasFloatingControls,
                    useFloatingControls = useFloatingControls,
                    onUseFloatingControlsChange = onUseFloatingControlsChange
                )
                TunePixelGridSection(
                    pixelsGap = pixelsGap,
                    onPixelsGapChange = onPixelsGapChange
                )
                if (hasInputAdapter) {
                    TuneInputPreferenceSection(
                        inputPreference = inputPreference,
                        onInputPreferenceChange = onInputPreferenceChange
                    )
                }
                HorizontalDivider(color = Color(0x2200E5FF))
                TuneEngineReadoutSection(
                    virtualResolutionText = virtualResolutionText,
                    layerCount = layerCount,
                    activeInputSource = activeInputSource
                )
            }
        }
    }
}

@Composable
private fun TuneInspectorHeader(onDismiss: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "ENGINE TUNE & INSPECTOR",
            color = Color(0xFF00E5FF),
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
        IconButton(
            onClick = onDismiss,
            modifier = Modifier
                .size(48.dp)
                .testTag("pixie_tune_close_button")
        ) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = "Close Tune Inspector",
                tint = Color(0xFFB0BEC5)
            )
        }
    }
}

@Composable
private fun TuneControlsPlacementSection(
    hasFloatingControls: Boolean,
    useFloatingControls: Boolean,
    onUseFloatingControlsChange: (Boolean) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        TuneSectionLabel("1. CONTROLS PLACEMENT")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = !useFloatingControls,
                onClick = { onUseFloatingControlsChange(false) },
                label = { Text("Docked", fontSize = 11.sp, fontFamily = FontFamily.Monospace) },
                colors = tuneChipColors(Color(0xFF00B0FF), Color.Black),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("pixie_tune_docked_chip")
            )
            FilterChip(
                selected = useFloatingControls && hasFloatingControls,
                onClick = { onUseFloatingControlsChange(true) },
                enabled = hasFloatingControls,
                label = { Text("Floating", fontSize = 11.sp, fontFamily = FontFamily.Monospace) },
                colors = tuneChipColors(Color(0xFFFF4081), Color.White),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("pixie_tune_floating_chip")
            )
        }
        if (!hasFloatingControls) {
            Text(
                text = "Floating controls not configured for this layout.",
                color = Color(0xFF78909C),
                fontSize = 10.sp,
                fontFamily = FontFamily.Monospace
            )
        }
    }
}

@Composable
private fun TunePixelGridSection(
    pixelsGap: Int,
    onPixelsGapChange: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        TuneSectionLabel("2. PIXEL GRID RENDERING")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = pixelsGap == 0,
                onClick = { onPixelsGapChange(0) },
                label = { Text("Solid", fontSize = 11.sp, fontFamily = FontFamily.Monospace) },
                colors = tuneChipColors(Color(0xFF00E676), Color.Black),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("pixie_tune_grid_solid")
            )
            FilterChip(
                selected = pixelsGap == 1,
                onClick = { onPixelsGapChange(1) },
                label = { Text("Scanline", fontSize = 11.sp, fontFamily = FontFamily.Monospace) },
                colors = tuneChipColors(Color(0xFF00E676), Color.Black),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("pixie_tune_grid_scanline")
            )
            FilterChip(
                selected = pixelsGap >= 2,
                onClick = { onPixelsGapChange(2) },
                label = { Text("2D Grid", fontSize = 11.sp, fontFamily = FontFamily.Monospace) },
                colors = tuneChipColors(Color(0xFF00E676), Color.Black),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("pixie_tune_grid_2d")
            )
        }
    }
}

@Composable
private fun TuneInputPreferenceSection(
    inputPreference: InputPreference,
    onInputPreferenceChange: (InputPreference) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        TuneSectionLabel("3. INPUT ROUTING")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = inputPreference == InputPreference.HYBRID_AUTO,
                onClick = { onInputPreferenceChange(InputPreference.HYBRID_AUTO) },
                label = { Text("Hybrid", fontSize = 11.sp, fontFamily = FontFamily.Monospace) },
                colors = tuneChipColors(Color(0xFFFFD54F), Color.Black),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("pixie_tune_input_hybrid")
            )
            FilterChip(
                selected = inputPreference == InputPreference.TOUCH_ONLY,
                onClick = { onInputPreferenceChange(InputPreference.TOUCH_ONLY) },
                label = { Text("Touch", fontSize = 11.sp, fontFamily = FontFamily.Monospace) },
                colors = tuneChipColors(Color(0xFFFFD54F), Color.Black),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("pixie_tune_input_touch")
            )
            FilterChip(
                selected = inputPreference == InputPreference.PHYSICAL_ONLY,
                onClick = { onInputPreferenceChange(InputPreference.PHYSICAL_ONLY) },
                label = { Text("Keys/Pad", fontSize = 11.sp, fontFamily = FontFamily.Monospace) },
                colors = tuneChipColors(Color(0xFFFFD54F), Color.Black),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("pixie_tune_input_physical")
            )
        }
    }
}

@Composable
private fun TuneEngineReadoutSection(
    virtualResolutionText: String,
    layerCount: Int,
    activeInputSource: InputSourceType
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "RES $virtualResolutionText • $layerCount LAYERS",
            color = Color(0xFF80CBC4),
            fontSize = 10.sp,
            fontFamily = FontFamily.Monospace
        )
        Text(
            text = "INPUT: ${activeInputSource.name}",
            color = Color(0xFF00E5FF),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
private fun TuneSectionLabel(text: String) {
    Text(
        text = text,
        color = Color(0xFFB0BEC5),
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold,
        fontFamily = FontFamily.Monospace
    )
}

@Composable
private fun tuneChipColors(selectedContainer: Color, selectedLabel: Color) =
    FilterChipDefaults.filterChipColors(
        selectedContainerColor = selectedContainer,
        selectedLabelColor = selectedLabel,
        labelColor = Color(0xFFE0F7FA)
    )
