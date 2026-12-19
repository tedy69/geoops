package com.geoops.app.feature.workspace

import com.geoops.app.domain.model.ActivityPage
import com.geoops.app.domain.model.DatasetInfo
import com.geoops.app.domain.model.Filter
import com.geoops.app.domain.model.TableOptions
import com.geoops.app.domain.model.WorkspaceSnapshot
import com.geoops.app.feature.playback.PlaybackUiState

data class DatasetUiState(
    val initializing: Boolean = true,
    val initializationError: String? = null,
    val dataset: DatasetInfo? = null,
)

data class AnalyticsUiState(
    val workspace: WorkspaceSnapshot? = null,
    val loading: Boolean = false,
    val error: String? = null,
)

data class WorkspaceContentState(
    val initializing: Boolean = true,
    val initializationError: String? = null,
    val dataset: DatasetInfo? = null,
    val filter: Filter = Filter.All,
    val workspace: WorkspaceSnapshot? = null,
    val workspaceLoading: Boolean = false,
    val workspaceError: String? = null,
) {
    val hasActiveFilter: Boolean
        get() = filter.startInclusive != null ||
            filter.endExclusive != null ||
            filter.categories.isNotEmpty() ||
            filter.regionCodes.isNotEmpty()
}

data class TableContentState(
    val table: ActivityPage? = null,
    val tableLoading: Boolean = false,
    val tableError: String? = null,
    val tableOptions: TableOptions = TableOptions(),
    val searchDraft: String = "",
)

// Compatibility aggregate for existing callers and tests; UI observes the granular state flows.
data class WorkspaceUiState(
    val initializing: Boolean = true,
    val initializationError: String? = null,
    val dataset: DatasetInfo? = null,
    val filter: Filter = Filter.All,
    val workspace: WorkspaceSnapshot? = null,
    val workspaceLoading: Boolean = false,
    val workspaceError: String? = null,
    val table: ActivityPage? = null,
    val tableLoading: Boolean = false,
    val tableError: String? = null,
    val tableOptions: TableOptions = TableOptions(),
    val searchDraft: String = "",
    val playback: PlaybackUiState = PlaybackUiState(),
) {
    val hasActiveFilter: Boolean
        get() = filter.startInclusive != null ||
            filter.endExclusive != null ||
            filter.categories.isNotEmpty() ||
            filter.regionCodes.isNotEmpty()
}
