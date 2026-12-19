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
import com.geoops.app.feature.playback.PlaybackUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalForInheritanceCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.FlowCollector
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@HiltViewModel
class WorkspaceViewModel @Inject constructor(
    private val repository: GeoOpsRepository,
) : ViewModel() {
    private val mutableDataset = MutableStateFlow(DatasetUiState())
    private val mutableFilter = MutableStateFlow(Filter.All)
    private val mutableAnalytics = MutableStateFlow(AnalyticsUiState())
    private val mutableTable = MutableStateFlow(TableContentState())
    private val mutablePlayback = MutableStateFlow(PlaybackUiState())
    private val mutableWorkspaceView = MutableStateFlow(WorkspaceContentState())

    val datasetState: StateFlow<DatasetUiState> = mutableDataset.asStateFlow()
    val filterState: StateFlow<Filter> = mutableFilter.asStateFlow()
    val analyticsState: StateFlow<AnalyticsUiState> = mutableAnalytics.asStateFlow()
    val tableState: StateFlow<TableContentState> = mutableTable.asStateFlow()
    val playbackState: StateFlow<PlaybackUiState> = mutablePlayback.asStateFlow()
    val workspaceState: StateFlow<WorkspaceContentState> = mutableWorkspaceView.asStateFlow()

    // Compatibility view over the granular flows for existing callers.
    @OptIn(ExperimentalForInheritanceCoroutinesApi::class)
    val state: StateFlow<WorkspaceUiState> = object : StateFlow<WorkspaceUiState> {
        override val value: WorkspaceUiState
            get() = snapshot()

        override val replayCache: List<WorkspaceUiState>
            get() = listOf(value)

        override suspend fun collect(collector: FlowCollector<WorkspaceUiState>): Nothing {
            combine(
                mutableDataset,
                mutableFilter,
                mutableAnalytics,
                mutableTable,
                mutablePlayback,
            ) { _, _, _, _, _ -> snapshot() }
                .distinctUntilChanged()
                .collect(collector)
            throw IllegalStateException("Workspace state flow completed")
        }
    }

    private var initJob: Job? = null
    private var workspaceJob: Job? = null
    private var tableJob: Job? = null
    private var searchJob: Job? = null
    private var playbackJob: Job? = null
    private var playbackWindowJob: Job? = null
    private var workspaceRequestId = 0L
    private var tableRequestId = 0L
    private var playbackWindowRequestId = 0L
    private var pendingPlaybackFilter: Filter? = null
    private var playbackBaseFilter: Filter? = null
    private var playbackRange: TimelineRange? = null

    init {
        initialize()
    }

    fun initialize() {
        initJob?.cancel()
        initJob = viewModelScope.launch {
            updateDataset { it.copy(initializing = true, initializationError = null) }
            val result = repository.initialize()
            result.fold(
                onSuccess = { dataset ->
                    updateDataset {
                        it.copy(initializing = false, dataset = dataset, initializationError = null)
                    }
                    refreshWorkspace()
                    refreshTable(mutableFilter.value, mutableTable.value.tableOptions.copy(page = 0))
                },
                onFailure = { error ->
                    if (error is CancellationException) throw error
                    updateDataset {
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
        playbackWindowJob?.cancel()
        playbackWindowRequestId += 1
        pendingPlaybackFilter = null
        val resetOptions = mutableTable.value.tableOptions.copy(page = 0)
        mutableFilter.value = filter
        mutableTable.update { it.copy(tableOptions = resetOptions, tableError = null) }
        mutableAnalytics.update { it.copy(error = null) }
        syncProjections()
        refreshWorkspace(filter = filter)
        refreshTable(filter = filter, options = resetOptions)
    }

    fun togglePlaybackPanel() {
        if (mutablePlayback.value.open) closePlayback() else openPlayback()
    }

    fun openPlayback() {
        val dataset = mutableDataset.value.dataset ?: return
        val base = mutableFilter.value
        val range = TimelineEngine.range(base, dataset) ?: return
        val initialStep = TimelineEngine.initialStep(base, range)
        playbackBaseFilter = base
        playbackRange = range
        updatePlayback {
            it.copy(
                open = true,
                playing = false,
                positionIndex = initialStep,
                maxStep = range.maxStep,
                rangeStart = range.start,
                rangeEndInclusive = range.endInclusive,
                windowDays = range.windowDays,
            )
        }
        applyPlaybackWindow(initialStep)
    }

    fun closePlayback() {
        if (!mutablePlayback.value.open) return
        val base = playbackBaseFilter ?: mutableFilter.value
        cancelPlaybackState()
        applyFilterInternal(base)
    }

    fun togglePlayback() {
        if (!mutablePlayback.value.open) return
        if (mutablePlayback.value.playing) pausePlayback() else playPlayback()
    }

    private fun playPlayback() {
        val playback = mutablePlayback.value
        if (!playback.open || playback.maxStep <= 0) return
        if (playback.positionIndex >= playback.maxStep) {
            applyPlaybackWindow(0)
        }
        updatePlayback { it.copy(playing = true) }
        schedulePlaybackJob()
    }

    private fun schedulePlaybackJob() {
        playbackJob?.cancel()
        val speed = mutablePlayback.value.speed
        playbackJob = viewModelScope.launch {
            while (isActive) {
                delay(speed.intervalMillis)
                val playback = mutablePlayback.value
                if (!playback.open || !playback.playing) break
                if (playback.positionIndex >= playback.maxStep) {
                    updatePlayback { it.copy(playing = false) }
                    break
                }
                val next = playback.positionIndex + 1
                applyPlaybackWindow(next)
                if (next >= playback.maxStep) {
                    updatePlayback { it.copy(positionIndex = next, playing = false) }
                    break
                }
            }
        }
    }

    fun pausePlayback() {
        playbackJob?.cancel()
        playbackJob = null
        updatePlayback { it.copy(playing = false) }
    }

    fun resetPlayback() {
        if (!mutablePlayback.value.open) return
        playbackJob?.cancel()
        playbackJob = null
        updatePlayback { it.copy(playing = false) }
        applyPlaybackWindow(0)
    }

    fun seekPlayback(index: Int) {
        val playback = mutablePlayback.value
        if (!playback.open) return
        playbackJob?.cancel()
        playbackJob = null
        val clamped = index.coerceIn(0, playback.maxStep)
        updatePlayback { it.copy(playing = false) }
        applyPlaybackWindow(clamped)
    }

    fun setPlaybackSpeed(speed: PlaybackSpeed) {
        val playback = mutablePlayback.value
        if (!playback.open) return
        updatePlayback { it.copy(speed = speed) }
        if (playback.playing) schedulePlaybackJob()
    }

    private fun applyPlaybackWindow(index: Int) {
        val base = playbackBaseFilter ?: return
        val range = playbackRange ?: return
        val clamped = index.coerceIn(0, range.maxStep)
        updatePlayback { it.copy(positionIndex = clamped) }
        refreshPlaybackWindow(TimelineEngine.windowFilter(base, range, clamped))
    }

    private fun refreshPlaybackWindow(filter: Filter) {
        playbackWindowJob?.cancel()
        workspaceJob?.cancel()
        tableJob?.cancel()
        workspaceRequestId += 1
        val requestId = ++playbackWindowRequestId
        val tableRequestAtStart = ++tableRequestId
        val options = mutableTable.value.tableOptions.copy(page = 0)
        pendingPlaybackFilter = filter
        if (mutableAnalytics.value.loading || mutableAnalytics.value.error != null) {
            updateAnalytics { it.copy(loading = false, error = null) }
        }
        if (mutableTable.value.tableLoading || mutableTable.value.tableError != null) {
            updateTable { it.copy(tableLoading = false, tableError = null) }
        }
        playbackWindowJob = viewModelScope.launch {
            val loaded = coroutineScope {
                val workspace = async { repository.loadWorkspace(filter) }
                val table = async { repository.loadActivityPage(filter, options) }
                workspace.await() to table.await()
            }
            if (requestId != playbackWindowRequestId) return@launch
            val workspaceResult = loaded.first
            val tableResult = loaded.second
            val failure = workspaceResult.exceptionOrNull() ?: tableResult.exceptionOrNull()
            if (failure != null) {
                if (failure is CancellationException) throw failure
                if (pendingPlaybackFilter == filter) pendingPlaybackFilter = null
                updateAnalytics {
                    it.copy(
                        loading = false,
                        error = failure.userMessage("GeoOps could not update the dashboard. Try again."),
                    )
                }
                return@launch
            }
            mutableFilter.value = filter
            if (pendingPlaybackFilter == filter) pendingPlaybackFilter = null
            mutableAnalytics.value = AnalyticsUiState(
                workspace = workspaceResult.getOrThrow(),
                loading = false,
                error = null,
            )
            val tableMatches = tableRequestId == tableRequestAtStart
            if (tableMatches) {
                mutableTable.update {
                    it.copy(
                        table = tableResult.getOrThrow(),
                        tableLoading = false,
                        tableError = null,
                        tableOptions = options,
                    )
                }
            }
            syncProjections()
        }
    }

    private fun cancelPlaybackState() {
        playbackJob?.cancel()
        playbackJob = null
        playbackWindowJob?.cancel()
        playbackWindowJob = null
        playbackWindowRequestId += 1
        playbackBaseFilter = null
        playbackRange = null
        pendingPlaybackFilter = null
        if (mutablePlayback.value.open || mutablePlayback.value.playing) {
            updatePlayback { it.copy(open = false, playing = false) }
        }
    }

    private fun refreshWorkspace(filter: Filter = mutableFilter.value) {
        workspaceJob?.cancel()
        val requestId = ++workspaceRequestId
        workspaceJob = viewModelScope.launch {
            updateAnalytics { it.copy(loading = true, error = null) }
            val result = repository.loadWorkspace(filter)
            if (requestId != workspaceRequestId) return@launch
            result.fold(
                onSuccess = { snapshot ->
                    if (mutableFilter.value != filter) return@fold
                    updateAnalytics {
                        it.copy(workspace = snapshot, loading = false, error = null)
                    }
                },
                onFailure = { error ->
                    if (error is CancellationException) throw error
                    if (mutableFilter.value != filter) return@fold
                    updateAnalytics {
                        it.copy(
                            loading = false,
                            error = error.userMessage("GeoOps could not update the dashboard. Try again."),
                        )
                    }
                },
            )
        }
    }

    private fun refreshTable(
        filter: Filter = activeFilter(),
        options: TableOptions = mutableTable.value.tableOptions,
    ) {
        tableJob?.cancel()
        val requestId = ++tableRequestId
        tableJob = viewModelScope.launch {
            updateTable { it.copy(tableLoading = true, tableError = null) }
            val result = repository.loadActivityPage(filter, options)
            if (requestId != tableRequestId) return@launch
            result.fold(
                onSuccess = { page ->
                    updateTable {
                        it.copy(table = page, tableLoading = false, tableError = null)
                    }
                },
                onFailure = { error ->
                    if (error is CancellationException) throw error
                    updateTable {
                        it.copy(
                            tableLoading = false,
                            tableError = error.userMessage("GeoOps could not update records. Try again."),
                        )
                    }
                },
            )
        }
    }

    private fun activeFilter(): Filter =
        if (mutablePlayback.value.open) pendingPlaybackFilter ?: mutableFilter.value else mutableFilter.value

    fun sortBy(column: SortColumn) {
        val options = mutableTable.value.tableOptions
        val direction = if (options.sort.column == column) {
            options.sort.direction.toggled()
        } else {
            SortDirection.Asc
        }
        updateTableOptions(options.copy(page = 0, sort = options.sort.copy(column = column, direction = direction)))
    }

    fun toggleSortDirection() {
        val options = mutableTable.value.tableOptions
        updateTableOptions(
            options.copy(
                page = 0,
                sort = options.sort.copy(direction = options.sort.direction.toggled()),
            ),
        )
    }

    fun requestPage(page: Int) {
        if (page < 0) return
        val options = mutableTable.value.tableOptions
        if (page == options.page) return
        updateTableOptions(options.copy(page = page))
    }

    fun onSearchChange(text: String) {
        val trimmed = text.take(MAX_SEARCH_LENGTH)
        updateTable { it.copy(searchDraft = trimmed, tableError = null) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(SEARCH_DEBOUNCE_MS)
            commitSearch(trimmed)
        }
    }

    fun submitSearch() {
        searchJob?.cancel()
        commitSearch(mutableTable.value.searchDraft)
    }

    fun clearSearch() {
        searchJob?.cancel()
        updateTable { it.copy(searchDraft = "") }
        val options = mutableTable.value.tableOptions
        if (options.search.isNotEmpty() || options.page != 0) {
            updateTableOptions(options.copy(page = 0, search = ""))
        }
    }

    private fun commitSearch(text: String) {
        val options = mutableTable.value.tableOptions
        if (text == options.search && options.page == 0) return
        updateTableOptions(options.copy(page = 0, search = text))
    }

    private fun updateTableOptions(options: TableOptions) {
        updateTable { it.copy(tableOptions = options) }
        refreshTable(activeFilter(), options)
    }

    fun retryWorkspace() {
        if (mutableDataset.value.dataset == null) initialize() else refreshWorkspace(mutableFilter.value)
    }

    fun retryTable() {
        if (mutableDataset.value.dataset == null) {
            initialize()
        } else {
            refreshTable(activeFilter(), mutableTable.value.tableOptions)
        }
    }

    private fun updateDataset(transform: (DatasetUiState) -> DatasetUiState) {
        mutableDataset.update(transform)
        syncProjections()
    }

    private fun updateAnalytics(transform: (AnalyticsUiState) -> AnalyticsUiState) {
        mutableAnalytics.update(transform)
        syncProjections()
    }

    private fun updateTable(transform: (TableContentState) -> TableContentState) {
        mutableTable.update(transform)
        syncProjections()
    }

    private fun updatePlayback(transform: (PlaybackUiState) -> PlaybackUiState) {
        mutablePlayback.update(transform)
        syncProjections()
    }

    private fun syncProjections() {
        val dataset = mutableDataset.value
        val analytics = mutableAnalytics.value
        mutableWorkspaceView.value = WorkspaceContentState(
            initializing = dataset.initializing,
            initializationError = dataset.initializationError,
            dataset = dataset.dataset,
            filter = mutableFilter.value,
            workspace = analytics.workspace,
            workspaceLoading = analytics.loading,
            workspaceError = analytics.error,
        )
    }

    private fun snapshot(): WorkspaceUiState {
        val dataset = mutableDataset.value
        val analytics = mutableAnalytics.value
        val table = mutableTable.value
        return WorkspaceUiState(
            initializing = dataset.initializing,
            initializationError = dataset.initializationError,
            dataset = dataset.dataset,
            filter = mutableFilter.value,
            workspace = analytics.workspace,
            workspaceLoading = analytics.loading,
            workspaceError = analytics.error,
            table = table.table,
            tableLoading = table.tableLoading,
            tableError = table.tableError,
            tableOptions = table.tableOptions,
            searchDraft = table.searchDraft,
            playback = mutablePlayback.value,
        )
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
