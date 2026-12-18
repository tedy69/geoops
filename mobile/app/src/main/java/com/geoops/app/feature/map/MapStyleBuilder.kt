package com.geoops.app.feature.map

import com.geoops.app.data.local.geo.MapBoundaries
import com.geoops.app.data.local.geo.MapPalette
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject

object MapStyleBuilder {
    private val json = Json { ignoreUnknownKeys = true }

    fun emptyFeatureCollectionJson(): String = """{"type":"FeatureCollection","features":[]}"""

    fun build(boundaries: MapBoundaries): String {
        val country = json.parseToJsonElement(boundaries.countryGeoJson)
        val provinces = json.parseToJsonElement(boundaries.provinceGeoJson)
        val empty = json.parseToJsonElement(emptyFeatureCollectionJson())
        val regionFeatures = buildRegionFeatureElement(provinces, emptyMap())
        val palette = MapPalette

        val style = buildJsonObject {
            put("version", 8)
            put("name", "GeoOps local Indonesia")
            putJsonObject("sources") {
                putJsonObject("country") {
                    put("type", "geojson")
                    put("data", country)
                    put("attribution", "Made with Natural Earth.")
                }
                putJsonObject("provinces") {
                    put("type", "geojson")
                    put("data", provinces)
                    put("attribution", "Made with Natural Earth.")
                }
                putJsonObject("regions") {
                    put("type", "geojson")
                    put("data", regionFeatures)
                    put("attribution", "Made with Natural Earth.")
                }
                putJsonObject("activities") {
                    put("type", "geojson")
                    put("data", empty)
                    put("cluster", true)
                    put("clusterRadius", 42)
                    put("clusterMaxZoom", 13)
                }
                putJsonObject("activityPoints") {
                    put("type", "geojson")
                    put("data", empty)
                }
                putJsonObject("selectedActivity") {
                    put("type", "geojson")
                    put("data", empty)
                }
            }
            putJsonArray("layers") {
                add(
                    buildJsonObject {
                        put("id", "water")
                        put("type", "background")
                        putJsonObject("paint") { put("background-color", palette.canvas) }
                    },
                )
                add(
                    buildJsonObject {
                        put("id", "land")
                        put("type", "fill")
                        put("source", "country")
                        putJsonObject("paint") { put("fill-color", palette.land) }
                    },
                )
                add(
                    buildJsonObject {
                        put("id", "coast")
                        put("type", "line")
                        put("source", "country")
                        putJsonObject("paint") {
                            put("line-color", palette.boundary)
                            put("line-width", 1)
                        }
                    },
                )
                add(
                    buildJsonObject {
                        put("id", "region-fill")
                        put("type", "fill")
                        put("source", "regions")
                        putJsonObject("layout") { put("visibility", "none") }
                        putJsonObject("paint") {
                            put("fill-color", palette.land)
                            put("fill-opacity", 0.9)
                            put("fill-outline-color", palette.boundary)
                        }
                    },
                )
                add(
                    buildJsonObject {
                        put("id", "density")
                        put("type", "heatmap")
                        put("source", "activityPoints")
                        putJsonObject("layout") { put("visibility", "none") }
                        putJsonObject("paint") {
                            put("heatmap-weight", 1)
                            put(
                                "heatmap-intensity",
                                expr(
                                    "interpolate", expr("linear"), expr("zoom"),
                                    3, 0.8, 10, 1.4,
                                ),
                            )
                            put(
                                "heatmap-radius",
                                expr(
                                    "interpolate", expr("linear"), expr("zoom"),
                                    3, 12, 8, 24, 12, 34,
                                ),
                            )
                            put("heatmap-opacity", 0.9)
                            put(
                                "heatmap-color",
                                expr(
                                    "interpolate", expr("linear"), expr("heatmap-density"),
                                    0, palette.rgba(palette.densityLow, 0f),
                                    0.12, palette.rgba(palette.densityLow, 0.45f),
                                    0.45, palette.rgba(palette.densityMid, 0.72f),
                                    0.8, palette.rgba(palette.densityHigh, 0.88f),
                                    1, palette.rgba(palette.densityHigh, 0.96f),
                                ),
                            )
                        }
                    },
                )
                add(
                    buildJsonObject {
                        put("id", "province")
                        put("type", "line")
                        put("source", "provinces")
                        putJsonObject("paint") {
                            put("line-color", palette.boundary)
                            put("line-width", 0.75)
                        }
                    },
                )
                add(
                    buildJsonObject {
                        put("id", "clusters")
                        put("type", "circle")
                        put("source", "activities")
                        put("filter", expr("has", "point_count"))
                        putJsonObject("paint") {
                            put(
                                "circle-color",
                                expr(
                                    "step", expr("get", "point_count"), palette.ink,
                                    20, palette.densityMid, 100, palette.support,
                                ),
                            )
                            put(
                                "circle-radius",
                                expr("step", expr("get", "point_count"), 14, 20, 19, 100, 25),
                            )
                            put("circle-stroke-color", palette.canvas)
                            put("circle-stroke-width", 2)
                        }
                    },
                )
                add(
                    buildJsonObject {
                        put("id", "cluster-count")
                        put("type", "symbol")
                        put("source", "activities")
                        put("filter", expr("has", "point_count"))
                        putJsonObject("layout") {
                            put("text-field", expr("to-string", expr("get", "point_count")))
                            put("text-font", JsonArray(listOf(JsonPrimitive("Noto Sans Regular"))))
                            put("text-size", 12)
                            put("text-allow-overlap", false)
                        }
                        putJsonObject("paint") {
                            put("text-color", palette.canvas)
                        }
                    },
                )
                add(
                    buildJsonObject {
                        put("id", "unclustered-point")
                        put("type", "circle")
                        put("source", "activities")
                        put("filter", expr("!", expr("has", "point_count")))
                        putJsonObject("paint") {
                            put(
                                "circle-radius",
                                expr("interpolate", expr("linear"), expr("zoom"), 3, 2.5, 10, 4.5),
                            )
                            put("circle-color", palette.support)
                            put("circle-stroke-color", palette.canvas)
                            put("circle-stroke-width", 1)
                        }
                    },
                )
                add(
                    buildJsonObject {
                        put("id", "selected-ring")
                        put("type", "circle")
                        put("source", "selectedActivity")
                        putJsonObject("paint") {
                            put("circle-radius", 9)
                            put("circle-color", "rgba(0, 0, 0, 0)")
                            put("circle-stroke-color", palette.ink)
                            put("circle-stroke-width", 2)
                        }
                    },
                )
                add(
                    buildJsonObject {
                        put("id", "selected-point")
                        put("type", "circle")
                        put("source", "selectedActivity")
                        putJsonObject("paint") {
                            put("circle-radius", 4.5)
                            put("circle-color", palette.ink)
                            put("circle-stroke-color", palette.canvas)
                            put("circle-stroke-width", 1.5)
                        }
                    },
                )
            }
        }
        return style.toString()
    }

    private fun expr(op: String, vararg values: Any?): JsonArray = buildJsonArray {
        add(JsonPrimitive(op))
        for (value in values) {
            when (value) {
                null -> add(JsonNull)
                is JsonElement -> add(value)
                is String -> add(JsonPrimitive(value))
                is Number -> add(JsonPrimitive(value))
                is Boolean -> add(JsonPrimitive(value))
                else -> error("Unsupported expression value: $value")
            }
        }
    }
}
