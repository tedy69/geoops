package com.geoops.app.data

import android.content.Context
import android.os.Debug
import android.os.SystemClock
import android.util.Log
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.geoops.app.core.database.GeoOpsDatabase
import com.geoops.app.data.local.seed.BundledDatasetSource
import com.geoops.app.data.local.seed.DatabaseSeeder
import com.geoops.app.data.local.seed.DatasetSource
import com.geoops.app.data.repository.GeoOpsRepositoryImpl
import com.geoops.app.domain.model.ActivityStatus
import com.geoops.app.domain.analytics.AnalyticsEngine
import com.geoops.app.domain.model.ComparisonEngine
import com.geoops.app.domain.model.TimelineEngine
import com.geoops.app.domain.graph.GraphInsets
import com.geoops.app.domain.graph.GraphLayout
import com.geoops.app.domain.graph.GraphPoint
import com.geoops.app.domain.graph.GraphProjection
import com.geoops.app.domain.graph.GraphSearch
import com.geoops.app.domain.graph.GraphSize
import com.geoops.app.domain.graph.GraphViewport
import com.geoops.app.domain.model.DatasetRecords
import com.geoops.app.domain.model.Filter
import com.geoops.app.domain.model.RecordDetail
import com.geoops.app.domain.model.Selection
import com.geoops.app.domain.model.SortColumn
import com.geoops.app.domain.model.SortDirection
import com.geoops.app.domain.model.TableOptions
import com.geoops.app.domain.model.TableSort
import com.geoops.app.domain.repository.GeoOpsRepository
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

private class MutableSource(private val delegate: DatasetSource) : DatasetSource {
    var overrideRecords: DatasetRecords? = null
    override suspend fun load(): DatasetRecords = overrideRecords ?: delegate.load()
}

