package com.bootcreator.studio.core.archive

import java.io.File

object StandaloneModuleBuilder {

    fun buildFlashableModuleZip(
        bootAnimationZip: File,
        animationName: String,
        hasAudio: Boolean,
        outputModuleZip: File,
    ): File {
        require(bootAnimationZip.isFile) { "bootanimation.zip not found" }
        val safeName = animationName
            .replace(Regex("[\"'`\$\\\\\\r\\n]"), "")
            .trim()
            .ifBlank { "Custom Boot Animation" }
            .take(48)
        val safeId = "bas_custom_" + safeName.lowercase().replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "anim" }.take(24)

        val moduleProp = buildString {
            appendLine("id=$safeId")
            appendLine("name=$safeName")
            appendLine("version=v1.0")
            appendLine("versionCode=1")
            appendLine("author=Boot Animation Studio")
            appendLine("description=Standalone boot animation packaged offline by Boot Animation Studio.")
        }

        val updateBinary = """
            #!/sbin/sh
            umask 022
            ui_print() { echo "${'$'}1"; }
            OUTFD=${'$'}2
            ZIPFILE=${'$'}3
            mount /data 2>/dev/null
            [ -f /data/adb/magisk/util_functions.sh ] || { ui_print "Magisk/KernelSU/APatch required"; exit 1; }
            . /data/adb/magisk/util_functions.sh
            install_module
            exit 0
        """.trimIndent() + "\n"

        val customizeSh = """
            #!/system/bin/sh
            ui_print "- Installing $safeName"
            ANIM_SRC="${'$'}MODPATH/bootanimation.zip"
            FOUND=0
            for TARGET in /product/media/bootanimation.zip /system_ext/media/bootanimation.zip /vendor/media/bootanimation.zip /odm/media/bootanimation.zip /system/media/bootanimation.zip /system/media/theme/bootanimation.zip /system/etc/media/bootanimation.zip /custom/media/bootanimation.zip /oem/media/bootanimation.zip; do
                if [ -f "${'$'}TARGET" ]; then
                    case "${'$'}TARGET" in
                        /system/*) DEST="${'$'}MODPATH${'$'}TARGET" ;;
                        /product/*|/vendor/*|/system_ext/*|/odm/*) DEST="${'$'}MODPATH/system${'$'}TARGET" ;;
                        *) DEST="${'$'}MODPATH${'$'}TARGET" ;;
                    esac
                    mkdir -p "$(dirname "${'$'}DEST")"
                    cp -f "${'$'}ANIM_SRC" "${'$'}DEST"
                    chmod 644 "${'$'}DEST"
                    FOUND=1
                fi
            done
            if [ "${'$'}FOUND" -eq 0 ]; then
                mkdir -p "${'$'}MODPATH/system/media" "${'$'}MODPATH/system/product/media"
                cp -f "${'$'}ANIM_SRC" "${'$'}MODPATH/system/media/bootanimation.zip"
                cp -f "${'$'}ANIM_SRC" "${'$'}MODPATH/system/product/media/bootanimation.zip"
                chmod 644 "${'$'}MODPATH/system/media/bootanimation.zip" "${'$'}MODPATH/system/product/media/bootanimation.zip"
            fi
            rm -f "${'$'}ANIM_SRC"
            ui_print "- Done! Reboot to enjoy your boot animation."
        """.trimIndent() + "\n"

        outputModuleZip.parentFile?.mkdirs()
        val tempFile = File(outputModuleZip.parentFile, "${outputModuleZip.name}.tmp")
        if (tempFile.exists()) tempFile.delete()
        try {
            StoredZipWriter(tempFile).use { writer ->
                writer.addDeflatedBytes("META-INF/com/google/android/update-binary", updateBinary.toByteArray(Charsets.UTF_8))
                writer.addDeflatedBytes("META-INF/com/google/android/updater-script", "#MAGISK\n".toByteArray(Charsets.UTF_8))
                writer.addDeflatedBytes("module.prop", moduleProp.toByteArray(Charsets.UTF_8))
                writer.addDeflatedBytes("customize.sh", customizeSh.toByteArray(Charsets.UTF_8))
                if (hasAudio) {
                    val sysProp = "persist.sys.bootanim.play_sound=1\nro.bootanim.set_volume=1\n"
                    writer.addDeflatedBytes("system.prop", sysProp.toByteArray(Charsets.UTF_8))
                }
                writer.addDeflatedFile("bootanimation.zip", bootAnimationZip)
            }
            if (outputModuleZip.exists()) outputModuleZip.delete()
            if (!tempFile.renameTo(outputModuleZip)) {
                tempFile.copyTo(outputModuleZip, overwrite = true)
                tempFile.delete()
            }
        } catch (t: Throwable) {
            tempFile.delete()
            throw t
        }
        return outputModuleZip
    }
}
