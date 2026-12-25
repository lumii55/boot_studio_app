package com.bootcreator.studio.core.updater

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

sealed interface UpdateCheckResult {
    data object UpToDate : UpdateCheckResult
    data class Available(
        val manifest: UpdateManifest,
        val apkUpdate: ApkReleaseInfo?,
        val moduleUpdate: ModuleReleaseInfo?,
    ) : UpdateCheckResult
    data class Error(val message: String) : UpdateCheckResult
}

class UpdaterEngine {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    fun evaluateManifest(
        manifest: UpdateManifest,
        currentApkVersionCode: Int,
        installedModuleVersionCode: Int,
        hasRoot: Boolean,
    ): UpdateCheckResult {
        val apkUpdate = manifest.apk.takeIf {
            it.versionCode > currentApkVersionCode && it.apkUrl.startsWith("https://")
        }
        val moduleUpdate = manifest.module.takeIf {
            hasRoot &&
                installedModuleVersionCode > 0 &&
                it.versionCode > installedModuleVersionCode &&
                it.zipUrl.startsWith("https://")
        }
        return if (apkUpdate == null && moduleUpdate == null) {
            UpdateCheckResult.UpToDate
        } else {
            UpdateCheckResult.Available(
                manifest = manifest,
                apkUpdate = apkUpdate,
                moduleUpdate = moduleUpdate,
            )
        }
    }

    suspend fun checkForUpdates(
        manifestUrl: String,
        currentApkVersionCode: Int,
        installedModuleVersionCode: Int,
        hasRoot: Boolean,
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        if (!manifestUrl.startsWith("https://")) {
            return@withContext UpdateCheckResult.Error("Only HTTPS update sources are allowed")
        }
        val conn = try {
            (URL(manifestUrl).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 10_000
                readTimeout = 10_000
                useCaches = false
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "BootAnimationStudio-Updater/2")
            }
        } catch (t: Throwable) {
            return@withContext UpdateCheckResult.Error(t.message ?: "Network error")
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) {
                return@withContext UpdateCheckResult.Error("HTTP $code")
            }
            val body = conn.inputStream.bufferedReader().use { reader ->
                val sb = StringBuilder()
                val buf = CharArray(4096)
                while (sb.length < 256_000) {
                    val n = reader.read(buf)
                    if (n <= 0) break
                    sb.append(buf, 0, n)
                }
                sb.toString()
            }
            val manifest = json.decodeFromString<UpdateManifest>(body)
            evaluateManifest(
                manifest = manifest,
                currentApkVersionCode = currentApkVersionCode,
                installedModuleVersionCode = installedModuleVersionCode,
                hasRoot = hasRoot,
            )
        } catch (t: Throwable) {
            UpdateCheckResult.Error(t.message ?: "Network error")
        } finally {
            conn.disconnect()
        }
    }

    suspend fun downloadVerifiedFile(
        url: String,
        destination: File,
        expectedSha256: String,
        onProgress: (Float) -> Unit = {},
    ): Result<File> = withContext(Dispatchers.IO) {
        val tempFile = File(destination.parentFile ?: File("."), "${destination.name}.tmp")
        runCatching {
            require(url.startsWith("https://")) { "Only HTTPS downloads are allowed" }
            val normalizedExpected = expectedSha256.trim().lowercase()
            require(normalizedExpected.length == 64 && normalizedExpected.all { it in '0'..'9' || it in 'a'..'f' }) {
                "Missing or invalid SHA-256 checksum"
            }
            destination.parentFile?.mkdirs()
            if (tempFile.exists()) tempFile.delete()

            val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                instanceFollowRedirects = true
                connectTimeout = 15_000
                readTimeout = 30_000
                setRequestProperty("User-Agent", "BootAnimationStudio-Updater/2")
            }
            val digest = MessageDigest.getInstance("SHA-256")
            var downloaded = 0L

            try {
                val code = conn.responseCode
                if (code !in 200..299) {
                    error("Download failed with HTTP $code")
                }
                val totalBytes = conn.contentLengthLong
                conn.inputStream.use { input ->
                    tempFile.outputStream().buffered().use { output ->
                        val buffer = ByteArray(16_384)
                        while (true) {
                            kotlinx.coroutines.currentCoroutineContext().let { ctx ->
                                if (!ctx[kotlinx.coroutines.Job]?.isActive.let { it ?: true }) {
                                    throw kotlinx.coroutines.CancellationException()
                                }
                            }
                            val count = input.read(buffer)
                            if (count <= 0) break
                            digest.update(buffer, 0, count)
                            output.write(buffer, 0, count)
                            downloaded += count
                            if (totalBytes > 0L) {
                                onProgress((downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                            }
                        }
                    }
                }
            } finally {
                conn.disconnect()
            }

            val actualSha = digest.digest().joinToString("") { "%02x".format(it) }
            if (actualSha != normalizedExpected) {
                tempFile.delete()
                error("Downloaded file checksum mismatch")
            }

            if (destination.exists()) destination.delete()
            if (!tempFile.renameTo(destination)) {
                tempFile.copyTo(destination, overwrite = true)
                tempFile.delete()
            }
            onProgress(1f)
            destination
        }.onFailure {
            tempFile.delete()
        }
    }

    companion object {
        fun computeSha256(file: File): String {
            val digest = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { input ->
                val buffer = ByteArray(16_384)
                while (true) {
                    val count = input.read(buffer)
                    if (count <= 0) break
                    digest.update(buffer, 0, count)
                }
            }
            return digest.digest().joinToString("") { "%02x".format(it) }
        }
    }
}
