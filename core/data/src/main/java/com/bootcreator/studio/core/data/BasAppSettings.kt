package com.bootcreator.studio.core.data

data class BasAppSettings(
    val autoCheckUpdates: Boolean = false,
    val preferRootApkInstall: Boolean = false,
    val languageTag: String = "",
)
