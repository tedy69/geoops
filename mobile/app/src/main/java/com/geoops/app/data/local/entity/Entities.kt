package com.geoops.app.data.local.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "dataset_metadata")
data class DatasetMetadataEntity(
    @PrimaryKey val id: Int = 1,
    val schemaVersion: Int,
    val datasetId: String,
    val datasetVersion: Int,
    val label: String,
    val synthetic: Boolean,
    val provenance: String,
    val timeZone: String,
)

@Entity(tableName = "regions")
data class RegionEntity(
    @PrimaryKey val code: String,
    val name: String,
)

@Entity(
    tableName = "facilities",
    foreignKeys = [
        ForeignKey(
            entity = RegionEntity::class,
            parentColumns = ["code"],
            childColumns = ["regionCode"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index("regionCode")],
)
data class FacilityEntity(
    @PrimaryKey val id: String,
    val name: String,
    val regionCode: String,
    val longitude: Double,
    val latitude: Double,
    val graphX: Double,
    val graphY: Double,
)

@Entity(
    tableName = "assets",
    foreignKeys = [
        ForeignKey(
            entity = FacilityEntity::class,
            parentColumns = ["id"],
            childColumns = ["facilityId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = RegionEntity::class,
            parentColumns = ["code"],
            childColumns = ["regionCode"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [Index("facilityId"), Index("regionCode")],
)
data class AssetEntity(
    @PrimaryKey val id: String,
    val name: String,
    val facilityId: String,
    val regionCode: String,
    val longitude: Double,
    val latitude: Double,
    val graphX: Double,
    val graphY: Double,
)

@Entity(
    tableName = "activities",
    foreignKeys = [
        ForeignKey(
            entity = AssetEntity::class,
            parentColumns = ["id"],
            childColumns = ["assetId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = RegionEntity::class,
            parentColumns = ["code"],
            childColumns = ["regionCode"],
            onDelete = ForeignKey.RESTRICT,
        ),
    ],
    indices = [
        Index("assetId"),
        Index("localDate"),
        Index("regionCode"),
        Index("category"),
        Index(value = ["localDate", "regionCode", "category"]),
    ],
)
data class ActivityEntity(
    @PrimaryKey val id: String,
    val assetId: String,
    val timestampIso: String,
    val timestampEpochMillis: Long,
    val localDate: String,
    val regionCode: String,
    val category: String,
    val status: String,
    val longitude: Double,
    val latitude: Double,
    val value: Double,
    val unit: String,
    val sourceOrder: Int,
)

@Entity(
    tableName = "relationships",
    indices = [Index("sourceNodeId"), Index("targetNodeId")],
)
data class RelationshipEntity(
    @PrimaryKey val id: String,
    val sourceType: String,
    val sourceId: String,
    val targetType: String,
    val targetId: String,
    val sourceNodeId: String,
    val targetNodeId: String,
    val kind: String,
    val weight: Double,
)

data class ActivityWithNamesRow(
    @Embedded val activity: ActivityEntity,
    val assetName: String,
    val regionName: String,
)

data class ActiveAssetRow(
    val id: String,
    val name: String,
    val facilityId: String,
    val regionCode: String,
    val regionName: String,
    val longitude: Double,
    val latitude: Double,
)
