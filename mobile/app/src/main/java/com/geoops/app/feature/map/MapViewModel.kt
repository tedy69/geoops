package com.geoops.app.feature.map

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.geoops.app.data.local.geo.MapBoundaries
import com.geoops.app.data.local.geo.MapGeoSource
import com.geoops.app.di.DefaultDispatcher
import com.geoops.app.domain.model.RecordDetail
import com.geoops.app.domain.model.Selection
import com.geoops.app.domain.model.WorkspaceSnapshot
import com.geoops.app.domain.repository.GeoOpsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class MapCameraSnapshot(
    val latitude: Double,
    val longitude: Double,
    val zoom: Double,
)

sealed interface MapSelectionState {
    val selectedActivityId: String? get() = null

    data class ActivityLoading(val activityId: String) : MapSelectionState {
        override val selectedActivityId: String get() = activityId
    }

    data class ActivityReady(val detail: RecordDetail.ActivityDetail) : MapSelectionState {
        override val selectedActivityId: String get() = detail.activity.id
    }

    data class ActivityError(val activityId: String, val message: String) : MapSelectionState {
        override val selectedActivityId: String get() = activityId
    }

    data class Region(val code: String, val name: String, val count: Int) : MapSelectionState
}

data class MapUiState(
    val baseStyleJson: String? = null,
    val baseLoading: Boolean = true,
    val baseError: String? = null,
    val layer: MapLayer = MapLayer.Markers,
    val scene: MapScene? = null,
    val sceneLoading: Boolean = false,
    val sceneError: String? = null,
    val selection: MapSelectionState? = null,
    val followScope: Boolean = true,
    val fitRequest: Int = 0,
    val camera: MapCameraSnapshot? = null,
    val rendererError: String? = null,
    val rendererKey: Int = 0,
)

