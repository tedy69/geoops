package com.geoops.app

import com.geoops.app.domain.analytics.AnalyticsEngine
import com.geoops.app.domain.model.ActiveAsset
import com.geoops.app.domain.model.ActivityPage
import com.geoops.app.domain.model.DatasetInfo
import com.geoops.app.domain.model.DatasetRecords
import com.geoops.app.domain.model.Filter
import com.geoops.app.domain.model.RecordDetail
import com.geoops.app.domain.model.Selection
import com.geoops.app.domain.model.TableOptions
import com.geoops.app.domain.model.WorkspaceSnapshot
import com.geoops.app.domain.repository.GeoOpsRepository

class TestRepository(
    val dataset: DatasetRecords = TestDatasets.loadDataset("fixture"),
) : GeoOpsRepository {
    var failDetail = false
    var failWorkspace = false
    var failActiveAssets = false
    val activeAssetFilters = mutableListOf<Filter>()

    override suspend fun initialize(): Result<DatasetInfo> = Result.success(buildDatasetInfo())

    override suspend fun datasetInfo(): Result<DatasetInfo> = Result.success(buildDatasetInfo())

    override suspend fun loadWorkspace(filter: Filter): Result<WorkspaceSnapshot> {
        if (failWorkspace) return Result.failure(IllegalStateException("workspace failed"))
        return Result.success(AnalyticsEngine.workspaceFromDataset(dataset, filter))
    }

    override suspend fun loadActivityPage(filter: Filter, options: TableOptions): Result<ActivityPage> =
        Result.success(AnalyticsEngine.activityPageFromDataset(dataset, filter, options))

    override suspend fun loadDetail(selection: Selection): Result<RecordDetail> {
        if (failDetail) return Result.failure(IllegalStateException("detail failed"))
        return runCatching {
            when (selection) {
                is Selection.Activity -> {
                    val activity = dataset.activities.first { it.id == selection.id }
                    val asset = dataset.assets.first { it.id == activity.assetId }
                    val facility = dataset.facilities.first { it.id == asset.facilityId }
                    RecordDetail.ActivityDetail(activity, asset, facility)
                }
                is Selection.Asset -> {
                    val asset = dataset.assets.first { it.id == selection.id }
                    val facility = dataset.facilities.first { it.id == asset.facilityId }
                    RecordDetail.AssetDetail(asset, facility)
                }
                is Selection.Facility -> {
                    val facility = dataset.facilities.first { it.id == selection.id }
                    RecordDetail.FacilityDetail(facility)
                }
            }
        }
    }

    override suspend fun loadActiveAssets(filter: Filter): Result<List<ActiveAsset>> {
        activeAssetFilters += filter
        if (failActiveAssets) return Result.failure(IllegalStateException("active assets failed"))
        val matchingAssetIds = dataset.activities
            .filter { AnalyticsEngine.matches(filter, it) }
            .map { it.assetId }
            .toSet()
        return Result.success(
            dataset.assets.filter { it.id in matchingAssetIds }.map { asset ->
                ActiveAsset(
                    id = asset.id,
                    name = asset.name,
                    facilityId = asset.facilityId,
                    regionCode = asset.regionCode,
                    regionName = dataset.regions[asset.regionCode] ?: asset.regionCode,
                    coordinates = asset.coordinates,
                )
            },
        )
    }

    private fun buildDatasetInfo(): DatasetInfo {
        val coverage = AnalyticsEngine.coverageOf(dataset.activities)
        val usedRegions = dataset.activities.map { it.regionCode }.distinct().sorted()
        return DatasetInfo(
            revision = dataset.metadata.datasetVersion,
            metadata = dataset.metadata,
            activityCount = dataset.activities.size,
            assetCount = dataset.assets.size,
            facilityCount = dataset.facilities.size,
            relationshipCount = dataset.relationships.size,
            firstDate = coverage?.first,
            lastDate = coverage?.second,
            categories = dataset.activities.map { it.category }.distinct().sorted(),
            regionNames = usedRegions.associateWith { dataset.regions.getValue(it) },
            totalEntityCount = dataset.assets.size + dataset.facilities.size,
        )
    }
}
