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
            for TARGET in /apex/com.android.bootanimation/etc/bootanimation.zip /product/media/bootanimation.zip /oem/media/bootanimation.zip /system_ext/media/bootanimation.zip /vendor/media/bootanimation.zip /odm/media/bootanimation.zip /system/media/bootanimation.zip; do
                if [ -f "${'$'}TARGET" ]; then
                    mkdir -p "${'$'}MODPATH$(dirname "${'$'}TARGET")"
                    cp -f "${'$'}ANIM_SRC" "${'$'}MODPATH${'$'}TARGET"
                    chmod 644 "${'$'}MODPATH${'$'}TARGET"
                    FOUND=1
                fi
            done
            if [ "${'$'}FOUND" -eq 0 ]; then
                mkdir -p "${'$'}MODPATH/system/media" "${'$'}MODPATH/product/media"
                cp -f "${'$'}ANIM_SRC" "${'$'}MODPATH/system/media/bootanimation.zip"
                cp -f "${'$'}ANIM_SRC" "${'$'}MODPATH/product/media/bootanimation.zip"
                chmod 644 "${'$'}MODPATH/system/media/bootanimation.zip" "${'$'}MODPATH/product/media/bootanimation.zip"
            fi
            rm -f "${'$'}ANIM_SRC"
            ui_print "- Done! Reboot to enjoy your boot animation."
        """.trimIndent() + "\n"

        outputModuleZip.parentFile?.mkdirs()
        StoredZipWriter(outputModuleZip).use { writer ->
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
        return outputModuleZip
    }
}
