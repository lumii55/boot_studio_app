package com.bootcreator.studio.core.root

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ModuleStatusTest {
    @Test
    fun detectsWhenModuleNeedsInstallOrUpgrade() {
        val noRoot = ModuleStatus(rootGranted = false, rootManager = RootManagerType.NONE, installed = false)
        assertFalse(noRoot.needsInstallOrUpdate(200))

        val missing = ModuleStatus(rootGranted = true, rootManager = RootManagerType.MAGISK, installed = false)
        assertTrue(missing.needsInstallOrUpdate(200))

        val legacy = ModuleStatus(
            rootGranted = true,
            rootManager = RootManagerType.KERNELSU,
            installed = true,
            installedVersion = "v1.5",
            installedVersionCode = 6,
            legacyDaemonDetected = true,
        )
        assertTrue(legacy.needsInstallOrUpdate(200))

        val current = ModuleStatus(
            rootGranted = true,
            rootManager = RootManagerType.APATCH,
            installed = true,
            installedVersion = "v2.0.0",
            installedVersionCode = 200,
        )
        assertFalse(current.needsInstallOrUpdate(200))

        val pending = missing.copy(pendingReboot = true)
        assertFalse(pending.needsInstallOrUpdate(200))
    }
}
