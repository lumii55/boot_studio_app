package com.bootcreator.studio.ui

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bootcreator.studio.BuildConfig
import com.bootcreator.studio.core.data.BasAppSettings
import com.bootcreator.studio.core.data.SettingsRepository
import com.bootcreator.studio.core.root.BundledModuleExtractor
import com.bootcreator.studio.core.root.BundledModuleInfo
import com.bootcreator.studio.core.root.DeviceProbeReport
import com.bootcreator.studio.core.root.ModuleStatus
import com.bootcreator.studio.core.root.RootBridge
import com.bootcreator.studio.core.root.RootManagerType
import com.bootcreator.studio.core.updater.ApkInstaller
import com.bootcreator.studio.core.updater.ApkReleaseInfo
import com.bootcreator.studio.core.updater.ModuleReleaseInfo
import com.bootcreator.studio.core.updater.UpdateCheckResult
import com.bootcreator.studio.core.updater.UpdaterEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

sealed interface UpdateUiState {
    data object Idle : UpdateUiState
    data object Checking : UpdateUiState
    data object UpToDate : UpdateUiState
    data class Available(
        val apkUpdate: ApkReleaseInfo?,
        val moduleUpdate: ModuleReleaseInfo?,
    ) : UpdateUiState
    data class Downloading(val label: String, val progress: Float) : UpdateUiState
    data class Error(val message: String) : UpdateUiState
}

data class BasUiState(
    val checkingRoot: Boolean = true,
    val moduleStatus: ModuleStatus = ModuleStatus(
        rootGranted = false,
        rootManager = RootManagerType.NONE,
        installed = false,
    ),
    val bundledModule: BundledModuleInfo? = null,
    val busyAction: Boolean = false,
    val showRebootDialog: Boolean = false,
    val bannerMessage: String? = null,
    val moduleLogs: String = "",
    val deviceProbe: DeviceProbeReport? = null,
    val updateState: UpdateUiState = UpdateUiState.Idle,
    val settings: BasAppSettings = BasAppSettings(),
) {
    val bundledVersionCode: Int
        get() = bundledModule?.versionCode ?: BuildConfig.BUNDLED_MODULE_VERSION_CODE

    val bundledVersionName: String
        get() = bundledModule?.version ?: BuildConfig.BUNDLED_MODULE_VERSION

    val needsModuleSetup: Boolean
        get() = moduleStatus.needsInstallOrUpdate(bundledVersionCode)
}

class BasAppViewModel(application: Application) : AndroidViewModel(application) {

    private val rootBridge = RootBridge()
    private val moduleExtractor = BundledModuleExtractor(application)
    private val updaterEngine = UpdaterEngine()
    private val settingsRepository = SettingsRepository(application)

