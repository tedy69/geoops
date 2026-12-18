package com.geoops.app.feature.nearby

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.geoops.app.di.DefaultDispatcher
import com.geoops.app.domain.geo.NearbyEngine
import com.geoops.app.domain.geo.RankedAsset
import com.geoops.app.domain.location.DeviceLocation
import com.geoops.app.domain.location.LocationGateway
import com.geoops.app.domain.location.LocationOutcome
import com.geoops.app.domain.model.Coordinates
import com.geoops.app.domain.model.Filter
import com.geoops.app.domain.repository.GeoOpsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface NearbyUiState {
    data object Idle : NearbyUiState
    data class PermissionDenied(val canAskAgain: Boolean) : NearbyUiState
    data object ServicesDisabled : NearbyUiState
    data object Locating : NearbyUiState
    data class Results(
        val location: DeviceLocation,
        val items: List<RankedAsset>,
        val activeAssetCount: Int,
        val radiusMeters: Double = NearbyEngine.DEFAULT_RADIUS_METERS,
    ) : NearbyUiState

    data class NoMatches(
        val location: DeviceLocation,
        val activeAssetCount: Int,
        val radiusMeters: Double = NearbyEngine.DEFAULT_RADIUS_METERS,
    ) : NearbyUiState

    data object Unavailable : NearbyUiState
    data class Error(val message: String) : NearbyUiState
}

@HiltViewModel
class NearbyViewModel @Inject constructor(
    private val repository: GeoOpsRepository,
    private val locationGateway: LocationGateway,
    @param:DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher,
) : ViewModel() {
    private val mutableState = MutableStateFlow<NearbyUiState>(NearbyUiState.Idle)
    val state: StateFlow<NearbyUiState> = mutableState.asStateFlow()

    private var currentFilter = Filter.All
    private var lastLocation: DeviceLocation? = null
    private var locateJob: Job? = null

    fun onFilterChanged(filter: Filter) {
        if (filter == currentFilter) return
        currentFilter = filter
        val state = mutableState.value
        val location = lastLocation
        if (location != null && (state is NearbyUiState.Results || state is NearbyUiState.NoMatches)) {
            startAssetRanking(filter, location)
        }
    }

    fun requestLocation(approximateOnly: Boolean) {
        locateJob?.cancel()
        mutableState.value = NearbyUiState.Locating
        locateJob = viewModelScope.launch {
            try {
                when (val outcome = locationGateway.currentLocation(approximateOnly)) {
                    LocationOutcome.ServicesDisabled -> {
                        lastLocation = null
                        mutableState.value = NearbyUiState.ServicesDisabled
                    }
                    LocationOutcome.Unavailable -> {
                        lastLocation = null
                        mutableState.value = NearbyUiState.Unavailable
                    }
                    is LocationOutcome.Available -> {
                        lastLocation = outcome.location
                        loadAndRank(currentFilter, outcome.location)
                    }
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                mutableState.value = NearbyUiState.Error(
                    "GeoOps could not get a current location. Try again when location is available.",
                )
            }
        }
    }

    fun onPermissionDenied(canAskAgain: Boolean) {
        locateJob?.cancel()
        lastLocation = null
        mutableState.value = NearbyUiState.PermissionDenied(canAskAgain)
    }

    fun cancelLocating() {
        if (mutableState.value is NearbyUiState.Locating) {
            locateJob?.cancel()
            mutableState.value = NearbyUiState.Idle
        }
    }

    fun onSheetDismissed() {
        if (mutableState.value is NearbyUiState.Locating) {
            locateJob?.cancel()
            mutableState.value = NearbyUiState.Idle
        }
    }

    private fun startAssetRanking(filter: Filter, location: DeviceLocation) {
        locateJob?.cancel()
        mutableState.value = NearbyUiState.Locating
        locateJob = viewModelScope.launch {
            try {
                loadAndRank(filter, location)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                mutableState.value = NearbyUiState.Error(
                    "GeoOps could not load active assets for Nearby. Retry to try again.",
                )
            }
        }
    }

    private suspend fun loadAndRank(filter: Filter, location: DeviceLocation) {
        val assetsResult = repository.loadActiveAssets(filter)
        val assets = assetsResult.getOrElse { error ->
            if (error is CancellationException) throw error
            mutableState.value = NearbyUiState.Error(
                "GeoOps could not load active assets for Nearby. Retry to try again.",
            )
            return
        }
        val origin = Coordinates(longitude = location.longitude, latitude = location.latitude)
        val ranked = withContext(defaultDispatcher) {
            NearbyEngine.rank(assets, origin)
        }
        mutableState.value = if (ranked.isEmpty()) {
            NearbyUiState.NoMatches(
                location = location,
                activeAssetCount = assets.size,
            )
        } else {
            NearbyUiState.Results(
                location = location,
                items = ranked,
                activeAssetCount = assets.size,
            )
        }
    }
}
