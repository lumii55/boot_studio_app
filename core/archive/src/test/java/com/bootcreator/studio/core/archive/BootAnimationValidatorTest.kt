package com.bootcreator.studio.core.archive

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class BootAnimationValidatorTest {

    private fun writeStoredZip(entries: Map<String, ByteArray>): File {
        val file = File.createTempFile("bas_test_", ".zip")
        ZipOutputStream(file.outputStream().buffered()).use { zos ->
            for ((name, bytes) in entries) {
                val crc = CRC32().apply { update(bytes) }.value
                val entry = ZipEntry(name).apply {
                    method = ZipEntry.STORED
                    size = bytes.size.toLong()
                    compressedSize = bytes.size.toLong()
                    this.crc = crc
                }
                zos.putNextEntry(entry)
                zos.write(bytes)
                zos.closeEntry()
            }
        }
        return file
    }

    @Test
    fun acceptsValidBootAnimationWithAudio() {
        val fakePng = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        val zip = writeStoredZip(
            mapOf(
                "desc.txt" to "1080 2400 30\np 1 0 part0\np 0 0 part1\n".toByteArray(),
                "part0/00001.png" to fakePng,
                "part0/audio.wav" to "RIFF".toByteArray(),
                "part1/00001.png" to fakePng,
                "part1/00002.png" to fakePng,
            )
        )
        try {
            val result = BootAnimationValidator.inspect(zip)
            assertTrue(result is ValidationResult.Valid)
            val info = (result as ValidationResult.Valid).inspection
            assertEquals(1080, info.width)
            assertEquals(2400, info.height)
            assertEquals(30, info.fps)
            assertEquals(3, info.frameCount)
            assertEquals(2, info.partCount)
            assertEquals("PNG", info.frameFormat)
            assertTrue(info.hasAudio)
            assertNotNull(info.firstFrameBytes)
        } finally {
            zip.delete()
        }
    }

    @Test
    fun rejectsPathTraversalEntry() {
        val zip = writeStoredZip(
            mapOf(
                "desc.txt" to "720 1280 24\np 1 0 part0\n".toByteArray(),
                "../evil.png" to byteArrayOf(1, 2, 3),
                "part0/00001.png" to byteArrayOf(1, 2, 3),
            )
        )
        try {
            val result = BootAnimationValidator.inspect(zip)
            assertTrue(result is ValidationResult.Invalid)
        } finally {
            zip.delete()
        }
    }

    @Test
    fun rejectsMissingDescTxt() {
        val zip = writeStoredZip(mapOf("part0/00001.png" to byteArrayOf(1, 2, 3)))
        try {
            val result = BootAnimationValidator.inspect(zip)
            assertTrue(result is ValidationResult.Invalid)
        } finally {
            zip.delete()
        }
    }

    @Test
    fun rejectsEmptyReferencedPart() {
        val zip = writeStoredZip(
            mapOf(
                "desc.txt" to "720 1280 24\np 1 0 part0\np 0 0 part1\n".toByteArray(),
                "part0/00001.png" to byteArrayOf(1, 2, 3),
            )
        )
        try {
            val result = BootAnimationValidator.inspect(zip)
            assertTrue(result is ValidationResult.Invalid)
            assertFalse((result as ValidationResult.Invalid).reason.isBlank())
        } finally {
            zip.delete()
        }
    }
}
