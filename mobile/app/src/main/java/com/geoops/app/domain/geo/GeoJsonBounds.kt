package com.geoops.app.domain.geo

import com.geoops.app.domain.model.Coordinates
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonObject

object GeoJsonBounds {
    private val json = Json { ignoreUnknownKeys = true }

    fun boundsOf(rawGeoJson: String): GeoBounds? {
        val root = json.parseToJsonElement(rawGeoJson).jsonObject
        val coordinates = mutableListOf<Coordinates>()
        collectCoordinateArrays(root, coordinates)
        if (coordinates.isEmpty()) return null
        val valid = coordinates.filter(GeoMath::isValid)
        if (valid.isEmpty()) return null
        return GeoBounds(
            west = valid.minOf { it.longitude },
            south = valid.minOf { it.latitude },
            east = valid.maxOf { it.longitude },
            north = valid.maxOf { it.latitude },
        )
    }

    private fun collectCoordinateArrays(element: JsonElement?, output: MutableList<Coordinates>) {
        when (element) {
            is JsonObject -> element.forEach { (key, value) ->
                if (key == "coordinates") {
                    collectCoordinatePairs(value, output)
                } else {
                    collectCoordinateArrays(value, output)
                }
            }
            is JsonArray -> element.forEach { collectCoordinateArrays(it, output) }
            else -> Unit
        }
    }

    private fun collectCoordinatePairs(element: JsonElement?, output: MutableList<Coordinates>) {
        val array = element as? JsonArray ?: return
        if (array.size >= 2) {
            val first = array[0] as? JsonPrimitive
            val second = array[1] as? JsonPrimitive
            val longitude = first?.doubleOrNull
            val latitude = second?.doubleOrNull
            if (longitude != null && latitude != null) {
                output += Coordinates(longitude = longitude, latitude = latitude)
                return
            }
        }
        for (child in array) collectCoordinatePairs(child, output)
    }
}
