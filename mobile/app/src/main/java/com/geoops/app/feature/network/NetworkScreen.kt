package com.geoops.app.feature.network

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.geoops.app.R
import com.geoops.app.core.common.Formatters
import com.geoops.app.core.designsystem.component.GeoDivider
import com.geoops.app.core.designsystem.component.GeoEmptyState
import com.geoops.app.core.designsystem.component.GeoErrorState
import com.geoops.app.core.designsystem.component.GeoIconButton
import com.geoops.app.core.designsystem.component.GeoInlineError
import com.geoops.app.core.designsystem.component.GeoLoadingState
import com.geoops.app.core.designsystem.component.GeoMetaRow
import com.geoops.app.core.designsystem.component.GeoNavigationRow
import com.geoops.app.core.designsystem.component.GeoPrimaryButton
import com.geoops.app.core.designsystem.component.GeoSearchField
import com.geoops.app.core.designsystem.component.GeoSheetDragHandle
import com.geoops.app.core.designsystem.component.GeoTopBar
import com.geoops.app.core.designsystem.theme.GeoDimens
import com.geoops.app.core.designsystem.theme.GeoIcons
import com.geoops.app.core.designsystem.theme.GeoLight
import com.geoops.app.core.designsystem.theme.GeoRadius
import com.geoops.app.core.designsystem.theme.GeoSpace
import com.geoops.app.domain.graph.GraphPoint
import com.geoops.app.domain.graph.GraphProjection
import com.geoops.app.domain.model.EntityType
import com.geoops.app.domain.model.GraphSnapshot
import com.geoops.app.domain.model.GraphNode
import com.geoops.app.domain.model.Selection
import com.geoops.app.feature.common.ViewportControls
import com.geoops.app.feature.filters.FilterToolbar
import com.geoops.app.feature.workspace.WorkspaceContentState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NetworkScreen(
    state: WorkspaceContentState,
    networkState: NetworkUiState,
    onGraphChanged: (GraphSnapshot?) -> Unit,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    onSelectNode: (String) -> Unit,
    onClearSelection: () -> Unit,
    onRetryLayout: () -> Unit,
    onOpenFilters: () -> Unit,
    onClearFilters: () -> Unit,
    onOpenData: () -> Unit,
    onOpenSelection: (Selection) -> Unit,
    onRetry: () -> Unit,
) {
    val workspace = state.workspace
    val graph = workspace?.graph
    LaunchedEffect(graph) { onGraphChanged(graph) }

    Column(Modifier.fillMaxSize().background(GeoLight.SurfaceCanvas)) {
        GeoTopBar(
            title = stringResource(R.string.network_title),
            modifier = Modifier.statusBarsPadding(),
            actions = {
                GeoIconButton(
                    icon = Icons.Outlined.TableChart,
                    contentDescription = stringResource(R.string.open_data),
                    onClick = onOpenData,
                )
            },
        )
        FilterToolbar(
            filter = state.filter,
            dataset = state.dataset,
            onOpenFilters = onOpenFilters,
        )
        when {
            state.initializing -> NetworkStateBox(modifier = Modifier.weight(1f)) {
                GeoLoadingState(message = stringResource(R.string.loading_workspace))
            }
            state.initializationError != null -> NetworkStateBox(modifier = Modifier.weight(1f)) {
                GeoErrorState(
                    title = stringResource(R.string.workspace_unavailable),
                    message = state.initializationError,
                    onRetry = onRetry,
                )
            }
            state.workspaceLoading && workspace == null -> NetworkStateBox(modifier = Modifier.weight(1f)) {
                GeoLoadingState(message = stringResource(R.string.loading_workspace))
            }
            state.workspaceError != null && workspace == null -> NetworkStateBox(modifier = Modifier.weight(1f)) {
                GeoErrorState(
                    title = stringResource(R.string.workspace_unavailable),
                    message = state.workspaceError,
                    onRetry = onRetry,
                )
            }
            graph == null || graph.nodes.isEmpty() -> NetworkStateBox(modifier = Modifier.weight(1f)) {
                val datasetEmpty = state.dataset?.activityCount == 0
                GeoEmptyState(
                    title = stringResource(
                        if (datasetEmpty) R.string.dataset_no_activities else R.string.network_empty_title,
                    ),
                    description = stringResource(
                        if (datasetEmpty) R.string.dataset_no_activities_desc else R.string.network_empty_desc,
                    ),
                    actionLabel = if (!datasetEmpty) stringResource(R.string.clear_filters) else null,
                    onAction = onClearFilters,
                )
            }
            else -> {
                val model = remember(graph) { GraphRenderModel.build(graph) }
                val viewportState = rememberGraphViewportState()
                val insets = rememberGraphViewportInsets()
                val focusManager = LocalFocusManager.current
                val keyboardController = LocalSoftwareKeyboardController.current
                val coroutineScope = rememberCoroutineScope()
                val selectedNode = networkState.selectedNode
                var dismissedSelectionId by rememberSaveable { mutableStateOf<String?>(null) }
                val showNodeSheet = selectedNode != null && selectedNode.id != dismissedSelectionId
                val selectNode: (String) -> Unit = { nodeId ->
                    dismissedSelectionId = null
                    onSelectNode(nodeId)
                }
                val graphDescription = if (selectedNode != null) {
                    stringResource(
                        R.string.network_graph_selected_description,
                        Formatters.count(graph.nodes.size),
                        Formatters.count(graph.edges.size),
                        selectedNode.label,
                        Formatters.count(networkState.neighbors.size),
                    )
                } else {
                    stringResource(
                        R.string.network_graph_description,
                        Formatters.count(graph.nodes.size),
                        Formatters.count(graph.edges.size),
                    )
                }
                var resultsVisible by rememberSaveable { mutableStateOf(false) }

                Box(Modifier.weight(1f).fillMaxWidth()) {
                    if (networkState.positions.isNotEmpty()) {
                        GraphCanvas(
                            model = model,
                            positions = networkState.positions,
                            viewportState = viewportState,
                            selectedNodeId = selectedNode?.id,
                            contentDescription = graphDescription,
                            onNodeTap = { nodeId ->
                                if (nodeId != null) {
                                    selectNode(nodeId)
                                } else {
                                    dismissedSelectionId = null
                                    onClearSelection()
                                }
                            },
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else if (networkState.layoutError != null) {
                        NetworkStateBox(modifier = Modifier.fillMaxSize()) {
                            GeoErrorState(
                                title = stringResource(R.string.network_layout_unavailable),
                                message = networkState.layoutError,
                                onRetry = onRetryLayout,
                            )
                        }
                    } else {
                        NetworkStateBox(modifier = Modifier.fillMaxSize()) {
                            GeoLoadingState(message = stringResource(R.string.loading_network))
                        }
                    }

                    if (networkState.positions.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .fillMaxWidth()
                                .padding(start = GeoSpace.S12, top = GeoSpace.S12, end = 72.dp),
                        ) {
                            GeoSearchField(
                                value = networkState.query,
                                onValueChange = { text ->
                                    onQueryChange(text)
                                    resultsVisible = text.isNotBlank()
                                },
                                placeholder = stringResource(R.string.find_node),
                                contentDescription = stringResource(R.string.find_node),
                                clearContentDescription = stringResource(R.string.clear_node_search),
                                onClear = {
                                    resultsVisible = false
                                    onClearQuery()
                                },
                                testTag = "node_search",
                            )
                            if (resultsVisible && networkState.query.isNotBlank()) {
                                NodeSearchResults(
                                    results = networkState.searchResults,
                                    modifier = Modifier.padding(top = GeoSpace.S4),
                                    onSelect = { node ->
                                        resultsVisible = false
                                        focusManager.clearFocus()
                                        keyboardController?.hide()
                                        selectNode(node.id)
                                        coroutineScope.launch {
                                            delay(400)
                                            networkState.positions[node.id]?.let { position ->
                                                viewportState.focusOn(position, insets)
                                            }
                                        }
                                    },
                                )
                            }
                        }
                        ViewportControls(
                            onZoomIn = {
                                viewportState.zoomAround(viewportState.center(), 1.4f, insets)
                            },
                            onZoomOut = {
                                viewportState.zoomAround(viewportState.center(), 1f / 1.4f, insets)
                            },
                            onFit = { viewportState.fit(insets) },
                            fitDescription = stringResource(R.string.fit_network),
                            testTagPrefix = "network",
                            modifier = Modifier.align(Alignment.TopEnd).padding(GeoSpace.S12),
                            zoomInEnabled = viewportState.viewport.zoom < GraphProjection.MAX_ZOOM - 0.05f,
                            zoomOutEnabled = viewportState.viewport.zoom > GraphProjection.MIN_ZOOM + 0.05f,
                        )
                        GraphLegendPanel(
                            nodeCount = model.nodes.size,
                            edgeCount = model.edges.size,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(GeoSpace.S12),
                        )
                    }

                    if (state.workspaceError != null) {
                        GeoInlineError(
                            message = state.workspaceError,
                            onRetry = onRetry,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(start = GeoSpace.S12, end = GeoSpace.S12, top = 68.dp),
                        )
                    }
                }

                if (selectedNode != null && showNodeSheet) {
                    NetworkNodeSheet(
                        selectedNode = selectedNode,
                        neighbors = networkState.neighbors,
                        componentSize = networkState.componentSize,
                        onDismiss = { dismissedSelectionId = selectedNode.id },
                        onSelectNeighbor = { neighbor ->
                            selectNode(neighbor.id)
                            networkState.positions[neighbor.id]?.let { position ->
                                viewportState.focusOn(position, insets)
                            }
                        },
                        onOpenSelection = { selection ->
                            onClearSelection()
                            onOpenSelection(selection)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun NetworkStateBox(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier.fillMaxWidth().padding(horizontal = GeoSpace.S16),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun NodeSearchResults(
    results: List<GraphNode>,
    onSelect: (GraphNode) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(GeoRadius.R4)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(GeoLight.SurfacePanel)
            .border(GeoDimens.Hairline, GeoLight.BorderControl, shape),
    ) {
        if (results.isEmpty()) {
            Text(
                text = stringResource(R.string.no_matching_nodes),
                style = MaterialTheme.typography.bodyMedium,
                color = GeoLight.TextSecondary,
                modifier = Modifier
                    .padding(GeoSpace.S12)
                    .semantics { liveRegion = LiveRegionMode.Polite },
            )
        } else {
            LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 220.dp).testTag("node_search_results")) {
                itemsIndexed(results, key = { _, node -> node.id }) { index, node ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("node_search_result_${node.entity.id}")
                            .clickable(role = Role.Button) { onSelect(node) }
                            .padding(horizontal = GeoSpace.S12, vertical = GeoSpace.S8),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(GeoSpace.S8),
                    ) {
                        Icon(
                            imageVector = if (node.entity.type == EntityType.Facility) {
                                Icons.Outlined.Business
                            } else {
                                Icons.Outlined.Build
                            },
                            contentDescription = null,
                            tint = GeoLight.TextSecondary,
                            modifier = Modifier.size(GeoIcons.Small),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = node.label,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${typeLabel(node.entity.type)} · ${node.entity.id}",
                                style = MaterialTheme.typography.labelMedium,
                                color = GeoLight.TextSecondary,
                                maxLines = 1,
                            )
                        }
                    }
                    if (index < results.lastIndex) GeoDivider()
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun NetworkNodeSheet(
    selectedNode: GraphNode,
    neighbors: List<GraphNode>,
    componentSize: Int,
    onDismiss: () -> Unit,
    onSelectNeighbor: (GraphNode) -> Unit,
    onOpenSelection: (Selection) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isFacility = selectedNode.entity.type == EntityType.Facility
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = GeoRadius.R8, topEnd = GeoRadius.R8),
        containerColor = GeoLight.SurfacePanel,
        scrimColor = GeoLight.TextPrimary.copy(alpha = 0.32f),
        dragHandle = { GeoSheetDragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .testTag("network_node_sheet"),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = GeoSpace.S16),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = typeLabel(selectedNode.entity.type),
                        style = MaterialTheme.typography.labelMedium,
                        color = GeoLight.TextSecondary,
                    )
                    Text(
                        text = selectedNode.label,
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.semantics { heading() },
                    )
                }
                GeoIconButton(
                    icon = Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.close_node_details),
                    onClick = onDismiss,
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 400.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = GeoSpace.S16)
                    .padding(top = GeoSpace.S12, bottom = GeoSpace.S12),
            ) {
                GeoMetaRow(
                    label = stringResource(R.string.entity_id),
                    value = selectedNode.entity.id,
                    emphasizeValue = true,
                )
                GeoDivider()
                GeoMetaRow(
                    label = stringResource(R.string.degree),
                    value = Formatters.count(selectedNode.degree),
                )
                GeoDivider()
                GeoMetaRow(
                    label = stringResource(R.string.degree_centrality),
                    value = Formatters.centrality(selectedNode.degreeCentrality),
                )
                GeoDivider()
                GeoMetaRow(
                    label = stringResource(R.string.component_size),
                    value = stringResource(R.string.component_size_value, Formatters.count(componentSize)),
                )
                Spacer(Modifier.height(GeoSpace.S16))
                Text(
                    text = stringResource(R.string.connections_title, Formatters.count(neighbors.size)),
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.semantics { heading() },
                )
                Spacer(Modifier.height(GeoSpace.S4))
                if (neighbors.isEmpty()) {
                    Text(
                        text = stringResource(R.string.no_connections),
                        style = MaterialTheme.typography.bodyMedium,
                        color = GeoLight.TextSecondary,
                        modifier = Modifier.padding(vertical = GeoSpace.S8),
                    )
                } else {
                    neighbors.forEachIndexed { index, neighbor ->
                        if (index > 0) GeoDivider()
                        GeoNavigationRow(
                            label = typeLabel(neighbor.entity.type),
                            title = neighbor.label,
                            icon = if (neighbor.entity.type == EntityType.Facility) {
                                Icons.Outlined.Business
                            } else {
                                Icons.Outlined.Build
                            },
                            onClick = { onSelectNeighbor(neighbor) },
                            onClickLabel = stringResource(R.string.select_node, neighbor.label),
                        )
                    }
                }
            }
            GeoDivider()
            Box(modifier = Modifier.fillMaxWidth().padding(GeoSpace.S16)) {
                GeoPrimaryButton(
                    text = if (isFacility) {
                        stringResource(R.string.open_facility)
                    } else {
                        stringResource(R.string.open_asset)
                    },
                    onClick = {
                        onOpenSelection(
                            if (isFacility) {
                                Selection.Facility(selectedNode.entity.id)
                            } else {
                                Selection.Asset(selectedNode.entity.id)
                            },
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    fillWidth = true,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GraphLegendPanel(
    nodeCount: Int,
    edgeCount: Int,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(GeoRadius.R4)
    Column(
        modifier = modifier
            .widthIn(max = 320.dp)
            .clip(shape)
            .background(GeoLight.SurfaceCanvas.copy(alpha = 0.94f))
            .border(GeoDimens.Hairline, GeoLight.Divider, shape)
            .padding(horizontal = GeoSpace.S8, vertical = GeoSpace.S8),
        verticalArrangement = Arrangement.spacedBy(GeoSpace.S4),
    ) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(GeoSpace.S12),
            verticalArrangement = Arrangement.spacedBy(GeoSpace.S4),
        ) {
            LegendItem(label = stringResource(R.string.legend_asset)) {
                Box(Modifier.size(10.dp).background(GeoLight.VizSupport, CircleShape))
            }
            LegendItem(label = stringResource(R.string.legend_facility)) {
                Box(Modifier.size(10.dp).background(GeoLight.VizInk, RoundedCornerShape(GeoRadius.R0)))
            }
            LegendItem(label = stringResource(R.string.legend_shared_service)) {
                Box(Modifier.width(18.dp).height(2.dp).background(GeoLight.VizSupport))
            }
            LegendItem(label = stringResource(R.string.legend_coordination)) {
                Canvas(Modifier.width(18.dp).height(8.dp)) {
                    drawLine(
                        color = GeoLight.VizSupport,
                        start = Offset(0f, size.height / 2f),
                        end = Offset(size.width, size.height / 2f),
                        strokeWidth = 1.5f * density,
                        cap = StrokeCap.Round,
                        pathEffect = PathEffect.dashPathEffect(
                            floatArrayOf(5.dp.toPx(), 3.dp.toPx()),
                            0f,
                        ),
                    )
                }
            }
        }
        Text(
            text = stringResource(
                R.string.network_scope_compact,
                Formatters.count(nodeCount),
                Formatters.count(edgeCount),
            ),
            style = MaterialTheme.typography.labelSmall,
            color = GeoLight.TextSecondary,
        )
    }
}

@Composable
private fun LegendItem(label: String, symbol: @Composable () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(GeoSpace.S4),
    ) {
        symbol()
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = GeoLight.TextSecondary,
            maxLines = 2,
        )
    }
}

@Composable
private fun typeLabel(type: EntityType): String =
    stringResource(if (type == EntityType.Facility) R.string.facility else R.string.asset)
