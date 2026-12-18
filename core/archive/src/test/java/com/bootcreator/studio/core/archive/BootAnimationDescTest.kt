package com.bootcreator.studio.core.archive

import org.junit.Assert.assertEquals
import org.junit.Test

class BootAnimationDescTest {
    @Test
    fun formatsStandardDescText() {
        val desc = BootAnimationDesc(
            width = 1080,
            height = 2400,
            fps = 30,
            parts = listOf(
                BootAnimationPart(type = "p", count = 1, pause = 0, folder = "part0"),
                BootAnimationPart(type = "p", count = 0, pause = 0, folder = "part1", backgroundHex = "#000000"),
                BootAnimationPart(type = "c", count = 1, pause = 0, folder = "part2"),
            ),
        )

        val expected = """
            1080 2400 30
            p 1 0 part0
            p 0 0 part1 #000000
            c 1 0 part2
        """.trimIndent() + "\n"

        assertEquals(expected, desc.toDescText())
    }
}
