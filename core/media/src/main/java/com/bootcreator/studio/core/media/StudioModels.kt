package com.bootcreator.studio.core.media

import kotlinx.serialization.Serializable

@Serializable
enum class SourceMediaType {
    VIDEO,
    GIF,
    IMAGE,
    BOOTANIMATION_ZIP,
}

@Serializable
data class StudioSource(
    val id: String,
    val name: String,
    val type: SourceMediaType,
    val filePath: String,
    val durationSec: Float,
    val width: Int,
    val height: Int,
    val fps: Int = 30,
    val frameCount: Int = 1,
    val hasAudio: Boolean = false,
)

@Serializable
enum class OutputImageFormat {
    PNG,
    JPEG,
}

@Serializable
enum class PartAudioMode {
    NONE,
    VIDEO,
    FILE,
}

@Serializable
enum class AudioFadeCurve {
    LINEAR,
    SMOOTH,
    EXPONENTIAL,
}

@Serializable
data class StudioPart(
    val id: String,
    val folder: String,
    val type: String = "p",
    val count: Int = 1,
    val pause: Int = 0,
    val startSec: Float = 0f,
    val endSec: Float = 1f,
    val sourceId: String? = null,
    val backgroundHex: String? = null,
    val audioMode: PartAudioMode = PartAudioMode.NONE,
    val audioFilePath: String? = null,
    val audioFadeInSec: Float = 0f,
    val audioFadeOutSec: Float = 0f,
    val audioFadeCurve: AudioFadeCurve = AudioFadeCurve.LINEAR,
    val audioGainDb: Float = 0f,
)

@Serializable
enum class CompositionLayerKind {
    TEXT,
    IMAGE,
}

@Serializable
enum class LayerFontFamily {
    FREDOKA,
    SANS,
    SERIF,
    MONO,
}

@Serializable
enum class LayerTextAlign {
    LEFT,
    CENTER,
    RIGHT,
}

@Serializable
enum class KeyframeEasing {
    LINEAR,
    EASE_IN,
    EASE_OUT,
    EASE_IN_OUT,
}

@Serializable
data class LayerKeyframe(
    val timeSec: Float,
    val xFraction: Float = 0.5f,
    val yFraction: Float = 0.5f,
    val scale: Float = 1f,
    val rotationDeg: Float = 0f,
    val opacity: Float = 1f,
    val easing: KeyframeEasing = KeyframeEasing.EASE_IN_OUT,
)

data class EvaluatedLayerTransform(
    val xFraction: Float,
    val yFraction: Float,
    val scale: Float,
    val rotationDeg: Float,
    val opacity: Float,
)

