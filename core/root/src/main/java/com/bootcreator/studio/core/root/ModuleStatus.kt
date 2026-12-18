package com.bootcreator.studio.core.root

enum class RootManagerType(val displayName: String) {
    MAGISK("Magisk"),
    KERNELSU("KernelSU"),
    APATCH("APatch"),
    UNKNOWN("Root"),
    NONE("No Root"),
}

data class ModuleStatus(
    val rootGranted: Boolean,
    val rootManager: RootManagerType,
    val installed: Boolean,
    val installedVersion: String? = null,
    val installedVersionCode: Int = 0,
    val pendingReboot: Boolean = false,
    val legacyDaemonDetected: Boolean = false,
) {
    fun needsInstallOrUpdate(bundledVersionCode: Int): Boolean {
        if (!rootGranted) return false
        if (pendingReboot) return false
        return !installed || installedVersionCode < bundledVersionCode
    }
}
