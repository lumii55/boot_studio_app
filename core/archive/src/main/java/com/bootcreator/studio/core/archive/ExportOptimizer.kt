package com.bootcreator.studio.core.archive

import com.bootcreator.studio.core.media.OutputImageFormat
import com.bootcreator.studio.core.media.StudioOutputConfig
import com.bootcreator.studio.core.media.StudioProjectSnapshot
import kotlin.math.roundToInt

data class ExportOptimizationPlan(
    val optimizedOutput: StudioOutputConfig,
    val currentSizeBytes: Long,
    val optimizedSizeBytes: Long,
    val savedBytes: Long,
    val savingsPercent: Int,
)

object ExportOptimizer {

    private const val TARGET_SIZE_BYTES = 20L * 1024L * 1024L
    private const val MIN_WORTHWHILE_BYTES = 8L * 1024L * 1024L

    fun suggest(
        project: StudioProjectSnapshot,
        deviceResolution: String? = null,
        qmgDetected: Boolean = false,
    ): ExportOptimizationPlan? {
        if (project.sources.isEmpty()) return null
        val baseline = CompatibilityAnalyzer.analyze(project, deviceResolution, qmgDetected)
        val overFrameLimit = baseline.estimatedFrames > CompatibilityAnalyzer.MAX_FRAME_BUDGET
        if (!overFrameLimit && baseline.estimatedSizeBytes < MIN_WORTHWHILE_BYTES && project.output.format == OutputImageFormat.JPEG && project.output.fps <= 30) {
            return null
        }

        var candidate = project.output

        if (candidate.format == OutputImageFormat.PNG) {
            candidate = candidate.copy(format = OutputImageFormat.JPEG, jpegQuality = candidate.jpegQuality.coerceAtMost(84))
        }

        var estimate = CompatibilityAnalyzer.analyze(project.copy(output = candidate), deviceResolution, qmgDetected)

        if ((estimate.estimatedSizeBytes > TARGET_SIZE_BYTES || estimate.estimatedFrames > CompatibilityAnalyzer.MAX_FRAME_BUDGET) && candidate.fps > 30) {
            candidate = candidate.copy(fps = 30)
            estimate = CompatibilityAnalyzer.analyze(project.copy(output = candidate), deviceResolution, qmgDetected)
        }

        if (estimate.estimatedSizeBytes > TARGET_SIZE_BYTES && candidate.jpegQuality > 78) {
            candidate = candidate.copy(jpegQuality = 78)
            estimate = CompatibilityAnalyzer.analyze(project.copy(output = candidate), deviceResolution, qmgDetected)
        }

        if ((estimate.estimatedSizeBytes > TARGET_SIZE_BYTES || estimate.estimatedFrames > CompatibilityAnalyzer.MAX_FRAME_BUDGET) && candidate.fps > 24) {
            candidate = candidate.copy(fps = 24)
            estimate = CompatibilityAnalyzer.analyze(project.copy(output = candidate), deviceResolution, qmgDetected)
        }

        if (estimate.estimatedFrames > CompatibilityAnalyzer.MAX_FRAME_BUDGET && candidate.fps > 15) {
            candidate = candidate.copy(fps = 15)
            estimate = CompatibilityAnalyzer.analyze(project.copy(output = candidate), deviceResolution, qmgDetected)
        }

        if (estimate.estimatedSizeBytes > TARGET_SIZE_BYTES && maxOf(candidate.width, candidate.height) > 1280) {
            val scale = 0.75f
            val newW = ((candidate.width * scale) / 2f).roundToInt() * 2
            val newH = ((candidate.height * scale) / 2f).roundToInt() * 2
            candidate = candidate.copy(width = newW.coerceAtLeast(360), height = newH.coerceAtLeast(360))
            estimate = CompatibilityAnalyzer.analyze(project.copy(output = candidate), deviceResolution, qmgDetected)
        }

        if (estimate.estimatedSizeBytes > TARGET_SIZE_BYTES && candidate.jpegQuality > 70) {
            candidate = candidate.copy(jpegQuality = 70)
            estimate = CompatibilityAnalyzer.analyze(project.copy(output = candidate), deviceResolution, qmgDetected)
        }

        if (candidate == project.output) return null
        val saved = (baseline.estimatedSizeBytes - estimate.estimatedSizeBytes).coerceAtLeast(0L)
        if (!overFrameLimit && saved <= 256L * 1024L) return null
        val pct = ((saved.toDouble() / baseline.estimatedSizeBytes.coerceAtLeast(1L).toDouble()) * 100.0).roundToInt().coerceIn(1, 99)

        return ExportOptimizationPlan(
            optimizedOutput = candidate,
            currentSizeBytes = baseline.estimatedSizeBytes,
            optimizedSizeBytes = estimate.estimatedSizeBytes,
            savedBytes = saved,
            savingsPercent = pct,
        )
    }
}
