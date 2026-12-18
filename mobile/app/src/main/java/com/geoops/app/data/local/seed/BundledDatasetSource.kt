package com.geoops.app.data.local.seed

import android.content.Context
import android.content.res.AssetManager
import com.geoops.app.domain.model.DatasetRecords
import com.geoops.app.domain.model.DatasetRules
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject

@Serializable
data class CoordinatesDto(val longitude: Double, val latitude: Double)

@Serializable
data class MetadataDto(
    val schemaVersion: Int,
    val datasetId: String,
    val datasetVersion: Int,
    val label: String,
    val synthetic: Boolean,
    val provenance: String,
    val timeZone: String,
)

@Serializable
data class FacilityDto(
    val id: String,
    val name: String,
    val regionCode: String,
    val coordinates: CoordinatesDto,
)

@Serializable
data class AssetDto(
    val id: String,
    val name: String,
    val facilityId: String,
    val regionCode: String,
    val coordinates: CoordinatesDto,
)

@Serializable
data class ActivityDto(
    val id: String,
    val assetId: String,
    val timestamp: String,
    val regionCode: String,
    val category: String,
    val status: String,
    val coordinates: CoordinatesDto,
    val value: Double,
    val unit: String,
)

@Serializable
data class EndpointDto(val type: String, val id: String)

@Serializable
data class RelationshipDto(
    val id: String,
    val source: EndpointDto,
    val target: EndpointDto,
    val kind: String,
    val weight: Double,
)

@Serializable
data class DatasetDto(
    val metadata: MetadataDto,
    val facilities: List<FacilityDto>,
    val assets: List<AssetDto>,
    val activities: List<ActivityDto>,
    val relationships: List<RelationshipDto>,
)

interface DatasetSource {
    suspend fun load(): DatasetRecords
}

@Singleton
class BundledDatasetSource @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : DatasetSource {
    private val json = Json { ignoreUnknownKeys = false }

    override suspend fun load(): DatasetRecords = loadFrom(context.assets, "geoops/datasets/demo.json")

    internal suspend fun loadFrom(assets: AssetManager, path: String): DatasetRecords =
        withContext(kotlinx.coroutines.Dispatchers.IO) { readDataset(assets, path) }

    private fun readDataset(datasetAssets: AssetManager, path: String): DatasetRecords {
        val dataset = datasetAssets.open(path).bufferedReader().use {
            json.decodeFromString(DatasetDto.serializer(), it.readText())
        }
        val provinceNames = readProvinceNames()
        val totalEntities = dataset.assets.size + dataset.facilities.size
        val metadata = DatasetMetadataDtoMapper.map(dataset.metadata)
        val facilities = dataset.facilities.mapIndexed { index, facility ->
            facility.toDomain(
                position = DatasetRules.graphPosition(
                    ordinal = dataset.assets.size + index,
                    totalEntities = totalEntities,
                ),
            )
        }
        val assets = dataset.assets.mapIndexed { index, asset ->
            asset.toDomain(
                position = DatasetRules.graphPosition(ordinal = index, totalEntities = totalEntities),
            )
        }
        val activities = dataset.activities.mapIndexed { index, activity ->
            activity.toDomain(index)
        }
        val relationships = dataset.relationships.map { it.toDomain() }
        val records = DatasetRecords(
            metadata = metadata,
            facilities = facilities,
            assets = assets,
            activities = activities,
            relationships = relationships,
            regions = provinceNames,
        )
        DatasetRules.validate(records)
        return records
    }

    private fun readProvinceNames(): Map<String, String> {
        val text = context.assets.open("geoops/map-styles/indonesia-provinces.geojson")
            .bufferedReader()
            .use { it.readText() }
        val root = json.parseToJsonElement(text).jsonObject
        val features = root["features"] as? JsonArray ?: error("Province catalog is unavailable.")
        val names = linkedMapOf<String, String>()
        for (feature in features) {
            val properties = (feature as? JsonObject)?.get("properties") as? JsonObject ?: continue
            val code = (properties["code"] as? JsonPrimitive)?.content ?: continue
            val name = (properties["name"] as? JsonPrimitive)?.content ?: continue
            if (code.isNotBlank() && name.isNotBlank()) names[code] = name
        }
        require(names.isNotEmpty()) { "Province catalog is empty." }
        return names
    }
}

internal object DatasetMetadataDtoMapper {
    fun map(dto: MetadataDto) = com.geoops.app.domain.model.DatasetMetadata(
        schemaVersion = dto.schemaVersion,
        datasetId = dto.datasetId,
        datasetVersion = dto.datasetVersion,
        label = dto.label,
        synthetic = dto.synthetic,
        provenance = dto.provenance,
        timeZone = dto.timeZone,
    )
}

internal fun FacilityDto.toDomain(position: com.geoops.app.domain.model.GraphPosition) =
    com.geoops.app.domain.model.Facility(
        id = id,
        name = name,
        regionCode = regionCode,
        coordinates = coordinates.toDomain(),
        position = position,
    )

internal fun AssetDto.toDomain(position: com.geoops.app.domain.model.GraphPosition) =
    com.geoops.app.domain.model.Asset(
        id = id,
        name = name,
        facilityId = facilityId,
        regionCode = regionCode,
        coordinates = coordinates.toDomain(),
        position = position,
    )

internal fun ActivityDto.toDomain(sourceOrder: Int): com.geoops.app.domain.model.Activity {
    val instant = DatasetRules.parseTimestamp(timestamp)
    return com.geoops.app.domain.model.Activity(
        id = id,
        assetId = assetId,
        timestamp = instant,
        localDate = DatasetRules.localDate(instant),
        regionCode = regionCode,
        category = category,
        status = com.geoops.app.domain.model.ActivityStatus.fromWire(status),
        coordinates = coordinates.toDomain(),
        value = value,
        unit = unit,
        sourceOrder = sourceOrder,
    )
}

internal fun RelationshipDto.toDomain() =
    com.geoops.app.domain.model.Relationship(
        id = id,
        source = EndpointDtoMapper.map(source),
        target = EndpointDtoMapper.map(target),
        kind = com.geoops.app.domain.model.RelationshipKind.fromWire(kind),
        weight = weight,
    )

internal fun CoordinatesDto.toDomain() =
    com.geoops.app.domain.model.Coordinates(longitude = longitude, latitude = latitude)

internal object EndpointDtoMapper {
    fun map(dto: EndpointDto) = com.geoops.app.domain.model.Endpoint(
        type = com.geoops.app.domain.model.EntityType.fromWire(dto.type),
        id = dto.id,
    )
}
