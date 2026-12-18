package com.bootcreator.studio.core.root

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceProbeReportTest {
    @Test
    fun parsesProbeOutputCorrectly() {
        val lines = listOf(
            "MANUFACTURER=Google",
            "BRAND=google",
            "MODEL=Pixel 8",
            "DEVICE=shiba",
            "ANDROID=15",
            "SDK=35",
            "RESOLUTION=1080x2400",
            "DENSITY_DPI=420",
            "AUDIO_WAV_MARKER=1",
            "AUDIO_CONF_MARKER=0",
            "QMG_DETECTED=0",
            "GLOBAL_MOUNT_ACCESS=1",
            "CUSTOM_APPLIED=1",
            "COMPAT_BIND=1",
            "BACKUP_KB=12400",
            "OBJECTS_KB=4500",
            "TARGET=/product/media/bootanimation.zip|1|1|1",
            "TARGET=/system/media/bootanimation.zip|0|0|0",
        )

        val report = DeviceProbeReport.parse(lines)

        assertEquals("Google", report.manufacturer)
        assertEquals("Pixel 8", report.model)
        assertEquals(35, report.sdkInt)
        assertEquals("1080x2400", report.resolution)
        assertEquals(420, report.densityDpi)
        assertTrue(report.audioWavMarker)
        assertFalse(report.audioConfMarker)
        assertFalse(report.qmgDetected)
        assertTrue(report.globalMountAccess)
        assertTrue(report.customApplied)
        assertTrue(report.compatBindMode)
        assertEquals(12400L, report.backupKb)
        assertEquals(2, report.targets.size)
        assertEquals("/product/media/bootanimation.zip", report.targets[0].path)
        assertTrue(report.targets[0].stockBackup)
        assertFalse(report.targets[1].globalPresent)
    }
}
