package com.pixie.android.audio

import com.pixie.engine.core.ports.MusicTrack
import kotlin.math.PI
import kotlin.math.asin
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Procedural 8-bit NES-style chiptune music synthesizer.
 *
 * Emulates the classic 4-channel 2A03 sound architecture:
 * - Pulse 1 (25% duty cycle) for bouncy major-key lead melodies
 * - Pulse 2 (12.5% duty cycle) for driving harmonic arpeggios
 * - Triangle wave for walking root-fifth basslines
 * - Pseudo-random noise channel for crisp retro kick/snare/hi-hat percussion
 *
 * Generates an original 8-bar seamless loop inspired by classic NES platformer
 * and rescue-adventure soundtracks without requiring external audio asset files.
 */
object RetroChiptuneSynthesizer {

    const val DEFAULT_SAMPLE_RATE: Int = 22050
    private const val DEFAULT_BPM: Float = 144f
    private const val STEPS_PER_BAR: Int = 16
    private const val TOTAL_BARS: Int = 8
    private const val TOTAL_STEPS: Int = STEPS_PER_BAR * TOTAL_BARS // 128 steps (~13.33s)

    private const val REST: Float = 0f
    private const val TIE: Float = -1f

    // Musical pitch table (Hz)
    private const val G2 = 98.00f
    private const val A2 = 110.00f
    private const val B2 = 123.47f
    private const val C3 = 130.81f
    private const val D3 = 146.83f
    private const val E3 = 164.81f
    private const val F3 = 174.61f
    private const val G3 = 196.00f
    private const val A3 = 220.00f
    private const val B3 = 246.94f
    private const val C4 = 261.63f
    private const val D4 = 293.66f
    private const val E4 = 329.63f
    private const val F4 = 349.23f
    private const val G4 = 392.00f
    private const val GS4 = 415.30f
    private const val A4 = 440.00f
    private const val B4 = 493.88f
    private const val C5 = 523.25f
    private const val D5 = 587.33f
    private const val E5 = 659.25f
    private const val F5 = 698.46f
    private const val G5 = 783.99f
    private const val GS5 = 830.61f
    private const val A5 = 880.00f
    private const val B5 = 987.77f
    private const val C6 = 1046.50f
    private const val D6 = 1174.66f
    private const val E6 = 1318.51f

    // 8-bar Pulse 1 lead melody: bouncy staccato overworld A-section + energetic adventure B-section
    private val OVERWORLD_LEAD: FloatArray = floatArrayOf(
        // Bar 1 (C)
        E5, REST, E5, G5, TIE, REST, C5, D5, E5, REST, G5, A5, G5, REST, E5, REST,
        // Bar 2 (F -> G)
        F5, REST, F5, A5, TIE, REST, C6, REST, B5, REST, G5, D5, G5, TIE, REST, REST,
        // Bar 3 (Am -> F)
        A5, REST, G5, E5, TIE, C5, E5, G5, F5, REST, E5, D5, TIE, C5, D5, E5,
        // Bar 4 (G7 turnaround)
        D5, REST, G5, B5, TIE, A5, G5, F5, E5, REST, D5, C5, D5, TIE, G4, REST,
        // Bar 5 (C -> Em/Am energetic climb)
        C5, E5, G5, C6, TIE, REST, B5, A5, G5, REST, E5, G5, A5, TIE, REST, REST,
        // Bar 6 (Dm7 -> G7)
        F5, A5, D6, C6, TIE, REST, B5, A5, G5, F5, E5, D5, G5, TIE, REST, REST,
        // Bar 7 (C -> E7 -> Am)
        E5, G5, C6, TIE, B5, GS5, E5, REST, A5, C6, E6, TIE, D6, C6, A5, REST,
        // Bar 8 (F -> G -> C cadence)
        F5, REST, A5, C6, G5, REST, B5, D6, C6, TIE, REST, G5, E5, D5, C5, REST
    )

