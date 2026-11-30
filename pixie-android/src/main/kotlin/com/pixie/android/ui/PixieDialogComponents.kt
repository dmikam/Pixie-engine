package com.pixie.android.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeMute
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

@Composable
internal fun PixieRetroDialogShell(
    palette: PixieDialogPalette,
    dialogTag: String,
    onDismissRequest: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    Dialog(onDismissRequest = onDismissRequest) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = palette.containerColor),
            border = BorderStroke(1.5.dp, palette.borderColor),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .testTag(dialogTag)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                content = content
            )
        }
    }
}

@Composable
internal fun PixieDialogHeader(
    title: String,
    subtitle: String?,
    palette: PixieDialogPalette,
    icon: ImageVector? = null,
    iconTint: Color = palette.secondaryAccentColor
) {
    if (icon != null) {
        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = iconTint,
            modifier = Modifier
                .padding(bottom = 6.dp)
                .size(36.dp)
        )
    }
    Text(
        text = title,
        color = palette.titleColor,
        fontSize = 19.sp,
        fontWeight = FontWeight.Black,
        fontFamily = FontFamily.Monospace,
        letterSpacing = 1.5.sp,
        textAlign = TextAlign.Center
    )
    if (!subtitle.isNullOrBlank()) {
        Text(
            text = subtitle,
            color = palette.subtitleColor,
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

@Composable
internal fun PixieAudioHapticPanel(
    sectionLabel: String,
    soundLabel: String,
    soundSubtitle: String,
    hapticLabel: String,
    hapticSubtitle: String,
    isSoundEnabled: Boolean,
    isHapticEnabled: Boolean,
    onToggleSound: (Boolean) -> Unit,
    onToggleHaptic: (Boolean) -> Unit,
    palette: PixieDialogPalette,
    soundTag: String,
    hapticTag: String
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = sectionLabel,
            color = palette.accentColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.padding(bottom = 6.dp)
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.panelColor, RoundedCornerShape(10.dp))
                .border(1.dp, palette.dividerColor, RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            PixieSettingToggleRow(
                icon = if (isSoundEnabled) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeMute,
                title = soundLabel,
                subtitle = soundSubtitle,
                isChecked = isSoundEnabled,
                onCheckedChange = onToggleSound,
                activeColor = palette.accentColor,
                testTag = soundTag
            )
            HorizontalDivider(color = palette.dividerColor, thickness = 1.dp)
            PixieSettingToggleRow(
                icon = Icons.Filled.Vibration,
                title = hapticLabel,
                subtitle = hapticSubtitle,
                isChecked = isHapticEnabled,
                onCheckedChange = onToggleHaptic,
                activeColor = palette.secondaryAccentColor,
                testTag = hapticTag
            )
        }
    }
}

@Composable
private fun PixieSettingToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    isChecked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    activeColor: Color,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(6.dp))
            .clickable { onCheckedChange(!isChecked) }
            .padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (isChecked) activeColor else Color(0xFF78909C),
                modifier = Modifier.size(20.dp)
            )
            Column {
                Text(
                    text = title,
                    color = if (isChecked) Color.White else Color(0xFF78909C),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        color = if (isChecked) Color(0xFFB0BEC5) else Color(0xFF607D8B),
                        fontSize = 10.sp
                    )
                }
            }
        }
        Switch(
            checked = isChecked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = activeColor,
                checkedTrackColor = activeColor.copy(alpha = 0.30f),
                uncheckedThumbColor = Color(0xFF78909C),
                uncheckedTrackColor = Color(0xFF212730)
            ),
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
internal fun PixieStatCard(
    stats: List<PixieStatItem>,
    palette: PixieDialogPalette
) {
    if (stats.isEmpty()) return
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.panelColor, RoundedCornerShape(10.dp))
            .border(1.dp, palette.dividerColor, RoundedCornerShape(10.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        stats.forEach { stat ->
            if (stat.showDividerAbove) {
                HorizontalDivider(
                    color = palette.dividerColor,
                    thickness = 1.dp,
                    modifier = Modifier.padding(vertical = 2.dp)
                )
            }
            PixieStatRow(stat = stat)
        }
    }
}

@Composable
private fun PixieStatRow(stat: PixieStatItem) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = stat.label,
            color = Color(0xFFB0BEC5),
            fontSize = 11.sp,
            fontFamily = FontFamily.Monospace
        )
        val valueModifier = if (stat.testTag != null) {
            Modifier.testTag(stat.testTag)
        } else {
            Modifier
        }
        Text(
            text = stat.value,
            color = stat.valueColor,
            fontSize = if (stat.isHighlighted) 15.sp else 12.sp,
            fontWeight = if (stat.isHighlighted) FontWeight.Black else FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            modifier = valueModifier
        )
    }
}

@Composable
internal fun PixiePrimaryDialogButton(
    label: String,
    containerColor: Color,
    contentColor: Color,
    testTag: String,
    icon: ImageVector? = null,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor
        ),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .testTag(testTag)
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, tint = contentColor)
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = label,
            color = contentColor,
            fontWeight = FontWeight.Black,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
internal fun PixieSecondaryDialogButton(
    label: String,
    borderColor: Color,
    contentColor: Color,
    testTag: String,
    icon: ImageVector? = null,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        colors = ButtonDefaults.outlinedButtonColors(contentColor = contentColor),
        border = BorderStroke(1.dp, borderColor),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .testTag(testTag)
    ) {
        if (icon != null) {
            Icon(imageVector = icon, contentDescription = null, tint = contentColor)
            Spacer(modifier = Modifier.width(6.dp))
        }
        Text(
            text = label,
            color = contentColor,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace
        )
    }
}

@Composable
internal fun PixieExitDialogButton(
    label: String,
    palette: PixieDialogPalette,
    testTag: String,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(
            containerColor = palette.exitButtonColor,
            contentColor = palette.exitButtonTextColor
        ),
        shape = RoundedCornerShape(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .testTag(testTag)
    ) {
        Text(
            text = label,
            color = palette.exitButtonTextColor,
            fontFamily = FontFamily.Monospace
        )
    }
}
