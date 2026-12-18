package com.bootcreator.studio.core.updater

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class UpdaterEngineTest {

    private val engine = UpdaterEngine()

    private fun sampleManifest(
        apkCode: Int = 20001,
        modCode: Int = 201,
    ) = UpdateManifest(
        schemaVersion = 2,
        apk = ApkReleaseInfo(
            versionName = "2.0.1",
            versionCode = apkCode,
            minModuleVersionCode = modCode,
            apkUrl = "https://github.com/lumii55/boot_studio_module/releases/download/v2.0.1/bas.apk",
            sha256 = "abc",
            changelog = "Bug fixes",
        ),
        module = ModuleReleaseInfo(
            versionName = "v2.0.1",
            versionCode = modCode,
            zipUrl = "https://github.com/lumii55/boot_studio_module/releases/download/v2.0.1/bas_module.zip",
            sha256 = "def",
            changelog = "Script fix",
        ),
    )

    @Test
    fun reportsUpToDateWhenVersionsMatch() {
        val result = engine.evaluateManifest(
            manifest = sampleManifest(apkCode = 20000, modCode = 200),
            currentApkVersionCode = 20000,
            installedModuleVersionCode = 200,
            hasRoot = true,
        )
        assertTrue(result is UpdateCheckResult.UpToDate)
    }

    @Test
    fun reportsBothUpdatesWhenBothAreNewerWithRoot() {
        val result = engine.evaluateManifest(
            manifest = sampleManifest(apkCode = 20005, modCode = 202),
            currentApkVersionCode = 20000,
            installedModuleVersionCode = 200,
            hasRoot = true,
        )
        assertTrue(result is UpdateCheckResult.Available)
        val avail = result as UpdateCheckResult.Available
        assertNotNull(avail.apkUpdate)
        assertNotNull(avail.moduleUpdate)
    }

    @Test
    fun hidesModuleUpdateWhenDeviceHasNoRoot() {
        val result = engine.evaluateManifest(
            manifest = sampleManifest(apkCode = 20005, modCode = 202),
            currentApkVersionCode = 20000,
            installedModuleVersionCode = 200,
            hasRoot = false,
        )
        assertTrue(result is UpdateCheckResult.Available)
        val avail = result as UpdateCheckResult.Available
        assertNotNull(avail.apkUpdate)
        assertNull(avail.moduleUpdate)
    }

    @Test
    fun reportsOnlyModuleUpdateForStandaloneHotfix() {
        val result = engine.evaluateManifest(
            manifest = sampleManifest(apkCode = 20000, modCode = 205),
            currentApkVersionCode = 20000,
            installedModuleVersionCode = 200,
            hasRoot = true,
        )
        assertTrue(result is UpdateCheckResult.Available)
        val avail = result as UpdateCheckResult.Available
        assertNull(avail.apkUpdate)
        assertEquals(205, avail.moduleUpdate?.versionCode)
    }

    @Test
    fun computesExpectedSha256() {
        val tmp = File.createTempFile("bas_sha_test", ".bin")
        try {
            tmp.writeText("abc")
            assertEquals(
                "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
                UpdaterEngine.computeSha256(tmp),
            )
        } finally {
            tmp.delete()
        }
    }
}
