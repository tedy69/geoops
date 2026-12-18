package com.geoops.app.data.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Looper
import androidx.core.content.ContextCompat
import com.geoops.app.domain.location.DeviceLocation
import com.geoops.app.domain.location.LocationGateway
import com.geoops.app.domain.location.LocationOutcome
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

@Singleton
class AndroidLocationGateway @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : LocationGateway {
    override suspend fun currentLocation(approximateOnly: Boolean): LocationOutcome {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return LocationOutcome.Unavailable
        if (!locationEnabled(manager)) return LocationOutcome.ServicesDisabled
        val provider = when {
            manager.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            else -> return LocationOutcome.ServicesDisabled
        }
        val location = try {
            withTimeoutOrNull(LOCATION_TIMEOUT_MS) { requestSingleLocation(manager, provider) }
        } catch (_: SecurityException) {
            null
        } ?: return LocationOutcome.Unavailable
        val accuracy = location.accuracy.takeIf { location.hasAccuracy() }
        val approximate = approximateOnly || (accuracy != null && accuracy > APPROXIMATE_ACCURACY_METERS)
        return LocationOutcome.Available(
            DeviceLocation(
                latitude = location.latitude,
                longitude = location.longitude,
                accuracyMeters = accuracy,
                isApproximate = approximate,
            ),
        )
    }

    private fun locationEnabled(manager: LocationManager): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            manager.isLocationEnabled
        } else {
            manager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
                manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
        }

    @SuppressLint("MissingPermission")
    private suspend fun requestSingleLocation(manager: LocationManager, provider: String): Location? =
        suspendCancellableCoroutine { continuation ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val cancellation = CancellationSignal()
                continuation.invokeOnCancellation { cancellation.cancel() }
                try {
                    manager.getCurrentLocation(
                        provider,
                        cancellation,
                        ContextCompat.getMainExecutor(context),
                    ) { location ->
                        if (continuation.isActive) continuation.resume(location)
                    }
                } catch (_: SecurityException) {
                    if (continuation.isActive) continuation.resume(null)
                }
            } else {
                val listener = object : LocationListener {
                    override fun onLocationChanged(location: Location) {
                        if (continuation.isActive) continuation.resume(location)
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
                    override fun onProviderEnabled(provider: String) = Unit
                    override fun onProviderDisabled(provider: String) {
                        if (continuation.isActive) continuation.resume(null)
                    }
                }
                continuation.invokeOnCancellation { manager.removeUpdates(listener) }
                try {
                    manager.requestSingleUpdate(provider, listener, Looper.getMainLooper())
                } catch (_: SecurityException) {
                    if (continuation.isActive) continuation.resume(null)
                }
            }
        }

    private companion object {
        const val LOCATION_TIMEOUT_MS = 10_000L
        const val APPROXIMATE_ACCURACY_METERS = 150f
    }
}