@Serializable
data class CompositionLayer(
    val id: String,
    val kind: CompositionLayerKind,
    val label: String,
    val text: String = "",
    val imagePath: String? = null,
    val colorArgb: Int = 0xFFFFFFFF.toInt(),
    val fontSizeSp: Float = 42f,
    val xFraction: Float = 0.5f,
    val yFraction: Float = 0.5f,
    val scale: Float = 1f,
    val rotationDeg: Float = 0f,
    val opacity: Float = 1f,
    val fontFamily: LayerFontFamily = LayerFontFamily.FREDOKA,
    val bold: Boolean = true,
    val textAlign: LayerTextAlign = LayerTextAlign.CENTER,
    val keyframes: List<LayerKeyframe> = emptyList(),
    val startSec: Float = 0f,
    val endSec: Float = 5f,
    val visible: Boolean = true,
) {
    fun evaluateAt(timeSec: Float): EvaluatedLayerTransform {
        if (keyframes.isEmpty()) {
            return EvaluatedLayerTransform(
                xFraction = xFraction.coerceIn(0f, 1f),
                yFraction = yFraction.coerceIn(0f, 1f),
                scale = scale.coerceIn(0.1f, 5f),
                rotationDeg = rotationDeg,
                opacity = opacity.coerceIn(0f, 1f),
            )
        }
        val sorted = keyframes.sortedBy { it.timeSec }
        if (sorted.size == 1 || timeSec <= sorted.first().timeSec) {
            val k = sorted.first()
            return EvaluatedLayerTransform(
                xFraction = k.xFraction.coerceIn(0f, 1f),
                yFraction = k.yFraction.coerceIn(0f, 1f),
                scale = k.scale.coerceIn(0.1f, 5f),
                rotationDeg = k.rotationDeg,
                opacity = k.opacity.coerceIn(0f, 1f),
            )
        }
        if (timeSec >= sorted.last().timeSec) {
            val k = sorted.last()
            return EvaluatedLayerTransform(
                xFraction = k.xFraction.coerceIn(0f, 1f),
                yFraction = k.yFraction.coerceIn(0f, 1f),
                scale = k.scale.coerceIn(0.1f, 5f),
                rotationDeg = k.rotationDeg,
                opacity = k.opacity.coerceIn(0f, 1f),
            )
        }
        var prev = sorted.first()
        var next = sorted.last()
        for (i in 0 until sorted.lastIndex) {
            if (timeSec >= sorted[i].timeSec && timeSec <= sorted[i + 1].timeSec) {
                prev = sorted[i]
                next = sorted[i + 1]
                break
            }
        }
        val span = (next.timeSec - prev.timeSec).coerceAtLeast(0.0001f)
        val rawT = ((timeSec - prev.timeSec) / span).coerceIn(0f, 1f)
        val t = applyEasing(rawT, next.easing)
        return EvaluatedLayerTransform(
            xFraction = lerp(prev.xFraction, next.xFraction, t).coerceIn(0f, 1f),
            yFraction = lerp(prev.yFraction, next.yFraction, t).coerceIn(0f, 1f),
            scale = lerp(prev.scale, next.scale, t).coerceIn(0.1f, 5f),
            rotationDeg = lerp(prev.rotationDeg, next.rotationDeg, t),
            opacity = lerp(prev.opacity, next.opacity, t).coerceIn(0f, 1f),
        )
    }

    private fun applyEasing(t: Float, easing: KeyframeEasing): Float {
        return when (easing) {
            KeyframeEasing.LINEAR -> t
            KeyframeEasing.EASE_IN -> t * t
            KeyframeEasing.EASE_OUT -> 1f - (1f - t) * (1f - t)
            KeyframeEasing.EASE_IN_OUT -> if (t < 0.5f) 2f * t * t else 1f - (-2f * t + 2f) * (-2f * t + 2f) / 2f
        }
    }

    private fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t
}

@Serializable
data class SimpleAudioConfig(
    val enabled: Boolean = false,
    val introMode: PartAudioMode = PartAudioMode.NONE,
    val introFilePath: String? = null,
    val introFadeInSec: Float = 0f,
    val introFadeOutSec: Float = 0f,
    val introFadeCurve: AudioFadeCurve = AudioFadeCurve.LINEAR,
    val introGainDb: Float = 0f,
    val loopMode: PartAudioMode = PartAudioMode.NONE,
    val loopFilePath: String? = null,
    val loopFadeInSec: Float = 0f,
    val loopFadeOutSec: Float = 0f,
    val loopFadeCurve: AudioFadeCurve = AudioFadeCurve.LINEAR,
    val loopGainDb: Float = 0f,
    val outroMode: PartAudioMode = PartAudioMode.NONE,
    val outroFilePath: String? = null,
    val outroFadeInSec: Float = 0f,
    val outroFadeOutSec: Float = 0f,
    val outroFadeCurve: AudioFadeCurve = AudioFadeCurve.LINEAR,
    val outroGainDb: Float = 0f,
)

@Serializable
data class SimpleMarkers(
    val introStart: Float = 0f,
    val loopStart: Float = 0f,
    val loopEnd: Float = 0f,
    val outroEnd: Float = 0f,
)

@Serializable
data class StudioOutputConfig(
    val name: String = "bootanimation",
    val width: Int = 1080,
    val height: Int = 1920,
    val fps: Int = 30,
    val format: OutputImageFormat = OutputImageFormat.JPEG,
    val jpegQuality: Int = 88,
    val framingMode: FramingMode = FramingMode.FILL,
    val focusX: Float = 0.5f,
    val focusY: Float = 0.5f,
)

@Serializable
data class StudioProjectSnapshot(
    val projectId: String = "",
    val projectName: String = "Boot animation project",
    val sources: List<StudioSource> = emptyList(),
    val markers: SimpleMarkers = SimpleMarkers(),
    val advancedPartsEnabled: Boolean = false,
    val parts: List<StudioPart> = emptyList(),
    val layers: List<CompositionLayer> = emptyList(),
    val audio: SimpleAudioConfig = SimpleAudioConfig(),
    val output: StudioOutputConfig = StudioOutputConfig(),
) {
    val totalDurationSec: Float
        get() = sources.sumOf { it.durationSec.toDouble() }.toFloat().coerceAtLeast(0f)
}
