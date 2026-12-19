package com.bootcreator.studio.core.data

data class BasAppSettings(
    val autoCheckUpdates: Boolean = false,
    val preferRootApkInstall: Boolean = false,
    val languageTag: String = "",
    val themeMode: String = THEME_SYSTEM,
    val dynamicColor: Boolean = true,
    val onboardingCompleted: Boolean = false,
    val rootModeEnabled: Boolean = true,
) {
    companion object {
        const val THEME_SYSTEM = "system"
        const val THEME_LIGHT = "light"
        const val THEME_DARK = "dark"
    }
}
