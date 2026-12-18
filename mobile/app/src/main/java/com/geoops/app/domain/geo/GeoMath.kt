package com.geoops.app.domain.geo

import com.geoops.app.domain.model.Coordinates
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

data class GeoBounds(
    val west: Double,
    val south: Double,
    val east: Double,
    val north: Double,
) {
    init {
        require(longitudeValid(west) && longitudeValid(east)) { "Longitude must be between -180 and 180." }
        require(latitudeValid(south) && latitudeValid(north)) { "Latitude must be between -90 and 90." }
        require(west <= east) { "West bound must not exceed east bound." }
        require(south <= north) { "South bound must not exceed north bound." }
    }

    companion object {
        private fun longitudeValid(value: Double) = value in -180.0..180.0 && value.isFinite()
        private fun latitudeValid(value: Double) = value in -90.0..90.0 && value.isFinite()
    }
}

object GeoMath {
    const val EARTH_RADIUS_METERS = 6_371_008.8

    fun distanceMeters(from: Coordinates, to: Coordinates): Double {
        require(isValid(from) && isValid(to)) { "Coordinates must be valid longitude and latitude values." }
        val lat1 = Math.toRadians(from.latitude)
        val lat2 = Math.toRadians(to.latitude)
        val deltaLat = Math.toRadians(to.latitude - from.latitude)
        val deltaLon = Math.toRadians(to.longitude - from.longitude)
        val haversine = sin(deltaLat / 2.0) * sin(deltaLat / 2.0) +
            cos(lat1) * cos(lat2) * sin(deltaLon / 2.0) * sin(deltaLon / 2.0)
        val clamped = min(1.0, haversine.coerceAtLeast(0.0))
        return 2.0 * EARTH_RADIUS_METERS * asin(sqrt(clamped))
    }

    fun isValid(coordinates: Coordinates): Boolean =
        coordinates.longitude.isFinite() &&
            coordinates.latitude.isFinite() &&
            coordinates.longitude in -180.0..180.0 &&
            coordinates.latitude in -90.0..90.0

    fun bounds(points: List<Coordinates>): GeoBounds? {
        val valid = points.filter(::isValid)
        if (valid.isEmpty()) return null
        return GeoBounds(
            west = valid.minOf { it.longitude },
            south = valid.minOf { it.latitude },
            east = valid.maxOf { it.longitude },
            north = valid.maxOf { it.latitude },
        )
    }

    fun contains(bounds: GeoBounds, coordinates: Coordinates): Boolean =
        isValid(coordinates) &&
            coordinates.longitude in bounds.west..bounds.east &&
            coordinates.latitude in bounds.south..bounds.north
}
