package com.geoops.app.data.mapper

import com.geoops.app.data.local.entity.ActiveAssetRow
import com.geoops.app.data.local.entity.ActivityEntity
import com.geoops.app.data.local.entity.ActivityWithNamesRow
import com.geoops.app.data.local.entity.AssetEntity
import com.geoops.app.data.local.entity.DatasetMetadataEntity
import com.geoops.app.data.local.entity.FacilityEntity
import com.geoops.app.data.local.entity.RegionEntity
import com.geoops.app.data.local.entity.RelationshipEntity
import com.geoops.app.domain.model.ActiveAsset
import com.geoops.app.domain.model.Activity
import com.geoops.app.domain.model.ActivityRow
import com.geoops.app.domain.model.ActivityStatus
import com.geoops.app.domain.model.Asset
import com.geoops.app.domain.model.Coordinates
import com.geoops.app.domain.model.DatasetMetadata
import com.geoops.app.domain.model.Endpoint
import com.geoops.app.domain.model.EntityType
import com.geoops.app.domain.model.Facility
import com.geoops.app.domain.model.GraphPosition
import com.geoops.app.domain.model.Region
import com.geoops.app.domain.model.Relationship
import com.geoops.app.domain.model.RelationshipKind
import java.time.Instant
import java.time.LocalDate

fun DatasetMetadata.toEntity() = DatasetMetadataEntity(
    schemaVersion = schemaVersion,
    datasetId = datasetId,
    datasetVersion = datasetVersion,
    label = label,
    synthetic = synthetic,
    provenance = provenance,
    timeZone = timeZone,
)

fun DatasetMetadataEntity.toDomain() = DatasetMetadata(
    schemaVersion = schemaVersion,
    datasetId = datasetId,
    datasetVersion = datasetVersion,
    label = label,
    synthetic = synthetic,
    provenance = provenance,
    timeZone = timeZone,
)

fun Region.toEntity() = RegionEntity(code = code, name = name)

fun RegionEntity.toDomain() = Region(code = code, name = name)

fun Facility.toEntity() = FacilityEntity(
    id = id,
    name = name,
    regionCode = regionCode,
    longitude = coordinates.longitude,
    latitude = coordinates.latitude,
    graphX = position.x,
    graphY = position.y,
)

fun FacilityEntity.toDomain() = Facility(
    id = id,
    name = name,
    regionCode = regionCode,
    coordinates = Coordinates(longitude = longitude, latitude = latitude),
    position = GraphPosition(x = graphX, y = graphY),
)

fun Asset.toEntity() = AssetEntity(
    id = id,
    name = name,
    facilityId = facilityId,
    regionCode = regionCode,
    longitude = coordinates.longitude,
    latitude = coordinates.latitude,
    graphX = position.x,
    graphY = position.y,
)

fun AssetEntity.toDomain() = Asset(
    id = id,
    name = name,
    facilityId = facilityId,
    regionCode = regionCode,
    coordinates = Coordinates(longitude = longitude, latitude = latitude),
    position = GraphPosition(x = graphX, y = graphY),
)

fun Activity.toEntity() = ActivityEntity(
    id = id,
    assetId = assetId,
    timestampIso = timestamp.toString(),
    timestampEpochMillis = timestamp.toEpochMilli(),
    localDate = localDate.toString(),
    regionCode = regionCode,
    category = category,
    status = status.wire,
    longitude = coordinates.longitude,
    latitude = coordinates.latitude,
    value = value,
    unit = unit,
    sourceOrder = sourceOrder,
)

fun ActivityEntity.toDomain() = Activity(
    id = id,
    assetId = assetId,
    timestamp = Instant.parse(timestampIso),
    localDate = LocalDate.parse(localDate),
    regionCode = regionCode,
    category = category,
    status = ActivityStatus.fromWire(status),
    coordinates = Coordinates(longitude = longitude, latitude = latitude),
    value = value,
    unit = unit,
    sourceOrder = sourceOrder,
)

fun ActivityWithNamesRow.toDomain() = ActivityRow(
    activity = activity.toDomain(),
    assetName = assetName,
    regionName = regionName,
)

fun ActiveAssetRow.toDomain() = ActiveAsset(
    id = id,
    name = name,
    facilityId = facilityId,
    regionCode = regionCode,
    regionName = regionName,
    coordinates = Coordinates(longitude = longitude, latitude = latitude),
)

fun Relationship.toEntity() = RelationshipEntity(
    id = id,
    sourceType = source.type.wire,
    sourceId = source.id,
    targetType = target.type.wire,
    targetId = target.id,
    sourceNodeId = source.nodeId,
    targetNodeId = target.nodeId,
    kind = kind.wire,
    weight = weight,
)

fun RelationshipEntity.toDomain() = Relationship(
    id = id,
    source = Endpoint(type = EntityType.fromWire(sourceType), id = sourceId),
    target = Endpoint(type = EntityType.fromWire(targetType), id = targetId),
    kind = RelationshipKind.fromWire(kind),
    weight = weight,
)