    // 8-bar Pulse 2 arpeggio accompaniment (12.5% thin pulse wave)
    private val OVERWORLD_ARP: FloatArray = floatArrayOf(
        // Bar 1 (C)
        C4, E4, G4, E4, C4, E4, G4, E4, C4, E4, G4, E4, C4, E4, G4, E4,
        // Bar 2 (F -> G)
        F4, A4, C5, A4, F4, A4, C5, A4, G4, B4, D5, B4, G4, B4, D5, B4,
        // Bar 3 (Am -> F)
        A3, C4, E4, C4, A3, C4, E4, C4, F4, A4, C5, A4, F4, A4, C5, A4,
        // Bar 4 (G7)
        G3, B3, D4, F4, G4, F4, D4, B3, G3, B3, D4, G4, B4, G4, D4, B3,
        // Bar 5 (C -> Am)
        C4, E4, G4, C5, G4, E4, C4, E4, A3, C4, E4, A4, E4, C4, A3, E4,
        // Bar 6 (Dm -> G)
        D4, F4, A4, F4, D4, F4, A4, F4, G3, B3, D4, F4, G4, D4, B3, G3,
        // Bar 7 (C -> E7 -> Am)
        C4, E4, G4, E4, E4, GS4, B4, GS4, A3, C4, E4, A4, E4, C4, A3, C4,
        // Bar 8 (F -> G -> C)
        F4, A4, C5, A4, G4, B4, D5, B4, C4, E4, G4, C5, G4, E4, C4, REST
    )

    // 8-bar Triangle bassline
    private val OVERWORLD_BASS: FloatArray = floatArrayOf(
        // Bar 1 (C)
        C3, TIE, G2, REST, C3, TIE, E3, G3, C3, TIE, G2, REST, C3, REST, G2, REST,
        // Bar 2 (F -> G)
        F3, TIE, C3, REST, F3, TIE, A3, C4, G3, TIE, D3, REST, G3, REST, D3, REST,
        // Bar 3 (Am -> F)
        A2, TIE, E3, REST, A2, TIE, E3, REST, F3, TIE, C3, REST, F3, REST, C3, REST,
        // Bar 4 (G7)
        G2, TIE, D3, REST, G2, TIE, B2, D3, G3, TIE, D3, B2, G2, REST, B2, REST,
        // Bar 5 (C -> Am)
        C3, REST, G2, REST, C3, REST, E3, G3, A2, REST, E3, REST, A2, REST, E3, REST,
        // Bar 6 (Dm -> G)
        D3, REST, A2, REST, D3, REST, F3, A3, G2, REST, D3, REST, G2, B2, D3, REST,
        // Bar 7 (C -> E7 -> Am)
        C3, TIE, G2, REST, E3, TIE, B2, REST, A2, TIE, E3, REST, A2, REST, E3, REST,
        // Bar 8 (F -> G -> C)
        F3, TIE, C3, REST, G3, TIE, D3, REST, C3, TIE, G2, REST, C3, REST, G2, REST
    )

    fun synthesizeTrack(
        track: MusicTrack,
        sampleRate: Int = DEFAULT_SAMPLE_RATE,
        bpm: Float = DEFAULT_BPM
    ): ShortArray {
        return when (track) {
            MusicTrack.NONE -> ShortArray(0)
            MusicTrack.PLATFORMER_OVERWORLD -> synthesizeOverworldLoop(sampleRate, bpm)
        }
    }

