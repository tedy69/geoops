package com.geoops.app.feature.workspace

import androidx.lifecycle.SavedStateHandle
import com.geoops.app.TestDatasets
import com.geoops.app.domain.analytics.AnalyticsEngine
import com.geoops.app.domain.model.ActiveAsset
import com.geoops.app.domain.model.ActivityPage
import com.geoops.app.domain.model.DatasetInfo
import com.geoops.app.domain.model.DatasetRecords
import com.geoops.app.domain.model.Filter
import com.geoops.app.domain.model.PlaybackSpeed
import com.geoops.app.domain.model.RecordDetail
import com.geoops.app.domain.model.Selection
import com.geoops.app.domain.model.SortColumn
import com.geoops.app.domain.model.SortDirection
import com.geoops.app.domain.model.TableOptions
import com.geoops.app.domain.model.WorkspaceSnapshot
import com.geoops.app.domain.repository.GeoOpsRepository
import com.geoops.app.feature.detail.DetailUiState
import com.geoops.app.feature.detail.DetailViewModel
import java.time.LocalDate
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description

@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    private val dispatcher: TestDispatcher = StandardTestDispatcher(),
) : TestWatcher() {
    override fun starting(description: Description) {
        Dispatchers.setMain(dispatcher)
    }

    override fun finished(description: Description) {
        Dispatchers.resetMain()
    }
}

