package com.geoops.app.feature.workspace

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.geoops.app.domain.model.Filter
import com.geoops.app.domain.model.PlaybackSpeed
import com.geoops.app.domain.model.SortColumn
import com.geoops.app.domain.model.SortDirection
import com.geoops.app.domain.model.TableOptions
import com.geoops.app.domain.model.TimelineEngine
import com.geoops.app.domain.model.TimelineRange
import com.geoops.app.domain.repository.GeoOpsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@HiltViewModel
class WorkspaceViewModel @Inject constructor(
    private val repository: GeoOpsRepository,
) : ViewModel() {
    private val mutableState = MutableStateFlow(WorkspaceUiState())
    val state: StateFlow<WorkspaceUiState> = mutableState.asStateFlow()

    private var initJob: Job? = null
    private var workspaceJob: Job? = null
    private var tableJob: Job? = null
    private var searchJob: Job? = null
    private var playbackJob: Job? = null
    private var playbackBaseFilter: Filter? = null
    private var playbackRange: TimelineRange? = null

    init {
        initialize()
    }

    fun initialize() {
        initJob?.cancel()
        initJob = viewModelScope.launch {
            mutableState.update {
                it.copy(initializing = true, initializationError = null)
            }
            val result = repository.initialize()
            result.fold(
                onSuccess = { dataset ->
                    mutableState.update {
                        it.copy(initializing = false, dataset = dataset, initializationError = null)
                    }
                    refreshWorkspace()
                    refreshTable()
                },
                onFailure = { error ->
                    if (error is CancellationException) throw error
                    mutableState.update {
                        it.copy(
                            initializing = false,
                            initializationError = error.userMessage("GeoOps could not open the local dataset. Try again."),
                        )
                    }
                },
            )
        }
    }

    fun applyFilter(filter: Filter) {
        cancelPlaybackState()
        applyFilterInternal(filter)
    }

    fun clearFilters() = applyFilter(Filter.All)

    private fun applyFilterInternal(filter: Filter) {
        val reset = mutableState.value.tableOptions.copy(page = 0)
        mutableState.update {
            it.copy(filter = filter, tableOptions = reset, workspaceError = null, tableError = null)
        }
        refreshWorkspace()
        refreshTable()
    }

    fun togglePlaybackPanel() {
        if (mutableState.value.playback.open) closePlayback() else openPlayback()
    }

    fun openPlayback() {
        val dataset = mutableState.value.dataset ?: return
        val base = mutableState.value.filter
        val range = TimelineEngine.range(base, dataset) ?: return
        val initialStep = TimelineEngine.initialStep(base, range)
        playbackBaseFilter = base
        playbackRange = range
        mutableState.update {
            it.copy(
                playback = it.playback.copy(
                    open = true,
                    playing = false,
                    positionIndex = initialStep,
                    maxStep = range.maxStep,
                    rangeStart = range.start,
                    rangeEndInclusive = range.endInclusive,
                    windowDays = range.windowDays,
                ),
            )
        }
        applyPlaybackWindow(initialStep)
    }

    fun closePlayback() {
        if (!mutableState.value.playback.open) return
        val base = playbackBaseFilter ?: mutableState.value.filter
        cancelPlaybackState()
        applyFilterInternal(base)
    }

    fun togglePlayback() {
        if (!mutableState.value.playback.open) return
        if (mutableState.value.playback.playing) pausePlayback() else playPlayback()
    }

    private fun playPlayback() {
        val playback = mutableState.value.playback
        if (!playback.open || playback.maxStep <= 0) return
        if (playback.positionIndex >= playback.maxStep) {
            applyPlaybackWindow(0)
        }
        mutableState.update { it.copy(playback = it.playback.copy(playing = true)) }
        schedulePlaybackJob()
    }

    private fun schedulePlaybackJob() {
        playbackJob?.cancel()
        val speed = mutableState.value.playback.speed
        playbackJob = viewModelScope.launch {
            while (isActive) {
                delay(speed.intervalMillis)
                val playback = mutableState.value.playback
                if (!playback.open || !playback.playing) break
                if (playback.positionIndex >= playback.maxStep) {
                    mutableState.update { it.copy(playback = it.playback.copy(playing = false)) }
                    break
                }
                val next = playback.positionIndex + 1
                applyPlaybackWindow(next)
                if (next >= playback.maxStep) {
                    mutableState.update { it.copy(playback = it.playback.copy(positionIndex = next, playing = false)) }
                    break
                }
            }
        }
    }

    fun pausePlayback() {
        playbackJob?.cancel()
        playbackJob = null
        mutableState.update { it.copy(playback = it.playback.copy(playing = false)) }
    }

    fun resetPlayback() {
        if (!mutableState.value.playback.open) return
        playbackJob?.cancel()
        playbackJob = null
        mutableState.update { it.copy(playback = it.playback.copy(playing = false)) }
        applyPlaybackWindow(0)
    }

    fun seekPlayback(index: Int) {
        val playback = mutableState.value.playback
        if (!playback.open) return
        playbackJob?.cancel()
        playbackJob = null
        val clamped = index.coerceIn(0, playback.maxStep)
        mutableState.update { it.copy(playback = it.playback.copy(playing = false)) }
        applyPlaybackWindow(clamped)
    }

    fun setPlaybackSpeed(speed: PlaybackSpeed) {
        val playback = mutableState.value.playback
        if (!playback.open) return
        mutableState.update { it.copy(playback = it.playback.copy(speed = speed)) }
        if (playback.playing) schedulePlaybackJob()
    }

    private fun applyPlaybackWindow(index: Int) {
        val base = playbackBaseFilter ?: return
        val range = playbackRange ?: return
        val clamped = index.coerceIn(0, range.maxStep)
        mutableState.update { it.copy(playback = it.playback.copy(positionIndex = clamped)) }
        applyFilterInternal(TimelineEngine.windowFilter(base, range, clamped))
    }

    private fun cancelPlaybackState() {
        playbackJob?.cancel()
        playbackJob = null
        playbackBaseFilter = null
        playbackRange = null
        if (mutableState.value.playback.open || mutableState.value.playback.playing) {
            mutableState.update { it.copy(playback = it.playback.copy(open = false, playing = false)) }
        }
    }

    private fun refreshWorkspace() {
        workspaceJob?.cancel()
        val filter = mutableState.value.filter
        workspaceJob = viewModelScope.launch {
            mutableState.update { it.copy(workspaceLoading = true, workspaceError = null) }
            val result = repository.loadWorkspace(filter)
            result.fold(
                onSuccess = { snapshot ->
                    mutableState.update {
                        if (it.filter != filter) it else it.copy(
                            workspace = snapshot,
                            workspaceLoading = false,
                            workspaceError = null,
                        )
                    }
                },
                onFailure = { error ->
                    if (error is CancellationException) throw error
                    mutableState.update {
                        if (it.filter != filter) it else it.copy(
                            workspaceLoading = false,
                            workspaceError = error.userMessage("GeoOps could not update the dashboard. Try again."),
                        )
                    }
                },
            )
        }
    }

    private fun refreshTable() {
        tableJob?.cancel()
        val filter = mutableState.value.filter
        val options = mutableState.value.tableOptions
        tableJob = viewModelScope.launch {
            mutableState.update { it.copy(tableLoading = true, tableError = null) }
            val result = repository.loadActivityPage(filter, options)
            result.fold(
                onSuccess = { page ->
                    mutableState.update {
                        if (it.filter != filter || it.tableOptions != options) it else it.copy(
                            table = page,
                            tableLoading = false,
                            tableError = null,
                        )
                    }
                },
                onFailure = { error ->
                    if (error is CancellationException) throw error
                    mutableState.update {
                        if (it.filter != filter || it.tableOptions != options) it else it.copy(
                            tableLoading = false,
                            tableError = error.userMessage("GeoOps could not update records. Try again."),
                        )
                    }
                },
            )
        }
    }

    fun sortBy(column: SortColumn) {
        val options = mutableState.value.tableOptions
        val direction = if (options.sort.column == column) {
            options.sort.direction.toggled()
        } else {
            SortDirection.Asc
        }
        updateTableOptions(options.copy(page = 0, sort = options.sort.copy(column = column, direction = direction)))
    }

    fun toggleSortDirection() {
        val options = mutableState.value.tableOptions
        updateTableOptions(
            options.copy(
                page = 0,
                sort = options.sort.copy(direction = options.sort.direction.toggled()),
            ),
        )
    }

    fun requestPage(page: Int) {
        if (page < 0) return
        val options = mutableState.value.tableOptions
        if (page == options.page) return
        updateTableOptions(options.copy(page = page))
    }

    fun onSearchChange(text: String) {
        val trimmed = text.take(MAX_SEARCH_LENGTH)
        mutableState.update { it.copy(searchDraft = trimmed, tableError = null) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MS)
            commitSearch(trimmed)
        }
    }

    fun submitSearch() {
        searchJob?.cancel()
        commitSearch(mutableState.value.searchDraft)
    }

    fun clearSearch() {
        searchJob?.cancel()
        mutableState.update { it.copy(searchDraft = "") }
        val options = mutableState.value.tableOptions
        if (options.search.isNotEmpty() || options.page != 0) {
            updateTableOptions(options.copy(page = 0, search = ""))
        }
    }

    private fun commitSearch(text: String) {
        if (text == mutableState.value.tableOptions.search && mutableState.value.tableOptions.page == 0) return
        val options = mutableState.value.tableOptions
        updateTableOptions(options.copy(page = 0, search = text))
    }

    private fun updateTableOptions(options: TableOptions) {
        mutableState.update { it.copy(tableOptions = options) }
        refreshTable()
    }

    fun retryWorkspace() {
        if (mutableState.value.dataset == null) initialize() else refreshWorkspace()
    }

    fun retryTable() {
        if (mutableState.value.dataset == null) initialize() else refreshTable()
    }

    private fun Throwable.userMessage(fallback: String): String = when (this) {
        is IllegalArgumentException, is NoSuchElementException -> message?.takeIf { it.isNotBlank() } ?: fallback
        else -> fallback
    }

    companion object {
        const val MAX_SEARCH_LENGTH = 160
        const val SEARCH_DEBOUNCE_MS = 230L
    }
}
