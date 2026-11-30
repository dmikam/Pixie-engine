package com.pixie.android.ui

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Theme palette configuring a retro M3 Pixie modal dialog.
 */
@Immutable
data class PixieDialogPalette(
    val containerColor: Color = Color(0xFF141822),
    val borderColor: Color = Color(0xFF00E5FF),
    val accentColor: Color = Color(0xFF00E5FF),
    val secondaryAccentColor: Color = Color(0xFFFFD54F),
    val titleColor: Color = Color(0xFF00E5FF),
    val subtitleColor: Color = Color(0xFF90A4AE),
    val panelColor: Color = Color(0xFF0E121A),
    val dividerColor: Color = Color(0xFF263238),
    val primaryButtonColor: Color = Color(0xFF00B0FF),
    val primaryButtonTextColor: Color = Color.White,
    val secondaryButtonBorderColor: Color = Color(0x66FFD54F),
    val secondaryButtonTextColor: Color = Color(0xFFFFD54F),
    val exitButtonColor: Color = Color(0xFF263238),
    val exitButtonTextColor: Color = Color(0xFFB0BEC5)
) {
    companion object {
        val PauseDefault = PixieDialogPalette()

        val GameOverDefault = PixieDialogPalette(
            containerColor = Color(0xFF1A1014),
            borderColor = Color(0xFFFF1744),
            accentColor = Color(0xFFFF1744),
            secondaryAccentColor = Color(0xFFFFD54F),
            titleColor = Color(0xFFFF1744),
            subtitleColor = Color(0xFFFF8A80),
            panelColor = Color(0xFF120B0E),
            dividerColor = Color(0x33FF1744),
            primaryButtonColor = Color(0xFFD50000),
            primaryButtonTextColor = Color.White
        )

        val VictoryDefault = PixieDialogPalette(
            containerColor = Color(0xFF101A14),
            borderColor = Color(0xFF00E676),
            accentColor = Color(0xFF00E676),
            secondaryAccentColor = Color(0xFFFFD700),
            titleColor = Color(0xFF00E676),
            subtitleColor = Color(0xFFB0BEC5),
            panelColor = Color(0xFF0A120E),
            dividerColor = Color(0x3300E676),
            primaryButtonColor = Color(0xFF00E676),
            primaryButtonTextColor = Color.Black
        )
    }
}

/**
 * Standardized Compose test tags for Pixie modal dialogs and their controls.
 */
@Immutable
data class PixieDialogTags(
    val pauseDialog: String = "pixie_pause_dialog",
    val soundSwitch: String = "pixie_sound_switch",
    val hapticSwitch: String = "pixie_haptic_switch",
    val resumeButton: String = "pixie_button_resume",
    val restartButton: String = "pixie_button_restart",
    val exitButton: String = "pixie_button_exit",
    val gameOverDialog: String = "pixie_game_over_dialog",
    val gameOverRestartButton: String = "pixie_button_retry",
    val gameOverExitButton: String = "pixie_button_game_over_exit",
    val victoryDialog: String = "pixie_victory_dialog",
    val victoryNextButton: String = "pixie_button_victory_next",
    val victoryReplayButton: String = "pixie_button_victory_replay",
    val victoryExitButton: String = "pixie_button_victory_exit"
) {
    companion object {
        val Default = PixieDialogTags()
    }
}

/**
 * Key-value stat entry displayed inside [PixieGameOverDialog] or [PixieVictoryDialog].
 */
@Immutable
data class PixieStatItem(
    val label: String,
    val value: String,
    val valueColor: Color = Color.White,
    val isHighlighted: Boolean = false,
    val showDividerAbove: Boolean = false,
    val testTag: String? = null
)
