package com.geoops.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RawQuery
import androidx.sqlite.db.SupportSQLiteQuery
import com.geoops.app.data.local.entity.ActiveAssetRow
import com.geoops.app.data.local.entity.ActivityEntity
import com.geoops.app.data.local.entity.ActivityWithNamesRow
import com.geoops.app.data.local.entity.AssetEntity
import com.geoops.app.data.local.entity.DatasetMetadataEntity
import com.geoops.app.data.local.entity.FacilityEntity
import com.geoops.app.data.local.entity.RegionEntity
import com.geoops.app.data.local.entity.RelationshipEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DatasetDao {
    @Query("SELECT * FROM dataset_metadata WHERE id = 1")
    suspend fun metadata(): DatasetMetadataEntity?

    @Query("SELECT * FROM dataset_metadata WHERE id = 1")
    fun observeMetadata(): Flow<DatasetMetadataEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMetadata(metadata: DatasetMetadataEntity)

    @Query("SELECT * FROM regions ORDER BY name")
    suspend fun regions(): List<RegionEntity>

    @Query("SELECT DISTINCT category FROM activities ORDER BY category")
    suspend fun categories(): List<String>

    @Query("SELECT DISTINCT regionCode FROM activities ORDER BY regionCode")
    suspend fun usedRegionCodes(): List<String>

    @Query("SELECT COUNT(*) FROM activities")
    suspend fun activityCount(): Int

    @Query("SELECT COUNT(*) FROM assets")
    suspend fun assetCount(): Int

    @Query("SELECT COUNT(*) FROM facilities")
    suspend fun facilityCount(): Int

    @Query("SELECT COUNT(*) FROM relationships")
    suspend fun relationshipCount(): Int

    @Query("SELECT MIN(localDate) FROM activities")
    suspend fun firstDate(): String?

    @Query("SELECT MAX(localDate) FROM activities")
    suspend fun lastDate(): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRegions(regions: List<RegionEntity>)

    @Query("DELETE FROM regions")
    suspend fun clearRegions()
}

@Dao
interface PlaceDao {
    @Query("SELECT * FROM facilities")
    suspend fun facilities(): List<FacilityEntity>

    @Query("SELECT * FROM assets")
    suspend fun assets(): List<AssetEntity>

    @Query("SELECT * FROM facilities WHERE id = :id")
    suspend fun facility(id: String): FacilityEntity?

    @Query("SELECT * FROM assets WHERE id = :id")
    suspend fun asset(id: String): AssetEntity?

    @RawQuery(observedEntities = [ActivityEntity::class, AssetEntity::class, RegionEntity::class])
    suspend fun activeAssets(query: SupportSQLiteQuery): List<ActiveAssetRow>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFacilities(facilities: List<FacilityEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAssets(assets: List<AssetEntity>)

    @Query("DELETE FROM assets")
    suspend fun clearAssets()

    @Query("DELETE FROM facilities")
    suspend fun clearFacilities()
}

@Dao
interface ActivityDao {
    @Query("SELECT * FROM activities WHERE id = :id")
    suspend fun activity(id: String): ActivityEntity?

    @RawQuery(observedEntities = [ActivityEntity::class, AssetEntity::class, RegionEntity::class])
    suspend fun rawActivities(query: SupportSQLiteQuery): List<ActivityWithNamesRow>

    @RawQuery(observedEntities = [ActivityEntity::class, AssetEntity::class, RegionEntity::class])
    suspend fun rawCount(query: SupportSQLiteQuery): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(activities: List<ActivityEntity>)

    @Query("DELETE FROM activities")
    suspend fun clear()
}

@Dao
interface RelationshipDao {
    @Query("SELECT * FROM relationships ORDER BY id")
    suspend fun all(): List<RelationshipEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(relationships: List<RelationshipEntity>)

    @Query("DELETE FROM relationships")
    suspend fun clear()
}
