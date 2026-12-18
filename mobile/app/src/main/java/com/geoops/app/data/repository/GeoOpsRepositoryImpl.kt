package com.geoops.app.data.repository

import com.geoops.app.data.local.dao.ActivityDao
import com.geoops.app.data.local.dao.DatasetDao
import com.geoops.app.data.local.dao.PlaceDao
import com.geoops.app.data.local.dao.RelationshipDao
import com.geoops.app.data.local.seed.DatabaseSeeder
import com.geoops.app.data.mapper.toDomain
import com.geoops.app.di.IoDispatcher
import com.geoops.app.domain.analytics.AnalyticsEngine
import com.geoops.app.domain.model.ActiveAsset
import com.geoops.app.domain.model.Activity
import com.geoops.app.domain.model.ActivityPage
import com.geoops.app.domain.model.DatasetInfo
import com.geoops.app.domain.model.Filter
import com.geoops.app.domain.model.FilterRules
import com.geoops.app.domain.model.RecordDetail
import com.geoops.app.domain.model.Selection
import com.geoops.app.domain.model.TableOptions
import com.geoops.app.domain.model.WorkspaceSnapshot
import com.geoops.app.domain.repository.GeoOpsRepository
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

@Singleton
class GeoOpsRepositoryImpl @Inject constructor(
    private val seeder: DatabaseSeeder,
    private val datasetDao: DatasetDao,
    private val placeDao: PlaceDao,
    private val activityDao: ActivityDao,
    private val relationshipDao: RelationshipDao,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : GeoOpsRepository {
    override suspend fun initialize(): Result<DatasetInfo> = perform {
        seeder.seedIfNeeded()
        info()
    }

    override suspend fun datasetInfo(): Result<DatasetInfo> = perform { info() }

    override suspend fun loadWorkspace(filter: Filter): Result<WorkspaceSnapshot> = perform {
        val regions = regionNames()
        FilterRules.validate(filter, regions.keys)
        val rows = activityDao.rawActivities(ActivitySqlBuilder.filteredActivities(filter))
        val activities = rows.map { it.activity.toDomain() }
        val coverage = coverage()
        val previousCount = FilterRules.previousPeriod(filter, coverage)?.let { (start, end) ->
            val previousFilter = Filter(
                startInclusive = start,
                endExclusive = end,
                categories = filter.categories,
                regionCodes = filter.regionCodes,
            )
            activityDao.rawCount(ActivitySqlBuilder.count(previousFilter))
        }
        val assets = placeDao.assets().associate { it.id to it.toDomain() }
        val facilities = placeDao.facilities().associate { it.id to it.toDomain() }
        val relationships = relationshipDao.all().map { it.toDomain() }
        AnalyticsEngine.buildWorkspace(
            filter = filter,
            matchingActivities = activities,
            previousCount = previousCount,
            assetsById = assets,
            facilitiesById = facilities,
            relationships = relationships,
            regions = regions,
            coverage = coverage,
        )
    }

    override suspend fun loadActivityPage(
        filter: Filter,
        options: TableOptions,
    ): Result<ActivityPage> = perform {
        val regions = regionNames()
        FilterRules.validate(filter, regions.keys)
        FilterRules.validateTable(options)
        val total = activityDao.rawCount(ActivitySqlBuilder.count(filter, options.search))
        val rows = if (total == 0) emptyList() else {
            activityDao.rawActivities(ActivitySqlBuilder.page(filter, options))
        }
        ActivityPage(
            page = options.page,
            pageSize = options.pageSize,
            totalCount = total,
            items = rows.map { it.activity.toDomain() },
            assetNames = rows.associate { it.activity.assetId to it.assetName },
        )
    }

    override suspend fun loadActiveAssets(filter: Filter): Result<List<ActiveAsset>> = perform {
        val regions = regionNames()
        FilterRules.validate(filter, regions.keys)
        placeDao.activeAssets(ActivitySqlBuilder.activeAssets(filter)).map { it.toDomain() }
    }

    override suspend fun loadDetail(selection: Selection): Result<RecordDetail> = perform {
        when (selection) {
            is Selection.Activity -> {
                val activity = activityDao.activity(selection.id)
                    ?: throw NoSuchElementException("That record is not in the current dataset.")
                val asset = placeDao.asset(activity.assetId)
                    ?: throw NoSuchElementException("The linked asset is unavailable.")
                val facility = placeDao.facility(asset.facilityId)
                    ?: throw NoSuchElementException("The linked facility is unavailable.")
                RecordDetail.ActivityDetail(
                    activity = activity.toDomain(),
                    asset = asset.toDomain(),
                    facility = facility.toDomain(),
                )
            }
            is Selection.Asset -> {
                val asset = placeDao.asset(selection.id)
                    ?: throw NoSuchElementException("That asset is not in the current dataset.")
                val facility = placeDao.facility(asset.facilityId)
                    ?: throw NoSuchElementException("The linked facility is unavailable.")
                RecordDetail.AssetDetail(asset = asset.toDomain(), facility = facility.toDomain())
            }
            is Selection.Facility -> {
                val facility = placeDao.facility(selection.id)
                    ?: throw NoSuchElementException("That facility is not in the current dataset.")
                RecordDetail.FacilityDetail(facility = facility.toDomain())
            }
        }
    }

    private suspend fun info(): DatasetInfo {
        val metadata = datasetDao.metadata()?.toDomain()
            ?: throw IllegalStateException("Dataset metadata is unavailable. Retry to seed the local database.")
        val regionMap = regionNames()
        val usedRegions = datasetDao.usedRegionCodes()
        val first = datasetDao.firstDate()?.let(LocalDate::parse)
        val last = datasetDao.lastDate()?.let(LocalDate::parse)
        val facilities = placeDao.facilities()
        val assets = placeDao.assets()
        return DatasetInfo(
            revision = metadata.datasetVersion,
            metadata = metadata,
            activityCount = datasetDao.activityCount(),
            assetCount = assets.size,
            facilityCount = facilities.size,
            relationshipCount = datasetDao.relationshipCount(),
            firstDate = first,
            lastDate = last,
            categories = datasetDao.categories(),
            regionNames = usedRegions.mapNotNull { code -> regionMap[code]?.let { code to it } }.toMap(),
            totalEntityCount = assets.size + facilities.size,
        )
    }

    private suspend fun regionNames(): Map<String, String> =
        datasetDao.regions().associate { it.code to it.name }

    private suspend fun coverage(): Pair<LocalDate, LocalDate>? {
        val first = datasetDao.firstDate()?.let(LocalDate::parse)
        val last = datasetDao.lastDate()?.let(LocalDate::parse)
        return if (first != null && last != null) first to last else null
    }

    private suspend fun <T> perform(block: suspend () -> T): Result<T> = withContext(ioDispatcher) {
        try {
            Result.success(block())
        } catch (error: CancellationException) {
            throw error
        } catch (error: Throwable) {
            Result.failure(error)
        }
    }
}
