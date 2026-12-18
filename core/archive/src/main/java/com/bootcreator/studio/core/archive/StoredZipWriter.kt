package com.bootcreator.studio.core.archive

import java.io.Closeable
import java.io.File
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class StoredZipWriter(outputFile: File) : Closeable {

    private val zos = ZipOutputStream(outputFile.outputStream().buffered())

    fun addStoredBytes(entryName: String, bytes: ByteArray) {
        val crc = CRC32().apply { update(bytes) }.value
        val entry = ZipEntry(entryName).apply {
            method = ZipEntry.STORED
            size = bytes.size.toLong()
            compressedSize = bytes.size.toLong()
            this.crc = crc
            time = 1700000000000L
        }
        zos.putNextEntry(entry)
        zos.write(bytes)
        zos.closeEntry()
    }

    fun addDeflatedBytes(entryName: String, bytes: ByteArray) {
        val entry = ZipEntry(entryName).apply {
            method = ZipEntry.DEFLATED
            time = 1700000000000L
        }
        zos.putNextEntry(entry)
        zos.write(bytes)
        zos.closeEntry()
    }

    fun addDeflatedFile(entryName: String, file: File) {
        val entry = ZipEntry(entryName).apply {
            method = ZipEntry.DEFLATED
            time = 1700000000000L
        }
        zos.putNextEntry(entry)
        file.inputStream().buffered().use { it.copyTo(zos) }
        zos.closeEntry()
    }

    override fun close() {
        zos.close()
    }
}
