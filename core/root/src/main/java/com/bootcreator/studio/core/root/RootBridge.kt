package com.bootcreator.studio.core.root

import com.topjohnwu.superuser.Shell
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class RootCommandResult(
    val success: Boolean,
    val output: String,
    val exitCode: Int = if (success) 0 else 1,
)

class RootBridge {

    suspend fun requestRootAndCheck(): ModuleStatus = withContext(Dispatchers.IO) {
        val shell = Shell.getShell()
        if (!shell.isRoot) {
            return@withContext ModuleStatus(
                rootGranted = false,
                rootManager = RootManagerType.NONE,
                installed = false,
            )
        }
        inspectModuleStatusLocked()
    }

    suspend fun checkModuleStatus(): ModuleStatus = withContext(Dispatchers.IO) {
        val granted = Shell.isAppGrantedRoot() == true
        if (!granted) {
            return@withContext ModuleStatus(
                rootGranted = false,
                rootManager = RootManagerType.NONE,
                installed = false,
            )
        }
        inspectModuleStatusLocked()
    }

    private fun inspectModuleStatusLocked(): ModuleStatus {
        val manager = detectRootManager()
        val activeProps = readPropFile("$MODULE_DIR/module.prop")
        val pendingProps = readPropFile("$MODULE_UPDATE_DIR/module.prop")

        val installed = activeProps.isNotEmpty()
        val pendingReboot = pendingProps.isNotEmpty()
        val version = pendingProps["version"] ?: activeProps["version"]
        val versionCode = (pendingProps["versionCode"] ?: activeProps["versionCode"])?.toIntOrNull() ?: 0

        val legacyCheck = Shell.cmd(
            "if [ -f '$MODULE_DIR/boot_server' ] || [ -f '$MODULE_DIR/companion.apk' ]; then echo 1; else echo 0; fi"
        ).exec()
        val legacyDetected = legacyCheck.isSuccess && legacyCheck.out.firstOrNull()?.trim() == "1"

        return ModuleStatus(
            rootGranted = true,
            rootManager = manager,
            installed = installed,
            installedVersion = version,
            installedVersionCode = versionCode,
            pendingReboot = pendingReboot,
            legacyDaemonDetected = legacyDetected,
        )
    }

    private fun detectRootManager(): RootManagerType {
        val res = Shell.cmd(
            "if [ -x /data/adb/apd ] || [ -d /data/adb/ap ]; then echo APATCH; " +
                "elif [ -x /data/adb/ksud ] || [ -d /data/adb/ksu ]; then echo KERNELSU; " +
                "elif command -v magisk >/dev/null 2>&1 || [ -d /data/adb/magisk ]; then echo MAGISK; " +
                "else echo UNKNOWN; fi"
        ).exec()
        return when (res.out.firstOrNull()?.trim()) {
            "MAGISK" -> RootManagerType.MAGISK
            "KERNELSU" -> RootManagerType.KERNELSU
            "APATCH" -> RootManagerType.APATCH
            else -> RootManagerType.UNKNOWN
        }
    }

    private fun readPropFile(path: String): Map<String, String> {
        val res = Shell.cmd("if [ -f ${shellQuote(path)} ]; then cat ${shellQuote(path)}; fi").exec()
        if (!res.isSuccess || res.out.isEmpty()) return emptyMap()
        val props = mutableMapOf<String, String>()
        for (line in res.out) {
            val eq = line.indexOf('=')
            if (eq > 0) {
                props[line.substring(0, eq).trim()] = line.substring(eq + 1).trim()
            }
        }
        return props
    }

