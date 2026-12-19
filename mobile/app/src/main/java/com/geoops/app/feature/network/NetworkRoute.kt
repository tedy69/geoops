package com.geoops.app.feature.network

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.geoops.app.domain.model.Selection
import com.geoops.app.feature.workspace.WorkspaceContentState

@Composable
fun NetworkRoute(
    state: WorkspaceContentState,
    onOpenFilters: () -> Unit,
    onClearFilters: () -> Unit,
    onOpenData: () -> Unit,
    onOpenSelection: (Selection) -> Unit,
    onRetryWorkspace: () -> Unit,
) {
    val viewModel: NetworkViewModel = hiltViewModel()
    val networkState by viewModel.state.collectAsStateWithLifecycle()
    NetworkScreen(
        state = state,
        networkState = networkState,
        onGraphChanged = viewModel::updateGraph,
        onQueryChange = viewModel::onQueryChange,
        onClearQuery = viewModel::clearQuery,
        onSelectNode = viewModel::selectNode,
        onClearSelection = viewModel::clearSelection,
        onRetryLayout = viewModel::retryLayout,
        onOpenFilters = onOpenFilters,
        onClearFilters = onClearFilters,
        onOpenData = onOpenData,
        onOpenSelection = onOpenSelection,
        onRetry = onRetryWorkspace,
    )
}
