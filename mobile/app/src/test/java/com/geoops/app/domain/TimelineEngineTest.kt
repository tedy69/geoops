package com.geoops.app.domain

import com.geoops.app.TestDatasets
import com.geoops.app.domain.model.DatasetInfo
import com.geoops.app.domain.model.Filter
import com.geoops.app.domain.model.TimelineEngine
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TimelineEngineTest {
    private val fixture = TestDatasets.loadDataset("fixture")
    private val dataset = DatasetInfo(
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
    )

    @Test
    fun buildsBoundedSevenDayWindowsAndPreservesFacetFilters() {
        val base = Filter(categories = listOf("inspection"), regionCodes = listOf("ID-JK"))
        val range = TimelineEngine.range(base, dataset)!!
        assertEquals(7, range.windowDays)
        assertEquals(25L, range.maxStep.toLong())
        assertEquals(LocalDate.of(2025, 5, 31), range.windowStart(0))
        assertEquals(LocalDate.of(2025, 6, 6), range.windowEndInclusive(0))
        val last = range.maxStep
        assertEquals(LocalDate.of(2025, 7, 1), range.windowEndInclusive(last))
        val filter = TimelineEngine.windowFilter(base, range, 0)
        assertEquals(LocalDate.of(2025, 5, 31), filter.startInclusive)
        assertEquals(LocalDate.of(2025, 6, 7), filter.endExclusive)
        assertEquals(listOf("inspection"), filter.categories)
        assertEquals(listOf("ID-JK"), filter.regionCodes)
        assertEquals(2, TimelineEngine.initialStep(Filter(startInclusive = LocalDate.of(2025, 6, 2)), range))
    }

    @Test
    fun clampsSeekingAndHandlesShortOrUnavailableRanges() {
        val range = TimelineEngine.range(Filter.All, dataset)!!
        assertEquals(0, range.windowStart(-10).let { range.indexFor(it) })
        assertEquals(range.maxStep, range.indexFor(LocalDate.of(2030, 1, 1)))
        val short = TimelineEngine.range(
            Filter(startInclusive = LocalDate.of(2025, 6, 1), endExclusive = LocalDate.of(2025, 6, 3)),
            dataset,
        )!!
        assertEquals(2, short.windowDays)
        assertEquals(0, short.maxStep)
        assertEquals(LocalDate.of(2025, 6, 2), short.windowEndInclusive(0))
        assertNull(TimelineEngine.range(Filter.All, dataset.copy(firstDate = null, lastDate = null)))
    }
}
