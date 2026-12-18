package com.geoops.app.feature.workspace

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.geoops.app.domain.model.Filter
import com.geoops.app.domain.model.SortColumn
import com.geoops.app.domain.model.SortDirection
import com.geoops.app.domain.model.TableOptions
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
        val reset = mutableState.value.tableOptions.copy(page = 0)
        mutableState.update {
            it.copy(filter = filter, tableOptions = reset, workspaceError = null, tableError = null)
        }
        refreshWorkspace()
        refreshTable()
    }

    fun clearFilters() = applyFilter(Filter.All)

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
