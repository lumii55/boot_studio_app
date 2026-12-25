package com.bootcreator.studio.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.res.ResourcesCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.bootcreator.studio.R
import com.bootcreator.studio.core.archive.BasProjectContainer
import com.bootcreator.studio.core.archive.BootAnimationExporter
import com.bootcreator.studio.core.archive.CompatibilityAnalyzer
import com.bootcreator.studio.core.archive.ExportEstimate
import com.bootcreator.studio.core.archive.ExportOptimizationPlan
import com.bootcreator.studio.core.archive.ExportOptimizer
import com.bootcreator.studio.core.archive.ExportProgress
import com.bootcreator.studio.core.archive.Mp4VideoExporter
import com.bootcreator.studio.core.archive.StandaloneModuleBuilder
import com.bootcreator.studio.core.data.CustomExportProfile
import com.bootcreator.studio.core.data.ProjectRepository
import com.bootcreator.studio.core.data.SavedProjectEntity
import com.bootcreator.studio.core.media.AudioFadeCurve
import com.bootcreator.studio.core.media.CompositionLayer
import com.bootcreator.studio.core.media.CompositionLayerKind
import com.bootcreator.studio.core.media.FrameCompositor
import com.bootcreator.studio.core.media.KeyframeEasing
import com.bootcreator.studio.core.media.LayerKeyframe
import com.bootcreator.studio.core.media.MediaFrameProvider
import com.bootcreator.studio.core.media.MediaFrameSession
import com.bootcreator.studio.core.media.PartAudioMode
import com.bootcreator.studio.core.media.SimpleMarkers
import com.bootcreator.studio.core.media.SourceMediaType
import com.bootcreator.studio.core.media.StudioOutputConfig
import com.bootcreator.studio.core.media.StudioPart
import com.bootcreator.studio.core.media.StudioProjectSnapshot
import com.bootcreator.studio.ui.components.resolveActiveSourceSlice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import kotlin.math.abs

enum class MarkerSlot {
    INTRO_START,
    LOOP_START,
    LOOP_END,
    OUTRO_END,
}

enum class AudioSection {
    INTRO,
    LOOP,
    OUTRO,
}

data class StudioUiState(
    val project: StudioProjectSnapshot = StudioProjectSnapshot(projectId = UUID.randomUUID().toString().take(12)),
    val playheadSec: Float = 0f,
    val isPlaying: Boolean = false,
    val muted: Boolean = false,
    val fallbackBitmap: Bitmap? = null,
    val filmstrip: List<Bitmap> = emptyList(),
    val selectedLayerId: String? = null,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val estimate: ExportEstimate = ExportEstimate(0, 0L, emptyList()),
    val optimizationPlan: ExportOptimizationPlan? = null,
    val phoneWidth: Int = 1080,
    val phoneHeight: Int = 2400,
    val recentProjects: List<SavedProjectEntity> = emptyList(),
    val busy: Boolean = false,
    val exportProgress: ExportProgress? = null,
    val statusMessage: String? = null,
)

class StudioViewModel(application: Application) : AndroidViewModel(application) {

    private val frameProvider = MediaFrameProvider()
    private val previewSession = MediaFrameSession()
    private val exporter = BootAnimationExporter(frameProvider)
    private val mp4Exporter = Mp4VideoExporter(frameProvider, exporter)
    private val projectRepository = ProjectRepository(application)
    private val fredokaTypeface: Typeface? = runCatching {
        ResourcesCompat.getFont(application, R.font.fredoka_variable)
    }.getOrNull()

    private val undoStack = ArrayDeque<StudioProjectSnapshot>()
    private val redoStack = ArrayDeque<StudioProjectSnapshot>()

    private var previewJob: Job? = null
    private var filmstripJob: Job? = null
    private var autosaveJob: Job? = null
    private var nonVideoPlaybackJob: Job? = null
    private var deviceResolutionHint: String? = null
    private var qmgHint: Boolean = false

    private val _uiState = MutableStateFlow(StudioUiState())
    val uiState: StateFlow<StudioUiState> = _uiState.asStateFlow()

