package com.geoops.app.domain

import com.geoops.app.TestDatasets
import com.geoops.app.domain.analytics.AnalyticsEngine
import com.geoops.app.domain.model.ComparisonEngine
import com.geoops.app.domain.model.ComparisonMode
import com.geoops.app.domain.model.Filter
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ComparisonEngineTest {
    private val fixture = TestDatasets.loadDataset("fixture")

    @Test
    fun comparesPeriodsUsingExistingAnalyticsAndHandlesZeroBaselineAndEmptySide() {
        val primary = AnalyticsEngine.workspaceFromDataset(
            fixture,
            Filter(LocalDate.of(2025, 6, 1), LocalDate.of(2025, 7, 1)),
        )
        val secondary = AnalyticsEngine.workspaceFromDataset(
            fixture,
            Filter(LocalDate.of(2025, 5, 31), LocalDate.of(2025, 6, 1)),
        )
        val result = ComparisonEngine.compare(primary, secondary)
        val activities = result.metrics.first { it.kind.key == "activities" }
        assertEquals(3, activities.primary)
        assertEquals(1, activities.secondary)
        assertEquals(2.0, activities.change.absolute, 0.0)
        assertEquals(200.0, activities.change.percentChange ?: 0.0, 0.0)
        assertEquals(LocalDate.of(2025, 5, 31), result.trend.first().date)
        assertNull(result.trend.first().primary)
        assertEquals(1, result.trend.first().secondary)
        assertNotNull(result.trend.firstOrNull { it.date == LocalDate.of(2025, 6, 1) }?.primary)
        assertEquals("inspection", result.categories.first().key)
        assertTrue(result.units.isNotEmpty())

        val empty = AnalyticsEngine.workspaceFromDataset(
            fixture,
            Filter(LocalDate.of(2030, 1, 1), LocalDate.of(2030, 1, 2)),
        )
        val zero = ComparisonEngine.compare(primary, empty)
        val zeroActivities = zero.metrics.first()
        assertEquals(3, zeroActivities.primary)
        assertEquals(0, zeroActivities.secondary)
        assertNull(zeroActivities.change.percentChange)
        assertTrue(zero.units.any { it.secondary == null && it.change == null })
        assertEquals(primary.trend.maxOf { it.count }, zero.maxCount)
    }

    @Test
    fun defaultSelectionSplitsCoverageAndBuildsIndependentPeriodAndRegionFilters() {
        val applied = Filter(
            startInclusive = LocalDate.of(2025, 6, 1),
            endExclusive = LocalDate.of(2025, 7, 1),
            categories = listOf("inspection"),
            regionCodes = listOf("ID-JK"),
        )
        val selection = ComparisonEngine.defaultSelection(
            com.geoops.app.domain.model.DatasetInfo(
                revision = 1,
                metadata = fixture.metadata,
                activityCount = fixture.activities.size,
                assetCount = fixture.assets.size,
                facilityCount = fixture.facilities.size,
                relationshipCount = fixture.relationships.size,
                firstDate = LocalDate.of(2025, 5, 31),
                lastDate = LocalDate.of(2025, 7, 1),
                categories = listOf("inspection"),
                regionNames = fixture.regions,
                totalEntityCount = fixture.assets.size + fixture.facilities.size,
            ),
            applied,
        )
        assertEquals(LocalDate.of(2025, 6, 1), selection.primary.from)
        assertEquals(LocalDate.of(2025, 6, 30), selection.primary.through)
        assertEquals(LocalDate.of(2025, 5, 2), selection.secondary.from)
        assertEquals(LocalDate.of(2025, 5, 31), selection.secondary.through)
        val periods = ComparisonEngine.buildFilters(selection, applied, ComparisonMode.Periods)
        assertEquals(listOf("inspection"), periods.first.categories)
        assertEquals(listOf("ID-JK"), periods.second.regionCodes)
        val regions = ComparisonEngine.buildFilters(selection, applied, ComparisonMode.Regions)
        assertEquals(listOf("ID-JK"), regions.first.regionCodes)
        assertTrue(regions.second.regionCodes.single() != "ID-JK")
        assertTrue(ComparisonEngine.validateSelection(selection.copy(primary = selection.primary.copy(through = LocalDate.of(2025, 5, 1)))) != null)
    }
}