@HiltViewModel
class MapViewModel @Inject constructor(
    private val repository: GeoOpsRepository,
    private val mapGeoSource: MapGeoSource,
    @param:DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher,
) : ViewModel() {
    private val mutableState = MutableStateFlow(MapUiState())
    val state: StateFlow<MapUiState> = mutableState.asStateFlow()

    private var boundaries: MapBoundaries? = null
    private var baseJob: Job? = null
    private var sceneJob: Job? = null
    private var selectionJob: Job? = null
    private var pendingWorkspace: WorkspaceSnapshot? = null
    private var sceneWorkspace: WorkspaceSnapshot? = null

    init {
        loadBaseStyle()
    }

    fun loadBaseStyle() {
        baseJob?.cancel()
        baseJob = viewModelScope.launch {
            mutableState.update { it.copy(baseLoading = true, baseError = null) }
            val result = mapGeoSource.loadBoundaries()
            result.fold(
                onSuccess = { loaded ->
                    try {
                        boundaries = loaded
                        val style = withContext(defaultDispatcher) { MapStyleBuilder.build(loaded) }
                        mutableState.update { it.copy(baseStyleJson = style, baseLoading = false, baseError = null) }
                        scheduleScene(pendingWorkspace)
                    } catch (error: CancellationException) {
                        throw error
                    } catch (error: Throwable) {
                        mutableState.update {
                            it.copy(
                                baseLoading = false,
                                baseError = "The local map could not be prepared. Retry to use the bundled boundaries.",
                            )
                        }
                    }
                },
                onFailure = { error ->
                    if (error is CancellationException) throw error
                    mutableState.update {
                        it.copy(
                            baseLoading = false,
                            baseError = "The local map could not be loaded. Retry to use the bundled boundaries.",
                        )
                    }
                },
            )
        }
    }

    fun onWorkspaceChanged(workspace: WorkspaceSnapshot?) {
        pendingWorkspace = workspace
        val selection = mutableState.value.selection
        if (selection != null && workspace != null) {
            when (selection) {
                is MapSelectionState.ActivityLoading ->
                    if (workspace.markers.none { it.activityId == selection.activityId }) clearSelection()
                is MapSelectionState.ActivityReady ->
                    if (workspace.markers.none { it.activityId == selection.detail.activity.id }) clearSelection()
                is MapSelectionState.ActivityError ->
                    if (workspace.markers.none { it.activityId == selection.activityId }) clearSelection()
                is MapSelectionState.Region ->
                    if (workspace.regions.none { it.key == selection.code }) clearSelection()
            }
        }
        scheduleScene(workspace)
    }

    private fun scheduleScene(workspace: WorkspaceSnapshot?) {
        val loadedBoundaries = boundaries ?: return
        if (sceneWorkspace === workspace && sceneJob?.isActive == true) return
        sceneWorkspace = workspace
        sceneJob?.cancel()
        sceneJob = viewModelScope.launch {
            if (mutableState.value.scene == null) {
                mutableState.update { it.copy(sceneLoading = true, sceneError = null) }
            } else if (mutableState.value.sceneError != null) {
                mutableState.update { it.copy(sceneError = null) }
            }
            try {
                val scene = withContext(defaultDispatcher) {
                    MapSceneBuilder.build(workspace, loadedBoundaries)
                }
                if (pendingWorkspace === workspace) {
                    mutableState.update {
                        it.copy(scene = scene, sceneLoading = false, sceneError = null)
                    }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                if (pendingWorkspace === workspace) {
                    mutableState.update {
                        it.copy(
                            sceneLoading = false,
                            sceneError = "The map data could not be prepared. Retry to reload the local map.",
                        )
                    }
                }
            }
        }
    }

    fun setLayer(layer: MapLayer) {
        if (mutableState.value.layer == layer) return
        val selection = mutableState.value.selection
        val clearSelection = when (layer) {
            MapLayer.Density -> selection != null
            MapLayer.Regions -> selection is MapSelectionState.ActivityLoading ||
                selection is MapSelectionState.ActivityReady ||
                selection is MapSelectionState.ActivityError
            MapLayer.Markers -> selection is MapSelectionState.Region
        }
        if (clearSelection) clearSelection()
        mutableState.update { it.copy(layer = layer) }
    }

    fun selectActivity(activityId: String) {
        val workspace = pendingWorkspace ?: return
        if (workspace.markers.none { it.activityId == activityId }) return
        selectionJob?.cancel()
        mutableState.update { it.copy(selection = MapSelectionState.ActivityLoading(activityId)) }
        selectionJob = viewModelScope.launch {
            val result = repository.loadDetail(Selection.Activity(activityId))
            result.fold(
                onSuccess = { detail ->
                    if (detail !is RecordDetail.ActivityDetail) return@fold
                    val current = mutableState.value.selection
                    if (current is MapSelectionState.ActivityLoading && current.activityId == activityId) {
                        mutableState.update { it.copy(selection = MapSelectionState.ActivityReady(detail)) }
                    }
                },
                onFailure = { error ->
                    if (error is CancellationException) throw error
                    val current = mutableState.value.selection
                    if (current is MapSelectionState.ActivityLoading && current.activityId == activityId) {
                        mutableState.update {
                            it.copy(
                                selection = MapSelectionState.ActivityError(
                                    activityId = activityId,
                                    message = "GeoOps could not open this activity. Retry or choose another marker.",
                                ),
                            )
                        }
                    }
                },
            )
        }
    }

    fun retrySelection() {
        val current = mutableState.value.selection
        when (current) {
            is MapSelectionState.ActivityError -> selectActivity(current.activityId)
            else -> Unit
        }
    }

    fun selectRegion(code: String, name: String, count: Int) {
        selectionJob?.cancel()
        mutableState.update { it.copy(selection = MapSelectionState.Region(code, name, count)) }
    }

    fun clearSelection() {
        selectionJob?.cancel()
        mutableState.update { it.copy(selection = null) }
    }

    fun fitToScope() {
        mutableState.update { it.copy(followScope = true, fitRequest = it.fitRequest + 1) }
    }

    fun onUserCameraMove() {
        if (mutableState.value.followScope) {
            mutableState.update { it.copy(followScope = false) }
        }
    }

    fun onCameraIdle(camera: MapCameraSnapshot) {
        mutableState.update { it.copy(camera = camera) }
    }

    fun onRendererError(message: String) {
        mutableState.update { it.copy(rendererError = message) }
    }

    fun retryRenderer() {
        mutableState.update { it.copy(rendererError = null, rendererKey = it.rendererKey + 1) }
    }

    fun retryScene() {
        sceneJob?.cancel()
        sceneWorkspace = null
        scheduleScene(pendingWorkspace)
    }
}
