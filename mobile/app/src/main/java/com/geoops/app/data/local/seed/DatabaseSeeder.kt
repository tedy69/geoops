package com.geoops.app.data.local.seed

import androidx.room.withTransaction
import com.geoops.app.core.database.GeoOpsDatabase
import com.geoops.app.data.local.dao.ActivityDao
import com.geoops.app.data.local.dao.DatasetDao
import com.geoops.app.data.local.dao.PlaceDao
import com.geoops.app.data.local.dao.RelationshipDao
import com.geoops.app.data.mapper.toEntity
import com.geoops.app.domain.model.DatasetRecords
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException

@Singleton
class DatabaseSeeder @Inject constructor(
    private val database: GeoOpsDatabase,
    private val source: DatasetSource,
    private val datasetDao: DatasetDao,
    private val placeDao: PlaceDao,
    private val activityDao: ActivityDao,
    private val relationshipDao: RelationshipDao,
) {
    suspend fun seedIfNeeded() {
        val existing = datasetDao.metadata()
        val records = try {
            source.load()
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            if (existing != null) return
            throw error
        }
        if (existing != null &&
            existing.datasetId == records.metadata.datasetId &&
            existing.datasetVersion == records.metadata.datasetVersion &&
            countsMatch(records)
        ) {
            return
        }
        try {
            database.withTransaction {
                replaceAll(records)
            }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            if (existing == null) throw error
        }
    }

    private suspend fun countsMatch(records: DatasetRecords): Boolean =
        datasetDao.activityCount() == records.activities.size &&
            datasetDao.assetCount() == records.assets.size &&
            datasetDao.facilityCount() == records.facilities.size &&
            datasetDao.relationshipCount() == records.relationships.size

    private suspend fun replaceAll(records: DatasetRecords) {
        relationshipDao.clear()
        activityDao.clear()
        placeDao.clearAssets()
        placeDao.clearFacilities()
        datasetDao.clearRegions()

        datasetDao.upsertMetadata(records.metadata.toEntity())
        datasetDao.insertRegions(records.regions.map { (code, name) ->
            com.geoops.app.domain.model.Region(code, name).toEntity()
        })
        placeDao.insertFacilities(records.facilities.map { it.toEntity() })
        placeDao.insertAssets(records.assets.map { it.toEntity() })
        activityDao.insertAll(records.activities.map { it.toEntity() })
        relationshipDao.insertAll(records.relationships.map { it.toEntity() })
    }
}