    private val _uiState = MutableStateFlow(BasUiState())
    val uiState: StateFlow<BasUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            settingsRepository.settings.collect { prefs ->
                _uiState.update { it.copy(settings = prefs) }
            }
        }
        viewModelScope.launch {
            val bundled = runCatching { moduleExtractor.readMetadata() }.getOrNull()
            _uiState.update { it.copy(bundledModule = bundled) }
            val status = rootBridge.requestRootAndCheck()
            val probe = if (status.rootGranted && status.installed && !status.legacyDaemonDetected) {
                rootBridge.runDeviceProbe()
            } else {
                null
            }
            _uiState.update {
                it.copy(
                    checkingRoot = false,
                    moduleStatus = status,
                    deviceProbe = probe,
                )
            }
            val currentSettings = settingsRepository.settings.first()
            if (currentSettings.autoCheckUpdates) {
                checkForUpdates()
            }
        }
    }

    fun clearBannerMessage() {
        _uiState.update { it.copy(bannerMessage = null) }
    }

    fun dismissRebootDialog() {
        _uiState.update { it.copy(showRebootDialog = false) }
    }

    fun requestRootAccess() {
        viewModelScope.launch {
            _uiState.update { it.copy(checkingRoot = true) }
            val status = rootBridge.requestRootAndCheck()
            val probe = if (status.rootGranted && status.installed && !status.legacyDaemonDetected) {
                rootBridge.runDeviceProbe()
            } else {
                null
            }
            _uiState.update {
                it.copy(
                    checkingRoot = false,
                    moduleStatus = status,
                    deviceProbe = probe,
                )
            }
        }
    }

    fun installBundledModule() {
        viewModelScope.launch {
            _uiState.update { it.copy(busyAction = true, bannerMessage = null) }
            val extracted = moduleExtractor.extractVerifiedZip()
            if (extracted.isFailure) {
                _uiState.update {
                    it.copy(
                        busyAction = false,
                        bannerMessage = extracted.exceptionOrNull()?.message ?: "Could not prepare bundled module",
                    )
                }
                return@launch
            }
            val result = rootBridge.installModuleZip(extracted.getOrThrow())
            val refreshed = rootBridge.checkModuleStatus()
            _uiState.update {
                it.copy(
                    busyAction = false,
                    moduleStatus = refreshed,
                    showRebootDialog = result.success,
                    bannerMessage = if (result.success) null else result.output,
                )
            }
        }
    }

    fun rebootDevice() {
        viewModelScope.launch {
            _uiState.update { it.copy(showRebootDialog = false, busyAction = true) }
            val res = rootBridge.rebootDevice()
            if (!res.success) {
                _uiState.update { it.copy(busyAction = false, bannerMessage = res.output) }
            }
        }
    }

    fun rescanPaths() {
        viewModelScope.launch {
            _uiState.update { it.copy(busyAction = true) }
            val res = rootBridge.rescanPaths()
            val probe = rootBridge.runDeviceProbe()
            _uiState.update {
                it.copy(
                    busyAction = false,
                    deviceProbe = probe ?: it.deviceProbe,
                    bannerMessage = if (res.success) "Paths rescanned" else res.output,
                )
            }
        }
    }

    fun restoreDefaultAnimation() {
        viewModelScope.launch {
            _uiState.update { it.copy(busyAction = true) }
            val res = rootBridge.restoreDefaultAnimation()
            val probe = rootBridge.runDeviceProbe()
            _uiState.update {
                it.copy(
                    busyAction = false,
                    deviceProbe = probe ?: it.deviceProbe,
                    bannerMessage = res.output.ifBlank { if (res.success) "Restored" else "Failed" },
                )
            }
        }
    }

    fun refreshLogs() {
        viewModelScope.launch {
            val logs = rootBridge.readModuleLogs()
            _uiState.update { it.copy(moduleLogs = logs) }
        }
    }

    fun refreshProbe() {
        viewModelScope.launch {
            _uiState.update { it.copy(busyAction = true) }
            val status = rootBridge.checkModuleStatus()
            val probe = if (status.rootGranted && status.installed) rootBridge.runDeviceProbe() else null
            _uiState.update {
                it.copy(
                    busyAction = false,
                    moduleStatus = status,
                    deviceProbe = probe,
                )
            }
        }
    }

    fun checkForUpdates() {
        viewModelScope.launch {
            _uiState.update { it.copy(updateState = UpdateUiState.Checking) }
            val status = _uiState.value.moduleStatus
            val result = updaterEngine.checkForUpdates(
                manifestUrl = BuildConfig.UPDATE_MANIFEST_URL,
                currentApkVersionCode = BuildConfig.VERSION_CODE,
                installedModuleVersionCode = status.installedVersionCode,
                hasRoot = status.rootGranted,
            )
            _uiState.update {
                it.copy(
                    updateState = when (result) {
                        is UpdateCheckResult.UpToDate -> UpdateUiState.UpToDate
                        is UpdateCheckResult.Available -> UpdateUiState.Available(
                            apkUpdate = result.apkUpdate,
                            moduleUpdate = result.moduleUpdate,
                        )
                        is UpdateCheckResult.Error -> UpdateUiState.Error(result.message)
                    }
                )
            }
        }
    }

    fun downloadAndInstallApk(release: ApkReleaseInfo) {
        viewModelScope.launch {
            val updatesDir = File(getApplication<Application>().cacheDir, "updates").apply { mkdirs() }
            val target = File(updatesDir, "bas-${release.versionName}.apk")
            _uiState.update {
                it.copy(updateState = UpdateUiState.Downloading("APK ${release.versionName}", 0f))
            }
            val downloaded = updaterEngine.downloadVerifiedFile(
                url = release.apkUrl,
                destination = target,
                expectedSha256 = release.sha256,
            ) { progress ->
                _uiState.update {
                    it.copy(updateState = UpdateUiState.Downloading("APK ${release.versionName}", progress))
                }
            }
            if (downloaded.isFailure) {
                _uiState.update {
                    it.copy(updateState = UpdateUiState.Error(downloaded.exceptionOrNull()?.message ?: "Download failed"))
                }
                return@launch
            }

            val apkFile = downloaded.getOrThrow()
            val state = _uiState.value
            if (state.settings.preferRootApkInstall && state.moduleStatus.rootGranted) {
                val res = rootBridge.installApkAsRoot(apkFile)
                _uiState.update {
                    it.copy(
                        updateState = if (res.success) UpdateUiState.UpToDate else UpdateUiState.Error(res.output),
                        bannerMessage = if (res.success) "APK updated" else res.output,
                    )
                }
            } else {
                val launched = ApkInstaller.launchSystemInstaller(getApplication(), apkFile)
                _uiState.update {
                    it.copy(
                        updateState = if (launched.isSuccess) UpdateUiState.Idle else UpdateUiState.Error(
                            launched.exceptionOrNull()?.message ?: "Installer could not start",
                        )
                    )
                }
            }
        }
    }

    fun downloadAndFlashModule(release: ModuleReleaseInfo) {
        viewModelScope.launch {
            val updatesDir = File(getApplication<Application>().cacheDir, "updates").apply { mkdirs() }
            val target = File(updatesDir, "bas-module-${release.versionName}.zip")
            _uiState.update {
                it.copy(updateState = UpdateUiState.Downloading("Module ${release.versionName}", 0f))
            }
            val downloaded = updaterEngine.downloadVerifiedFile(
                url = release.zipUrl,
                destination = target,
                expectedSha256 = release.sha256,
            ) { progress ->
                _uiState.update {
                    it.copy(updateState = UpdateUiState.Downloading("Module ${release.versionName}", progress))
                }
            }
            if (downloaded.isFailure) {
                _uiState.update {
                    it.copy(updateState = UpdateUiState.Error(downloaded.exceptionOrNull()?.message ?: "Download failed"))
                }
                return@launch
            }
            val res = rootBridge.installModuleZip(downloaded.getOrThrow())
            val refreshed = rootBridge.checkModuleStatus()
            _uiState.update {
                it.copy(
                    moduleStatus = refreshed,
                    showRebootDialog = res.success,
                    updateState = if (res.success) UpdateUiState.UpToDate else UpdateUiState.Error(res.output),
                    bannerMessage = if (res.success) null else res.output,
                )
            }
        }
    }

    fun setAutoCheckUpdates(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setAutoCheckUpdates(enabled) }
    }

    fun setPreferRootApkInstall(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setPreferRootApkInstall(enabled) }
    }

    fun setLanguage(tag: String) {
        viewModelScope.launch {
            settingsRepository.setLanguageTag(tag)
            val locales = if (tag.isBlank()) {
                LocaleListCompat.getEmptyLocaleList()
            } else {
                LocaleListCompat.forLanguageTags(tag)
            }
            AppCompatDelegate.setApplicationLocales(locales)
        }
    }
}
