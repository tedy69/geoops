package com.geoops.app.domain

import com.geoops.app.TestDatasets
import com.geoops.app.domain.analytics.AnalyticsEngine
import com.geoops.app.domain.model.Endpoint
import com.geoops.app.domain.model.EntityType
import com.geoops.app.domain.model.Filter
import com.geoops.app.domain.model.SortColumn
import com.geoops.app.domain.model.SortDirection
import com.geoops.app.domain.model.TableOptions
import com.geoops.app.domain.model.TableSort
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class AnalyticsEngineTest {
    private val fixture = TestDatasets.loadDataset("fixture")

    @Test
    fun juneWindowMatchesDesktopRustFixture() {
        val filter = Filter(
            startInclusive = LocalDate.of(2025, 6, 1),
            endExclusive = LocalDate.of(2025, 7, 1),
        )
        val snapshot = AnalyticsEngine.workspaceFromDataset(fixture, filter)
        assertEquals(3, snapshot.summary.activityCount)
        assertEquals(2, snapshot.summary.activeAssetCount)
        assertEquals(2, snapshot.summary.regionCount)
        assertEquals(3, snapshot.summary.relationshipCount)
        assertEquals(30, snapshot.trend.size)
        assertEquals(LocalDate.of(2025, 6, 1), snapshot.trend.first().date)
        assertEquals(LocalDate.of(2025, 6, 30), snapshot.trend.last().date)
        assertEquals(3, snapshot.trend.sumOf { it.count })
        assertEquals(
            mapOf("inspection" to 2, "inventory-check" to 1),
            snapshot.categories.associate { it.key to it.count },
        )
        assertEquals(
            mapOf("ID-JB" to 1, "ID-JK" to 2),
            snapshot.regions.associate { it.key to it.count },
        )
        assertEquals(
            mapOf("items" to 6.0, "minutes" to 60.0),
            snapshot.valueTotals.associate { it.unit to it.total },
        )
        assertEquals(listOf("EV-2", "EV-3", "EV-4"), snapshot.markers.map { it.activityId })
        assertEquals(listOf("EV-4", "EV-3", "EV-2"), snapshot.activityPage.items.map { it.id })
        assertEquals(4, snapshot.graph.nodes.size)
        assertEquals(3, snapshot.graph.edges.size)

        val detail = AnalyticsEngine.nodeDetail(snapshot.graph, Endpoint(EntityType.Asset, "A-1"))
        assertNotNull(detail)
        detail ?: return
        assertEquals(2, detail.node.degree)
        assertEquals(2.0 / 3.0, detail.node.degreeCentrality, 1e-10)
        assertEquals(4, detail.componentSize)
        assertEquals(listOf("asset:A-2", "facility:F-1"), detail.neighbors.map { it.id })

        val narrow = Filter(
            startInclusive = LocalDate.of(2025, 6, 1),
            endExclusive = LocalDate.of(2025, 7, 1),
            categories = listOf("inventory-check", "incident-response"),
            regionCodes = listOf("ID-JK", "ID-YO"),
        )
        val narrowSnapshot = AnalyticsEngine.workspaceFromDataset(fixture, narrow)
        assertEquals(1, narrowSnapshot.summary.activityCount)
        assertEquals("EV-3", narrowSnapshot.markers.single().activityId)
        val positions = snapshot.graph.nodes.associate { it.id to it.position }
        narrowSnapshot.graph.nodes.forEach { node ->
            assertEquals(positions[node.id], node.position)
        }
        assertNull(AnalyticsEngine.nodeDetail(narrowSnapshot.graph, Endpoint(EntityType.Asset, "A-2")))
    }

    @Test
    fun comparisonHandlesZeroBaselineAndCoverageLimits() {
        val zeroBaseline = Filter(
            startInclusive = LocalDate.of(2025, 6, 10),
            endExclusive = LocalDate.of(2025, 6, 11),
            categories = listOf("inventory-check"),
        )
        val zero = AnalyticsEngine.workspaceFromDataset(fixture, zeroBaseline).summary.comparison
        assertNotNull(zero)
        assertEquals(0, zero?.previousCount)
        assertEquals(1, zero?.absoluteChange)
        assertNull(zero?.percentChange)

        val overlap = Filter(
            startInclusive = LocalDate.of(2025, 6, 2),
            endExclusive = LocalDate.of(2025, 6, 3),
        )
        val overlapComparison = AnalyticsEngine.workspaceFromDataset(fixture, overlap).summary.comparison
        assertEquals(1, overlapComparison?.previousCount)
        assertEquals(-1, overlapComparison?.absoluteChange)
        assertEquals(-100.0, overlapComparison?.percentChange ?: 0.0, 1e-10)

        val uncovered = Filter(
            startInclusive = LocalDate.of(2025, 6, 1),
            endExclusive = LocalDate.of(2025, 7, 1),
        )
        assertNull(AnalyticsEngine.workspaceFromDataset(fixture, uncovered).summary.comparison)

        assertThrows(IllegalArgumentException::class.java) {
            AnalyticsEngine.workspaceFromDataset(
                fixture,
                Filter(
                    startInclusive = LocalDate.of(2025, 7, 1),
                    endExclusive = LocalDate.of(2025, 6, 1),
                ),
            )
        }
        assertThrows(IllegalArgumentException::class.java) {
            AnalyticsEngine.workspaceFromDataset(
                fixture,
                Filter(regionCodes = listOf("ID-XX")),
            )
        }
        assertThrows(IllegalArgumentException::class.java) {
            AnalyticsEngine.workspaceFromDataset(
                fixture,
                Filter(categories = listOf("Inspection")),
            )
        }
    }

    @Test
    fun emptyAndLongWindowsStayBounded() {
        val empty = fixture.copy(activities = emptyList())
        val emptySnapshot = AnalyticsEngine.workspaceFromDataset(empty, Filter.All)
        assertEquals(0, emptySnapshot.summary.activityCount)
        assertTrue(emptySnapshot.trend.isEmpty())
        assertTrue(emptySnapshot.markers.isEmpty())
        assertTrue(emptySnapshot.graph.nodes.isEmpty())
        assertEquals(0, emptySnapshot.activityPage.totalCount)

        val longWindow = Filter(
            startInclusive = LocalDate.of(2000, 1, 1),
            endExclusive = LocalDate.of(2030, 1, 1),
        )
        val longSnapshot = AnalyticsEngine.workspaceFromDataset(fixture, longWindow)
        assertEquals(36, longSnapshot.summary.activityCount)
        assertTrue(longSnapshot.trend.isNotEmpty())
        assertTrue(longSnapshot.trend.size < 3660)
    }

    @Test
    fun searchSortAndPaginationFollowDesktopRules() {
        val all = AnalyticsEngine.activityPageFromDataset(
            fixture,
            Filter.All,
            TableOptions(pageSize = 100),
        )
        assertEquals(36, all.totalCount)
        assertEquals(TableSort(SortColumn.Timestamp, SortDirection.Desc), TableOptions().sort)
        all.items.zipWithNext().forEach { (left, right) ->
            assertTrue(!left.timestamp.isBefore(right.timestamp))
        }

        val search = AnalyticsEngine.activityPageFromDataset(
            fixture,
            Filter.All,
            TableOptions(pageSize = 100, search = "jakarta"),
        )
        assertTrue(search.totalCount > 0)
        assertTrue(search.totalCount < all.totalCount)
        search.items.forEach { activity ->
            val assetName = fixture.assets.first { it.id == activity.assetId }.name
            val regionName = fixture.regions.getValue(activity.regionCode)
            assertTrue(
                listOf(activity.id, assetName, activity.category, activity.regionCode, regionName)
                    .any { it.lowercase().contains("jakarta") },
            )
        }

        val valueAsc = AnalyticsEngine.activityPageFromDataset(
            fixture,
            Filter.All,
            TableOptions(pageSize = 100, sort = TableSort(SortColumn.Value, SortDirection.Asc)),
        )
        val valueDesc = AnalyticsEngine.activityPageFromDataset(
            fixture,
            Filter.All,
            TableOptions(pageSize = 100, sort = TableSort(SortColumn.Value, SortDirection.Desc)),
        )
        assertEquals(36, valueAsc.items.size)
        val ascUnits = valueAsc.items.map { it.unit }
        assertEquals(ascUnits.sorted(), ascUnits)
        val descUnits = valueDesc.items.map { it.unit }
        assertEquals(descUnits.sorted(), descUnits)
        valueAsc.items.groupBy { it.unit }.values.forEach { rows ->
            rows.zipWithNext().forEach { (left, right) -> assertTrue(left.value <= right.value) }
        }
        valueDesc.items.groupBy { it.unit }.values.forEach { rows ->
            rows.zipWithNext().forEach { (left, right) -> assertTrue(left.value >= right.value) }
        }

        val page0 = AnalyticsEngine.activityPageFromDataset(fixture, Filter.All, TableOptions(pageSize = 5))
        val page1 = AnalyticsEngine.activityPageFromDataset(fixture, Filter.All, TableOptions(page = 1, pageSize = 5))
        assertEquals(page0.items.map { it.id }, all.items.take(5).map { it.id })
        assertEquals(all.items.drop(5).take(5).map { it.id }, page1.items.map { it.id })
        assertEquals(36, page1.totalCount)
        val beyond = AnalyticsEngine.activityPageFromDataset(fixture, Filter.All, TableOptions(page = 99, pageSize = 5))
        assertTrue(beyond.items.isEmpty())
        assertEquals(36, beyond.totalCount)
    }
}
