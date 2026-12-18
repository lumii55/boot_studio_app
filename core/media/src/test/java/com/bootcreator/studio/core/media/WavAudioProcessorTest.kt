package com.bootcreator.studio.core.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WavAudioProcessorTest {
    @Test
    fun writesValidRiffWavePcmHeader() {
        val pcm = ByteArray(100) { 0x10 }
        val wav = WavAudioProcessor.wrapPcmAsWav(pcm, sampleRate = 44100, channels = 2)
        assertEquals(144, wav.size)
        assertEquals("RIFF", String(wav, 0, 4, Charsets.US_ASCII))
        assertEquals("WAVE", String(wav, 8, 4, Charsets.US_ASCII))
        assertEquals("fmt ", String(wav, 12, 4, Charsets.US_ASCII))
        assertEquals("data", String(wav, 36, 4, Charsets.US_ASCII))
        assertTrue(wav[44] == 0x10.toByte())
    }
}