private class FakeRepository(
    private val dataset: DatasetRecords = TestDatasets.loadDataset("fixture"),
) : GeoOpsRepository {
    var failInitialize = false
    var failWorkspace = false
    var failTable = false
    var workspaceGate: CompletableDeferred<Unit>? = null
    var tableGate: CompletableDeferred<Unit>? = null
    val workspaceCalls = mutableListOf<Filter>()
    val tableCalls = mutableListOf<Pair<Filter, TableOptions>>()

    override suspend fun initialize(): Result<DatasetInfo> =
        if (failInitialize) Result.failure(IllegalStateException("seed failed"))
        else Result.success(buildDatasetInfo())

    override suspend fun datasetInfo(): Result<DatasetInfo> = Result.success(buildDatasetInfo())

    override suspend fun loadWorkspace(filter: Filter): Result<WorkspaceSnapshot> {
        workspaceCalls += filter
        val gate = workspaceGate
        workspaceGate = null
        gate?.await()
        if (failWorkspace) return Result.failure(IllegalStateException("workspace failed"))
        return Result.success(AnalyticsEngine.workspaceFromDataset(dataset, filter))
    }

    override suspend fun loadActivityPage(filter: Filter, options: TableOptions): Result<ActivityPage> {
        tableCalls += filter to options
        val gate = tableGate
        tableGate = null
        gate?.await()
        if (failTable) return Result.failure(IllegalStateException("table failed"))
        return Result.success(AnalyticsEngine.activityPageFromDataset(dataset, filter, options))
    }

    override suspend fun loadActiveAssets(filter: Filter): Result<List<ActiveAsset>> {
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

    override suspend fun loadDetail(selection: Selection): Result<RecordDetail> {
        return when (selection) {
            is Selection.Activity -> {
                val activity = dataset.activities.firstOrNull { it.id == selection.id }
                    ?: return Result.failure(NoSuchElementException("That record is not in the current dataset."))
                val asset = dataset.assets.first { it.id == activity.assetId }
                val facility = dataset.facilities.first { it.id == asset.facilityId }
                Result.success(RecordDetail.ActivityDetail(activity, asset, facility))
            }
            is Selection.Asset -> {
                val asset = dataset.assets.firstOrNull { it.id == selection.id }
                    ?: return Result.failure(NoSuchElementException("That asset is not in the current dataset."))
                val facility = dataset.facilities.first { it.id == asset.facilityId }
                Result.success(RecordDetail.AssetDetail(asset, facility))
            }
            is Selection.Facility -> {
                val facility = dataset.facilities.firstOrNull { it.id == selection.id }
                    ?: return Result.failure(NoSuchElementException("That facility is not in the current dataset."))
                Result.success(RecordDetail.FacilityDetail(facility))
            }
        }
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

@OptIn(ExperimentalCoroutinesApi::class)
class WorkspaceViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun initializationLoadsDashboardAndFirstPage() = runTest {
        val repository = FakeRepository()
        val viewModel = WorkspaceViewModel(repository)
        advanceUntilIdle()
        val state = viewModel.state.value
        assertFalse(state.initializing)
        assertNull(state.initializationError)
        assertEquals(36, state.dataset?.activityCount)
        assertEquals(36, state.workspace?.summary?.activityCount)
        assertEquals(25, state.table?.items?.size)
        assertEquals(36, state.table?.totalCount)
        assertEquals(Filter.All, state.filter)
        assertEquals(1, repository.workspaceCalls.size)
        assertEquals(1, repository.tableCalls.size)
    }

    @Test
    fun applyFilterResetsPageAndReloadsBothViews() = runTest {
        val repository = FakeRepository()
        val viewModel = WorkspaceViewModel(repository)
        advanceUntilIdle()
        viewModel.requestPage(1)
        advanceUntilIdle()
        assertEquals(1, viewModel.state.value.tableOptions.page)

        val filter = Filter(categories = listOf("inspection"))
        viewModel.applyFilter(filter)
        advanceUntilIdle()
        val state = viewModel.state.value
        assertEquals(filter, state.filter)
        assertEquals(0, state.tableOptions.page)
        assertEquals(filter, repository.workspaceCalls.last())
        assertEquals(filter, repository.tableCalls.last().first)
        assertEquals(0, repository.tableCalls.last().second.page)
        assertTrue(state.table?.totalCount ?: 0 < 36)

        viewModel.clearFilters()
        advanceUntilIdle()
        assertEquals(Filter.All, viewModel.state.value.filter)
        assertEquals(36, viewModel.state.value.workspace?.summary?.activityCount)
    }

    @Test
    fun timelinePlaybackStepsWindowStopsWhenPausedAndRestoresPreviousScope() = runTest {
        val repository = FakeRepository()
        val viewModel = WorkspaceViewModel(repository)
        advanceUntilIdle()

        viewModel.openPlayback()
        advanceUntilIdle()
        val opened = viewModel.state.value
        assertTrue(opened.playback.open)
        assertFalse(opened.playback.playing)
        assertEquals(0, opened.playback.positionIndex)
        assertEquals(108, opened.playback.maxStep)
        assertEquals("2025-05-31", opened.filter.startInclusive.toString())
        assertEquals("2025-06-07", opened.filter.endExclusive.toString())

        viewModel.togglePlayback()
        advanceTimeBy(700)
        runCurrent()
        assertEquals(1, viewModel.state.value.playback.positionIndex)
        assertEquals("2025-06-01", viewModel.state.value.filter.startInclusive.toString())
        assertEquals("2025-06-08", viewModel.state.value.filter.endExclusive.toString())

        viewModel.togglePlayback()
        val callsPaused = repository.workspaceCalls.size
        advanceTimeBy(3000)
        runCurrent()
        assertEquals(callsPaused, repository.workspaceCalls.size)

        viewModel.resetPlayback()
        advanceUntilIdle()
        assertEquals(0, viewModel.state.value.playback.positionIndex)
        assertEquals("2025-05-31", viewModel.state.value.filter.startInclusive.toString())

        viewModel.setPlaybackSpeed(com.geoops.app.domain.model.PlaybackSpeed.Double)
        viewModel.togglePlayback()
        advanceTimeBy(350)
        runCurrent()
        assertEquals(1, viewModel.state.value.playback.positionIndex)

        viewModel.seekPlayback(108)
        advanceUntilIdle()
        assertEquals(108, viewModel.state.value.playback.positionIndex)
        assertEquals("2025-09-22", viewModel.state.value.filter.endExclusive?.minusDays(1).toString())

        viewModel.togglePlayback()
        runCurrent()
        assertTrue(viewModel.state.value.playback.playing)
        assertEquals(0, viewModel.state.value.playback.positionIndex)
        assertEquals("2025-05-31", viewModel.state.value.filter.startInclusive.toString())
        advanceTimeBy(350)
        runCurrent()
        assertEquals(1, viewModel.state.value.playback.positionIndex)
        assertEquals("2025-06-01", viewModel.state.value.filter.startInclusive.toString())
        viewModel.pausePlayback()

        viewModel.closePlayback()
        advanceUntilIdle()
        assertFalse(viewModel.state.value.playback.open)
        assertEquals(Filter.All, viewModel.state.value.filter)
        assertEquals(Filter.All, repository.workspaceCalls.last())
    }

    @Test
    fun playbackWindowCommitKeepsFilterAnalyticsAndTableSynchronizedWithoutLoadingFlicker() = runTest {
        val repository = FakeRepository()
        val viewModel = WorkspaceViewModel(repository)
        advanceUntilIdle()
        val initialWorkspace = viewModel.analyticsState.value.workspace
        val initialTable = viewModel.tableState.value.table
        val workspaceGate = CompletableDeferred<Unit>()
        val tableGate = CompletableDeferred<Unit>()
        repository.workspaceGate = workspaceGate
        repository.tableGate = tableGate

        viewModel.openPlayback()
        runCurrent()
        assertTrue(viewModel.playbackState.value.open)
        assertEquals(Filter.All, viewModel.filterState.value)
        assertSame(initialWorkspace, viewModel.analyticsState.value.workspace)
        assertSame(initialTable, viewModel.tableState.value.table)
        assertFalse(viewModel.analyticsState.value.loading)
        assertFalse(viewModel.tableState.value.tableLoading)
        assertFalse(viewModel.state.value.workspaceLoading)
        assertFalse(viewModel.state.value.tableLoading)

        workspaceGate.complete(Unit)
        runCurrent()
        assertEquals(Filter.All, viewModel.filterState.value)
        assertSame(initialWorkspace, viewModel.analyticsState.value.workspace)
        assertSame(initialTable, viewModel.tableState.value.table)

        tableGate.complete(Unit)
        advanceUntilIdle()
        val committedFilter = viewModel.filterState.value
        assertEquals("2025-05-31", committedFilter.startInclusive.toString())
        assertEquals("2025-06-07", committedFilter.endExclusive.toString())
        assertEquals(committedFilter, viewModel.analyticsState.value.workspace?.filter)
        assertEquals(committedFilter, viewModel.state.value.workspace?.filter)
        assertEquals(0, viewModel.tableState.value.tableOptions.page)
        assertFalse(viewModel.analyticsState.value.loading)
        assertFalse(viewModel.tableState.value.tableLoading)
    }

    @Test
    fun playbackStepsEmitOneAnalyticsAndTableUpdatePerWindowAndStaySeparateFromControls() = runTest {
        val repository = FakeRepository()
        val viewModel = WorkspaceViewModel(repository)
        advanceUntilIdle()
        viewModel.openPlayback()
        advanceUntilIdle()
        val analyticsBeforeControls = viewModel.analyticsState.value
        val tableBeforeControls = viewModel.tableState.value
        val workspaceViewBeforeControls = viewModel.workspaceState.value
        val filterBeforeControls = viewModel.filterState.value
        val workspaceCallsAtOpen = repository.workspaceCalls.size
        val tableCallsAtOpen = repository.tableCalls.size

        viewModel.setPlaybackSpeed(PlaybackSpeed.Double)
        viewModel.togglePlayback()
        runCurrent()
        assertSame(analyticsBeforeControls, viewModel.analyticsState.value)
        assertSame(tableBeforeControls, viewModel.tableState.value)
        assertSame(workspaceViewBeforeControls, viewModel.workspaceState.value)
        assertEquals(filterBeforeControls, viewModel.filterState.value)
        assertEquals(workspaceCallsAtOpen, repository.workspaceCalls.size)
        assertEquals(tableCallsAtOpen, repository.tableCalls.size)

        val analyticsEmissions = mutableListOf<com.geoops.app.feature.workspace.AnalyticsUiState>()
        val tableEmissions = mutableListOf<com.geoops.app.feature.workspace.TableContentState>()
        val analyticsJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.analyticsState.collect { analyticsEmissions += it }
        }
        val tableJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.tableState.collect { tableEmissions += it }
        }
        analyticsEmissions.clear()
        tableEmissions.clear()

        repeat(3) {
            advanceTimeBy(350)
            runCurrent()
        }
        assertEquals(3, viewModel.playbackState.value.positionIndex)
        assertEquals(workspaceCallsAtOpen + 3, repository.workspaceCalls.size)
        assertEquals(tableCallsAtOpen + 3, repository.tableCalls.size)
        assertEquals(3, analyticsEmissions.size)
        assertTrue(tableEmissions.size in 1..3)
        assertTrue(analyticsEmissions.none { it.loading })
        assertTrue(tableEmissions.none { it.tableLoading })
        assertEquals(viewModel.filterState.value, viewModel.analyticsState.value.workspace?.filter)
        analyticsJob.cancel()
        tableJob.cancel()
        viewModel.pausePlayback()
    }

    @Test
    fun rapidSpeedChangesRescheduleWithoutDuplicateSteps() = runTest {
        val repository = FakeRepository()
        val viewModel = WorkspaceViewModel(repository)
        advanceUntilIdle()
        viewModel.openPlayback()
        advanceUntilIdle()
        val callsAtOpen = repository.workspaceCalls.size
        viewModel.setPlaybackSpeed(PlaybackSpeed.Half)
        viewModel.togglePlayback()
        runCurrent()
        advanceTimeBy(300)
        runCurrent()
        assertEquals(0, viewModel.playbackState.value.positionIndex)

        viewModel.setPlaybackSpeed(PlaybackSpeed.Double)
        runCurrent()
        advanceTimeBy(350)
        runCurrent()
        assertEquals(1, viewModel.playbackState.value.positionIndex)
        assertEquals(callsAtOpen + 1, repository.workspaceCalls.size)

        viewModel.setPlaybackSpeed(PlaybackSpeed.Normal)
        runCurrent()
        advanceTimeBy(700)
        runCurrent()
        assertEquals(2, viewModel.playbackState.value.positionIndex)
        assertEquals(callsAtOpen + 2, repository.workspaceCalls.size)
        viewModel.pausePlayback()
    }

    @Test
    fun sortingAndPaginationUpdateTableQueries() = runTest {
        val repository = FakeRepository()
        val viewModel = WorkspaceViewModel(repository)
        advanceUntilIdle()
        assertEquals(SortColumn.Timestamp, viewModel.state.value.tableOptions.sort.column)
        assertEquals(SortDirection.Desc, viewModel.state.value.tableOptions.sort.direction)

        viewModel.sortBy(SortColumn.Asset)
        advanceUntilIdle()
        assertEquals(SortColumn.Asset, viewModel.state.value.tableOptions.sort.column)
        assertEquals(SortDirection.Asc, viewModel.state.value.tableOptions.sort.direction)
        assertEquals(SortColumn.Asset, repository.tableCalls.last().second.sort.column)
        assertEquals(0, repository.tableCalls.last().second.page)

        viewModel.sortBy(SortColumn.Asset)
        advanceUntilIdle()
        assertEquals(SortDirection.Desc, viewModel.state.value.tableOptions.sort.direction)

        viewModel.toggleSortDirection()
        advanceUntilIdle()
        assertEquals(SortDirection.Asc, viewModel.state.value.tableOptions.sort.direction)

        viewModel.requestPage(1)
        advanceUntilIdle()
        assertEquals(1, viewModel.state.value.tableOptions.page)
        assertEquals(11, viewModel.state.value.table?.items?.size)
        assertEquals(1, repository.tableCalls.last().second.page)

        val callsBefore = repository.tableCalls.size
        viewModel.requestPage(-1)
        advanceUntilIdle()
        assertEquals(callsBefore, repository.tableCalls.size)
    }

    @Test
    fun searchIsDebouncedAndClearIsImmediate() = runTest {
        val repository = FakeRepository()
        val viewModel = WorkspaceViewModel(repository)
        advanceUntilIdle()
        val callsAfterInit = repository.tableCalls.size

        viewModel.onSearchChange("Jakarta")
        assertEquals("Jakarta", viewModel.state.value.searchDraft)
        advanceTimeBy(100)
        runCurrent()
        assertEquals(callsAfterInit, repository.tableCalls.size)

        viewModel.onSearchChange("Jak")
        advanceTimeBy(100)
        runCurrent()
        assertEquals(callsAfterInit, repository.tableCalls.size)
        advanceTimeBy(131)
        runCurrent()
        assertEquals(callsAfterInit + 1, repository.tableCalls.size)
        assertEquals("Jak", repository.tableCalls.last().second.search)
        assertEquals(0, repository.tableCalls.last().second.page)

        viewModel.clearSearch()
        advanceUntilIdle()
        assertEquals("", viewModel.state.value.searchDraft)
        assertEquals("", viewModel.state.value.tableOptions.search)
        assertEquals("", repository.tableCalls.last().second.search)
        assertEquals(0, repository.tableCalls.last().second.page)
    }

    @Test
    fun latestFilterResultWinsWhenEarlierRequestIsSlow() = runTest {
        val repository = FakeRepository()
        val viewModel = WorkspaceViewModel(repository)
        advanceUntilIdle()

        val gate = CompletableDeferred<Unit>()
        repository.workspaceGate = gate
        val slow = Filter(categories = listOf("inspection"))
        val latest = Filter(categories = listOf("inventory-check"))
        viewModel.applyFilter(slow)
        runCurrent()
        viewModel.applyFilter(latest)
        runCurrent()
        advanceUntilIdle()
        gate.complete(Unit)
        advanceUntilIdle()

        assertEquals(latest, viewModel.state.value.filter)
        assertEquals(latest, viewModel.state.value.workspace?.filter)
        assertEquals(latest, viewModel.state.value.workspace?.filter)
    }

    @Test
    fun failuresPreservePreviousWorkspaceAndRetryRecovers() = runTest {
        val repository = FakeRepository()
        repository.failInitialize = true
        val viewModel = WorkspaceViewModel(repository)
        advanceUntilIdle()
        assertFalse(viewModel.state.value.initializing)
        assertNotNull(viewModel.state.value.initializationError)
        assertNull(viewModel.state.value.dataset)

        repository.failInitialize = false
        viewModel.initialize()
        advanceUntilIdle()
        assertEquals(36, viewModel.state.value.dataset?.activityCount)
        val previous = viewModel.state.value.workspace
        assertNotNull(previous)

        repository.failWorkspace = true
        val filter = Filter(startInclusive = LocalDate.of(2025, 6, 1), endExclusive = LocalDate.of(2025, 7, 1))
        viewModel.applyFilter(filter)
        advanceUntilIdle()
        assertNotNull(viewModel.state.value.workspaceError)
        assertEquals(previous, viewModel.state.value.workspace)

        repository.failWorkspace = false
        viewModel.retryWorkspace()
        advanceUntilIdle()
        assertNull(viewModel.state.value.workspaceError)
        assertEquals(filter, viewModel.state.value.workspace?.filter)
    }

    @Test
    fun detailViewModelLoadsRecordAndMapsUnavailableSelection() = runTest {
        val repository = FakeRepository()
        val ready = DetailViewModel(
            SavedStateHandle(mapOf("selectionType" to "activity", "id" to "EV-4")),
            repository,
        )
        advanceUntilIdle()
        val readyState = ready.state.value
        assertTrue(readyState is DetailUiState.Ready)
        val detail = (readyState as DetailUiState.Ready).detail as RecordDetail.ActivityDetail
        assertEquals("EV-4", detail.activity.id)

        val missing = DetailViewModel(
            SavedStateHandle(mapOf("selectionType" to "activity", "id" to "EV-missing")),
            repository,
        )
        advanceUntilIdle()
        assertTrue(missing.state.value is DetailUiState.Error)
    }
}
