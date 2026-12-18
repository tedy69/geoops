package com.geoops.app.domain.repository

import com.geoops.app.domain.model.ActiveAsset
import com.geoops.app.domain.model.ActivityPage
import com.geoops.app.domain.model.DatasetInfo
import com.geoops.app.domain.model.Filter
import com.geoops.app.domain.model.RecordDetail
import com.geoops.app.domain.model.Selection
import com.geoops.app.domain.model.TableOptions
import com.geoops.app.domain.model.WorkspaceSnapshot

interface GeoOpsRepository {
    suspend fun initialize(): Result<DatasetInfo>
    suspend fun datasetInfo(): Result<DatasetInfo>
    suspend fun loadWorkspace(filter: Filter): Result<WorkspaceSnapshot>
    suspend fun loadActivityPage(filter: Filter, options: TableOptions): Result<ActivityPage>
    suspend fun loadDetail(selection: Selection): Result<RecordDetail>
    suspend fun loadActiveAssets(filter: Filter): Result<List<ActiveAsset>>
}