    suspend fun installModuleZip(zipFile: File): RootCommandResult = withContext(Dispatchers.IO) {
        if (!zipFile.isFile) {
            return@withContext RootCommandResult(false, "Module ZIP not found")
        }
        val shell = Shell.getShell()
        if (!shell.isRoot) {
            return@withContext RootCommandResult(false, "Root access required")
        }

        val manager = detectRootManager()
        val staged = "/data/local/tmp/bas_module_install.zip"
        val stopLegacyCmd =
            "for p in /proc/[0-9]*/cmdline; do " +
                "c=\$(tr '\\000' ' ' < \"\$p\" 2>/dev/null); " +
                "case \"\$c\" in '$MODULE_DIR/boot_server'*) " +
                "pid=\${p#/proc/}; pid=\${pid%/cmdline}; kill \"\$pid\" 2>/dev/null || true ;; esac; " +
                "done"

        val installCmd = when (manager) {
            RootManagerType.APATCH -> "/data/adb/apd module install ${shellQuote(staged)}"
            RootManagerType.KERNELSU -> "/data/adb/ksud module install ${shellQuote(staged)}"
            RootManagerType.MAGISK -> "magisk --install-module ${shellQuote(staged)}"
            RootManagerType.UNKNOWN, RootManagerType.NONE ->
                "if command -v magisk >/dev/null 2>&1; then magisk --install-module ${shellQuote(staged)}; " +
                    "elif [ -x /data/adb/ksud ]; then /data/adb/ksud module install ${shellQuote(staged)}; " +
                    "elif [ -x /data/adb/apd ]; then /data/adb/apd module install ${shellQuote(staged)}; " +
                    "else echo 'No supported root manager found'; exit 1; fi"
        }

        val res = Shell.cmd(
            "cp -f ${shellQuote(zipFile.absolutePath)} ${shellQuote(staged)} && chmod 644 ${shellQuote(staged)}",
            stopLegacyCmd,
            installCmd,
        ).exec()

        Shell.cmd("rm -f ${shellQuote(staged)}").exec()

        val combined = (res.out + res.err).joinToString("\n").trim()
        RootCommandResult(
            success = res.isSuccess,
            output = combined.ifBlank { if (res.isSuccess) "Module installed" else "Installation failed" },
            exitCode = res.code,
        )
    }

    suspend fun rebootDevice(): RootCommandResult = withContext(Dispatchers.IO) {
        val res = Shell.cmd("svc power reboot || reboot").exec()
        RootCommandResult(res.isSuccess, (res.out + res.err).joinToString("\n").trim(), res.code)
    }

    suspend fun injectAnimation(zipFile: File, silent: Boolean = false): RootCommandResult = withContext(Dispatchers.IO) {
        if (!zipFile.isFile) return@withContext RootCommandResult(false, "Animation ZIP not found")
        val staged = "/data/local/tmp/bas_inject_stage.zip"
        val envPrefix = if (silent) "BAS_SILENT_INJECT=1 " else ""
        val res = Shell.cmd(
            "cp -f ${shellQuote(zipFile.absolutePath)} ${shellQuote(staged)} && chmod 644 ${shellQuote(staged)}",
            "${envPrefix}/system/bin/sh ${shellQuote("$MODULE_DIR/inject.sh")} ${shellQuote(staged)}",
        ).exec()
        Shell.cmd("rm -f ${shellQuote(staged)}").exec()
        RootCommandResult(res.isSuccess, (res.out + res.err).joinToString("\n").trim(), res.code)
    }

    suspend fun restoreDefaultAnimation(): RootCommandResult = withContext(Dispatchers.IO) {
        val res = Shell.cmd("/system/bin/sh ${shellQuote("$MODULE_DIR/clean.sh")}").exec()
        RootCommandResult(res.isSuccess, (res.out + res.err).joinToString("\n").trim(), res.code)
    }

    suspend fun rescanPaths(): RootCommandResult = withContext(Dispatchers.IO) {
        val res = Shell.cmd("/system/bin/sh ${shellQuote("$MODULE_DIR/rescan_paths.sh")}").exec()
        RootCommandResult(res.isSuccess, (res.out + res.err).joinToString("\n").trim(), res.code)
    }

    suspend fun startPreview(zipFile: File, timeoutSeconds: Int = 15): RootCommandResult = withContext(Dispatchers.IO) {
        if (!zipFile.isFile) return@withContext RootCommandResult(false, "Preview ZIP not found")
        val staged = "/data/local/tmp/bas_preview_stage.zip"
        val clamped = timeoutSeconds.coerceIn(3, 60)
        val res = Shell.cmd(
            "cp -f ${shellQuote(zipFile.absolutePath)} ${shellQuote(staged)} && chmod 644 ${shellQuote(staged)}",
            "/system/bin/sh ${shellQuote("$MODULE_DIR/preview.sh")} start ${shellQuote(staged)} $clamped",
        ).exec()
        Shell.cmd("rm -f ${shellQuote(staged)}").exec()
        RootCommandResult(res.isSuccess, (res.out + res.err).joinToString("\n").trim(), res.code)
    }

