package com.geoops.app.core.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.geoops.app.data.local.dao.ActivityDao
import com.geoops.app.data.local.dao.DatasetDao
import com.geoops.app.data.local.dao.PlaceDao
import com.geoops.app.data.local.dao.RelationshipDao
import com.geoops.app.data.local.entity.ActivityEntity
import com.geoops.app.data.local.entity.AssetEntity
import com.geoops.app.data.local.entity.DatasetMetadataEntity
import com.geoops.app.data.local.entity.FacilityEntity
import com.geoops.app.data.local.entity.RegionEntity
import com.geoops.app.data.local.entity.RelationshipEntity

@Database(
    entities = [
        DatasetMetadataEntity::class,
        RegionEntity::class,
        FacilityEntity::class,
        AssetEntity::class,
        ActivityEntity::class,
        RelationshipEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class GeoOpsDatabase : RoomDatabase() {
    abstract fun datasetDao(): DatasetDao
    abstract fun placeDao(): PlaceDao
    abstract fun activityDao(): ActivityDao
    abstract fun relationshipDao(): RelationshipDao
}
