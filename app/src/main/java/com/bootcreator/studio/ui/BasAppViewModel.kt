package com.bootcreator.studio.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bootcreator.studio.BuildConfig
import com.bootcreator.studio.core.archive.BootAnimationInspection
import com.bootcreator.studio.core.archive.BootAnimationValidator
import com.bootcreator.studio.core.archive.ValidationResult
import com.bootcreator.studio.core.data.BasAppSettings
import com.bootcreator.studio.core.data.BootQueueEntity
import com.bootcreator.studio.core.data.HistoryEntryEntity
import com.bootcreator.studio.core.data.LibraryRepository
import com.bootcreator.studio.core.data.PlaylistEntity
import com.bootcreator.studio.core.data.PlaylistItemEntity
import com.bootcreator.studio.core.data.RotationConfigEntity
import com.bootcreator.studio.core.data.SettingsRepository
import com.bootcreator.studio.core.root.BootActivityRecord
import com.bootcreator.studio.core.root.BundledModuleExtractor
import com.bootcreator.studio.core.root.BundledModuleInfo
import com.bootcreator.studio.core.root.DeviceProbeReport
import com.bootcreator.studio.core.root.ModuleStatus
import com.bootcreator.studio.core.root.NextBootInfo
import com.bootcreator.studio.core.root.RootBridge
import com.bootcreator.studio.core.root.RootManagerType
import com.bootcreator.studio.core.updater.ApkInstaller
import com.bootcreator.studio.core.updater.ApkReleaseInfo
import com.bootcreator.studio.core.updater.ModuleReleaseInfo
import com.bootcreator.studio.core.updater.UpdateCheckResult
import com.bootcreator.studio.core.updater.UpdaterEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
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

data class StagedAnimationUi(
    val file: File,
    val name: String,
    val inspection: BootAnimationInspection,
)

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
    val settingsLoaded: Boolean = false,
    val stagedAnimation: StagedAnimationUi? = null,
    val previewActive: Boolean = false,
    val history: List<HistoryEntryEntity> = emptyList(),
    val playlists: List<PlaylistEntity> = emptyList(),
    val playlistItems: List<PlaylistItemEntity> = emptyList(),
    val bootQueue: List<BootQueueEntity> = emptyList(),
    val rotationConfig: RotationConfigEntity = RotationConfigEntity(),
    val bootActivity: List<BootActivityRecord> = emptyList(),
    val nextBootInfo: NextBootInfo? = null,
    val replayingOnboarding: Boolean = false,
) {
    val bundledVersionCode: Int
        get() = bundledModule?.versionCode ?: BuildConfig.BUNDLED_MODULE_VERSION_CODE

    val bundledVersionName: String
        get() = bundledModule?.version ?: BuildConfig.BUNDLED_MODULE_VERSION

    val needsModuleSetup: Boolean
        get() = moduleStatus.needsInstallOrUpdate(bundledVersionCode)

    val moduleReady: Boolean
        get() = moduleStatus.rootGranted && moduleStatus.installed && !moduleStatus.pendingReboot && !moduleStatus.legacyDaemonDetected
}

class BasAppViewModel(application: Application) : AndroidViewModel(application) {

    private val rootBridge = RootBridge()
    private val moduleExtractor = BundledModuleExtractor(application)
    private val updaterEngine = UpdaterEngine()
    private val settingsRepository = SettingsRepository(application)
    private val libraryRepository = LibraryRepository(application)

    private val _uiState = MutableStateFlow(BasUiState())
    val uiState: StateFlow<BasUiState> = _uiState.asStateFlow()

    private fun str(resId: Int, vararg args: Any): String =
        getApplication<Application>().getString(resId, *args)

