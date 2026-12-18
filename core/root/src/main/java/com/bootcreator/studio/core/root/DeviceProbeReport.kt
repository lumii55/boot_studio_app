package com.bootcreator.studio.core.root

data class BootTargetProbe(
    val path: String,
    val globalPresent: Boolean,
    val moduleOverlay: Boolean,
    val stockBackup: Boolean,
)

data class DeviceProbeReport(
    val manufacturer: String = "",
    val brand: String = "",
    val model: String = "",
    val device: String = "",
    val androidVersion: String = "",
    val sdkInt: Int = 0,
    val buildId: String = "",
    val buildDisplay: String = "",
    val securityPatch: String = "",
    val slot: String = "",
    val resolution: String = "",
    val densityDpi: Int = 0,
    val playSoundProp: String = "",
    val setVolumeProp: String = "",
    val rendererPath: String = "",
    val audioWavMarker: Boolean = false,
    val audioConfMarker: Boolean = false,
    val qmgDetected: Boolean = false,
    val globalMountAccess: Boolean = false,
    val customApplied: Boolean = false,
    val compatBindMode: Boolean = false,
    val pathSchema: String = "",
    val pathEnvStatus: String = "unknown",
    val backupKb: Long = 0,
    val objectsKb: Long = 0,
    val stagingKb: Long = 0,
    val totalKb: Long = 0,
    val targets: List<BootTargetProbe> = emptyList(),
) {
    companion object {
        fun parse(lines: List<String>): DeviceProbeReport {
            val map = mutableMapOf<String, String>()
            val targets = mutableListOf<BootTargetProbe>()
            for (raw in lines) {
                val line = raw.trim()
                if (line.isEmpty()) continue
                val eq = line.indexOf('=')
                if (eq <= 0) continue
                val key = line.substring(0, eq)
                val value = line.substring(eq + 1)
                if (key == "TARGET") {
                    val parts = value.split('|')
                    if (parts.size >= 4 && parts[0].isNotBlank()) {
                        targets += BootTargetProbe(
                            path = parts[0],
                            globalPresent = parts[1] == "1",
                            moduleOverlay = parts[2] == "1",
                            stockBackup = parts[3] == "1",
                        )
                    }
                } else {
                    map[key] = value
                }
            }
            return DeviceProbeReport(
                manufacturer = map["MANUFACTURER"].orEmpty(),
                brand = map["BRAND"].orEmpty(),
                model = map["MODEL"].orEmpty(),
                device = map["DEVICE"].orEmpty(),
                androidVersion = map["ANDROID"].orEmpty(),
                sdkInt = map["SDK"]?.toIntOrNull() ?: 0,
                buildId = map["BUILD_ID"].orEmpty(),
                buildDisplay = map["BUILD_DISPLAY"].orEmpty(),
                securityPatch = map["SECURITY_PATCH"].orEmpty(),
                slot = map["SLOT"].orEmpty(),
                resolution = map["RESOLUTION"].orEmpty(),
                densityDpi = map["DENSITY_DPI"]?.toIntOrNull() ?: 0,
                playSoundProp = map["PLAY_SOUND_PROP"].orEmpty(),
                setVolumeProp = map["SET_VOLUME_PROP"].orEmpty(),
                rendererPath = map["RENDERER_PATH"].orEmpty(),
                audioWavMarker = map["AUDIO_WAV_MARKER"] == "1",
                audioConfMarker = map["AUDIO_CONF_MARKER"] == "1",
                qmgDetected = map["QMG_DETECTED"] == "1",
                globalMountAccess = map["GLOBAL_MOUNT_ACCESS"] == "1",
                customApplied = map["CUSTOM_APPLIED"] == "1",
                compatBindMode = map["COMPAT_BIND"] == "1",
                pathSchema = map["PATH_SCHEMA"].orEmpty(),
                pathEnvStatus = map["PATH_ENV_STATUS"].orEmpty().ifBlank { "unknown" },
                backupKb = map["BACKUP_KB"]?.toLongOrNull() ?: 0L,
                objectsKb = map["OBJECTS_KB"]?.toLongOrNull() ?: 0L,
                stagingKb = map["STAGING_KB"]?.toLongOrNull() ?: 0L,
                totalKb = map["TOTAL_KB"]?.toLongOrNull() ?: 0L,
                targets = targets,
            )
        }
    }
}
