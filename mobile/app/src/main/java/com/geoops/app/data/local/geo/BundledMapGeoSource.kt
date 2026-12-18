package com.geoops.app.data.local.geo

import android.content.Context
import com.geoops.app.domain.geo.GeoJsonBounds
import com.geoops.app.di.IoDispatcher
import com.geoops.app.domain.geo.GeoBounds
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

data class MapBoundaries(
    val countryGeoJson: String,
    val provinceGeoJson: String,
    val indonesiaBounds: GeoBounds,
)

interface MapGeoSource {
    suspend fun loadBoundaries(): Result<MapBoundaries>
}

@Singleton
class BundledMapGeoSource @Inject constructor(
    @param:ApplicationContext private val context: Context,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : MapGeoSource {
    private var cached: MapBoundaries? = null

    override suspend fun loadBoundaries(): Result<MapBoundaries> = withContext(ioDispatcher) {
        cached?.let { return@withContext Result.success(it) }
        try {
            val country = context.assets.open("geoops/map-styles/indonesia-country.geojson")
                .bufferedReader().use { it.readText() }
            val provinces = context.assets.open("geoops/map-styles/indonesia-provinces.geojson")
                .bufferedReader().use { it.readText() }
            val bounds = GeoJsonBounds.boundsOf(country)
                ?: error("The bundled administrative boundaries are unavailable.")
            val boundaries = MapBoundaries(
                countryGeoJson = country,
                provinceGeoJson = provinces,
                indonesiaBounds = bounds,
            )
            cached = boundaries
            Result.success(boundaries)
        } catch (error: Throwable) {
            Result.failure(error)
        }
    }
}