@RunWith(AndroidJUnit4::class)
class RepositoryRoomTest {
    private lateinit var context: Context
    private lateinit var database: GeoOpsDatabase
    private lateinit var source: MutableSource
    private lateinit var seeder: DatabaseSeeder
    private lateinit var repository: GeoOpsRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        database = Room.inMemoryDatabaseBuilder(context, GeoOpsDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        source = MutableSource(BundledDatasetSource(context))
        seeder = DatabaseSeeder(
            database = database,
            source = source,
            datasetDao = database.datasetDao(),
            placeDao = database.placeDao(),
            activityDao = database.activityDao(),
            relationshipDao = database.relationshipDao(),
        )
        repository = GeoOpsRepositoryImpl(
            seeder = seeder,
            datasetDao = database.datasetDao(),
            placeDao = database.placeDao(),
            activityDao = database.activityDao(),
            relationshipDao = database.relationshipDao(),
            ioDispatcher = Dispatchers.IO,
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun seedingIsTransactionalIdempotentAndTracked() = runBlocking {
        database.openHelper.writableDatabase
        assertEquals(1, database.openHelper.readableDatabase.version)

        seeder.seedIfNeeded()
        val metadata = database.datasetDao().metadata()
        assertNotNull(metadata)
        assertEquals(1, metadata?.datasetVersion)
        assertEquals(2000, database.datasetDao().activityCount())
        assertEquals(200, database.datasetDao().assetCount())
        assertEquals(24, database.datasetDao().facilityCount())
        assertEquals(399, database.datasetDao().relationshipCount())
        assertEquals(33, database.datasetDao().regions().size)

        seeder.seedIfNeeded()
        assertEquals(2000, database.datasetDao().activityCount())
        assertEquals(399, database.datasetDao().relationshipCount())

        val indexes = mutableSetOf<String>()
        database.openHelper.readableDatabase.query("PRAGMA index_list('activities')").use { cursor ->
            val nameIndex = cursor.getColumnIndex("name")
            while (cursor.moveToNext()) {
                if (nameIndex >= 0) indexes += cursor.getString(nameIndex)
            }
        }
        assertTrue(indexes.any { it.contains("localDate") })
        assertTrue(indexes.any { it.contains("category") })
        assertTrue(indexes.any { it.contains("regionCode") })
        assertTrue(indexes.any { it.contains("assetId") })
    }

    @Test
    fun repositoryMatchesSeededDemoAnalyticsAndQueries() = runBlocking {
        val info = repository.initialize().getOrThrow()
        assertEquals(2000, info.activityCount)
        assertEquals(200, info.assetCount)
        assertEquals(24, info.facilityCount)
        assertEquals(399, info.relationshipCount)
        assertEquals(224, info.totalEntityCount)
        assertEquals(12, info.regionNames.size)
        assertEquals(4, info.categories.size)

        val all = repository.loadWorkspace(Filter.All).getOrThrow()
        assertEquals(2000, all.summary.activityCount)
        assertEquals(200, all.summary.activeAssetCount)
        assertEquals(12, all.summary.regionCount)
        assertEquals(399, all.summary.relationshipCount)
        assertEquals(93, all.trend.size)
        assertEquals(2000, all.trend.sumOf { it.count })
        assertEquals(224, all.graph.nodes.size)
        assertEquals(399, all.graph.edges.size)
        assertEquals(2000, all.markers.size)
        assertEquals(25, all.activityPage.items.size)
        assertEquals("EV-240", all.activityPage.items.first().id)
        assertEquals(
            mapOf(
                "preventive-maintenance" to 521,
                "inventory-check" to 518,
                "inspection" to 496,
                "incident-response" to 465,
            ),
            all.categories.associate { it.key to it.count },
        )

        val activeAll = repository.loadActiveAssets(Filter.All).getOrThrow()
        assertEquals(200, activeAll.size)
        assertEquals("A-1", activeAll.first().id)
        assertEquals("Jakarta Raya", activeAll.first().regionName)
        assertTrue(activeAll.all { it.coordinates.longitude in -180.0..180.0 && it.coordinates.latitude in -90.0..90.0 })

        val scoped = Filter(categories = listOf("inspection"), regionCodes = listOf("ID-JK"))
        val scopedWorkspace = repository.loadWorkspace(scoped).getOrThrow()
        assertEquals(52, scopedWorkspace.summary.activityCount)
        val scopedAssets = repository.loadActiveAssets(scoped).getOrThrow()
        assertEquals(scopedWorkspace.summary.activeAssetCount, scopedAssets.size)
        assertTrue(scopedAssets.all { it.regionCode == "ID-JK" })
        val page0 = repository.loadActivityPage(scoped, TableOptions()).getOrThrow()
        assertEquals(52, page0.totalCount)
        assertEquals(25, page0.items.size)
        assertTrue(page0.items.all { it.category == "inspection" && it.regionCode == "ID-JK" })
        val page2 = repository.loadActivityPage(scoped, TableOptions(page = 2)).getOrThrow()
        assertEquals(2, page2.items.size)
        assertEquals(52, page2.totalCount)

        val byId = repository.loadActivityPage(Filter.All, TableOptions(search = "ev-240")).getOrThrow()
        assertEquals(1, byId.totalCount)
        assertEquals("EV-240", byId.items.single().id)
        assertEquals("Backup unit 40", byId.assetNames["A-40"])
        val byAsset = repository.loadActivityPage(Filter.All, TableOptions(search = "backup unit 40")).getOrThrow()
        assertTrue(byAsset.totalCount >= 1)
        assertTrue(byAsset.items.all { it.assetId == "A-40" })
        val byRegion = repository.loadActivityPage(Filter.All, TableOptions(search = "jakarta raya")).getOrThrow()
        assertTrue(byRegion.totalCount > 0)
        assertTrue(byRegion.items.all { it.regionCode == "ID-JK" })

        val sorted = repository.loadActivityPage(
            scoped,
            TableOptions(pageSize = 100, sort = TableSort(SortColumn.Value, SortDirection.Desc)),
        ).getOrThrow()
        assertEquals(52, sorted.items.size)
        val units = sorted.items.map { it.unit }
        assertEquals(units.sorted(), units)
        sorted.items.groupBy { it.unit }.values.forEach { rows ->
            rows.zipWithNext().forEach { (left, right) ->
                assertTrue(left.value >= right.value)
            }
        }
        val statusSorted = repository.loadActivityPage(
            scoped,
            TableOptions(pageSize = 100, sort = TableSort(SortColumn.Status, SortDirection.Asc)),
        ).getOrThrow()
        assertEquals(
            statusSorted.items.map { it.status },
            statusSorted.items.sortedBy { it.status.ordinal }.map { it.status },
        )

        val detail = repository.loadDetail(Selection.Activity("EV-240")).getOrThrow()
        assertTrue(detail is RecordDetail.ActivityDetail)
        val activityDetail = detail as RecordDetail.ActivityDetail
        assertEquals("EV-240", activityDetail.activity.id)
        assertEquals("Backup unit 40", activityDetail.asset.name)
        assertEquals("ID-YO", activityDetail.activity.regionCode)
        assertEquals(38.0, activityDetail.activity.value, 0.0)
        assertEquals("minutes", activityDetail.activity.unit)

        val assetDetail = repository.loadDetail(Selection.Asset(activityDetail.asset.id)).getOrThrow()
        assertTrue(assetDetail is RecordDetail.AssetDetail)
        val facilityDetail = repository.loadDetail(Selection.Facility(activityDetail.facility.id)).getOrThrow()
        assertTrue(facilityDetail is RecordDetail.FacilityDetail)
        assertTrue(repository.loadDetail(Selection.Activity("EV-missing")).isFailure)
    }

    @Test
    fun roomMatchesTheJakartaBoundaryFixture() = runBlocking {
        source.overrideRecords = loadTestDataset("fixture.json")
        assertEquals("fixture", repository.initialize().getOrThrow().metadata.datasetId)
        val june = Filter(LocalDate.parse("2025-06-01"), LocalDate.parse("2025-07-01"))
        val all = repository.loadWorkspace(june).getOrThrow()
        assertEquals(listOf("EV-2", "EV-3", "EV-4"), all.markers.map { it.activityId })
        assertEquals(listOf("EV-4", "EV-3", "EV-2"), all.activityPage.items.map { it.id })
        assertEquals(4, all.graph.nodes.size)
        assertEquals(3, all.graph.edges.size)
        assertEquals(mapOf("items" to 6.0, "minutes" to 60.0), all.valueTotals.associate { it.unit to it.total })
        val scoped = june.copy(categories = listOf("inventory-check"), regionCodes = listOf("ID-JK"))
        val page = repository.loadActivityPage(scoped, TableOptions(search = " inventory check ")).getOrThrow()
        assertEquals(listOf("EV-3"), page.items.map { it.id })
        val detail = repository.loadDetail(Selection.Activity("EV-3")).getOrThrow() as RecordDetail.ActivityDetail
        assertEquals("A-1", detail.asset.id)
        assertEquals("F-1", detail.facility.id)
    }

    @Test
    fun nearbyLabelsTheAssetRegionWhenTheActivityIsInAnotherProvince() = runBlocking {
        val fixture = loadTestDataset("fixture.json")
        source.overrideRecords = fixture.copy(activities = fixture.activities.map {
            if (it.id == "EV-3") it.copy(regionCode = "ID-YO") else it
        })
        repository.initialize().getOrThrow()
        val filter = Filter(
            LocalDate.parse("2025-06-10"),
            LocalDate.parse("2025-06-11"),
            categories = listOf("inventory-check"),
            regionCodes = listOf("ID-YO"),
        )
        val asset = repository.loadActiveAssets(filter).getOrThrow().single()
        assertEquals("A-1", asset.id)
        assertEquals("ID-JK", asset.regionCode)
        assertEquals("Jakarta Raya", asset.regionName)
    }

    @Test
    fun benchmarkRoomWorkspaceAndGraph(): Unit = runBlocking {
        val seedStart = SystemClock.elapsedRealtimeNanos()
        source.overrideRecords = loadTestDataset("benchmark.json")
        val info = repository.initialize().getOrThrow()
        val seedMs = elapsedMillis(seedStart)
        assertEquals("benchmark", info.metadata.datasetId)
        assertEquals(12_000, info.activityCount)
        assertEquals(1_200, info.assetCount)
        val scoped = Filter(
            LocalDate.parse("2025-07-01"),
            LocalDate.parse("2025-09-01"),
            categories = listOf("inspection"),
            regionCodes = listOf("ID-JK"),
        )
        val start = SystemClock.elapsedRealtimeNanos()
        val full = repository.loadWorkspace(Filter.All).getOrThrow()
        val coldMs = elapsedMillis(start)
        assertEquals(12_000, full.markers.size)
        assertEquals(1_284, full.graph.nodes.size)
        assertEquals(2_399, full.graph.edges.size)
        val endpoint = full.graph.nodes.first().entity
        val samples = (1..15).map {
            val fullStart = SystemClock.elapsedRealtimeNanos()
            val reset = repository.loadWorkspace(Filter.All).getOrThrow()
            val fullMs = elapsedMillis(fullStart)
            val narrowStart = SystemClock.elapsedRealtimeNanos()
            val narrow = repository.loadWorkspace(scoped).getOrThrow()
            val narrowMs = elapsedMillis(narrowStart)
            val detailStart = SystemClock.elapsedRealtimeNanos()
            val detail = AnalyticsEngine.nodeDetail(reset.graph, endpoint)!!
            val detailMs = elapsedMillis(detailStart)
            assertEquals(1_284, detail.componentSize)
            assertTrue(narrow.markers.isNotEmpty())
            Log.i("GeoOpsPerf", "scoped=${narrow.markers.size}/${narrow.graph.nodes.size}/${narrow.graph.edges.size}")
            listOf(fullMs, narrowMs, detailMs)
        }
        val options = listOf(
            "default" to TableOptions(),
            "search" to TableOptions(search = "backup unit"),
            "sort-asset" to TableOptions(sort = TableSort(SortColumn.Asset, SortDirection.Asc)),
            "page-10" to TableOptions(page = 10),
        )
        val tableSamples = (1..15).map {
            options.map { (name, option) ->
                val tableStart = SystemClock.elapsedRealtimeNanos()
                val page = repository.loadActivityPage(Filter.All, option).getOrThrow()
                val tableMs = elapsedMillis(tableStart)
                if (name == "search") {
                    assertTrue(page.totalCount in 1 until 12_000)
                } else {
                    assertEquals(12_000, page.totalCount)
                }
                assertEquals(25, page.items.size)
                tableMs
            }
        }
        check(tableSamples.first()[1] > 0.0)
        val layoutStart = SystemClock.elapsedRealtimeNanos()
        val positions = GraphLayout.compute(full.graph)
        val layoutMs = elapsedMillis(layoutStart)
        assertEquals(1_284, positions.size)
        val layouts = listOf(1, 2).map {
            val layoutAgain = SystemClock.elapsedRealtimeNanos()
            val next = GraphLayout.compute(full.graph)
            val nextMs = elapsedMillis(layoutAgain)
            assertEquals(1_284, next.size)
            nextMs
        }
        val lookupSamples = (1..15).map {
            val searchStart = SystemClock.elapsedRealtimeNanos()
            val results = GraphSearch.matchNodes(full.graph.nodes, "backup unit")
            val searchMs = elapsedMillis(searchStart)
            val hitStart = SystemClock.elapsedRealtimeNanos()
            val hit = GraphProjection.hitTest(
                positions = positions,
                screenPoint = GraphPoint(540f, 1200f),
                size = GraphSize(1080f, 2400f),
                viewport = GraphViewport(),
                insets = GraphInsets(0f, 0f, 0f, 0f),
                hitRadiusPx = 64f,
            )
            val hitMs = elapsedMillis(hitStart)
            assertTrue(results.isNotEmpty())
            assertNotNull(hit)
            listOf(searchMs, hitMs)
        }
        val timelineRange = TimelineEngine.range(Filter.All, info)!!
        val timelineSamples = (1..15).map { attempt ->
            val index = (attempt * 5) % (timelineRange.maxStep + 1)
            val started = SystemClock.elapsedRealtimeNanos()
            val snapshot = repository.loadWorkspace(TimelineEngine.windowFilter(Filter.All, timelineRange, index)).getOrThrow()
            val elapsed = elapsedMillis(started)
            assertTrue(snapshot.markers.size <= 12_000)
            elapsed
        }
        val comparisonPrimary = repository.loadWorkspace(Filter.All).getOrThrow()
        val comparisonSample = repository.loadWorkspace(scoped).getOrThrow()
        val comparisonSamples = (1..15).map {
            val started = SystemClock.elapsedRealtimeNanos()
            val compared = ComparisonEngine.compare(comparisonPrimary, comparisonSample)
            val elapsed = elapsedMillis(started)
            assertEquals(12_000, compared.metrics.first().primary)
            elapsed
        }
        val memory = Debug.MemoryInfo().also(Debug::getMemoryInfo)
        Log.i("GeoOpsPerf", "seedMs=$seedMs coldMs=$coldMs pssKiB=${memory.totalPss} layoutMs=${listOf(layoutMs) + layouts}")
        Log.i("GeoOpsPerf", "samplesMs [full, scoped, node detail]=$samples")
        Log.i("GeoOpsPerf", "tableMs [default, search, sort-asset, page-10]=$tableSamples")
        Log.i("GeoOpsPerf", "lookupMs [node search, hit test]=$lookupSamples")
        Log.i("GeoOpsPerf", "p1 timelineMs=$timelineSamples comparisonComputeMs=$comparisonSamples")
    }

    private suspend fun loadTestDataset(path: String): DatasetRecords {
        val testAssets = InstrumentationRegistry.getInstrumentation().context.assets
        return BundledDatasetSource(context).loadFrom(testAssets, path)
    }

    private fun elapsedMillis(start: Long): Double =
        (SystemClock.elapsedRealtimeNanos() - start) / 1_000_000.0

    @Test
    fun failedReplacementKeepsLastValidDataset() = runBlocking {
        val first = BundledDatasetSource(context).load()
        source.overrideRecords = first
        seeder.seedIfNeeded()
        assertEquals(1, database.datasetDao().metadata()?.datasetVersion)

        source.overrideRecords = first.copy(
            metadata = first.metadata.copy(datasetVersion = 2),
            assets = first.assets + first.assets.first().copy(id = "A-broken", facilityId = "F-missing"),
        )
        seeder.seedIfNeeded()

        assertEquals(1, database.datasetDao().metadata()?.datasetVersion)
        assertEquals(2000, database.datasetDao().activityCount())
        assertEquals(200, database.datasetDao().assetCount())
        assertFalse(database.placeDao().assets().any { it.id == "A-broken" })
    }
}