    suspend fun stopPreview(): RootCommandResult = withContext(Dispatchers.IO) {
        val res = Shell.cmd("/system/bin/sh ${shellQuote("$MODULE_DIR/preview.sh")} stop").exec()
        RootCommandResult(res.isSuccess, (res.out + res.err).joinToString("\n").trim(), res.code)
    }

    suspend fun isPreviewActive(): Boolean = withContext(Dispatchers.IO) {
        val res = Shell.cmd("/system/bin/sh ${shellQuote("$MODULE_DIR/preview.sh")} status").exec()
        res.isSuccess && res.out.any { it.trim() == "ACTIVE=1" }
    }

    suspend fun runDeviceProbe(): DeviceProbeReport? = withContext(Dispatchers.IO) {
        val res = Shell.cmd("/system/bin/sh ${shellQuote("$MODULE_DIR/probe.sh")}").exec()
        if (!res.isSuccess || res.out.isEmpty()) return@withContext null
        DeviceProbeReport.parse(res.out)
    }

    suspend fun readModuleLogs(maxLines: Int = 80): String = withContext(Dispatchers.IO) {
        val res = Shell.cmd(
            "if [ -f ${shellQuote("$MODULE_DIR/bas_module.log")} ]; then tail -n $maxLines ${shellQuote("$MODULE_DIR/bas_module.log")}; fi"
        ).exec()
        res.out.joinToString("\n").trim()
    }

    suspend fun pullAnimationTo(destination: File, preferStockBackup: Boolean): RootCommandResult = withContext(Dispatchers.IO) {
        val destParent = destination.parentFile
        if (destParent != null && !destParent.exists()) destParent.mkdirs()
        val cmd = if (preferStockBackup) {
            "TARGET=\$(head -n 1 ${shellQuote("$MODULE_DIR/saved_paths.txt")} 2>/dev/null); " +
                "SRC=${shellQuote("$MODULE_DIR/backup")}\"\$TARGET\"; " +
                "if [ ! -f \"\$SRC\" ]; then SRC=\"\$TARGET\"; fi; " +
                "cp -f \"\$SRC\" ${shellQuote(destination.absolutePath)} && chmod 644 ${shellQuote(destination.absolutePath)}"
        } else {
            "TARGET=\$(head -n 1 ${shellQuote("$MODULE_DIR/saved_paths.txt")} 2>/dev/null); " +
                "SRC=${shellQuote(MODULE_DIR)}\"\$TARGET\"; " +
                "if [ ! -f \"\$SRC\" ]; then SRC=\"\$TARGET\"; fi; " +
                "cp -f \"\$SRC\" ${shellQuote(destination.absolutePath)} && chmod 644 ${shellQuote(destination.absolutePath)}"
        }
        val res = Shell.cmd(cmd).exec()
        RootCommandResult(res.isSuccess, (res.out + res.err).joinToString("\n").trim(), res.code)
    }

    suspend fun installApkAsRoot(apkFile: File): RootCommandResult = withContext(Dispatchers.IO) {
        if (!apkFile.isFile) return@withContext RootCommandResult(false, "APK file not found")
        val staged = "/data/local/tmp/bas_update.apk"
        val res = Shell.cmd(
            "cp -f ${shellQuote(apkFile.absolutePath)} ${shellQuote(staged)} && chmod 644 ${shellQuote(staged)}",
            "pm install -r ${shellQuote(staged)}",
        ).exec()
        Shell.cmd("rm -f ${shellQuote(staged)}").exec()
        RootCommandResult(res.isSuccess, (res.out + res.err).joinToString("\n").trim(), res.code)
    }

    companion object {
        const val MODULE_ID = "boot_creator"
        const val MODULE_DIR = "/data/adb/modules/$MODULE_ID"
        const val MODULE_UPDATE_DIR = "/data/adb/modules_update/$MODULE_ID"

        fun shellQuote(value: String): String = "'" + value.replace("'", "'\\''") + "'"
    }
}
