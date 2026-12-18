import java.security.MessageDigest
import java.util.Properties
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.ksp) apply false
}

/**
 * Packages the minimal root module (`module/`) into a deterministic flashable ZIP
 * (`bas_module.zip`) along with its SHA-256 digest and metadata, and copies them into
 * `app/src/main/assets/module/` so the APK can install or upgrade the module offline.
 */
tasks.register("packageModule") {
    group = "bas"
    description = "Packages module/ into a flashable bas_module.zip and embeds it in app assets."

    val moduleSrcDir = layout.projectDirectory.dir("module")
    val moduleDistDir = layout.buildDirectory.dir("outputs/module")
    val appAssetsModuleDir = layout.projectDirectory.dir("app/src/main/assets/module")

    inputs.dir(moduleSrcDir)
    outputs.dir(moduleDistDir)
    outputs.dir(appAssetsModuleDir)

    doLast {
        val srcRoot = moduleSrcDir.asFile
        val propFile = srcRoot.resolve("module.prop")
        require(propFile.isFile) { "Missing module/module.prop" }

        val props = Properties().apply { propFile.inputStream().use { load(it) } }
        val modVersion = props.getProperty("version", "v2.0.0").trim()
        val modVersionCode = props.getProperty("versionCode", "200").trim()

        val distDir = moduleDistDir.get().asFile.apply { mkdirs() }
        val assetsDir = appAssetsModuleDir.asFile.apply { mkdirs() }

        val distZip = distDir.resolve("bas_module.zip")
        val files = srcRoot.walkTopDown()
            .filter { it.isFile }
            .sortedBy { it.relativeTo(srcRoot).invariantSeparatorsPath }
            .toList()

        ZipOutputStream(distZip.outputStream().buffered()).use { zos ->
            for (file in files) {
                val entryName = file.relativeTo(srcRoot).invariantSeparatorsPath
                val entry = ZipEntry(entryName).apply {
                    // Fixed timestamp for reproducible module ZIP hashes across builds
                    time = 1700000000000L
                }
                zos.putNextEntry(entry)
                file.inputStream().use { it.copyTo(zos) }
                zos.closeEntry()
            }
        }

        val digest = MessageDigest.getInstance("SHA-256")
        distZip.inputStream().use { input ->
            val buf = ByteArray(8192)
            while (true) {
                val read = input.read(buf)
                if (read <= 0) break
                digest.update(buf, 0, read)
            }
        }
        val sha256 = digest.digest().joinToString("") { "%02x".format(it) }

        val metadataJson = """
            {
              "id": "${props.getProperty("id", "boot_creator").trim()}",
              "version": "$modVersion",
              "versionCode": $modVersionCode,
              "sha256": "$sha256",
              "sizeBytes": ${distZip.length()}
            }
        """.trimIndent() + "\n"

        distDir.resolve("bas_module.sha256").writeText("$sha256  bas_module.zip\n")
        distDir.resolve("bas_module.json").writeText(metadataJson)

        distZip.copyTo(assetsDir.resolve("bas_module.zip"), overwrite = true)
        assetsDir.resolve("bas_module.json").writeText(metadataJson)

        logger.lifecycle("Packaged BAS minimal module $modVersion (code $modVersionCode, ${distZip.length()} bytes, sha256=$sha256)")
    }
}
