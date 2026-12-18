package com.geoops.app.feature.map

import com.geoops.app.TestDatasets
import com.geoops.app.data.local.geo.MapBoundaries
import com.geoops.app.domain.analytics.AnalyticsEngine
import com.geoops.app.domain.geo.GeoJsonBounds
import com.geoops.app.domain.model.Filter
import java.io.File
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.double
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MapSceneBuilderTest {
    private val shared = File(System.getProperty("geoops.shared") ?: "../../shared")
    private val country = File(shared, "map-styles/indonesia-country.geojson").readText()
    private val provinces = File(shared, "map-styles/indonesia-provinces.geojson").readText()
    private val boundaries = MapBoundaries(
        countryGeoJson = country,
        provinceGeoJson = provinces,
        indonesiaBounds = GeoJsonBounds.boundsOf(country)!!,
    )
    private val fixture = TestDatasets.loadDataset("fixture")
    private val workspace = AnalyticsEngine.workspaceFromDataset(fixture, Filter.All)
    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun styleUsesLocalInlineBoundariesMonochromeTokensAndClusterConfig() {
        val style = json.parseToJsonElement(MapStyleBuilder.build(boundaries)).jsonObject
        assertEquals(8, style["version"]!!.jsonPrimitive.int)
        val sources = style["sources"]!!.jsonObject
        assertTrue(sources.keys.containsAll(listOf("country", "provinces", "regions", "activities", "activityPoints", "selectedActivity")))
        assertTrue(sources["activities"]!!.jsonObject["cluster"]!!.jsonPrimitive.content.toBoolean())
        assertEquals(42, sources["activities"]!!.jsonObject["clusterRadius"]!!.jsonPrimitive.int)
        val layers = style["layers"]!!.jsonArray
        val byId = layers.associateBy { it.jsonObject["id"]!!.jsonPrimitive.content }
        assertTrue(byId.keys.containsAll(listOf("water", "land", "coast", "region-fill", "density", "province", "clusters", "unclustered-point", "selected-ring", "selected-point")))
        assertEquals("heatmap", byId.getValue("density").jsonObject["type"]!!.jsonPrimitive.content)
        assertEquals("circle", byId.getValue("clusters").jsonObject["type"]!!.jsonPrimitive.content)
        assertFalse(MapStyleBuilder.build(boundaries).contains("http://"))
        assertFalse(MapStyleBuilder.build(boundaries).contains("https://"))
    }

    @Test
    fun sceneSerializesActivityPointsInLongitudeLatitudeOrderAndRegionCounts() {
        val scene = MapSceneBuilder.build(workspace, boundaries)
        assertEquals(workspace.markers.size, scene.markerCount)
        val features = json.parseToJsonElement(scene.activityFeaturesJson).jsonObject["features"]!!.jsonArray
        assertEquals(workspace.markers.size, features.size)
        val first = features.first().jsonObject
        val coordinates = first["geometry"]!!.jsonObject["coordinates"]!!.jsonArray
        val firstMarker = workspace.markers.first()
        assertEquals(firstMarker.coordinates.longitude, coordinates[0].jsonPrimitive.double, 0.0)
        assertEquals(firstMarker.coordinates.latitude, coordinates[1].jsonPrimitive.double, 0.0)
        assertEquals(firstMarker.activityId, first["properties"]!!.jsonObject["activityId"]!!.jsonPrimitive.content)
        assertTrue(scene.markerCount > 0)

        val regionFeatures = json.parseToJsonElement(scene.regionFeaturesJson).jsonObject["features"]!!.jsonArray
        assertEquals(33, regionFeatures.size)
        val byCode = regionFeatures.associateBy { feature ->
            feature.jsonObject["properties"]!!.jsonObject["code"]!!.jsonPrimitive.content
        }
        val regionCount = workspace.regions.first()
        assertEquals(
            regionCount.count,
            byCode.getValue(regionCount.key).jsonObject["properties"]!!.jsonObject["activityCount"]!!.jsonPrimitive.int,
        )
        assertNotNull(GeoJsonBounds.boundsOf(scene.activityFeaturesJson))
    }

    @Test
    fun selectedFeatureAndRegionBinsAreDeterministic() {
        val empty = json.parseToJsonElement(MapSceneBuilder.selectedActivityJson(null, null)).jsonObject
        assertEquals(0, (empty["features"] as JsonArray).size)
        val marker = workspace.markers.first()
        val selected = json.parseToJsonElement(
            MapSceneBuilder.selectedActivityJson(marker.activityId, marker.coordinates),
        ).jsonObject
        assertEquals(1, (selected["features"] as JsonArray).size)

        assertTrue(MapSceneBuilder.regionBins(emptyList()).isEmpty())
        val same = MapSceneBuilder.regionBins(listOf(5, 5))
        assertEquals(1, same.size)
        assertEquals(5, same.single().start)
        assertEquals(5, same.single().end)
        val three = MapSceneBuilder.regionBins(listOf(160, 170, 180, 190))
        assertEquals(3, three.size)
        assertEquals(160, three.first().start)
        assertEquals(190, three.last().end)
        assertTrue(three.first().start <= three.first().end)
        assertTrue(three.zipWithNext().all { (a, b) -> a.end < b.start })
    }

    @Test
    fun emptyWorkspaceFallsBackToIndonesiaBounds() {
        val scene = MapSceneBuilder.build(null, boundaries)
        assertEquals(0, scene.markerCount)
        assertEquals(boundaries.indonesiaBounds, scene.bounds)
        assertTrue(scene.regionBins.isEmpty())
    }
}