    init {
        viewModelScope.launch {
            settingsRepository.settings.collect { prefs ->
                _uiState.update { it.copy(settings = prefs, settingsLoaded = true) }
            }
        }
        viewModelScope.launch {
            libraryRepository.history.collect { items ->
                _uiState.update { it.copy(history = items) }
            }
        }
        viewModelScope.launch {
            libraryRepository.playlists.collect { items ->
                _uiState.update { it.copy(playlists = items) }
            }
        }
        viewModelScope.launch {
            libraryRepository.allPlaylistItems.collect { items ->
                _uiState.update { it.copy(playlistItems = items) }
            }
        }
        viewModelScope.launch {
            libraryRepository.bootQueue.collect { items ->
                _uiState.update { it.copy(bootQueue = items) }
            }
        }
        viewModelScope.launch {
            libraryRepository.rotationConfig.collect { cfg ->
                _uiState.update { it.copy(rotationConfig = cfg) }
            }
        }
        viewModelScope.launch {
            val bundled = runCatching { moduleExtractor.readMetadata() }.getOrNull()
            _uiState.update { it.copy(bundledModule = bundled) }
            val currentSettings = settingsRepository.settings.first()
            if (currentSettings.onboardingCompleted && currentSettings.rootModeEnabled) {
                val status = rootBridge.requestRootAndCheck()
                refreshRootDerivedState(status)
            } else {
                _uiState.update { it.copy(checkingRoot = false) }
            }
            if (currentSettings.autoCheckUpdates) {
                checkForUpdates()
            }
        }
    }

    private suspend fun refreshRootDerivedState(status: ModuleStatus) {
        val ready = status.rootGranted && status.installed && !status.legacyDaemonDetected
        val probe = if (ready) rootBridge.runDeviceProbe() else null
        val activity = if (ready) rootBridge.readBootActivity() else emptyList()
        val nextBoot = if (ready) rootBridge.readNextBootInfo() else null
        val previewOn = if (ready) rootBridge.isPreviewActive() else false
        _uiState.update {
            it.copy(
                checkingRoot = false,
                moduleStatus = status,
                deviceProbe = probe,
                bootActivity = activity,
                nextBootInfo = nextBoot,
                previewActive = previewOn,
            )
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
            settingsRepository.setRootModeEnabled(true)
            _uiState.update { it.copy(checkingRoot = true) }
            val status = rootBridge.requestRootAndCheck()
            refreshRootDerivedState(status)
        }
    }

    fun chooseOnboardingRootMode(useRoot: Boolean) {
        viewModelScope.launch {
            settingsRepository.setRootModeEnabled(useRoot)
            if (useRoot) {
                _uiState.update { it.copy(checkingRoot = true) }
                val status = rootBridge.requestRootAndCheck()
                refreshRootDerivedState(status)
            } else {
                _uiState.update { it.copy(checkingRoot = false) }
            }
        }
    }

