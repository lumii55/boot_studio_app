package com.bootcreator.studio.core.archive

import com.bootcreator.studio.core.media.OutputImageFormat
import com.bootcreator.studio.core.media.StudioProjectSnapshot
import kotlin.math.floor

enum class DiagnosticSeverity {
    BLOCKED,
    WARNING,
    INFO,
}

data class CompatibilityDiagnostic(
    val code: String,
    val severity: DiagnosticSeverity,
    val message: String,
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

        val fps = project.output.fps.coerceIn(1, 120)
        val totalDur = if (project.advancedPartsEnabled && project.parts.isNotEmpty()) {
            project.parts.sumOf { (it.endSec - it.startSec).coerceAtLeast(0.05f).toDouble() }.toFloat()
        } else {
            val m = project.markers
            val end = if (m.outroEnd > m.introStart) m.outroEnd else project.totalDurationSec
            (end - m.introStart).coerceAtLeast(0.1f)
        }

        val frames = (floor(totalDur * fps).toInt() + 1).coerceAtLeast(1)
        val pixels = project.output.width.toLong() * project.output.height.toLong()
        val bytesPerFrame = if (project.output.format == OutputImageFormat.JPEG) {
            (pixels * 0.14 * (project.output.jpegQuality / 88.0)).toLong().coerceAtLeast(8_192L)
        } else {
            (pixels * 0.42).toLong().coerceAtLeast(16_384L)
        }
        val estimatedBytes = frames.toLong() * bytesPerFrame

        if (frames > MAX_FRAME_BUDGET) {
            diagnostics += CompatibilityDiagnostic(
                "FRAME_LIMIT",
                DiagnosticSeverity.BLOCKED,
                "Estimated $frames frames exceeds the $MAX_FRAME_BUDGET limit. Reduce FPS or duration.",
            )
        }
        if (estimatedBytes > LARGE_SIZE_WARNING_BYTES) {
            val mb = estimatedBytes / (1024L * 1024L)
            diagnostics += CompatibilityDiagnostic(
                "LARGE_OUTPUT",
                DiagnosticSeverity.WARNING,
                "Estimated ~${mb} MB. Large animations (>25 MB) can stutter or delay boot; try JPEG or lower FPS.",
            )
        }
        if (project.output.fps > 60) {
            diagnostics += CompatibilityDiagnostic("HIGH_FPS", DiagnosticSeverity.WARNING, "FPS above 60 can drop frames on boot.")
        }
        if (qmgDetected) {
            diagnostics += CompatibilityDiagnostic("SAMSUNG_QMG", DiagnosticSeverity.WARNING, "Stock Samsung .qmg detected; Custom ROM/GSI required for .zip animations.")
        }
        if (!deviceResolution.isNullOrBlank() && deviceResolution.contains('x')) {
            val currentRes = "${project.output.width}x${project.output.height}"
            if (currentRes != deviceResolution) {
                diagnostics += CompatibilityDiagnostic(
                    "RES_MISMATCH",
                    DiagnosticSeverity.INFO,
                    "Output ($currentRes) differs from phone resolution ($deviceResolution).",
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
