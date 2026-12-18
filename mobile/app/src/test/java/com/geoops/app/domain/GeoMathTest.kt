package com.geoops.app.domain

import com.geoops.app.TestRepository
import com.geoops.app.core.common.Formatters
import com.geoops.app.domain.geo.GeoBounds
import com.geoops.app.domain.geo.GeoJsonBounds
import com.geoops.app.domain.geo.GeoMath
import com.geoops.app.domain.geo.NearbyEngine
import com.geoops.app.domain.geo.RankedAsset
import com.geoops.app.domain.model.ActiveAsset
import com.geoops.app.domain.model.Coordinates
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GeoMathTest {
    @Test
    fun haversineDistanceHandlesKnownPointsAndRejectsInvalidCoordinates() {
        val jakarta = Coordinates(longitude = 106.8456, latitude = -6.2088)
        val bandung = Coordinates(longitude = 107.6098, latitude = -6.9175)
        assertEquals(0.0, GeoMath.distanceMeters(jakarta, jakarta), 0.0001)
        val oneDegreeEquator = GeoMath.distanceMeters(
            Coordinates(0.0, 0.0),
            Coordinates(1.0, 0.0),
        )
        assertEquals(111_195.0, oneDegreeEquator, 200.0)
        assertEquals(116_800.0, GeoMath.distanceMeters(jakarta, bandung), 1_500.0)
        assertFalse(GeoMath.isValid(Coordinates(181.0, 0.0)))
        assertFalse(GeoMath.isValid(Coordinates(0.0, -91.0)))
        assertTrue(runCatching { GeoMath.distanceMeters(Coordinates(181.0, 0.0), jakarta) }.isFailure)
    }

    @Test
    fun boundsAndGeoJsonBoundsPreserveLongitudeLatitudeOrder() {
        val points = listOf(
            Coordinates(longitude = 95.0, latitude = -11.0),
            Coordinates(longitude = 141.0, latitude = 6.0),
            Coordinates(longitude = 110.0, latitude = -7.0),
        )
        val bounds = GeoMath.bounds(points)
        assertNotNull(bounds)
        assertEquals(95.0, bounds!!.west, 0.0)
        assertEquals(141.0, bounds.east, 0.0)
        assertEquals(-11.0, bounds.south, 0.0)
        assertEquals(6.0, bounds.north, 0.0)
        assertTrue(GeoMath.contains(bounds, Coordinates(110.0, -7.0)))
        assertFalse(GeoMath.contains(bounds, Coordinates(150.0, -7.0)))

        val sample = """
            {"type":"FeatureCollection","features":[{"type":"Feature","geometry":{"type":"Point","coordinates":[106.8456,-6.2088]}}]}
        """.trimIndent()
        val parsed = GeoJsonBounds.boundsOf(sample)
        assertEquals(106.8456, parsed?.west ?: 0.0, 0.0001)
        assertEquals(-6.2088, parsed?.south ?: 0.0, 0.0001)

        val shared = File(System.getProperty("geoops.shared") ?: "../../shared")
        val countryBounds = GeoJsonBounds.boundsOf(File(shared, "map-styles/indonesia-country.geojson").readText())
        assertNotNull(countryBounds)
        assertTrue(countryBounds!!.west in 94.0..96.0)
        assertTrue(countryBounds.east in 140.0..142.0)
        assertTrue(countryBounds.south in -12.0..-10.0)
        assertTrue(countryBounds.north in 5.0..7.0)
    }

    @Test
    fun nearbyRankingSortsByDistanceThenIdAndAppliesRadius() {
        val origin = Coordinates(longitude = 110.0, latitude = -7.0)
        val near = ActiveAsset(
            id = "A-2",
            name = "Near two",
            facilityId = "F-1",
            regionCode = "ID-YO",
            regionName = "Yogyakarta",
            coordinates = Coordinates(longitude = 110.01, latitude = -7.0),
        )
        val sameDistance = near.copy(id = "A-1", name = "Near one")
        val far = near.copy(
            id = "A-3",
            name = "Far",
            coordinates = Coordinates(longitude = 120.0, latitude = -7.0),
        )
        val ranked = NearbyEngine.rank(listOf(far, near, sameDistance), origin)
        assertEquals(listOf("A-1", "A-2"), ranked.map { it.asset.id })
        assertTrue(ranked.zipWithNext().all { (left, right) -> left.distanceMeters <= right.distanceMeters })
        assertTrue(NearbyEngine.rank(listOf(far), origin).isEmpty())
        assertEquals(
            "A-3",
            NearbyEngine.rank(listOf(far), origin, radiusMeters = 2_000_000.0).single().asset.id,
        )
    }

    @Test
    fun distanceAccuracyAndCentralityFormattingUsesMetersAndKilometres() {
        assertEquals("0 m", Formatters.distance(0.0))
        assertEquals("850 m", Formatters.distance(850.4))
        assertEquals("1.2 km", Formatters.distance(1_234.0))
        assertEquals("200 km", Formatters.distance(200_000.0))
        assertEquals("Unavailable", Formatters.distance(Double.NaN))
        assertEquals("±15 m", Formatters.accuracy(15.2f))
        assertNull(Formatters.accuracy(null))
        assertEquals("1.3%", Formatters.centrality(0.013))
    }

    @Test
    fun geoboundsRejectsInvertedCoordinates() {
        assertTrue(runCatching { GeoBounds(west = 120.0, south = 0.0, east = 100.0, north = 1.0) }.isFailure)
        assertNotNull(TestRepository().dataset)
    }
}
