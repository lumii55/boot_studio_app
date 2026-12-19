package com.bootcreator.studio.core.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder

class StudioMediaFeaturesTest {

    @Test
    fun keyframesInterpolateSmoothlyAcrossTime() {
        val layer = CompositionLayer(
            id = "l1",
            kind = CompositionLayerKind.TEXT,
            label = "Title",
            text = "Hello",
            keyframes = listOf(
                LayerKeyframe(timeSec = 0f, xFraction = 0.2f, yFraction = 0.5f, scale = 1f, rotationDeg = 0f, opacity = 0f, easing = KeyframeEasing.LINEAR),
                LayerKeyframe(timeSec = 2f, xFraction = 0.8f, yFraction = 0.5f, scale = 2f, rotationDeg = 90f, opacity = 1f, easing = KeyframeEasing.LINEAR),
            ),
        )
        val mid = layer.evaluateAt(1f)
        assertEquals(0.5f, mid.xFraction, 0.001f)
        assertEquals(1.5f, mid.scale, 0.001f)
        assertEquals(45f, mid.rotationDeg, 0.01f)
        assertEquals(0.5f, mid.opacity, 0.001f)

        val before = layer.evaluateAt(-1f)
        assertEquals(0.2f, before.xFraction, 0.001f)
        assertEquals(0f, before.opacity, 0.001f)

        val after = layer.evaluateAt(5f)
        assertEquals(0.8f, after.xFraction, 0.001f)
        assertEquals(1f, after.opacity, 0.001f)
    }

    @Test
    fun audioFadesRampStartAndEndWithoutCorruptingCenter() {
        val sampleRate = 1000
        val frames = 1000
        val pcm = ByteArray(frames * 2)
        val bb = ByteBuffer.wrap(pcm).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until frames) {
            bb.putShort(i * 2, 10_000.toShort())
        }

        val faded = WavAudioProcessor.applyFadesToPcm16Le(pcm, sampleRate, 1, fadeInSec = 0.2f, fadeOutSec = 0.2f)
        val outBb = ByteBuffer.wrap(faded).order(ByteOrder.LITTLE_ENDIAN)

        assertEquals(0, outBb.getShort(0).toInt())
        assertTrue(outBb.getShort(100 * 2).toInt() in 4500..5500)
        assertEquals(10_000, outBb.getShort(500 * 2).toInt())
        assertEquals(0, outBb.getShort((frames - 1) * 2).toInt())
    }
}
