package com.geoops.app.feature.map

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.geoops.app.R
import com.geoops.app.core.common.Formatters
import com.geoops.app.core.designsystem.component.GeoEmptyState
import com.geoops.app.core.designsystem.component.GeoErrorState
import com.geoops.app.core.designsystem.component.GeoLoadingState
import com.geoops.app.core.designsystem.component.GeoTopBar
import com.geoops.app.core.designsystem.theme.GeoDimens
import com.geoops.app.core.designsystem.theme.GeoLight
import com.geoops.app.core.designsystem.theme.GeoRadius
import com.geoops.app.core.designsystem.theme.GeoSpace
import com.geoops.app.domain.model.Coordinates
import com.geoops.app.domain.model.Selection
import com.geoops.app.domain.model.WorkspaceSnapshot
import com.geoops.app.feature.common.ViewportControls
import com.geoops.app.feature.filters.FilterToolbar
import com.geoops.app.feature.workspace.WorkspaceContentState

data class MapFocusedAsset(
    val id: String,
    val name: String,
    val coordinates: Coordinates,
)

@Composable
fun MapScreen(
    state: WorkspaceContentState,
    mapState: MapUiState,
    preserveCamera: Boolean,
    focusRequest: MapFocusRequest?,
    focusedAsset: MapFocusedAsset?,
    onWorkspaceChanged: (WorkspaceSnapshot?) -> Unit,
    onOpenFilters: () -> Unit,
    onClearFilters: () -> Unit,
    onOpenNearby: () -> Unit,
    onOpenSelection: (Selection) -> Unit,
    onLayerChange: (MapLayer) -> Unit,
    onActivitySelected: (String) -> Unit,
    onRegionSelected: (String, String, Int) -> Unit,
    onClearSelection: () -> Unit,
    onClearFocusedAsset: () -> Unit,
    onRetrySelection: () -> Unit,
    onFit: () -> Unit,
    onUserCameraMove: () -> Unit,
    onCameraIdle: (MapCameraSnapshot) -> Unit,
    onMapError: (String) -> Unit,
    onRetryRenderer: () -> Unit,
    onRetryBase: () -> Unit,
    onRetryScene: () -> Unit,
    onRetryWorkspace: () -> Unit,
    onFocusHandled: () -> Unit,
) {
    val workspace = state.workspace
    LaunchedEffect(workspace) { onWorkspaceChanged(workspace) }

    var zoomSequence by remember { mutableIntStateOf(0) }
    var zoomRequest by remember { mutableStateOf<MapZoomRequest?>(null) }

    Column(Modifier.fillMaxSize().background(GeoLight.SurfaceCanvas)) {
        GeoTopBar(
            title = stringResource(R.string.map_title),
            modifier = Modifier.statusBarsPadding(),
        )
        FilterToolbar(
            filter = state.filter,
            dataset = state.dataset,
            onOpenFilters = onOpenFilters,
        )
        when {
            state.initializing -> MapStateBox(Modifier.weight(1f)) {
                GeoLoadingState(message = stringResource(R.string.loading_workspace))
            }
            state.initializationError != null -> MapStateBox(Modifier.weight(1f)) {
                GeoErrorState(
                    title = stringResource(R.string.workspace_unavailable),
                    message = state.initializationError,
                    onRetry = onRetryWorkspace,
                )
            }
            state.workspaceLoading && workspace == null -> MapStateBox(Modifier.weight(1f)) {
                GeoLoadingState(message = stringResource(R.string.loading_workspace))
            }
            state.workspaceError != null && workspace == null -> MapStateBox(Modifier.weight(1f)) {
                GeoErrorState(
                    title = stringResource(R.string.workspace_unavailable),
                    message = state.workspaceError,
                    onRetry = onRetryWorkspace,
                )
            }
            mapState.baseError != null && mapState.baseStyleJson == null -> MapStateBox(Modifier.weight(1f)) {
                GeoErrorState(
                    title = stringResource(R.string.map_unavailable_title),
                    message = mapState.baseError,
                    onRetry = onRetryBase,
                )
            }
            mapState.baseStyleJson == null -> MapStateBox(Modifier.weight(1f)) {
                GeoLoadingState(message = stringResource(R.string.loading_map))
            }
            else -> {
                val selectedActivityId = mapState.selection?.selectedActivityId
                val selectedCoordinates = remember(workspace?.markers, selectedActivityId, focusedAsset) {
                    selectedActivityId?.let { id ->
                        workspace?.markers?.firstOrNull { it.activityId == id }?.coordinates
                    } ?: focusedAsset?.coordinates
                }
                val selectionOverlayId = selectedActivityId ?: focusedAsset?.id
                val layerLabel = layerLabel(mapState.layer)
                val locations = workspace?.summary?.activityCount ?: 0
                val regions = workspace?.summary?.regionCount ?: 0
                val mapDescription = when {
                    selectedActivityId != null -> stringResource(
                        R.string.map_description_selected,
                        Formatters.count(locations),
                        selectedActivityId,
                        layerLabel,
                    )
                    focusedAsset != null -> stringResource(
                        R.string.map_description_focused,
                        Formatters.count(locations),
                        Formatters.count(regions),
                        layerLabel,
                        focusedAsset.name,
                    )
                    else -> stringResource(
                        R.string.map_description,
                        Formatters.count(locations),
                        Formatters.count(regions),
                        layerLabel,
                    )
                }

                Box(Modifier.weight(1f).fillMaxWidth().background(GeoLight.MapCanvas)) {
                    MapLibreMapHost(
                        rendererKey = mapState.rendererKey,
                        styleJson = mapState.baseStyleJson,
                        scene = mapState.scene,
                        preserveCamera = preserveCamera,
                        layer = mapState.layer,
                        selectedActivityId = selectionOverlayId,
                        selectedCoordinates = selectedCoordinates,
                        fitRequest = mapState.fitRequest,
                        followScope = mapState.followScope,
                        savedCamera = mapState.camera,
                        focusRequest = focusRequest,
                        zoomRequest = zoomRequest,
                        onCameraIdle = onCameraIdle,
                        onUserCameraMove = onUserCameraMove,
                        onMapError = onMapError,
                        onActivityTap = onActivitySelected,
                        onRegionTap = onRegionSelected,
                        onEmptyMapTap = onClearSelection,
                        onFocusHandled = onFocusHandled,
                        mapDescription = mapDescription,
                        modifier = Modifier.fillMaxSize(),
                    )
                    MapLayerSelector(
                        layer = mapState.layer,
                        onSelect = onLayerChange,
                        modifier = Modifier.align(Alignment.TopStart).padding(GeoSpace.S12),
                    )
                    ViewportControls(
                        onZoomIn = {
                            onUserCameraMove()
                            zoomSequence += 1
                            zoomRequest = MapZoomRequest(id = zoomSequence, zoomIn = true)
                        },
                        onZoomOut = {
                            onUserCameraMove()
                            zoomSequence += 1
                            zoomRequest = MapZoomRequest(id = zoomSequence, zoomIn = false)
                        },
                        onFit = onFit,
                        fitDescription = stringResource(R.string.fit_map),
                        testTagPrefix = "map",
                        modifier = Modifier.align(Alignment.TopEnd).padding(GeoSpace.S12),
                    )
                    MapBottomOverlay(
                        scene = mapState.scene,
                        layer = mapState.layer,
                        activityCount = locations,
                        focusedAssetName = focusedAsset?.name,
                        onClearFocusedAsset = onClearFocusedAsset,
                        onOpenNearby = onOpenNearby,
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .fillMaxWidth()
                            .padding(GeoSpace.S12),
                    )
                    if (mapState.scene == null && mapState.sceneLoading) {
                        MapOverlayCard(modifier = Modifier.align(Alignment.Center)) {
                            GeoLoadingState(message = stringResource(R.string.preparing_map_data))
                        }
                    }
                    if (mapState.sceneError != null) {
                        MapOverlayCard(modifier = Modifier.align(Alignment.Center)) {
                            GeoErrorState(
                                title = stringResource(R.string.map_unavailable_title),
                                message = mapState.sceneError,
                                onRetry = onRetryScene,
                            )
                        }
                    }
                    if (mapState.rendererError != null) {
                        MapOverlayCard(modifier = Modifier.align(Alignment.Center)) {
                            GeoErrorState(
                                title = stringResource(R.string.map_unavailable_title),
                                message = mapState.rendererError,
                                onRetry = onRetryRenderer,
                            )
                        }
                    }
                    if (workspace != null && workspace.summary.activityCount == 0) {
                        val datasetEmpty = state.dataset?.activityCount == 0
                        MapOverlayCard(
                            modifier = Modifier.align(Alignment.Center).padding(horizontal = GeoSpace.S24),
                        ) {
                            GeoEmptyState(
                                title = stringResource(
                                    if (datasetEmpty) R.string.dataset_no_activities else R.string.no_activities_match,
                                ),
                                description = stringResource(
                                    if (datasetEmpty) R.string.dataset_no_activities_desc else R.string.no_activities_match_desc,
                                ),
                                actionLabel = if (!datasetEmpty) stringResource(R.string.clear_filters) else null,
                                onAction = onClearFilters,
                            )
                        }
                    }
                    if (mapState.selection != null) {
                        MapSelectionSheet(
                            selection = mapState.selection,
                            regionNames = state.dataset?.regionNames.orEmpty(),
                            onDismiss = onClearSelection,
                            onRetrySelection = onRetrySelection,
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
}

@Composable
private fun MapStateBox(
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
private fun MapOverlayCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(GeoRadius.R4)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(GeoLight.SurfaceCanvas.copy(alpha = 0.96f))
            .border(GeoDimens.Hairline, GeoLight.Divider, shape),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}
