package com.geoops.app.feature.map

import com.geoops.app.data.local.geo.MapBoundaries
import com.geoops.app.data.local.geo.MapPalette
import com.geoops.app.domain.geo.GeoBounds
import com.geoops.app.domain.geo.GeoMath
import com.geoops.app.domain.model.Coordinates
import com.geoops.app.domain.model.WorkspaceSnapshot
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

enum class MapLayer { Markers, Density, Regions }

data class MapRegionBin(
    val start: Int,
    val end: Int,
    val colorHex: String,
)

data class MapScene(
    val activityFeaturesJson: String,
    val regionFeaturesJson: String,
    val markerCount: Int,
    val regionCount: Int,
    val regionBins: List<MapRegionBin>,
    val bounds: GeoBounds,
)

object MapSceneBuilder {
    private val json = Json { ignoreUnknownKeys = true }

    fun build(workspace: WorkspaceSnapshot?, boundaries: MapBoundaries): MapScene {
        val markers = workspace?.markers.orEmpty()
        val regions = workspace?.regions.orEmpty().associate { it.key to it.count }
        val provinces = json.parseToJsonElement(boundaries.provinceGeoJson)
        return MapScene(
            activityFeaturesJson = activityFeaturesJson(markers),
            regionFeaturesJson = buildRegionFeatureElement(provinces, regions).toString(),
            markerCount = markers.size,
            regionCount = regions.size,
            regionBins = regionBins(regions.values.toList()),
            bounds = GeoMath.bounds(markers.map { it.coordinates }) ?: boundaries.indonesiaBounds,
        )
    }

    fun activityFeaturesJson(markers: List<com.geoops.app.domain.model.Marker>): String =
        buildJsonObject {
            put("type", "FeatureCollection")
            putJsonArray("features") {
                for (marker in markers) {
                    add(
                        buildJsonObject {
                            put("type", "Feature")
                            putJsonObject("properties") {
                                put("activityId", marker.activityId)
                            }
                            putJsonObject("geometry") {
                                put("type", "Point")
                                putJsonArray("coordinates") {
                                    add(JsonPrimitive(marker.coordinates.longitude))
                                    add(JsonPrimitive(marker.coordinates.latitude))
                                }
                            }
                        },
                    )
                }
            }
        }.toString()

    fun selectedActivityJson(activityId: String?, coordinates: Coordinates?): String =
        buildJsonObject {
            put("type", "FeatureCollection")
            putJsonArray("features") {
                if (activityId != null && coordinates != null && GeoMath.isValid(coordinates)) {
                    add(
                        buildJsonObject {
                            put("type", "Feature")
                            putJsonObject("properties") { put("activityId", activityId) }
                            putJsonObject("geometry") {
                                put("type", "Point")
                                putJsonArray("coordinates") {
                                    add(JsonPrimitive(coordinates.longitude))
                                    add(JsonPrimitive(coordinates.latitude))
                                }
                            }
                        },
                    )
                }
            }
        }.toString()

    fun regionBins(counts: List<Int>): List<MapRegionBin> {
        val positive = counts.filter { it > 0 }
        if (positive.isEmpty()) return emptyList()
        val minimum = positive.min()
        val maximum = positive.max()
        val palette = MapPalette
        if (minimum == maximum) {
            return listOf(MapRegionBin(minimum, maximum, palette.densityMid))
        }
        val count = if (maximum - minimum >= 2) 3 else 2
        val paletteColors = if (count == 3) {
            listOf(palette.densityLow, palette.densityMid, palette.densityHigh)
        } else {
            listOf(palette.densityLow, palette.densityHigh)
        }
        val span = maximum - minimum + 1
        val bins = mutableListOf<MapRegionBin>()
        var start = minimum
        for (index in 0 until count) {
            val end = if (index == count - 1) {
                maximum
            } else {
                minimum + Math.ceil(span.toDouble() * (index + 1) / count).toInt() - 1
            }
            bins += MapRegionBin(start, end, paletteColors[index])
            start = end + 1
        }
        return bins
    }
}

internal fun buildRegionFeatureElement(
    provinces: JsonElement,
    counts: Map<String, Int>,
): JsonObject {
    val root = provinces as? JsonObject ?: return JsonObject(emptyMap())
    val features = root["features"] as? JsonArray ?: JsonArray(emptyList())
    val updatedFeatures = features.mapNotNull { element ->
        val feature = element as? JsonObject ?: return@mapNotNull null
        val properties = feature["properties"] as? JsonObject ?: JsonObject(emptyMap())
        val code = (properties["code"] as? JsonPrimitive)?.contentOrNull
        val updatedProperties = buildJsonObject {
            properties.forEach { (key, value) -> put(key, value) }
            put("activityCount", JsonPrimitive(code?.let { counts[it] ?: 0 } ?: 0))
        }
        buildJsonObject {
            feature.forEach { (key, value) ->
                if (key != "properties") put(key, value)
            }
            put("properties", updatedProperties)
        }
    }
    return buildJsonObject {
        put("type", "FeatureCollection")
        put("features", JsonArray(updatedFeatures))
    }
}
