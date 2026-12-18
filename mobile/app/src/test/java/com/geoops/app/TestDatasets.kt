package com.geoops.app

import com.geoops.app.data.local.seed.DatasetDto
import com.geoops.app.domain.model.Activity
import com.geoops.app.domain.model.ActivityStatus
import com.geoops.app.domain.model.Asset
import com.geoops.app.domain.model.Coordinates
import com.geoops.app.domain.model.DatasetMetadata
import com.geoops.app.domain.model.DatasetRecords
import com.geoops.app.domain.model.DatasetRules
import com.geoops.app.domain.model.Endpoint
import com.geoops.app.domain.model.EntityType
import com.geoops.app.domain.model.Facility
import com.geoops.app.domain.model.Relationship
import com.geoops.app.domain.model.RelationshipKind
import java.io.File
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

object TestDatasets {
    private val sharedDir: File by lazy {
        File(System.getProperty("geoops.shared") ?: "../../shared")
    }
    private val json = Json { ignoreUnknownKeys = false }

    fun loadDataset(name: String = "fixture"): DatasetRecords {
        val dto = File(sharedDir, "datasets/$name.json").readText().let {
            json.decodeFromString(DatasetDto.serializer(), it)
        }
        val regions = loadRegions()
        val totalEntities = dto.assets.size + dto.facilities.size
        val metadata = DatasetMetadata(
            schemaVersion = dto.metadata.schemaVersion,
            datasetId = dto.metadata.datasetId,
            datasetVersion = dto.metadata.datasetVersion,
            label = dto.metadata.label,
            synthetic = dto.metadata.synthetic,
            provenance = dto.metadata.provenance,
            timeZone = dto.metadata.timeZone,
        )
        val facilities = dto.facilities.mapIndexed { index, facility ->
            Facility(
                id = facility.id,
                name = facility.name,
                regionCode = facility.regionCode,
                coordinates = Coordinates(facility.coordinates.longitude, facility.coordinates.latitude),
                position = DatasetRules.graphPosition(dto.assets.size + index, totalEntities),
            )
        }
        val assets = dto.assets.mapIndexed { index, asset ->
            Asset(
                id = asset.id,
                name = asset.name,
                facilityId = asset.facilityId,
                regionCode = asset.regionCode,
                coordinates = Coordinates(asset.coordinates.longitude, asset.coordinates.latitude),
                position = DatasetRules.graphPosition(index, totalEntities),
            )
        }
        val activities = dto.activities.mapIndexed { index, activity ->
            val instant = DatasetRules.parseTimestamp(activity.timestamp)
            Activity(
                id = activity.id,
                assetId = activity.assetId,
                timestamp = instant,
                localDate = DatasetRules.localDate(instant),
                regionCode = activity.regionCode,
                category = activity.category,
                status = ActivityStatus.fromWire(activity.status),
                coordinates = Coordinates(activity.coordinates.longitude, activity.coordinates.latitude),
                value = activity.value,
                unit = activity.unit,
                sourceOrder = index,
            )
        }
        val relationships = dto.relationships.map { relationship ->
            Relationship(
                id = relationship.id,
                source = Endpoint(EntityType.fromWire(relationship.source.type), relationship.source.id),
                target = Endpoint(EntityType.fromWire(relationship.target.type), relationship.target.id),
                kind = RelationshipKind.fromWire(relationship.kind),
                weight = relationship.weight,
            )
        }
        return DatasetRecords(
            metadata = metadata,
            facilities = facilities,
            assets = assets,
            activities = activities,
            relationships = relationships,
            regions = regions,
        )
    }

    private fun loadRegions(): Map<String, String> {
        val root = json.parseToJsonElement(
            File(sharedDir, "map-styles/indonesia-provinces.geojson").readText(),
        ) as JsonObject
        val features = root["features"] as JsonArray
        val result = linkedMapOf<String, String>()
        for (feature in features) {
            val properties = (feature as JsonObject)["properties"] as JsonObject
            val code = (properties["code"] as JsonPrimitive).content
            val name = (properties["name"] as JsonPrimitive).content
            result[code] = name
        }
        return result
    }
}
