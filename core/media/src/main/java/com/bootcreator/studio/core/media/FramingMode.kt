package com.bootcreator.studio.core.media

import kotlinx.serialization.Serializable

@Serializable
enum class FramingMode {
    FIT,
    FILL,
    STRETCH,
}

@Serializable
data class FramingFocus(
    val x: Float = 0.5f,
    val y: Float = 0.5f,
)
