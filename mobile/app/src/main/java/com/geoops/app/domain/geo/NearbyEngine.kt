package com.geoops.app.domain.geo

import com.geoops.app.domain.model.ActiveAsset
import com.geoops.app.domain.model.Coordinates

data class RankedAsset(
    val asset: ActiveAsset,
    val distanceMeters: Double,
)

object NearbyEngine {
    const val DEFAULT_RADIUS_METERS = 200_000.0

    fun rank(
        assets: List<ActiveAsset>,
        origin: Coordinates,
        radiusMeters: Double = DEFAULT_RADIUS_METERS,
    ): List<RankedAsset> {
        if (!GeoMath.isValid(origin) || !radiusMeters.isFinite() || radiusMeters <= 0.0) {
            return emptyList()
        }
        return assets
            .asSequence()
            .filter { GeoMath.isValid(it.coordinates) }
            .map { asset -> RankedAsset(asset, GeoMath.distanceMeters(origin, asset.coordinates)) }
            .filter { ranked -> ranked.distanceMeters <= radiusMeters }
            .sortedWith(compareBy<RankedAsset> { it.distanceMeters }.thenBy { it.asset.id })
            .toList()
    }
}