    fun installBundledModule() {
        if (_uiState.value.busyAction) return
        viewModelScope.launch {
            _uiState.update { it.copy(busyAction = true, bannerMessage = null) }
            val extracted = moduleExtractor.extractVerifiedZip()
            if (extracted.isFailure) {
                _uiState.update {
                    it.copy(
                        busyAction = false,
                        bannerMessage = extracted.exceptionOrNull()?.message ?: str(com.bootcreator.studio.R.string.msg_module_prepare_failed),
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
            } else {
                kotlinx.coroutines.delay(5_000L)
                _uiState.update { it.copy(busyAction = false) }
            }
        }
    }

    fun installZipFromUri(uri: Uri) {
        if (_uiState.value.busyAction) return
        viewModelScope.launch {
            _uiState.update { it.copy(busyAction = true) }
            val copied = copyUriToTempFile(uri, "apply")
            if (copied == null) {
                _uiState.update { it.copy(busyAction = false, bannerMessage = str(com.bootcreator.studio.R.string.msg_zip_read_failed)) }
                return@launch
            }
            val (tempFile, displayName) = copied
            try {
                when (val check = withContext(Dispatchers.IO) { BootAnimationValidator.inspect(tempFile) }) {
                    is ValidationResult.Invalid -> {
                        _uiState.update { it.copy(busyAction = false, bannerMessage = check.reason) }
                    }
                    is ValidationResult.Valid -> {
                        val res = rootBridge.injectAnimation(tempFile)
                        if (res.success) {
                            libraryRepository.recordAppliedHistory(displayName, tempFile, check.inspection)
                            val probe = rootBridge.runDeviceProbe()
                            _uiState.update {
                                it.copy(
                                    busyAction = false,
                                    deviceProbe = probe ?: it.deviceProbe,
                                    bannerMessage = str(com.bootcreator.studio.R.string.msg_animation_applied),
                                )
                            }
                        } else {
                            _uiState.update { it.copy(busyAction = false, bannerMessage = res.output) }
                        }
                    }
                }
            } finally {
                tempFile.delete()
            }
        }
    }

    fun applyBuiltZipFile(zipFile: File, name: String) {
        if (_uiState.value.busyAction) return
        viewModelScope.launch {
            _uiState.update { it.copy(busyAction = true) }
            try {
                when (val check = withContext(Dispatchers.IO) { BootAnimationValidator.inspect(zipFile) }) {
                    is ValidationResult.Invalid -> {
                        _uiState.update { it.copy(busyAction = false, bannerMessage = check.reason) }
                    }
                    is ValidationResult.Valid -> {
                        val res = rootBridge.injectAnimation(zipFile)
                        if (res.success) {
                            libraryRepository.recordAppliedHistory(name, zipFile, check.inspection)
                            val probe = rootBridge.runDeviceProbe()
                            _uiState.update {
                                it.copy(
                                    busyAction = false,
                                    deviceProbe = probe ?: it.deviceProbe,
                                    bannerMessage = str(com.bootcreator.studio.R.string.msg_animation_applied),
                                )
                            }
                        } else {
                            _uiState.update { it.copy(busyAction = false, bannerMessage = res.output) }
                        }
                    }
                }
            } finally {
                zipFile.delete()
            }
        }
    }

    fun testBuiltZipFile(zipFile: File, name: String) {
        if (_uiState.value.busyAction) return
        viewModelScope.launch {
            _uiState.update { it.copy(busyAction = true) }
            when (val check = withContext(Dispatchers.IO) { BootAnimationValidator.inspect(zipFile) }) {
                is ValidationResult.Invalid -> {
                    zipFile.delete()
                    _uiState.update { it.copy(busyAction = false, bannerMessage = check.reason) }
                }
                is ValidationResult.Valid -> {
                    if (_uiState.value.previewActive) {
                        rootBridge.stopPreview()
                    }
                    val stageDir = File(getApplication<Application>().cacheDir, "staging").apply { mkdirs() }
                    val stagedFile = File(stageDir, "staged_bootanimation.zip")
                    withContext(Dispatchers.IO) {
                        zipFile.copyTo(stagedFile, overwrite = true)
                        zipFile.delete()
                    }
                    val res = rootBridge.startPreview(stagedFile, timeoutSeconds = 15)
                    _uiState.update {
                        it.copy(
                            busyAction = false,
                            stagedAnimation = StagedAnimationUi(stagedFile, name, check.inspection),
                            previewActive = res.success,
                            bannerMessage = if (res.success) str(com.bootcreator.studio.R.string.msg_preview_started) else res.output,
                        )
                    }
                    if (res.success) schedulePreviewAutoReset()
                }
            }
        }
    }

    fun stageZipFromUri(uri: Uri) {
        if (_uiState.value.busyAction) return
        viewModelScope.launch {
            _uiState.update { it.copy(busyAction = true) }
            val copied = copyUriToTempFile(uri, "stage")
            if (copied == null) {
                _uiState.update { it.copy(busyAction = false, bannerMessage = str(com.bootcreator.studio.R.string.msg_zip_read_failed)) }
                return@launch
            }
            val (tempFile, displayName) = copied
            when (val check = withContext(Dispatchers.IO) { BootAnimationValidator.inspect(tempFile) }) {
                is ValidationResult.Invalid -> {
                    tempFile.delete()
                    _uiState.update { it.copy(busyAction = false, bannerMessage = check.reason) }
                }
                is ValidationResult.Valid -> {
                    if (_uiState.value.previewActive) {
                        rootBridge.stopPreview()
                        _uiState.update { it.copy(previewActive = false) }
                    }
                    val stageDir = File(getApplication<Application>().cacheDir, "staging").apply { mkdirs() }
                    val stagedFile = File(stageDir, "staged_bootanimation.zip")
                    withContext(Dispatchers.IO) {
                        tempFile.copyTo(stagedFile, overwrite = true)
                        tempFile.delete()
                    }
                    _uiState.update {
                        it.copy(
                            busyAction = false,
                            stagedAnimation = StagedAnimationUi(
                                file = stagedFile,
                                name = displayName.removeSuffix(".zip"),
                                inspection = check.inspection,
                            ),
                            bannerMessage = str(com.bootcreator.studio.R.string.msg_staged_preview),
                        )
                    }
                }
            }
        }
    }

    private var previewTimeoutJob: kotlinx.coroutines.Job? = null

    private fun schedulePreviewAutoReset() {
        previewTimeoutJob?.cancel()
        previewTimeoutJob = viewModelScope.launch {
            kotlinx.coroutines.delay(15_500L)
            val stillActive = rootBridge.isPreviewActive()
            _uiState.update { it.copy(previewActive = stillActive) }
        }
    }

    fun startStagedPreview() {
        val staged = _uiState.value.stagedAnimation ?: return
        previewZipFile(staged.file)
    }

    fun previewZipFile(zipFile: File) {
        if (_uiState.value.busyAction) return
        viewModelScope.launch {
            if (!zipFile.isFile) {
                _uiState.update { it.copy(bannerMessage = str(com.bootcreator.studio.R.string.msg_file_not_found)) }
                return@launch
            }
            _uiState.update { it.copy(busyAction = true) }
            val res = rootBridge.startPreview(zipFile, timeoutSeconds = 15)
            _uiState.update {
                it.copy(
                    busyAction = false,
                    previewActive = res.success,
                    bannerMessage = if (res.success) str(com.bootcreator.studio.R.string.msg_preview_started) else res.output,
                )
            }
            if (res.success) schedulePreviewAutoReset()
        }
    }

    fun stopPreview() {
        previewTimeoutJob?.cancel()
        viewModelScope.launch {
            _uiState.update { it.copy(busyAction = true) }
            val res = rootBridge.stopPreview()
            _uiState.update {
                it.copy(
                    busyAction = false,
                    previewActive = false,
                    bannerMessage = if (res.success) str(com.bootcreator.studio.R.string.msg_preview_stopped) else res.output,
                )
            }
        }
    }

    fun applyStagedAnimation() {
        if (_uiState.value.busyAction) return
        val staged = _uiState.value.stagedAnimation ?: return
        if (!staged.file.isFile) {
            _uiState.update { it.copy(stagedAnimation = null, bannerMessage = str(com.bootcreator.studio.R.string.msg_file_not_found)) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(busyAction = true) }
            val res = rootBridge.injectAnimation(staged.file)
            if (res.success) {
                libraryRepository.recordAppliedHistory(staged.name, staged.file, staged.inspection)
                val probe = rootBridge.runDeviceProbe()
                _uiState.update {
                    it.copy(
                        busyAction = false,
                        deviceProbe = probe ?: it.deviceProbe,
                        bannerMessage = str(com.bootcreator.studio.R.string.msg_animation_applied),
                    )
                }
            } else {
                _uiState.update { it.copy(busyAction = false, bannerMessage = res.output) }
            }
        }
    }

    fun discardStagedAnimation() {
        val staged = _uiState.value.stagedAnimation
        val wasPreviewing = _uiState.value.previewActive
        _uiState.update { it.copy(stagedAnimation = null, previewActive = false) }
        previewTimeoutJob?.cancel()
        viewModelScope.launch(Dispatchers.IO) {
            if (wasPreviewing) {
                runCatching { rootBridge.stopPreview() }
            }
            runCatching { staged?.file?.delete() }
        }
    }

    fun setCompatBindMode(enabled: Boolean) {
        if (_uiState.value.busyAction) return
        viewModelScope.launch {
            _uiState.update { it.copy(busyAction = true) }
            val res = rootBridge.setCompatBindMode(enabled)
            val probe = rootBridge.runDeviceProbe()
            val msg = if (res.success) {
                str(
                    if (enabled) com.bootcreator.studio.R.string.msg_compat_enabled
                    else com.bootcreator.studio.R.string.msg_compat_disabled
                )
            } else {
                res.output
            }
            _uiState.update {
                it.copy(
                    busyAction = false,
                    deviceProbe = probe ?: it.deviceProbe?.copy(compatBindMode = enabled),
                    bannerMessage = msg,
                )
            }
        }
    }

    fun pullAnimationForStudio(preferStockBackup: Boolean, onPulled: (File, String) -> Unit) {
        if (_uiState.value.busyAction) return
        viewModelScope.launch {
            _uiState.update { it.copy(busyAction = true) }
            val label = if (preferStockBackup) "stock_bootanimation.zip" else "current_bootanimation.zip"
            val tempOut = File(getApplication<Application>().cacheDir, "exports/$label")
            tempOut.parentFile?.mkdirs()
            val res = rootBridge.pullAnimationTo(tempOut, preferStockBackup)
            _uiState.update { it.copy(busyAction = false) }
            if (res.success && tempOut.isFile) {
                onPulled(tempOut, label)
            } else {
                _uiState.update {
                    it.copy(bannerMessage = res.output.ifBlank { str(com.bootcreator.studio.R.string.msg_pull_failed) })
                }
            }
        }
    }

    fun pullAnimationToUri(destUri: Uri, preferStockBackup: Boolean) {
        if (_uiState.value.busyAction) return
        viewModelScope.launch {
            _uiState.update { it.copy(busyAction = true) }
            val tempOut = File(getApplication<Application>().cacheDir, "exports/pulled_bootanimation.zip")
            tempOut.parentFile?.mkdirs()
            val res = rootBridge.pullAnimationTo(tempOut, preferStockBackup)
            if (!res.success || !tempOut.isFile) {
                _uiState.update {
                    it.copy(
                        busyAction = false,
                        bannerMessage = res.output.ifBlank { str(com.bootcreator.studio.R.string.msg_pull_failed) },
                    )
                }
                return@launch
            }
            val copied = withContext(Dispatchers.IO) {
                runCatching {
                    getApplication<Application>().contentResolver.openOutputStream(destUri)?.use { out ->
                        tempOut.inputStream().use { it.copyTo(out) }
                    } ?: error(str(com.bootcreator.studio.R.string.msg_export_failed))
                }
            }
            tempOut.delete()
            _uiState.update {
                it.copy(
                    busyAction = false,
                    bannerMessage = if (copied.isSuccess) str(com.bootcreator.studio.R.string.msg_pull_saved) else copied.exceptionOrNull()?.message,
                )
            }
        }
    }

    fun applyHistoryEntry(entry: HistoryEntryEntity) {
        if (_uiState.value.busyAction) return
        viewModelScope.launch {
            val file = File(entry.filePath)
            if (!file.isFile) {
                _uiState.update { it.copy(bannerMessage = str(com.bootcreator.studio.R.string.msg_file_not_found)) }
                return@launch
            }
            _uiState.update { it.copy(busyAction = true) }
            val res = rootBridge.injectAnimation(file)
            val probe = if (res.success) rootBridge.runDeviceProbe() else null
            _uiState.update {
                it.copy(
                    busyAction = false,
                    deviceProbe = probe ?: it.deviceProbe,
                    bannerMessage = if (res.success) str(com.bootcreator.studio.R.string.msg_applied_named, entry.name) else res.output,
                )
            }
        }
    }

    fun previewHistoryEntry(entry: HistoryEntryEntity) {
        previewZipFile(File(entry.filePath))
    }

    fun deleteHistoryEntry(entry: HistoryEntryEntity) {
        viewModelScope.launch {
            libraryRepository.deleteHistoryEntry(entry.id)
        }
    }

    fun addHistoryToPlaylist(playlistId: Long, entry: HistoryEntryEntity) {
        viewModelScope.launch {
            libraryRepository.addHistoryItemToPlaylist(playlistId, entry)
            syncAutomationIfReady()
            _uiState.update { it.copy(bannerMessage = str(com.bootcreator.studio.R.string.msg_added_playlist)) }
        }
    }

    fun createPlaylist(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            libraryRepository.createPlaylist(name)
        }
    }

    fun renamePlaylist(id: Long, newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch {
            libraryRepository.renamePlaylist(id, newName)
        }
    }

    fun duplicatePlaylist(id: Long, newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch {
            libraryRepository.duplicatePlaylist(id, newName)
        }
    }

    fun deletePlaylist(id: Long) {
        viewModelScope.launch {
            libraryRepository.deletePlaylist(id)
            syncAutomationIfReady()
        }
    }

    fun addZipToPlaylist(playlistId: Long, uri: Uri) {
        if (_uiState.value.busyAction) return
        viewModelScope.launch {
            _uiState.update { it.copy(busyAction = true) }
            val copied = copyUriToTempFile(uri, "playlist")
            if (copied == null) {
                _uiState.update { it.copy(busyAction = false, bannerMessage = str(com.bootcreator.studio.R.string.msg_zip_read_failed)) }
                return@launch
            }
            val (tempFile, displayName) = copied
            try {
                when (val check = withContext(Dispatchers.IO) { BootAnimationValidator.inspect(tempFile) }) {
                    is ValidationResult.Invalid -> {
                        _uiState.update { it.copy(busyAction = false, bannerMessage = check.reason) }
                    }
                    is ValidationResult.Valid -> {
                        libraryRepository.addZipToPlaylist(playlistId, displayName, tempFile, check.inspection)
                        syncAutomationIfReady()
                        _uiState.update { it.copy(busyAction = false, bannerMessage = str(com.bootcreator.studio.R.string.msg_added_playlist)) }
                    }
                }
            } finally {
                tempFile.delete()
            }
        }
    }

    fun addStagedToPlaylist(playlistId: Long) {
        val staged = _uiState.value.stagedAnimation ?: return
        if (!staged.file.isFile) {
            _uiState.update { it.copy(stagedAnimation = null, bannerMessage = str(com.bootcreator.studio.R.string.msg_file_not_found)) }
            return
        }
        viewModelScope.launch {
            libraryRepository.addZipToPlaylist(playlistId, staged.name, staged.file, staged.inspection)
            syncAutomationIfReady()
            _uiState.update { it.copy(bannerMessage = str(com.bootcreator.studio.R.string.msg_added_playlist)) }
        }
    }

    fun removePlaylistItem(itemId: Long) {
        viewModelScope.launch {
            libraryRepository.removePlaylistItem(itemId)
            syncAutomationIfReady()
        }
    }

    fun applyPlaylistItem(item: PlaylistItemEntity) {
        if (_uiState.value.busyAction) return
        viewModelScope.launch {
            val file = libraryRepository.objectFile(item.objectSha256)
            if (!file.isFile) {
                _uiState.update { it.copy(bannerMessage = str(com.bootcreator.studio.R.string.msg_file_not_found)) }
                return@launch
            }
            _uiState.update { it.copy(busyAction = true) }
            val res = rootBridge.injectAnimation(file)
            val probe = if (res.success) rootBridge.runDeviceProbe() else null
            _uiState.update {
                it.copy(
                    busyAction = false,
                    deviceProbe = probe ?: it.deviceProbe,
                    bannerMessage = if (res.success) str(com.bootcreator.studio.R.string.msg_applied_named, item.name) else res.output,
                )
            }
        }
    }

    fun previewPlaylistItem(item: PlaylistItemEntity) {
        previewZipFile(libraryRepository.objectFile(item.objectSha256))
    }

    fun resolvePlaylistItemFile(item: PlaylistItemEntity): File? =
        libraryRepository.objectFile(item.objectSha256).takeIf { it.isFile }

    fun useNextBoot(sha256: String, name: String, sourceZip: File? = null, inspection: BootAnimationInspection? = null) {
        viewModelScope.launch {
            libraryRepository.setNextBootOverride(sha256, name, sourceZip, inspection)
            val synced = syncAutomationIfReady()
            _uiState.update {
                it.copy(
                    bannerMessage = if (synced) {
                        str(com.bootcreator.studio.R.string.msg_next_boot_named, name)
                    } else {
                        str(com.bootcreator.studio.R.string.msg_next_boot_saved)
                    }
                )
            }
        }
    }

    fun clearNextBootOverride() {
        viewModelScope.launch {
            libraryRepository.clearNextBootOverride()
            syncAutomationIfReady()
        }
    }

    fun addToQueue(sha256: String, name: String, sourceZip: File? = null, inspection: BootAnimationInspection? = null) {
        viewModelScope.launch {
            libraryRepository.enqueueObject(sha256, name, sourceZip, inspection)
            syncAutomationIfReady()
            _uiState.update { it.copy(bannerMessage = str(com.bootcreator.studio.R.string.msg_queued_named, name)) }
        }
    }

    fun removeQueueItem(id: Long) {
        viewModelScope.launch {
            libraryRepository.removeQueueItem(id)
            syncAutomationIfReady()
        }
    }

    fun clearQueue() {
        viewModelScope.launch {
            libraryRepository.clearQueue()
            syncAutomationIfReady()
        }
    }

    fun saveRotation(enabled: Boolean, paused: Boolean, playlistId: Long?, mode: String) {
        if (_uiState.value.busyAction) return
        viewModelScope.launch {
            _uiState.update { it.copy(busyAction = true) }
            libraryRepository.saveRotation(enabled, paused, playlistId, mode)
            val synced = syncAutomationIfReady(resetShuffleBag = true)
            _uiState.update {
                it.copy(
                    busyAction = false,
                    bannerMessage = str(
                        if (synced) com.bootcreator.studio.R.string.msg_rotation_synced else com.bootcreator.studio.R.string.msg_rotation_saved
                    ),
                )
            }
        }
    }

    private suspend fun syncAutomationIfReady(resetShuffleBag: Boolean = false): Boolean {
        if (!_uiState.value.moduleReady) return false
        val result = libraryRepository.syncAutomationToModule(rootBridge, resetShuffleBag)
        if (result.isSuccess) {
            val nextInfo = rootBridge.readNextBootInfo()
            _uiState.update { it.copy(nextBootInfo = nextInfo) }
            return true
        }
        return false
    }

    fun refreshBootActivity() {
        viewModelScope.launch {
            if (!_uiState.value.moduleReady) return@launch
            val records = rootBridge.readBootActivity()
            val next = rootBridge.readNextBootInfo()
            _uiState.update { it.copy(bootActivity = records, nextBootInfo = next) }
        }
    }

    fun clearBootActivity() {
        viewModelScope.launch {
            if (!_uiState.value.moduleReady) return@launch
            rootBridge.clearBootActivity()
            _uiState.update { it.copy(bootActivity = emptyList(), bannerMessage = str(com.bootcreator.studio.R.string.msg_activity_cleared)) }
        }
    }

    fun rescanPaths() {
        if (_uiState.value.busyAction) return
        viewModelScope.launch {
            _uiState.update { it.copy(busyAction = true) }
            val res = rootBridge.rescanPaths()
            val probe = rootBridge.runDeviceProbe()
            _uiState.update {
                it.copy(
                    busyAction = false,
                    deviceProbe = probe ?: it.deviceProbe,
                    bannerMessage = if (res.success) str(com.bootcreator.studio.R.string.msg_paths_rescanned) else res.output,
                )
            }
        }
    }

    fun restoreDefaultAnimation() {
        if (_uiState.value.busyAction) return
        viewModelScope.launch {
            _uiState.update { it.copy(busyAction = true) }
            val res = rootBridge.restoreDefaultAnimation()
            val probe = rootBridge.runDeviceProbe()
            _uiState.update {
                it.copy(
                    busyAction = false,
                    deviceProbe = probe ?: it.deviceProbe,
                    bannerMessage = if (res.success) {
                        str(com.bootcreator.studio.R.string.msg_restored_default)
                    } else {
                        res.output.ifBlank { str(com.bootcreator.studio.R.string.msg_action_failed) }
                    },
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
        if (_uiState.value.busyAction) return
        viewModelScope.launch {
            _uiState.update { it.copy(busyAction = true) }
            val status = rootBridge.checkModuleStatus()
            refreshRootDerivedState(status)
            _uiState.update { it.copy(busyAction = false) }
        }
    }

    fun runSafeMaintenance() {
        if (_uiState.value.busyAction) return
        viewModelScope.launch {
            if (!_uiState.value.moduleReady) return@launch
            _uiState.update { it.copy(busyAction = true) }
            val keep = libraryRepository.collectReferencedModuleHashes()
            val res = rootBridge.runSafeMaintenance(keep)
            val probe = rootBridge.runDeviceProbe()
            _uiState.update {
                it.copy(
                    busyAction = false,
                    deviceProbe = probe ?: it.deviceProbe,
                    bannerMessage = if (res.success) str(com.bootcreator.studio.R.string.msg_cleanup_done) else res.output,
                )
            }
        }
    }

    fun shareDiagnostics() {
        val state = _uiState.value
        val probe = state.deviceProbe
        val report = buildString {
            appendLine("Boot Animation Studio Diagnostics")
            appendLine("App: ${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            appendLine("Root mode: ${state.settings.rootModeEnabled} · Granted: ${state.moduleStatus.rootGranted} (${state.moduleStatus.rootManager.displayName})")
            appendLine("Module: ${state.moduleStatus.installedVersion ?: "not installed"} (code ${state.moduleStatus.installedVersionCode})")
            if (probe != null) {
                appendLine("Device: ${probe.brand} ${probe.model} (${probe.device})")
                appendLine("Android: ${probe.androidVersion} SDK ${probe.sdkInt} Build ${probe.buildId} Slot ${probe.slot}")
                appendLine("Resolution: ${probe.resolution} @ ${probe.densityDpi}dpi")
                appendLine("Renderer: ${probe.rendererPath} audio.wav=${probe.audioWavMarker} audio_conf=${probe.audioConfMarker}")
                appendLine("Samsung QMG: ${probe.qmgDetected} · Global Mount: ${probe.globalMountAccess} · Compat Bind: ${probe.compatBindMode}")
                appendLine("Path env: ${probe.pathEnvStatus} · Custom applied: ${probe.customApplied}")
                appendLine("Storage KB: total=${probe.totalKb} backup=${probe.backupKb} objects=${probe.objectsKb} staging=${probe.stagingKb}")
                probe.targets.forEach { t ->
                    appendLine("Target: ${t.path} [sys=${t.globalPresent} overlay=${t.moduleOverlay} backup=${t.stockBackup}]")
                }
            }
            if (state.moduleLogs.isNotBlank()) {
                appendLine("--- Module Logs ---")
                appendLine(state.moduleLogs.lines().takeLast(25).joinToString("\n"))
            }
        }
        val title = str(com.bootcreator.studio.R.string.settings_export_diag)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, report)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launched = runCatching {
            getApplication<Application>().startActivity(
                Intent.createChooser(intent, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
        if (launched.isFailure) {
            _uiState.update { it.copy(bannerMessage = str(com.bootcreator.studio.R.string.msg_action_failed)) }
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
        if (_uiState.value.updateState is UpdateUiState.Downloading) return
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
                    it.copy(updateState = UpdateUiState.Error(downloaded.exceptionOrNull()?.message ?: str(com.bootcreator.studio.R.string.msg_download_failed)))
                }
                return@launch
            }
            val apkFile = downloaded.getOrThrow()
            val state = _uiState.value
            if (state.settings.preferRootApkInstall && state.moduleStatus.rootGranted) {
                val res = rootBridge.installApkAsRoot(apkFile)
                apkFile.delete()
                _uiState.update {
                    it.copy(
                        updateState = if (res.success) UpdateUiState.UpToDate else UpdateUiState.Error(res.output),
                        bannerMessage = if (res.success) str(com.bootcreator.studio.R.string.msg_apk_updated) else res.output,
                    )
                }
            } else {
                val launched = ApkInstaller.launchSystemInstaller(getApplication(), apkFile)
                _uiState.update {
                    it.copy(
                        updateState = if (launched.isSuccess) UpdateUiState.Idle else UpdateUiState.Error(
                            launched.exceptionOrNull()?.message ?: str(com.bootcreator.studio.R.string.msg_installer_failed),
                        )
                    )
                }
            }
        }
    }

    fun downloadAndFlashModule(release: ModuleReleaseInfo) {
        if (_uiState.value.updateState is UpdateUiState.Downloading) return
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
                    it.copy(updateState = UpdateUiState.Error(downloaded.exceptionOrNull()?.message ?: str(com.bootcreator.studio.R.string.msg_download_failed)))
                }
                return@launch
            }
            val zipFile = downloaded.getOrThrow()
            val res = rootBridge.installModuleZip(zipFile)
            zipFile.delete()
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

    fun setThemeMode(mode: String) {
        viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    }

    fun setDynamicColor(enabled: Boolean) {
        viewModelScope.launch { settingsRepository.setDynamicColor(enabled) }
    }

    fun completeOnboarding() {
        _uiState.update { it.copy(replayingOnboarding = false) }
        viewModelScope.launch { settingsRepository.setOnboardingCompleted(true) }
    }

    fun replayOnboarding() {
        _uiState.update { it.copy(replayingOnboarding = true) }
        viewModelScope.launch { settingsRepository.setOnboardingCompleted(false) }
    }

    fun saveCustomProfile(profile: com.bootcreator.studio.core.data.CustomExportProfile) {
        viewModelScope.launch { settingsRepository.saveCustomProfile(profile) }
    }

    fun deleteCustomProfile(id: String) {
        viewModelScope.launch { settingsRepository.deleteCustomProfile(id) }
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

    private suspend fun copyUriToTempFile(uri: Uri, prefix: String): Pair<File, String>? = withContext(Dispatchers.IO) {
        val resolver = getApplication<Application>().contentResolver
        val displayName = resolveDisplayName(uri) ?: "bootanimation.zip"
        val outDir = File(getApplication<Application>().cacheDir, "imports").apply { mkdirs() }
        val outFile = File(outDir, "${prefix}_${System.currentTimeMillis()}.zip")
        val ok = runCatching {
            resolver.openInputStream(uri)?.use { input ->
                outFile.outputStream().buffered().use { output ->
                    input.copyTo(output)
                }
            } ?: error("Null input stream")
        }.isSuccess
        if (!ok) {
            outFile.delete()
            null
        } else {
            outFile to displayName
        }
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return runCatching {
            getApplication<Application>().contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) cursor.getString(idx) else null
            }
        }.getOrNull()
    }
}
