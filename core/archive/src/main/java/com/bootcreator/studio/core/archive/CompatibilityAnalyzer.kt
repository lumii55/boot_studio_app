package com.bootcreator.studio.core.archive

import com.bootcreator.studio.core.media.OutputImageFormat
import com.bootcreator.studio.core.media.PartAudioMode
import com.bootcreator.studio.core.media.StudioProjectSnapshot
import kotlin.math.floor
import kotlin.math.pow

enum class DiagnosticSeverity {
    BLOCKED,
    WARNING,
    INFO,
}

data class CompatibilityDiagnostic(
    val code: String,
    val severity: DiagnosticSeverity,
    val message: String,
    val args: List<String> = emptyList(),
)

data class ExportEstimate(
    val estimatedFrames: Int,
    val estimatedSizeBytes: Long,
    val diagnostics: List<CompatibilityDiagnostic>,
) {
    val isBlocked: Boolean
        get() = diagnostics.any { it.severity == DiagnosticSeverity.BLOCKED }
}

object CompatibilityAnalyzer {

    const val MAX_FRAME_BUDGET = 10_000
    const val LARGE_SIZE_WARNING_BYTES = 25L * 1024L * 1024L

    fun analyze(
        project: StudioProjectSnapshot,
        deviceResolution: String? = null,
        qmgDetected: Boolean = false,
    ): ExportEstimate {
        val diagnostics = mutableListOf<CompatibilityDiagnostic>()
        if (project.sources.isEmpty()) {
            diagnostics += CompatibilityDiagnostic("NO_SOURCE", DiagnosticSeverity.BLOCKED, "Add a video, GIF, image, or ZIP first.")
            return ExportEstimate(0, 0L, diagnostics)
        }

        val fps = project.output.fps.coerceIn(1, 60)
        val totalDur = if (project.advancedPartsEnabled && project.parts.isNotEmpty()) {
            project.parts.sumOf { (it.endSec - it.startSec).coerceAtLeast(0.05f).toDouble() }.toFloat()
        } else {
            val m = project.markers
            val total = project.totalDurationSec.coerceAtLeast(0.2f)
            val m0 = m.introStart.coerceIn(0f, total)
            val m3 = (if (m.outroEnd > m0) m.outroEnd else total).coerceIn(m0, total)
            (m3 - m0).coerceAtLeast(0.1f)
        }

        val width = project.output.width.coerceIn(64, 4096)
        val height = project.output.height.coerceIn(64, 4096)
        val frames = floor(totalDur * fps).toInt().coerceAtLeast(1)
        val pixels = width.toLong() * height.toLong()
        val bytesPerFrame = if (project.output.format == OutputImageFormat.JPEG) {
            val q = project.output.jpegQuality.coerceIn(45, 100)
            val qualityFactor = ((q - 30.0) / 58.0).coerceAtLeast(0.25).pow(1.45)
            (pixels * 0.088 * qualityFactor).toLong().coerceAtLeast(6_144L)
        } else {
            (pixels * 0.27).toLong().coerceAtLeast(12_288L)
        }
        val hasAudio = if (project.advancedPartsEnabled) {
            project.parts.any { it.audioMode != PartAudioMode.NONE }
        } else {
            project.audio.enabled && (
                project.audio.introMode != PartAudioMode.NONE ||
                    project.audio.loopMode != PartAudioMode.NONE ||
                    project.audio.outroMode != PartAudioMode.NONE
                )
        }
        val audioBytes = if (hasAudio) (totalDur * 176_400f).toLong() else 0L
        val zipOverheadBytes = frames.toLong() * 112L + 512L
        val estimatedBytes = frames.toLong() * bytesPerFrame + audioBytes + zipOverheadBytes

        if (frames > MAX_FRAME_BUDGET) {
            diagnostics += CompatibilityDiagnostic(
                code = "FRAME_LIMIT",
                severity = DiagnosticSeverity.BLOCKED,
                message = "Estimated $frames frames exceeds the $MAX_FRAME_BUDGET limit. Reduce FPS or duration.",
                args = listOf(frames.toString(), MAX_FRAME_BUDGET.toString()),
            )
        }
        if (width % 2 != 0 || height % 2 != 0) {
            diagnostics += CompatibilityDiagnostic(
                code = "ODD_DIMENSIONS",
                severity = DiagnosticSeverity.WARNING,
                message = "Odd dimensions (${width}x${height}) can fail on some encoders.",
                args = listOf("${width}x${height}"),
            )
        }
        if (project.advancedPartsEnabled && project.parts.isNotEmpty()) {
            val folders = project.parts.map { it.folder.trim().ifBlank { "part" } }
            if (folders.size != folders.toSet().size) {
                diagnostics += CompatibilityDiagnostic(
                    code = "DUPLICATE_PART_FOLDER",
                    severity = DiagnosticSeverity.WARNING,
                    message = "Duplicate part folder names detected; duplicates will be renamed automatically.",
                )
            }
        }
        if (estimatedBytes > LARGE_SIZE_WARNING_BYTES) {
            val mb = estimatedBytes / (1024L * 1024L)
            diagnostics += CompatibilityDiagnostic(
                code = "LARGE_OUTPUT",
                severity = DiagnosticSeverity.WARNING,
                message = "Estimated ~${mb} MB. Large animations (>25 MB) can stutter or delay boot; try JPEG or lower FPS.",
                args = listOf(mb.toString()),
            )
        }
        if (project.output.fps > 60) {
            diagnostics += CompatibilityDiagnostic(
                code = "HIGH_FPS",
                severity = DiagnosticSeverity.WARNING,
                message = "FPS above 60 can drop frames on boot.",
            )
        }
        if (qmgDetected) {
            diagnostics += CompatibilityDiagnostic(
                code = "SAMSUNG_QMG",
                severity = DiagnosticSeverity.WARNING,
                message = "Stock Samsung .qmg detected; Custom ROM/GSI required for .zip animations.",
            )
        }
        if (!deviceResolution.isNullOrBlank() && deviceResolution.contains('x')) {
            val currentRes = "${width}x${height}"
            if (currentRes != deviceResolution) {
                diagnostics += CompatibilityDiagnostic(
                    code = "RES_MISMATCH",
                    severity = DiagnosticSeverity.INFO,
                    message = "Output ($currentRes) differs from phone resolution ($deviceResolution).",
                    args = listOf(currentRes, deviceResolution),
                )
            }
        }

        return ExportEstimate(
            estimatedFrames = frames,
            estimatedSizeBytes = estimatedBytes,
            diagnostics = diagnostics,
        )
    }
}
