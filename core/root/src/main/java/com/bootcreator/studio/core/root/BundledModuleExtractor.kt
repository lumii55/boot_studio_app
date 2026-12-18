package com.bootcreator.studio.core.root

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

data class BundledModuleInfo(
    val id: String,
    val version: String,
    val versionCode: Int,
    val sha256: String,
    val sizeBytes: Long,
)

class BundledModuleExtractor(private val context: Context) {

    fun readMetadata(): BundledModuleInfo {
        val raw = context.assets.open(ASSET_METADATA_PATH).bufferedReader().use { it.readText() }
        val json = JSONObject(raw)
        return BundledModuleInfo(
            id = json.optString("id", "boot_creator"),
            version = json.optString("version", "v2.0.0"),
            versionCode = json.optInt("versionCode", 200),
            sha256 = json.optString("sha256", ""),
            sizeBytes = json.optLong("sizeBytes", 0L),
        )
    }

    suspend fun extractVerifiedZip(): Result<File> = withContext(Dispatchers.IO) {
        runCatching {
            val metadata = readMetadata()
            val outDir = File(context.cacheDir, "module").apply { mkdirs() }
            val tempFile = File(outDir, "bas_module.zip.tmp")
            val targetFile = File(outDir, "bas_module.zip")

            val digest = MessageDigest.getInstance("SHA-256")
            context.assets.open(ASSET_ZIP_PATH).use { input ->
                tempFile.outputStream().buffered().use { output ->
                    val buffer = ByteArray(8192)
                    while (true) {
                        val count = input.read(buffer)
                        if (count <= 0) break
                        digest.update(buffer, 0, count)
                        output.write(buffer, 0, count)
                    }
                }
            }

            val actualSha = digest.digest().joinToString("") { "%02x".format(it) }
            if (metadata.sha256.isNotBlank() && !actualSha.equals(metadata.sha256, ignoreCase = true)) {
                tempFile.delete()
                error("Bundled module integrity check failed")
            }

            if (targetFile.exists()) targetFile.delete()
            if (!tempFile.renameTo(targetFile)) {
                tempFile.copyTo(targetFile, overwrite = true)
                tempFile.delete()
            }
            targetFile
        }
    }

    companion object {
        private const val ASSET_ZIP_PATH = "module/bas_module.zip"
        private const val ASSET_METADATA_PATH = "module/bas_module.json"
    }
}
