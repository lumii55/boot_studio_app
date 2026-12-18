package com.bootcreator.studio.core.archive

import com.bootcreator.studio.core.media.CompositionLayer
import com.bootcreator.studio.core.media.CompositionLayerKind
import com.bootcreator.studio.core.media.OutputImageFormat
import com.bootcreator.studio.core.media.SourceMediaType
import com.bootcreator.studio.core.media.StudioOutputConfig
import com.bootcreator.studio.core.media.StudioProjectSnapshot
import com.bootcreator.studio.core.media.StudioSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.zip.ZipFile

class StudioArchiveEnginesTest {

    @Test
    fun buildsFlashableStandaloneModuleWithAudioProp() {
        val animZip = File.createTempFile("bas_anim_", ".zip")
        val outMod = File.createTempFile("bas_mod_", ".zip")
        try {
            StoredZipWriter(animZip).use {
                it.addStoredBytes("desc.txt", "720 1280 30\np 1 0 part0\n".toByteArray())
                it.addStoredBytes("part0/00001.png", byteArrayOf(1, 2, 3))
            }
            StandaloneModuleBuilder.buildFlashableModuleZip(
                bootAnimationZip = animZip,
                animationName = "My Custom Boot",
                hasAudio = true,
                outputModuleZip = outMod,
            )
            ZipFile(outMod).use { zip ->
                assertNotNull(zip.getEntry("META-INF/com/google/android/update-binary"))
                assertNotNull(zip.getEntry("META-INF/com/google/android/updater-script"))
                assertNotNull(zip.getEntry("module.prop"))
                assertNotNull(zip.getEntry("customize.sh"))
                assertNotNull(zip.getEntry("system.prop"))
                assertNotNull(zip.getEntry("bootanimation.zip"))
            }
        } finally {
            animZip.delete()
            outMod.delete()
        }
    }

    @Test
    fun roundTripsBasProjectContainerWithAssets() {
        val fakeMedia = File.createTempFile("bas_src_", ".mp4")
        val projectFile = File.createTempFile("bas_proj_", ".basproject")
        val extractDir = File(System.getProperty("java.io.tmpdir"), "bas_extract_${System.currentTimeMillis()}")
        try {
            fakeMedia.writeBytes(byteArrayOf(9, 8, 7, 6))
            val snapshot = StudioProjectSnapshot(
                projectId = "proj01",
                projectName = "Test Project",
                sources = listOf(
                    StudioSource(
                        id = "s1",
                        name = "clip.mp4",
                        type = SourceMediaType.VIDEO,
                        filePath = fakeMedia.absolutePath,
                        durationSec = 4.0f,
                        width = 1080,
                        height = 1920,
                    )
                ),
                layers = listOf(
                    CompositionLayer(
                        id = "l1",
                        kind = CompositionLayerKind.TEXT,
                        label = "Hello",
                        text = "Hello BAS",
                    )
                ),
            )
            BasProjectContainer.save(snapshot, projectFile)
            val reopened = BasProjectContainer.open(projectFile, extractDir)
            assertTrue(reopened.isSuccess)
            val restored = reopened.getOrThrow()
            assertEquals("Test Project", restored.projectName)
            assertEquals(1, restored.sources.size)
            assertTrue(File(restored.sources.first().filePath).isFile)
            assertEquals("Hello BAS", restored.layers.first().text)
        } finally {
            fakeMedia.delete()
            projectFile.delete()
            extractDir.deleteRecursively()
        }
    }

    @Test
    fun compatibilityAnalyzerFlagsHeavyAndQmgProjects() {
        val snapshot = StudioProjectSnapshot(
            sources = listOf(
                StudioSource("s1", "long.mp4", SourceMediaType.VIDEO, "/tmp/x", 10f, 1080, 2400, 30, 300)
            ),
            output = StudioOutputConfig(width = 1080, height = 2400, fps = 30, format = OutputImageFormat.PNG),
        )
        val estimate = CompatibilityAnalyzer.analyze(snapshot, deviceResolution = "1440x3200", qmgDetected = true)
        assertTrue(estimate.estimatedFrames >= 300)
        assertTrue(estimate.diagnostics.any { it.code == "LARGE_OUTPUT" })
        assertTrue(estimate.diagnostics.any { it.code == "SAMSUNG_QMG" })
        assertTrue(estimate.diagnostics.any { it.code == "RES_MISMATCH" })
    }
}