    init {
        val metrics = application.resources.displayMetrics
        val defaultW = (metrics.widthPixels.coerceIn(360, 2160) / 2) * 2
        val defaultH = (metrics.heightPixels.coerceIn(640, 3840) / 2) * 2
        _uiState.update {
            val initial = it.project.copy(
                output = it.project.output.copy(width = defaultW, height = defaultH)
            )
            it.copy(
                project = initial,
                phoneWidth = defaultW,
                phoneHeight = defaultH,
                estimate = CompatibilityAnalyzer.analyze(initial, "${defaultW}x${defaultH}", false),
                optimizationPlan = ExportOptimizer.suggest(initial, "${defaultW}x${defaultH}", false),
            )
        }
        viewModelScope.launch {
            projectRepository.recentProjects.collect { list ->
                _uiState.update { it.copy(recentProjects = list) }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        previewJob?.cancel()
        filmstripJob?.cancel()
        autosaveJob?.cancel()
        nonVideoPlaybackJob?.cancel()
        previewSession.close()
    }

    private fun str(resId: Int, vararg args: Any): String =
        getApplication<Application>().getString(resId, *args)

    fun updateDeviceHints(resolution: String?, qmgDetected: Boolean) {
        deviceResolutionHint = resolution
        qmgHint = qmgDetected
        recomputeEstimate()
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    fun toggleMuted() {
        _uiState.update { it.copy(muted = !it.muted) }
    }

    fun recordUndoCheckpoint() {
        val current = _uiState.value.project
        if (undoStack.lastOrNull() == current) return
        if (undoStack.size >= 25) undoStack.removeFirst()
        undoStack.addLast(current)
        redoStack.clear()
        _uiState.update { it.copy(canUndo = undoStack.isNotEmpty(), canRedo = false) }
    }

    fun newProject() {
        stopPlayback()
        previewJob?.cancel()
        filmstripJob?.cancel()
        autosaveJob?.cancel()
        previewSession.close()
        undoStack.clear()
        redoStack.clear()
        val metrics = getApplication<Application>().resources.displayMetrics
        val defaultW = (metrics.widthPixels.coerceIn(360, 2160) / 2) * 2
        val defaultH = (metrics.heightPixels.coerceIn(640, 3840) / 2) * 2
        val fresh = StudioProjectSnapshot(
            projectId = UUID.randomUUID().toString().take(12),
            output = StudioOutputConfig(
                width = defaultW,
                height = defaultH,
            ),
        )
        _uiState.update {
            it.copy(
                project = fresh,
                playheadSec = 0f,
                fallbackBitmap = null,
                filmstrip = emptyList(),
                selectedLayerId = null,
                canUndo = false,
                canRedo = false,
                estimate = CompatibilityAnalyzer.analyze(fresh, deviceResolutionHint, qmgHint),
                optimizationPlan = null,
            )
        }
    }

    fun importLocalFile(
        file: File,
        displayName: String,
        replaceExisting: Boolean = false,
        deleteSourceAfterCopy: Boolean = false,
    ) {
        viewModelScope.launch {
            if (replaceExisting) newProject()
            _uiState.update { it.copy(busy = true) }
            val projectId = _uiState.value.project.projectId.ifBlank { UUID.randomUUID().toString().take(12) }
            val mediaDir = File(getApplication<Application>().filesDir, "studio_media/$projectId").apply { mkdirs() }
            val safeName = displayName.replace(Regex("[^A-Za-z0-9._-]"), "_").take(80)
            val dest = File(mediaDir, "${System.currentTimeMillis()}_$safeName")
            val source = withContext(Dispatchers.IO) {
                runCatching {
                    file.copyTo(dest, overwrite = true)
                    frameProvider.probeSource(dest, displayName, null)
                }.getOrNull().also {
                    if (deleteSourceAfterCopy) runCatching { file.delete() }
                }
            }
            if (source == null) {
                dest.delete()
                _uiState.update { it.copy(busy = false, statusMessage = str(R.string.msg_import_failed)) }
                return@launch
            }
            appendSources(projectId, listOf(source))
            _uiState.update { it.copy(busy = false) }
            rebuildFilmstripAndPreview()
        }
    }

    fun importMediaUris(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            _uiState.update { it.copy(busy = true) }
            val projectId = _uiState.value.project.projectId.ifBlank { UUID.randomUUID().toString().take(12) }
            val mediaDir = File(getApplication<Application>().filesDir, "studio_media/$projectId").apply { mkdirs() }
            val added = withContext(Dispatchers.IO) {
                uris.mapNotNull { uri ->
                    val name = resolveDisplayName(uri) ?: "media_${System.currentTimeMillis()}"
                    val mime = getApplication<Application>().contentResolver.getType(uri)
                    val safeName = name.replace(Regex("[^A-Za-z0-9._-]"), "_").take(80)
                    val dest = File(mediaDir, "${System.currentTimeMillis()}_$safeName")
                    val copied = runCatching {
                        getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
                            dest.outputStream().buffered().use { output -> input.copyTo(output) }
                        } ?: error("Cannot read URI")
                    }.isSuccess
                    if (!copied) {
                        dest.delete()
                        null
                    } else {
                        runCatching { frameProvider.probeSource(dest, name, mime) }.getOrNull()
                    }
                }
            }
            if (added.isEmpty()) {
                _uiState.update { it.copy(busy = false, statusMessage = str(R.string.msg_import_failed)) }
                return@launch
            }
            appendSources(projectId, added)
            _uiState.update { it.copy(busy = false) }
            rebuildFilmstripAndPreview()
        }
    }

    private fun appendSources(projectId: String, added: List<com.bootcreator.studio.core.media.StudioSource>) {
        val hadSources = _uiState.value.project.sources.isNotEmpty()
        mutateProject { current ->
            val newSources = current.sources + added
            val total = newSources.sumOf { it.durationSec.toDouble() }.toFloat().coerceAtLeast(0.2f)
            val newMarkers = if (!hadSources) {
                SimpleMarkers(
                    introStart = 0f,
                    loopStart = (total * 0.25f).coerceIn(0f, total),
                    loopEnd = (total * 0.75f).coerceIn(0f, total),
                    outroEnd = total,
                )
            } else {
                current.markers.copy(outroEnd = total)
            }
            val newName = if (!hadSources) {
                added.first().name.substringBeforeLast('.').ifBlank { current.projectName }
            } else {
                current.projectName
            }
            current.copy(
                projectId = projectId,
                projectName = newName,
                sources = newSources,
                markers = newMarkers,
                output = if (!hadSources) current.output.copy(fps = added.first().fps.coerceIn(1, 60)) else current.output,
            )
        }
    }

    fun moveSource(index: Int, delta: Int) {
        val list = _uiState.value.project.sources
        val target = index + delta
        if (index !in list.indices || target !in list.indices) return
        mutateProject { current ->
            val mutable = current.sources.toMutableList()
            val item = mutable.removeAt(index)
            mutable.add(target, item)
            current.copy(sources = mutable)
        }
        rebuildFilmstripAndPreview()
    }

    fun removeSource(sourceId: String) {
        stopPlayback()
        previewSession.close()
        mutateProject { current ->
            val remaining = current.sources.filterNot { it.id == sourceId }
            val total = remaining.sumOf { it.durationSec.toDouble() }.toFloat()
            val cleanedParts = current.parts.map { part ->
                if (part.sourceId == sourceId) part.copy(sourceId = null) else part
            }
            current.copy(
                sources = remaining,
                parts = cleanedParts,
                markers = SimpleMarkers(
                    introStart = current.markers.introStart.coerceIn(0f, total),
                    loopStart = current.markers.loopStart.coerceIn(0f, total),
                    loopEnd = current.markers.loopEnd.coerceIn(0f, total),
                    outroEnd = total,
                ),
            )
        }
        rebuildFilmstripAndPreview()
    }

    fun onScrubStart() {
        if (_uiState.value.isPlaying) {
            stopPlayback()
        }
    }

    fun seekTo(timeSec: Float) {
        val total = _uiState.value.project.totalDurationSec.coerceAtLeast(0f)
        val clamped = timeSec.coerceIn(0f, total)
        _uiState.update { it.copy(playheadSec = clamped) }
        val active = resolveActiveSourceSlice(_uiState.value.project.sources, clamped)
        if (active != null && active.source.type != SourceMediaType.VIDEO) {
            scheduleFallbackRender(clamped)
        }
    }

    fun onHardwarePlaybackTick(masterTimeSec: Float) {
        val total = _uiState.value.project.totalDurationSec.coerceAtLeast(0f)
        val clamped = masterTimeSec.coerceIn(0f, total)
        _uiState.update { it.copy(playheadSec = clamped) }
        val active = resolveActiveSourceSlice(_uiState.value.project.sources, clamped)
        if (active != null && active.source.type != SourceMediaType.VIDEO && _uiState.value.isPlaying) {
            ensureNonVideoTickerRunning()
        }
    }

    fun togglePlayback() {
        if (_uiState.value.isPlaying) {
            stopPlayback()
            return
        }
        val total = _uiState.value.project.totalDurationSec
        if (total <= 0.05f) return
        val startAt = if (_uiState.value.playheadSec >= total - 0.05f) 0f else _uiState.value.playheadSec
        _uiState.update { it.copy(playheadSec = startAt, isPlaying = true) }
        val active = resolveActiveSourceSlice(_uiState.value.project.sources, startAt)
        if (active != null && active.source.type != SourceMediaType.VIDEO) {
            ensureNonVideoTickerRunning()
        }
    }

    private fun ensureNonVideoTickerRunning() {
        if (nonVideoPlaybackJob?.isActive == true) return
        nonVideoPlaybackJob = viewModelScope.launch {
            var lastTickNs = System.nanoTime()
            while (isActive && _uiState.value.isPlaying) {
                val nowNs = System.nanoTime()
                val dt = ((nowNs - lastTickNs) / 1_000_000_000f).coerceIn(0.01f, 0.1f)
                lastTickNs = nowNs
                val state = _uiState.value
                val total = state.project.totalDurationSec.coerceAtLeast(0.1f)
                val active = resolveActiveSourceSlice(state.project.sources, state.playheadSec)
                if (active == null || active.source.type == SourceMediaType.VIDEO) {
                    nonVideoPlaybackJob = null
                    return@launch
                }
                val candidate = state.playheadSec + dt
                if (candidate >= total) {
                    _uiState.update { it.copy(playheadSec = 0f, isPlaying = false) }
                    renderFallbackImmediate(0f)
                    nonVideoPlaybackJob = null
                    return@launch
                }
                _uiState.update { it.copy(playheadSec = candidate) }
                renderFallbackImmediate(candidate)
                delay(33L)
            }
        }
    }

    fun stopPlayback() {
        nonVideoPlaybackJob?.cancel()
        nonVideoPlaybackJob = null
        _uiState.update { it.copy(isPlaying = false) }
    }

    fun markSection(slot: MarkerSlot) {
        val t = _uiState.value.playheadSec
        val total = _uiState.value.project.totalDurationSec.coerceAtLeast(0.1f)
        mutateProject { current ->
            val m = current.markers
            val updated = when (slot) {
                MarkerSlot.INTRO_START -> m.copy(
                    introStart = t.coerceIn(0f, total),
                    loopStart = maxOf(m.loopStart, t).coerceAtMost(total),
                    loopEnd = maxOf(m.loopEnd, t).coerceAtMost(total),
                    outroEnd = maxOf(m.outroEnd, t).coerceAtMost(total),
                )
                MarkerSlot.LOOP_START -> m.copy(
                    introStart = minOf(m.introStart, t),
                    loopStart = t.coerceIn(0f, total),
                    loopEnd = maxOf(m.loopEnd, t).coerceAtMost(total),
                    outroEnd = maxOf(m.outroEnd, t).coerceAtMost(total),
                )
                MarkerSlot.LOOP_END -> m.copy(
                    introStart = minOf(m.introStart, t),
                    loopStart = minOf(m.loopStart, t),
                    loopEnd = t.coerceIn(0f, total),
                    outroEnd = maxOf(m.outroEnd, t).coerceAtMost(total),
                )
                MarkerSlot.OUTRO_END -> m.copy(
                    introStart = minOf(m.introStart, t),
                    loopStart = minOf(m.loopStart, t),
                    loopEnd = minOf(m.loopEnd, t),
                    outroEnd = t.coerceIn(0f, total),
                )
            }
            current.copy(markers = updated)
        }
    }

    fun setAdvancedPartsEnabled(enabled: Boolean) {
        mutateProject { current ->
            val seeded = if (enabled && current.parts.isEmpty() && current.sources.isNotEmpty()) {
                val m = current.markers
                val a = current.audio
                val total = current.totalDurationSec.coerceAtLeast(0.2f)
                val out = mutableListOf<StudioPart>()
                if (m.loopStart > m.introStart + 0.02f) {
                    out += StudioPart(
                        id = UUID.randomUUID().toString().take(8),
                        folder = "part0",
                        type = "p",
                        count = 1,
                        pause = 0,
                        startSec = m.introStart,
                        endSec = m.loopStart,
                        audioMode = if (a.enabled) a.introMode else PartAudioMode.NONE,
                        audioFilePath = a.introFilePath,
                        audioFadeInSec = a.introFadeInSec,
                        audioFadeOutSec = a.introFadeOutSec,
                        audioFadeCurve = a.introFadeCurve,
                        audioGainDb = a.introGainDb,
                    )
                }
                if (m.loopEnd > m.loopStart + 0.02f) {
                    out += StudioPart(
                        id = UUID.randomUUID().toString().take(8),
                        folder = "part${out.size}",
                        type = "p",
                        count = 0,
                        pause = 0,
                        startSec = m.loopStart,
                        endSec = m.loopEnd,
                        audioMode = if (a.enabled) a.loopMode else PartAudioMode.NONE,
                        audioFilePath = a.loopFilePath,
                        audioFadeInSec = a.loopFadeInSec,
                        audioFadeOutSec = a.loopFadeOutSec,
                        audioFadeCurve = a.loopFadeCurve,
                        audioGainDb = a.loopGainDb,
                    )
                }
                if (m.outroEnd > m.loopEnd + 0.02f) {
                    out += StudioPart(
                        id = UUID.randomUUID().toString().take(8),
                        folder = "part${out.size}",
                        type = "c",
                        count = 1,
                        pause = 0,
                        startSec = m.loopEnd,
                        endSec = m.outroEnd,
                        audioMode = if (a.enabled) a.outroMode else PartAudioMode.NONE,
                        audioFilePath = a.outroFilePath,
                        audioFadeInSec = a.outroFadeInSec,
                        audioFadeOutSec = a.outroFadeOutSec,
                        audioFadeCurve = a.outroFadeCurve,
                        audioGainDb = a.outroGainDb,
                    )
                }
                if (out.isEmpty()) {
                    out += StudioPart(
                        id = UUID.randomUUID().toString().take(8),
                        folder = "part0",
                        type = "p",
                        count = 0,
                        pause = 0,
                        startSec = 0f,
                        endSec = total,
                        audioMode = if (a.enabled) a.loopMode else PartAudioMode.NONE,
                        audioFilePath = a.loopFilePath,
                        audioFadeInSec = a.loopFadeInSec,
                        audioFadeOutSec = a.loopFadeOutSec,
                        audioFadeCurve = a.loopFadeCurve,
                        audioGainDb = a.loopGainDb,
                    )
                }
                out
            } else {
                current.parts
            }
            current.copy(advancedPartsEnabled = enabled, parts = seeded)
        }
    }

    fun addPart() {
        val total = _uiState.value.project.totalDurationSec.coerceAtLeast(1f)
        mutateProject { current ->
            val nextIdx = current.parts.size
            val part = StudioPart(
                id = UUID.randomUUID().toString().take(8),
                folder = "part$nextIdx",
                type = "p",
                count = 1,
                pause = 0,
                startSec = 0f,
                endSec = total,
            )
            current.copy(parts = current.parts + part)
        }
    }

    fun duplicatePart(index: Int) {
        val list = _uiState.value.project.parts
        if (index !in list.indices) return
        mutateProject { current ->
            val copy = current.parts[index].copy(id = UUID.randomUUID().toString().take(8))
            val mutable = current.parts.toMutableList()
            mutable.add(index + 1, copy)
            current.copy(parts = mutable.mapIndexed { idx, p -> p.copy(folder = "part$idx") })
        }
    }

    fun updatePart(updated: StudioPart, recordUndo: Boolean = true) {
        mutateProject(recordUndo = recordUndo) { current ->
            current.copy(parts = current.parts.map { if (it.id == updated.id) updated else it })
        }
    }

    fun removePart(id: String) {
        mutateProject { current ->
            val filtered = current.parts.filterNot { it.id == id }
                .mapIndexed { idx, part -> part.copy(folder = "part$idx") }
            current.copy(parts = filtered)
        }
    }

    fun movePart(index: Int, delta: Int) {
        val list = _uiState.value.project.parts
        val target = index + delta
        if (index !in list.indices || target !in list.indices) return
        mutateProject { current ->
            val mutable = current.parts.toMutableList()
            val item = mutable.removeAt(index)
            mutable.add(target, item)
            current.copy(parts = mutable.mapIndexed { idx, p -> p.copy(folder = "part$idx") })
        }
    }

    fun splitPartAtPlayhead() {
        val state = _uiState.value
        val t = state.playheadSec
        val current = state.project
        if (!current.advancedPartsEnabled || current.parts.isEmpty()) return
        val idx = current.parts.indexOfFirst { t > it.startSec + 0.08f && t < it.endSec - 0.08f }
        if (idx < 0) {
            _uiState.update { it.copy(statusMessage = str(R.string.msg_split_unavailable)) }
            return
        }
        mutateProject { proj ->
            val target = proj.parts[idx]
            val firstHalf = target.copy(
                endSec = t,
                count = if (target.count == 0) 1 else target.count,
            )
            val secondHalf = target.copy(
                id = UUID.randomUUID().toString().take(8),
                startSec = t,
                endSec = target.endSec,
            )
            val mutable = proj.parts.toMutableList()
            mutable[idx] = firstHalf
            mutable.add(idx + 1, secondHalf)
            proj.copy(parts = mutable.mapIndexed { i, p -> p.copy(folder = "part$i") })
        }
    }

    fun attachPartAudioUri(partId: String, uri: Uri) {
        viewModelScope.launch {
            val projectId = _uiState.value.project.projectId.ifBlank { UUID.randomUUID().toString().take(12) }
            val dir = File(getApplication<Application>().filesDir, "studio_media/$projectId").apply { mkdirs() }
            val name = resolveDisplayName(uri) ?: "audio.wav"
            val dest = File(dir, "audio_part_${partId}_${System.currentTimeMillis()}_${name.replace(Regex("[^A-Za-z0-9._-]"), "_")}")
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
                        dest.outputStream().buffered().use { output -> input.copyTo(output) }
                    } ?: error("Cannot read audio")
                }.isSuccess
            }
            if (!ok) {
                dest.delete()
                return@launch
            }
            mutateProject { current ->
                current.copy(
                    parts = current.parts.map { part ->
                        if (part.id == partId) {
                            part.copy(audioMode = PartAudioMode.FILE, audioFilePath = dest.absolutePath)
                        } else {
                            part
                        }
                    }
                )
            }
            _uiState.update { it.copy(statusMessage = str(R.string.msg_audio_attached, name)) }
        }
    }

    fun selectLayer(id: String?) {
        _uiState.update { it.copy(selectedLayerId = id) }
    }

    fun addTextLayer(text: String) {
        val total = _uiState.value.project.totalDurationSec.coerceAtLeast(3f)
        val fallbackLabel = str(R.string.layer_default_text_label)
        val layer = CompositionLayer(
            id = UUID.randomUUID().toString().take(8),
            kind = CompositionLayerKind.TEXT,
            label = text.ifBlank { fallbackLabel }.take(20),
            text = text.ifBlank { "BAS" },
            startSec = 0f,
            endSec = total,
        )
        mutateProject { it.copy(layers = it.layers + layer) }
        _uiState.update { it.copy(selectedLayerId = layer.id) }
    }

    fun addImageLayerFromUri(uri: Uri) {
        viewModelScope.launch {
            val projectId = _uiState.value.project.projectId.ifBlank { UUID.randomUUID().toString().take(12) }
            val dir = File(getApplication<Application>().filesDir, "studio_media/$projectId").apply { mkdirs() }
            val name = resolveDisplayName(uri) ?: "overlay.png"
            val dest = File(dir, "layer_${System.currentTimeMillis()}_${name.replace(Regex("[^A-Za-z0-9._-]"), "_")}")
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
                        dest.outputStream().buffered().use { output -> input.copyTo(output) }
                    } ?: error("Cannot read image")
                }.isSuccess
            }
            if (!ok) {
                dest.delete()
                return@launch
            }
            val total = _uiState.value.project.totalDurationSec.coerceAtLeast(3f)
            val layer = CompositionLayer(
                id = UUID.randomUUID().toString().take(8),
                kind = CompositionLayerKind.IMAGE,
                label = name.substringBeforeLast('.').take(20),
                imagePath = dest.absolutePath,
                startSec = 0f,
                endSec = total,
            )
            mutateProject { it.copy(layers = it.layers + layer) }
            _uiState.update { it.copy(selectedLayerId = layer.id) }
        }
    }

    fun updateLayer(updated: CompositionLayer, recordUndo: Boolean = true) {
        mutateProject(recordUndo = recordUndo) { current ->
            current.copy(layers = current.layers.map { if (it.id == updated.id) updated else it })
        }
    }

    fun updateLayerTransform(
        layerId: String,
        scale: Float? = null,
        rotationDeg: Float? = null,
        opacity: Float? = null,
        xFraction: Float? = null,
        yFraction: Float? = null,
        recordUndo: Boolean = false,
    ) {
        val t = _uiState.value.playheadSec
        mutateProject(recordUndo = recordUndo) { current ->
            val layers = current.layers.map { layer ->
                if (layer.id != layerId) return@map layer
                if (layer.keyframes.isEmpty()) {
                    layer.copy(
                        xFraction = (xFraction ?: layer.xFraction).coerceIn(0f, 1f),
                        yFraction = (yFraction ?: layer.yFraction).coerceIn(0f, 1f),
                        scale = (scale ?: layer.scale).coerceIn(0.2f, 5f),
                        rotationDeg = (rotationDeg ?: layer.rotationDeg).coerceIn(-360f, 360f),
                        opacity = (opacity ?: layer.opacity).coerceIn(0f, 1f),
                    )
                } else {
                    val eval = layer.evaluateAt(t)
                    val existingIdx = layer.keyframes.indexOfFirst { abs(it.timeSec - t) <= 0.12f }
                    val existingEasing = if (existingIdx >= 0) layer.keyframes[existingIdx].easing else KeyframeEasing.EASE_IN_OUT
                    val nx = (xFraction ?: eval.xFraction).coerceIn(0f, 1f)
                    val ny = (yFraction ?: eval.yFraction).coerceIn(0f, 1f)
                    val ns = (scale ?: eval.scale).coerceIn(0.2f, 5f)
                    val nr = (rotationDeg ?: eval.rotationDeg).coerceIn(-360f, 360f)
                    val no = (opacity ?: eval.opacity).coerceIn(0f, 1f)
                    val newKf = LayerKeyframe(
                        timeSec = if (existingIdx >= 0) layer.keyframes[existingIdx].timeSec else t,
                        xFraction = nx,
                        yFraction = ny,
                        scale = ns,
                        rotationDeg = nr,
                        opacity = no,
                        easing = existingEasing,
                    )
                    val filtered = layer.keyframes.filterNot { abs(it.timeSec - t) <= 0.12f }
                    layer.copy(
                        xFraction = nx,
                        yFraction = ny,
                        scale = ns,
                        rotationDeg = nr,
                        opacity = no,
                        keyframes = (filtered + newKf).sortedBy { it.timeSec },
                    )
                }
            }
            current.copy(layers = layers)
        }
    }

    fun moveLayer(layerId: String, delta: Int) {
        val list = _uiState.value.project.layers
        val index = list.indexOfFirst { it.id == layerId }
        val target = index + delta
        if (index !in list.indices || target !in list.indices) return
        mutateProject { current ->
            val mutable = current.layers.toMutableList()
            val item = mutable.removeAt(index)
            mutable.add(target, item)
            current.copy(layers = mutable)
        }
    }

    fun upsertKeyframeAtPlayhead(layerId: String, easing: KeyframeEasing = KeyframeEasing.EASE_IN_OUT) {
        val t = _uiState.value.playheadSec
        mutateProject { current ->
            val layers = current.layers.map { layer ->
                if (layer.id != layerId) return@map layer
                val eval = layer.evaluateAt(t)
                val newKf = LayerKeyframe(
                    timeSec = t,
                    xFraction = if (layer.keyframes.isEmpty()) layer.xFraction else eval.xFraction,
                    yFraction = if (layer.keyframes.isEmpty()) layer.yFraction else eval.yFraction,
                    scale = if (layer.keyframes.isEmpty()) layer.scale else eval.scale,
                    rotationDeg = if (layer.keyframes.isEmpty()) layer.rotationDeg else eval.rotationDeg,
                    opacity = if (layer.keyframes.isEmpty()) layer.opacity else eval.opacity,
                    easing = easing,
                )
                val filtered = layer.keyframes.filterNot { abs(it.timeSec - t) <= 0.12f }
                layer.copy(
                    xFraction = newKf.xFraction,
                    yFraction = newKf.yFraction,
                    scale = newKf.scale,
                    rotationDeg = newKf.rotationDeg,
                    opacity = newKf.opacity,
                    keyframes = (filtered + newKf).sortedBy { it.timeSec },
                )
            }
            current.copy(layers = layers)
        }
    }

    fun setKeyframeEasingAtPlayhead(layerId: String, easing: KeyframeEasing) {
        val t = _uiState.value.playheadSec
        mutateProject { current ->
            val layers = current.layers.map { layer ->
                if (layer.id != layerId) return@map layer
                val idx = layer.keyframes.indexOfFirst { abs(it.timeSec - t) <= 0.12f }
                if (idx >= 0) {
                    val mutable = layer.keyframes.toMutableList()
                    mutable[idx] = mutable[idx].copy(easing = easing)
                    layer.copy(keyframes = mutable)
                } else {
                    val eval = layer.evaluateAt(t)
                    val newKf = LayerKeyframe(
                        timeSec = t,
                        xFraction = eval.xFraction,
                        yFraction = eval.yFraction,
                        scale = eval.scale,
                        rotationDeg = eval.rotationDeg,
                        opacity = eval.opacity,
                        easing = easing,
                    )
                    layer.copy(keyframes = (layer.keyframes + newKf).sortedBy { it.timeSec })
                }
            }
            current.copy(layers = layers)
        }
    }

    fun removeKeyframeNearPlayhead(layerId: String) {
        val t = _uiState.value.playheadSec
        mutateProject { current ->
            val layers = current.layers.map { layer ->
                if (layer.id != layerId) return@map layer
                layer.copy(keyframes = layer.keyframes.filterNot { abs(it.timeSec - t) <= 0.12f })
            }
            current.copy(layers = layers)
        }
    }

    fun clearLayerKeyframes(layerId: String) {
        mutateProject { current ->
            val layers = current.layers.map { layer ->
                if (layer.id != layerId) return@map layer
                layer.copy(keyframes = emptyList())
            }
            current.copy(layers = layers)
        }
    }

    fun seekToAdjacentKeyframe(layerId: String, next: Boolean) {
        val layer = _uiState.value.project.layers.firstOrNull { it.id == layerId } ?: return
        val sorted = layer.keyframes.sortedBy { it.timeSec }
        if (sorted.isEmpty()) return
        val t = _uiState.value.playheadSec
        val target = if (next) {
            sorted.firstOrNull { it.timeSec > t + 0.05f } ?: sorted.first()
        } else {
            sorted.lastOrNull { it.timeSec < t - 0.05f } ?: sorted.last()
        }
        seekTo(target.timeSec)
    }

    fun removeLayer(id: String) {
        mutateProject { current ->
            current.copy(layers = current.layers.filterNot { it.id == id })
        }
        if (_uiState.value.selectedLayerId == id) {
            _uiState.update { it.copy(selectedLayerId = null) }
        }
    }

    fun dragPreview(dxFraction: Float, dyFraction: Float) {
        val selectedId = _uiState.value.selectedLayerId
        if (selectedId != null) {
            val layer = _uiState.value.project.layers.firstOrNull { it.id == selectedId }
            if (layer != null) {
                val base = layer.evaluateAt(_uiState.value.playheadSec)
                updateLayerTransform(
                    layerId = selectedId,
                    xFraction = (base.xFraction + dxFraction).coerceIn(0f, 1f),
                    yFraction = (base.yFraction + dyFraction).coerceIn(0f, 1f),
                    recordUndo = false,
                )
                return
            }
        }
        updateOutput(recordUndo = false) { out ->
            out.copy(
                focusX = (out.focusX - dxFraction).coerceIn(0f, 1f),
                focusY = (out.focusY - dyFraction).coerceIn(0f, 1f),
            )
        }
    }

    fun resetFocus() {
        updateOutput { it.copy(focusX = 0.5f, focusY = 0.5f) }
    }

    fun setAudioEnabled(enabled: Boolean) {
        mutateProject { it.copy(audio = it.audio.copy(enabled = enabled)) }
    }

    fun setSectionAudioMode(section: AudioSection, mode: PartAudioMode) {
        mutateProject { current ->
            val a = current.audio
            val updated = when (section) {
                AudioSection.INTRO -> a.copy(introMode = mode)
                AudioSection.LOOP -> a.copy(loopMode = mode)
                AudioSection.OUTRO -> a.copy(outroMode = mode)
            }
            current.copy(audio = updated)
        }
    }

    fun setSectionAudioFade(
        section: AudioSection,
        fadeInSec: Float? = null,
        fadeOutSec: Float? = null,
        recordUndo: Boolean = false,
    ) {
        mutateProject(recordUndo = recordUndo) { current ->
            val a = current.audio
            val updated = when (section) {
                AudioSection.INTRO -> a.copy(
                    introFadeInSec = (fadeInSec ?: a.introFadeInSec).coerceIn(0f, 3f),
                    introFadeOutSec = (fadeOutSec ?: a.introFadeOutSec).coerceIn(0f, 3f),
                )
                AudioSection.LOOP -> a.copy(
                    loopFadeInSec = (fadeInSec ?: a.loopFadeInSec).coerceIn(0f, 3f),
                    loopFadeOutSec = (fadeOutSec ?: a.loopFadeOutSec).coerceIn(0f, 3f),
                )
                AudioSection.OUTRO -> a.copy(
                    outroFadeInSec = (fadeInSec ?: a.outroFadeInSec).coerceIn(0f, 3f),
                    outroFadeOutSec = (fadeOutSec ?: a.outroFadeOutSec).coerceIn(0f, 3f),
                )
            }
            current.copy(audio = updated)
        }
    }

    fun setSectionAudioFadeCurve(section: AudioSection, curve: AudioFadeCurve) {
        mutateProject { current ->
            val a = current.audio
            val updated = when (section) {
                AudioSection.INTRO -> a.copy(introFadeCurve = curve)
                AudioSection.LOOP -> a.copy(loopFadeCurve = curve)
                AudioSection.OUTRO -> a.copy(outroFadeCurve = curve)
            }
            current.copy(audio = updated)
        }
    }

    fun setSectionAudioGain(section: AudioSection, gainDb: Float, recordUndo: Boolean = false) {
        val clamped = gainDb.coerceIn(-24f, 12f)
        mutateProject(recordUndo = recordUndo) { current ->
            val a = current.audio
            val updated = when (section) {
                AudioSection.INTRO -> a.copy(introGainDb = clamped)
                AudioSection.LOOP -> a.copy(loopGainDb = clamped)
                AudioSection.OUTRO -> a.copy(outroGainDb = clamped)
            }
            current.copy(audio = updated)
        }
    }

    fun resetSectionAudio(section: AudioSection) {
        mutateProject { current ->
            val a = current.audio
            val updated = when (section) {
                AudioSection.INTRO -> a.copy(introFadeInSec = 0f, introFadeOutSec = 0f, introFadeCurve = AudioFadeCurve.LINEAR, introGainDb = 0f)
                AudioSection.LOOP -> a.copy(loopFadeInSec = 0f, loopFadeOutSec = 0f, loopFadeCurve = AudioFadeCurve.LINEAR, loopGainDb = 0f)
                AudioSection.OUTRO -> a.copy(outroFadeInSec = 0f, outroFadeOutSec = 0f, outroFadeCurve = AudioFadeCurve.LINEAR, outroGainDb = 0f)
            }
            current.copy(audio = updated)
        }
    }

    fun attachSectionAudioUri(section: AudioSection, uri: Uri) {
        viewModelScope.launch {
            val projectId = _uiState.value.project.projectId.ifBlank { UUID.randomUUID().toString().take(12) }
            val dir = File(getApplication<Application>().filesDir, "studio_media/$projectId").apply { mkdirs() }
            val name = resolveDisplayName(uri) ?: "audio.wav"
            val dest = File(dir, "audio_${section.name.lowercase()}_${System.currentTimeMillis()}_${name.replace(Regex("[^A-Za-z0-9._-]"), "_")}")
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
                        dest.outputStream().buffered().use { output -> input.copyTo(output) }
                    } ?: error("Cannot read audio")
                }.isSuccess
            }
            if (!ok) {
                dest.delete()
                return@launch
            }
            mutateProject { current ->
                val a = current.audio
                val updated = when (section) {
                    AudioSection.INTRO -> a.copy(enabled = true, introMode = PartAudioMode.FILE, introFilePath = dest.absolutePath)
                    AudioSection.LOOP -> a.copy(enabled = true, loopMode = PartAudioMode.FILE, loopFilePath = dest.absolutePath)
                    AudioSection.OUTRO -> a.copy(enabled = true, outroMode = PartAudioMode.FILE, outroFilePath = dest.absolutePath)
                }
                current.copy(audio = updated)
            }
            _uiState.update { it.copy(statusMessage = str(R.string.msg_audio_attached, name)) }
        }
    }

    fun updateOutput(recordUndo: Boolean = true, transform: (StudioOutputConfig) -> StudioOutputConfig) {
        mutateProject(recordUndo = recordUndo) { current ->
            val nextOut = transform(current.output)
            val syncedName = if (nextOut.name != current.output.name && nextOut.name.isNotBlank()) {
                nextOut.name
            } else {
                current.projectName
            }
            current.copy(projectName = syncedName, output = nextOut)
        }
        val active = resolveActiveSourceSlice(_uiState.value.project.sources, _uiState.value.playheadSec)
        if (active != null && active.source.type != SourceMediaType.VIDEO) {
            scheduleFallbackRender(_uiState.value.playheadSec)
        }
    }

    fun fixOddDimensions() {
        updateOutput { out ->
            out.copy(
                width = ((out.width / 2) * 2).coerceAtLeast(64),
                height = ((out.height / 2) * 2).coerceAtLeast(64),
            )
        }
    }

    fun applyOptimizationPlan() {
        val plan = _uiState.value.optimizationPlan ?: return
        updateOutput { plan.optimizedOutput }
        _uiState.update { it.copy(statusMessage = str(R.string.msg_optimizer_applied, plan.savingsPercent)) }
    }

    fun applyCustomProfile(profile: CustomExportProfile) {
        updateOutput { out ->
            out.copy(
                width = profile.width,
                height = profile.height,
                fps = profile.fps,
                format = profile.format,
                jpegQuality = profile.jpegQuality,
                framingMode = profile.framingMode,
            )
        }
        _uiState.update { it.copy(statusMessage = str(R.string.msg_profile_applied, profile.name)) }
    }

    fun resolveSimulationParts(): List<StudioPart> = exporter.resolveBuildParts(_uiState.value.project)

    fun undo() {
        val prev = undoStack.removeLastOrNull() ?: return
        redoStack.addLast(_uiState.value.project)
        applySnapshotWithoutPush(prev)
        scheduleAutosave(prev)
        rebuildFilmstripAndPreview()
    }

    fun redo() {
        val next = redoStack.removeLastOrNull() ?: return
        undoStack.addLast(_uiState.value.project)
        applySnapshotWithoutPush(next)
        scheduleAutosave(next)
        rebuildFilmstripAndPreview()
    }

    fun saveBasProjectToUri(uri: Uri) {
        if (_uiState.value.busy) return
        viewModelScope.launch {
            _uiState.update { it.copy(busy = true) }
            val tmp = File(getApplication<Application>().cacheDir, "exports/project_${System.currentTimeMillis()}.basproject")
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    BasProjectContainer.save(_uiState.value.project, tmp)
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                        tmp.inputStream().use { it.copyTo(out) }
                    } ?: error(str(R.string.msg_export_failed))
                }
            }
            tmp.delete()
            _uiState.update {
                it.copy(
                    busy = false,
                    statusMessage = if (result.isSuccess) str(R.string.msg_project_saved) else result.exceptionOrNull()?.message,
                )
            }
        }
    }

    fun openBasProjectFromUri(uri: Uri) {
        if (_uiState.value.busy) return
        viewModelScope.launch {
            stopPlayback()
            previewSession.close()
            _uiState.update { it.copy(busy = true) }
            val tmp = File(getApplication<Application>().cacheDir, "imports/open_${System.currentTimeMillis()}.basproject")
            tmp.parentFile?.mkdirs()
            val opened = withContext(Dispatchers.IO) {
                runCatching {
                    getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
                        tmp.outputStream().buffered().use { output -> input.copyTo(output) }
                    } ?: error(str(R.string.msg_project_invalid))
                    val extractDir = File(getApplication<Application>().filesDir, "studio_media/restored_${System.currentTimeMillis()}")
                    BasProjectContainer.open(tmp, extractDir).getOrThrow()
                }
            }
            tmp.delete()
            if (opened.isFailure) {
                _uiState.update {
                    it.copy(busy = false, statusMessage = opened.exceptionOrNull()?.message ?: str(R.string.msg_project_invalid))
                }
                return@launch
            }
            undoStack.clear()
            redoStack.clear()
            applySnapshotWithoutPush(opened.getOrThrow())
            _uiState.update { it.copy(busy = false, statusMessage = str(R.string.msg_project_loaded)) }
            rebuildFilmstripAndPreview()
        }
    }

    fun openRecentProject(entity: SavedProjectEntity) {
        if (_uiState.value.busy) return
        viewModelScope.launch {
            stopPlayback()
            previewSession.close()
            _uiState.update { it.copy(busy = true) }
            val decoded = withContext(Dispatchers.IO) {
                projectRepository.decodeSnapshot(entity)
            }
            if (decoded == null) {
                _uiState.update { it.copy(busy = false, statusMessage = str(R.string.msg_project_invalid)) }
                return@launch
            }
            val missingMedia = withContext(Dispatchers.IO) {
                decoded.sources.any { !File(it.filePath).isFile }
            }
            undoStack.clear()
            redoStack.clear()
            applySnapshotWithoutPush(decoded)
            _uiState.update {
                it.copy(
                    busy = false,
                    statusMessage = if (missingMedia) str(R.string.msg_project_missing_media) else null,
                )
            }
            rebuildFilmstripAndPreview()
        }
    }

    fun deleteRecentProject(id: String) {
        viewModelScope.launch {
            projectRepository.deleteProject(id)
            withContext(Dispatchers.IO) {
                runCatching {
                    File(getApplication<Application>().filesDir, "studio_media/$id").deleteRecursively()
                }
            }
        }
    }

    fun exportBootAnimationToUri(destUri: Uri, asFlashableModule: Boolean) {
        if (_uiState.value.busy) return
        viewModelScope.launch {
            stopPlayback()
            _uiState.update { it.copy(busy = true, exportProgress = ExportProgress(0f, 0, 1)) }
            val proj = _uiState.value.project
            val tempZip = File(getApplication<Application>().cacheDir, "exports/build_${System.currentTimeMillis()}.zip")
            val built = exporter.exportBootAnimation(proj, tempZip, fredokaTypeface) { prog ->
                _uiState.update { it.copy(exportProgress = prog) }
            }
            if (built.isFailure) {
                tempZip.delete()
                _uiState.update {
                    it.copy(
                        busy = false,
                        exportProgress = null,
                        statusMessage = built.exceptionOrNull()?.message ?: str(R.string.msg_export_failed),
                    )
                }
                return@launch
            }

            val hasAudio = exporter.resolveBuildParts(proj).any { it.audioMode != PartAudioMode.NONE }
            val finalFileResult = if (asFlashableModule) {
                val modFile = File(getApplication<Application>().cacheDir, "exports/module_${System.currentTimeMillis()}.zip")
                withContext(Dispatchers.IO) {
                    runCatching {
                        StandaloneModuleBuilder.buildFlashableModuleZip(
                            bootAnimationZip = tempZip,
                            animationName = proj.output.name,
                            hasAudio = hasAudio,
                            outputModuleZip = modFile,
                        )
                    }
                }
            } else {
                Result.success(tempZip)
            }

            if (finalFileResult.isFailure) {
                tempZip.delete()
                _uiState.update {
                    it.copy(
                        busy = false,
                        exportProgress = null,
                        statusMessage = finalFileResult.exceptionOrNull()?.message ?: str(R.string.msg_export_failed),
                    )
                }
                return@launch
            }

            val finalFile = finalFileResult.getOrThrow()
            val saved = withContext(Dispatchers.IO) {
                runCatching {
                    getApplication<Application>().contentResolver.openOutputStream(destUri)?.use { out ->
                        finalFile.inputStream().use { it.copyTo(out) }
                    } ?: error(str(R.string.msg_export_failed))
                }
            }
            tempZip.delete()
            if (finalFile != tempZip) finalFile.delete()

            _uiState.update {
                it.copy(
                    busy = false,
                    exportProgress = null,
                    statusMessage = if (saved.isSuccess) {
                        str(if (asFlashableModule) R.string.msg_module_exported else R.string.msg_zip_exported)
                    } else {
                        saved.exceptionOrNull()?.message
                    },
                )
            }
        }
    }

    fun exportMp4VideoToUri(destUri: Uri) {
        if (_uiState.value.busy) return
        viewModelScope.launch {
            stopPlayback()
            _uiState.update { it.copy(busy = true, exportProgress = ExportProgress(0f, 0, 1)) }
            val proj = _uiState.value.project
            val tempMp4 = File(getApplication<Application>().cacheDir, "exports/video_${System.currentTimeMillis()}.mp4")
            val built = mp4Exporter.exportMp4Video(proj, tempMp4, fredokaTypeface) { prog ->
                _uiState.update { it.copy(exportProgress = prog) }
            }
            if (built.isFailure) {
                tempMp4.delete()
                _uiState.update {
                    it.copy(
                        busy = false,
                        exportProgress = null,
                        statusMessage = built.exceptionOrNull()?.message ?: str(R.string.msg_export_failed),
                    )
                }
                return@launch
            }
            val saved = withContext(Dispatchers.IO) {
                runCatching {
                    getApplication<Application>().contentResolver.openOutputStream(destUri)?.use { out ->
                        tempMp4.inputStream().use { it.copyTo(out) }
                    } ?: error(str(R.string.msg_export_failed))
                }
            }
            tempMp4.delete()
            _uiState.update {
                it.copy(
                    busy = false,
                    exportProgress = null,
                    statusMessage = if (saved.isSuccess) str(R.string.msg_video_exported) else saved.exceptionOrNull()?.message,
                )
            }
        }
    }

    fun buildAndDeliver(onBuilt: (File, String) -> Unit) {
        if (_uiState.value.busy) return
        viewModelScope.launch {
            stopPlayback()
            _uiState.update { it.copy(busy = true, exportProgress = ExportProgress(0f, 0, 1)) }
            val proj = _uiState.value.project
            val outZip = File(getApplication<Application>().cacheDir, "exports/direct_${System.currentTimeMillis()}.zip")
            val built = exporter.exportBootAnimation(proj, outZip, fredokaTypeface) { prog ->
                _uiState.update { it.copy(exportProgress = prog) }
            }
            _uiState.update { it.copy(busy = false, exportProgress = null) }
            if (built.isSuccess) {
                onBuilt(outZip, proj.output.name.ifBlank { proj.projectName })
            } else {
                outZip.delete()
                _uiState.update { it.copy(statusMessage = built.exceptionOrNull()?.message ?: str(R.string.msg_export_failed)) }
            }
        }
    }

    private fun mutateProject(recordUndo: Boolean = true, transform: (StudioProjectSnapshot) -> StudioProjectSnapshot) {
        val current = _uiState.value.project
        val next = transform(current)
        if (next == current) return
        if (recordUndo) {
            if (undoStack.size >= 25) undoStack.removeFirst()
            undoStack.addLast(current)
            redoStack.clear()
        }
        applySnapshotWithoutPush(next)
        scheduleAutosave(next)
    }

    private fun scheduleAutosave(snapshot: StudioProjectSnapshot) {
        autosaveJob?.cancel()
        autosaveJob = viewModelScope.launch {
            delay(450L)
            projectRepository.autosave(snapshot)
        }
    }

    private fun applySnapshotWithoutPush(snapshot: StudioProjectSnapshot) {
        val estimate = CompatibilityAnalyzer.analyze(snapshot, deviceResolutionHint, qmgHint)
        val plan = ExportOptimizer.suggest(snapshot, deviceResolutionHint, qmgHint)
        val total = snapshot.totalDurationSec.coerceAtLeast(0f)
        _uiState.update { state ->
            val validSelected = state.selectedLayerId?.takeIf { id -> snapshot.layers.any { it.id == id } }
            state.copy(
                project = snapshot,
                playheadSec = state.playheadSec.coerceIn(0f, total),
                selectedLayerId = validSelected,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty(),
                estimate = estimate,
                optimizationPlan = plan,
            )
        }
    }

    private fun recomputeEstimate() {
        _uiState.update {
            it.copy(
                estimate = CompatibilityAnalyzer.analyze(it.project, deviceResolutionHint, qmgHint),
                optimizationPlan = ExportOptimizer.suggest(it.project, deviceResolutionHint, qmgHint),
            )
        }
    }

    private fun rebuildFilmstripAndPreview() {
        filmstripJob?.cancel()
        val sources = _uiState.value.project.sources
        if (sources.isEmpty()) {
            _uiState.update { it.copy(filmstrip = emptyList(), fallbackBitmap = null) }
            return
        }
        filmstripJob = viewModelScope.launch {
            val strip = withContext(Dispatchers.IO) { frameProvider.extractFilmstrip(sources, count = 16) }
            if (!isActive) return@launch
            _uiState.update { it.copy(filmstrip = strip) }
            val active = resolveActiveSourceSlice(sources, _uiState.value.playheadSec)
            if (active != null && active.source.type != SourceMediaType.VIDEO) {
                renderFallbackImmediate(_uiState.value.playheadSec)
            }
        }
    }

    private fun scheduleFallbackRender(timeSec: Float) {
        previewJob?.cancel()
        previewJob = viewModelScope.launch {
            delay(16L)
            renderFallbackImmediate(timeSec)
        }
    }

    private suspend fun renderFallbackImmediate(timeSec: Float) {
        val proj = _uiState.value.project
        if (proj.sources.isEmpty()) return
        val rendered = withContext(Dispatchers.IO) {
            val ratio = proj.output.width.toFloat() / proj.output.height.coerceAtLeast(1).toFloat()
            val previewH = 420
            val previewW = (previewH * ratio).toInt().coerceIn(140, 560)
            val raw = previewSession.extractMasterFrame(proj.sources, timeSec, maxDimension = 560, exact = false)
            try {
                FrameCompositor.composeFrame(
                    sourceBitmap = raw,
                    outWidth = previewW,
                    outHeight = previewH,
                    framingMode = proj.output.framingMode,
                    focusX = proj.output.focusX,
                    focusY = proj.output.focusY,
                    layers = emptyList(),
                    timeSec = timeSec,
                )
            } finally {
                raw?.recycle()
            }
        }
        _uiState.update { it.copy(fallbackBitmap = rendered) }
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
