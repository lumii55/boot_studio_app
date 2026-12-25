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
            val safeType = if (part.type in setOf("p", "c", "f")) part.type else "p"
            val safeFolder = part.folder.replace(Regex("[^A-Za-z0-9._-]"), "_").ifBlank { "part0" }
            append("$safeType ${part.count.coerceAtLeast(0)} ${part.pause.coerceAtLeast(0)} $safeFolder")
            val rawBg = part.backgroundHex?.trim()?.removePrefix("#")
            if (!rawBg.isNullOrBlank() && rawBg.length == 6 && rawBg.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) {
                append(" #$rawBg")
            }
            appendLine()
        }
    }
}
