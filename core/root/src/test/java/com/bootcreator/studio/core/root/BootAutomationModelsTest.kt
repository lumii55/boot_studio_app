package com.bootcreator.studio.core.root

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class BootAutomationModelsTest {
    @Test
    fun parsesActivityTsvNewestFirst() {
        val lines = listOf(
            "1700000001000\taaaa1111\tFirstAnim\trotation\tcompleted",
            "1700000002000\tbbbb2222\tSecondAnim\tqueue\tcompleted",
        )
        val parsed = BootActivityRecord.parseTsv(lines)
        assertEquals(2, parsed.size)
        assertEquals("SecondAnim", parsed[0].name)
        assertEquals("queue", parsed[0].source)
        assertEquals("FirstAnim", parsed[1].name)
    }

    @Test
    fun parsesNextBootLine() {
        val info = NextBootInfo.parseLine("cccc3333\tNextAnim\toverride\t1700000003000")
        assertNotNull(info)
        assertEquals("cccc3333", info!!.objectSha256)
        assertEquals("NextAnim", info.name)
        assertEquals("override", info.source)
        assertEquals(1700000003000L, info.preparedAtMs)
    }
}
