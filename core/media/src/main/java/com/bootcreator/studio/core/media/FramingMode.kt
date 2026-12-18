package com.bootcreator.studio.core.media

enum class FramingMode {
    FIT,
    FILL,
    STRETCH,
}

data class FramingFocus(
    val x: Float = 0.5f,
    val y: Float = 0.5f,
)
