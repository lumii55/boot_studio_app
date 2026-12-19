package com.bootcreator.studio.core.archive

import com.bootcreator.studio.core.media.OutputImageFormat
import com.bootcreator.studio.core.media.SourceMediaType
import com.bootcreator.studio.core.media.StudioOutputConfig
import com.bootcreator.studio.core.media.StudioProjectSnapshot
import com.bootcreator.studio.core.media.StudioSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExportOptimizerTest {

    @Test
    fun suggestsLighterConfigForHeavyPngAnimation() {
        val project = StudioProjectSnapshot(
            sources = listOf(
                StudioSource(
                    id = "s1",
                    name = "clip.mp4",
                    type = SourceMediaType.VIDEO,
                    filePath = "/tmp/clip.mp4",
                    durationSec = 6f,
                    width = 1080,
                    height = 2400,
                    fps = 60,
                )
            ),
            output = StudioOutputConfig(
                width = 1080,
                height = 2400,
                fps = 60,
                format = OutputImageFormat.PNG,
            ),
        )
        val plan = ExportOptimizer.suggest(project)
        assertNotNull(plan)
        assertEquals(OutputImageFormat.JPEG, plan!!.optimizedOutput.format)
        assertTrue(plan.optimizedSizeBytes < plan.currentSizeBytes)
        assertTrue(plan.savingsPercent >= 50)
    }
}
