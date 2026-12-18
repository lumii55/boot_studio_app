package com.bootcreator.studio.core.archive

import kotlinx.serialization.Serializable

@Serializable
data class BootAnimationPart(
    val type: String = "p",
    val count: Int = 1,
    val pause: Int = 0,
    val folder: String,
    val backgroundHex: String? = null,
)

@Serializable
data class BootAnimationDesc(
    val width: Int,
    val height: Int,
    val fps: Int,
    val parts: List<BootAnimationPart>,
) {
    fun toDescText(): String = buildString {
        appendLine("$width $height $fps")
        for (part in parts) {
            append("${part.type} ${part.count} ${part.pause} ${part.folder}")
            if (!part.backgroundHex.isNullOrBlank()) {
                append(" ${part.backgroundHex}")
            }
            appendLine()
        }
    }
}