    /**
     * Synthesizes a seamless 8-bar 16-bit PCM mono loop of the overworld chiptune.
     */
    fun synthesizeOverworldLoop(
        sampleRate: Int = DEFAULT_SAMPLE_RATE,
        bpm: Float = DEFAULT_BPM
    ): ShortArray {
        val stepSeconds = 60.0 / bpm / 4.0
        val stepSamples = (stepSeconds * sampleRate).toInt().coerceAtLeast(1)
        val totalSamples = stepSamples * TOTAL_STEPS
        val out = ShortArray(totalSamples)

        val rng = Random(2026)
        var leadPhase = 0.0
        var arpPhase = 0.0
        var bassPhase = 0.0
        var kickPhase = 0.0
        var lpNoise = 0.0

        var activeLeadFreq = 0f
        var leadNoteAgeSamples = 0
        var leadNoteTotalSamples = stepSamples

        var activeBassFreq = 0f
        var bassNoteAgeSamples = 0
        var bassNoteTotalSamples = stepSamples

        val attackSamples = (0.004 * sampleRate).toInt().coerceAtLeast(1)
        val releaseSamples = (0.008 * sampleRate).toInt().coerceAtLeast(1)

        for (step in 0 until TOTAL_STEPS) {
            val leadCode = OVERWORLD_LEAD[step]
            if (leadCode > 0f) {
                activeLeadFreq = leadCode
                leadNoteAgeSamples = 0
                leadNoteTotalSamples = countNoteSteps(OVERWORLD_LEAD, step) * stepSamples
            } else if (leadCode == REST) {
                activeLeadFreq = 0f
            }

            val bassCode = OVERWORLD_BASS[step]
            if (bassCode > 0f) {
                activeBassFreq = bassCode
                bassNoteAgeSamples = 0
                bassNoteTotalSamples = countNoteSteps(OVERWORLD_BASS, step) * stepSamples
            } else if (bassCode == REST) {
                activeBassFreq = 0f
            }

            val arpFreq = OVERWORLD_ARP[step]
            val stepInBar = step % STEPS_PER_BAR
            val isKick = stepInBar == 0 || stepInBar == 8
            val isSnare = stepInBar == 4 || stepInBar == 12
            val isHiHat = stepInBar % 2 == 1 && !isKick && !isSnare
            if (isKick) kickPhase = 0.0

            val baseIndex = step * stepSamples
            for (s in 0 until stepSamples) {
                // Channel 1: Pulse 1 Lead (25% duty cycle)
                val leadSample = if (activeLeadFreq > 0f) {
                    leadPhase = (leadPhase + activeLeadFreq.toDouble() / sampleRate) % 1.0
                    val wave = if (leadPhase < 0.25) 1.0 else -1.0
                    val env = computeNoteEnvelope(
                        age = leadNoteAgeSamples,
                        total = leadNoteTotalSamples,
                        attack = attackSamples,
                        release = releaseSamples,
                        sustainDecay = 0.28
                    )
                    leadNoteAgeSamples++
                    wave * env * 0.34
                } else {
                    0.0
                }

                // Channel 2: Pulse 2 Arpeggio (12.5% duty cycle)
                val arpSample = if (arpFreq > 0f) {
                    arpPhase = (arpPhase + arpFreq.toDouble() / sampleRate) % 1.0
                    val wave = if (arpPhase < 0.125) 1.0 else -1.0
                    val env = computeNoteEnvelope(
                        age = s,
                        total = stepSamples,
                        attack = attackSamples / 2,
                        release = releaseSamples / 2,
                        sustainDecay = 0.45
                    )
                    wave * env * 0.16
                } else {
                    0.0
                }

                // Channel 3: Triangle Bassline
                val bassSample = if (activeBassFreq > 0f) {
                    bassPhase = (bassPhase + activeBassFreq.toDouble() / sampleRate) % 1.0
                    val tri = (2.0 / PI) * asin(sin(2.0 * PI * bassPhase))
                    val env = computeNoteEnvelope(
                        age = bassNoteAgeSamples,
                        total = bassNoteTotalSamples,
                        attack = attackSamples,
                        release = releaseSamples,
                        sustainDecay = 0.15
                    )
                    bassNoteAgeSamples++
                    tri * env * 0.32
                } else {
                    0.0
                }

                // Channel 4: 8-bit Percussion (Kick / Snare / Hi-hat)
                val tStep = s.toDouble() / sampleRate
                val percSample = when {
                    isKick -> {
                        val kFreq = 130.0 * exp(-tStep * 42.0) + 42.0
                        kickPhase = (kickPhase + kFreq / sampleRate) % 1.0
                        val tri = (2.0 / PI) * asin(sin(2.0 * PI * kickPhase))
                        tri * exp(-tStep * 36.0) * 0.20
                    }
                    isSnare -> {
                        val raw = rng.nextDouble() * 2.0 - 1.0
                        lpNoise = lpNoise * 0.45 + raw * 0.55
                        lpNoise * exp(-tStep * 48.0) * 0.14
                    }
                    isHiHat -> {
                        val raw = rng.nextDouble() * 2.0 - 1.0
                        val hp = raw - lpNoise
                        lpNoise = raw * 0.3 + lpNoise * 0.7
                        hp * exp(-tStep * 95.0) * 0.06
                    }
                    else -> 0.0
                }

                val mixed = leadSample + arpSample + bassSample + percSample
                out[baseIndex + s] = (mixed * 16500.0).toInt().coerceIn(-32767, 32767).toShort()
            }
        }
        return out
    }

    private fun countNoteSteps(pattern: FloatArray, startStep: Int): Int {
        var count = 1
        var idx = startStep + 1
        while (idx < pattern.size && pattern[idx] == TIE) {
            count++
            idx++
        }
        return count
    }

    private fun computeNoteEnvelope(
        age: Int,
        total: Int,
        attack: Int,
        release: Int,
        sustainDecay: Double
    ): Double {
        val attackGain = if (age < attack) age.toDouble() / attack else 1.0
        val remaining = (total - age).coerceAtLeast(0)
        val releaseGain = if (remaining < release) remaining.toDouble() / release else 1.0
        val prog = (age.toDouble() / total.coerceAtLeast(1)).coerceIn(0.0, 1.0)
        val sustain = 1.0 - prog * sustainDecay
        return attackGain * releaseGain * sustain
    }
}
