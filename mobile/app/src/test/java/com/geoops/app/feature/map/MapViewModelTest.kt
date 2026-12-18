package com.geoops.app.feature.map

import com.geoops.app.TestMapData
import com.geoops.app.TestRepository
import com.geoops.app.data.local.geo.MapBoundaries
import com.geoops.app.data.local.geo.MapGeoSource
import com.geoops.app.domain.model.Filter
import com.geoops.app.feature.workspace.MainDispatcherRule
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private class FakeMapGeoSource : MapGeoSource {
    var fail = false
    var calls = 0
    private val boundaries = TestMapData.loadBoundaries()

    override suspend fun loadBoundaries(): Result<MapBoundaries> {
        calls += 1
        return if (fail) Result.failure(IllegalStateException("missing assets")) else Result.success(boundaries)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class MapViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun loadsBaseStyleBuildsSceneAndValidatesSelectionAgainstFilters() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = TestRepository()
        val source = FakeMapGeoSource()
        val viewModel = MapViewModel(repository, source, dispatcher)
        advanceUntilIdle()
        assertFalse(viewModel.state.value.baseLoading)
        assertNotNull(viewModel.state.value.baseStyleJson)
        assertNull(viewModel.state.value.baseError)

        val allWorkspace = repository.loadWorkspace(Filter.All).getOrThrow()
        viewModel.onWorkspaceChanged(allWorkspace)
        advanceUntilIdle()
        assertEquals(36, viewModel.state.value.scene?.markerCount)
        assertFalse(viewModel.state.value.sceneLoading)

        val selectedId = allWorkspace.markers.first().activityId
        viewModel.selectActivity(selectedId)
        assertTrue(viewModel.state.value.selection is MapSelectionState.ActivityLoading)
        advanceUntilIdle()
        val ready = viewModel.state.value.selection as MapSelectionState.ActivityReady
        assertEquals(selectedId, ready.detail.activity.id)

        val firstActivity = repository.dataset.activities.first { it.id == selectedId }
        val otherCategory = repository.dataset.activities.first { it.category != firstActivity.category }.category
        val filtered = repository.loadWorkspace(Filter(categories = listOf(otherCategory))).getOrThrow()
        assertTrue(filtered.markers.none { it.activityId == selectedId })
        viewModel.onWorkspaceChanged(filtered)
        advanceUntilIdle()
        assertNull(viewModel.state.value.selection)

        viewModel.onWorkspaceChanged(allWorkspace)
        advanceUntilIdle()
        viewModel.selectActivity(selectedId)
        advanceUntilIdle()
        assertTrue(viewModel.state.value.selection is MapSelectionState.ActivityReady)
        viewModel.setLayer(MapLayer.Density)
        assertEquals(MapLayer.Density, viewModel.state.value.layer)
        assertNull(viewModel.state.value.selection)

        viewModel.selectRegion("ID-YO", "Yogyakarta", 12)
        viewModel.setLayer(MapLayer.Markers)
        assertNull(viewModel.state.value.selection)
    }

    @Test
    fun cameraFollowingSelectionErrorsAndRetry() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = TestRepository()
        val source = FakeMapGeoSource()
        val viewModel = MapViewModel(repository, source, dispatcher)
        advanceUntilIdle()
        val workspace = repository.loadWorkspace(Filter.All).getOrThrow()
        viewModel.onWorkspaceChanged(workspace)
        advanceUntilIdle()
        assertEquals(36, viewModel.state.value.scene?.markerCount)

        viewModel.onUserCameraMove()
        assertFalse(viewModel.state.value.followScope)
        viewModel.fitToScope()
        assertTrue(viewModel.state.value.followScope)
        assertEquals(1, viewModel.state.value.fitRequest)

        viewModel.onCameraIdle(MapCameraSnapshot(latitude = -7.8, longitude = 110.3, zoom = 5.0))
        assertEquals(MapCameraSnapshot(-7.8, 110.3, 5.0), viewModel.state.value.camera)

        repository.failDetail = true
        viewModel.selectActivity(workspace.markers.first().activityId)
        advanceUntilIdle()
        assertTrue(viewModel.state.value.selection is MapSelectionState.ActivityError)
        repository.failDetail = false
        viewModel.retrySelection()
        advanceUntilIdle()
        assertTrue(viewModel.state.value.selection is MapSelectionState.ActivityReady)

        viewModel.clearSelection()
        assertNull(viewModel.state.value.selection)

        viewModel.onRendererError("renderer failed")
        assertEquals("renderer failed", viewModel.state.value.rendererError)
        viewModel.retryRenderer()
        assertNull(viewModel.state.value.rendererError)
        assertEquals(1, viewModel.state.value.rendererKey)

        val failingSource = FakeMapGeoSource().apply { fail = true }
        val failing = MapViewModel(TestRepository(), failingSource, dispatcher)
        advanceUntilIdle()
        assertNotNull("state=${failing.state.value} calls=${failingSource.calls}", failing.state.value.baseError)
        failingSource.fail = false
        failing.loadBaseStyle()
        advanceUntilIdle()
        assertNotNull(failing.state.value.baseStyleJson)
        assertEquals(2, failingSource.calls)
    }
}
