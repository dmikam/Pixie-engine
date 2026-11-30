package com.pixie.android.audio

import com.pixie.engine.core.ports.MusicTrack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RetroChiptuneSynthesizerTest {

    @Test
    fun `synthesizeTrack generates 8-bar overworld chiptune loop with headroom and dynamic range`() {
        val samples = RetroChiptuneSynthesizer.synthesizeTrack(MusicTrack.PLATFORMER_OVERWORLD)

        // ~13.3 seconds at 22050Hz
        assertTrue("Overworld loop should be several seconds long", samples.size > 22050 * 10)

        var minVal = Short.MAX_VALUE
        var maxVal = Short.MIN_VALUE
        var nonZero = 0
        for (sample in samples) {
            if (sample.toInt() != 0) nonZero++
            if (sample < minVal) minVal = sample
            if (sample > maxVal) maxVal = sample
            assertTrue("Samples must stay within 16-bit PCM bounds without clipping", sample in -32767..32767)
        }

        assertTrue("Chiptune loop must contain rich audio output", nonZero > samples.size / 2)
        assertTrue("Chiptune loop must span positive and negative polarity", minVal < -2000 && maxVal > 2000)
    }

    @Test
    fun `synthesizeTrack returns empty array for NONE track`() {
        val samples = RetroChiptuneSynthesizer.synthesizeTrack(MusicTrack.NONE)
        assertEquals(0, samples.size)
    }
}
