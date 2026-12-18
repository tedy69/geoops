package com.geoops.app.domain.location

data class DeviceLocation(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float?,
    val isApproximate: Boolean,
)

sealed interface LocationOutcome {
    data class Available(val location: DeviceLocation) : LocationOutcome
    data object ServicesDisabled : LocationOutcome
    data object Unavailable : LocationOutcome
}

interface LocationGateway {
    suspend fun currentLocation(approximateOnly: Boolean): LocationOutcome
}
