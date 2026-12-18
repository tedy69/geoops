package com.geoops.app.feature.nearby

import com.geoops.app.TestRepository
import com.geoops.app.domain.location.DeviceLocation
import com.geoops.app.domain.location.LocationGateway
import com.geoops.app.domain.location.LocationOutcome
import com.geoops.app.domain.model.Filter
import com.geoops.app.feature.workspace.MainDispatcherRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private class FakeLocationGateway : LocationGateway {
    var outcome: LocationOutcome = LocationOutcome.Unavailable
    var gate: CompletableDeferred<Unit>? = null
    val approximateFlags = mutableListOf<Boolean>()

    override suspend fun currentLocation(approximateOnly: Boolean): LocationOutcome {
        approximateFlags += approximateOnly
        gate?.await()
        return outcome
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class NearbyViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun requestLocationSortsNearestAssetsAndMarksApproximateFixes() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = TestRepository()
        val gateway = FakeLocationGateway()
        val target = repository.dataset.assets.first()
        gateway.outcome = LocationOutcome.Available(
            DeviceLocation(
                latitude = target.coordinates.latitude,
                longitude = target.coordinates.longitude,
                accuracyMeters = 20f,
                isApproximate = true,
            ),
        )
        val viewModel = NearbyViewModel(repository, gateway, dispatcher)
        viewModel.requestLocation(approximateOnly = true)
        advanceUntilIdle()
        val state = viewModel.state.value as NearbyUiState.Results
        assertEquals(listOf(true), gateway.approximateFlags)
        assertEquals(target.id, state.items.first().asset.id)
        assertEquals(0.0, state.items.first().distanceMeters, 0.01)
        assertTrue(state.items.zipWithNext().all { (a, b) -> a.distanceMeters <= b.distanceMeters })
        assertTrue(state.location.isApproximate)
        assertTrue(state.items.all { it.distanceMeters <= state.radiusMeters })
    }

    @Test
    fun servicesUnavailableDeniedAndNoMatchesHaveDistinctStates() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = TestRepository()
        val gateway = FakeLocationGateway()
        val viewModel = NearbyViewModel(repository, gateway, dispatcher)

        gateway.outcome = LocationOutcome.ServicesDisabled
        viewModel.requestLocation(false)
        advanceUntilIdle()
        assertEquals(NearbyUiState.ServicesDisabled, viewModel.state.value)

        gateway.outcome = LocationOutcome.Unavailable
        viewModel.requestLocation(false)
        advanceUntilIdle()
        assertEquals(NearbyUiState.Unavailable, viewModel.state.value)

        viewModel.onPermissionDenied(canAskAgain = false)
        assertEquals(NearbyUiState.PermissionDenied(false), viewModel.state.value)
        viewModel.onPermissionDenied(canAskAgain = true)
        assertEquals(NearbyUiState.PermissionDenied(true), viewModel.state.value)

        gateway.outcome = LocationOutcome.Available(
            DeviceLocation(latitude = 0.0, longitude = 0.0, accuracyMeters = 5f, isApproximate = false),
        )
        viewModel.requestLocation(false)
        advanceUntilIdle()
        val noMatches = viewModel.state.value as NearbyUiState.NoMatches
        assertEquals(repository.dataset.assets.size, noMatches.activeAssetCount)
    }

    @Test
    fun filterChangeRecomputesAndDismissCancelsPendingLocation() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = TestRepository()
        val gateway = FakeLocationGateway()
        val target = repository.dataset.assets.first()
        gateway.outcome = LocationOutcome.Available(
            DeviceLocation(
                latitude = target.coordinates.latitude,
                longitude = target.coordinates.longitude,
                accuracyMeters = 10f,
                isApproximate = false,
            ),
        )
        val viewModel = NearbyViewModel(repository, gateway, dispatcher)
        viewModel.requestLocation(false)
        advanceUntilIdle()
        assertTrue(viewModel.state.value is NearbyUiState.Results)

        val category = repository.dataset.activities.first().category
        val filter = Filter(categories = listOf(category))
        viewModel.onFilterChanged(filter)
        advanceUntilIdle()
        assertEquals(filter, repository.activeAssetFilters.last())
        assertTrue(viewModel.state.value is NearbyUiState.Results || viewModel.state.value is NearbyUiState.NoMatches)

        val gate = CompletableDeferred<Unit>()
        gateway.gate = gate
        viewModel.requestLocation(false)
        runCurrent()
        assertEquals(NearbyUiState.Locating, viewModel.state.value)
        viewModel.onSheetDismissed()
        assertEquals(NearbyUiState.Idle, viewModel.state.value)
        gate.complete(Unit)
        advanceUntilIdle()
        assertEquals(NearbyUiState.Idle, viewModel.state.value)

        repository.failActiveAssets = true
        gateway.gate = null
        viewModel.requestLocation(false)
        advanceUntilIdle()
        val error = viewModel.state.value
        assertTrue(error is NearbyUiState.Error)
    }
}
