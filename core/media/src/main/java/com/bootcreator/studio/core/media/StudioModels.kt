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
)

@Serializable
enum class CompositionLayerKind {
    TEXT,
    IMAGE,
}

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
    val opacity: Float = 1f,
    val startSec: Float = 0f,
    val endSec: Float = 5f,
    val visible: Boolean = true,
)

@Serializable
data class SimpleAudioConfig(
    val enabled: Boolean = false,
    val introMode: PartAudioMode = PartAudioMode.NONE,
    val introFilePath: String? = null,
    val loopMode: PartAudioMode = PartAudioMode.NONE,
    val loopFilePath: String? = null,
    val outroMode: PartAudioMode = PartAudioMode.NONE,
    val outroFilePath: String? = null,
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
