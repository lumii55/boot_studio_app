package com.bootcreator.studio.core.data

import com.bootcreator.studio.core.media.FramingMode
import com.bootcreator.studio.core.media.OutputImageFormat
import kotlinx.serialization.Serializable

@Serializable
data class CustomExportProfile(
    val id: String,
    val name: String,
    val width: Int,
    val height: Int,
    val fps: Int,
    val format: OutputImageFormat = OutputImageFormat.JPEG,
    val jpegQuality: Int = 88,
    val framingMode: FramingMode = FramingMode.FILL,
)

data class BasAppSettings(
    val autoCheckUpdates: Boolean = false,
    val preferRootApkInstall: Boolean = false,
    val languageTag: String = "",
    val themeMode: String = THEME_SYSTEM,
    val dynamicColor: Boolean = true,
    val onboardingCompleted: Boolean = false,
    val rootModeEnabled: Boolean = true,
    val customProfiles: List<CustomExportProfile> = emptyList(),
) {
    companion object {
        const val THEME_SYSTEM = "system"
        const val THEME_LIGHT = "light"
        const val THEME_DARK = "dark"
    }
}
