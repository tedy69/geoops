package com.geoops.app.domain

import com.geoops.app.TestDatasets
import com.geoops.app.domain.model.DatasetRules
import com.geoops.app.domain.model.Filter
import com.geoops.app.domain.model.FilterRules
import com.geoops.app.domain.model.Relationship
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class DatasetRulesTest {
    private val fixture = TestDatasets.loadDataset("fixture")

    @Test
    fun jakartaBoundaryConvertsUtcInstantToLocalDay() {
        val beforeMidnight = DatasetRules.parseTimestamp("2025-05-31T16:59:59Z")
        assertEquals(LocalDate.of(2025, 5, 31), DatasetRules.localDate(beforeMidnight))
        val afterMidnight = DatasetRules.parseTimestamp("2025-05-31T17:00:00Z")
        assertEquals(LocalDate.of(2025, 6, 1), DatasetRules.localDate(afterMidnight))
        assertThrows(IllegalArgumentException::class.java) {
            DatasetRules.parseTimestamp("2025-05-31 16:59:59")
        }
    }

    @Test
    fun rejectsBrokenReferencesAndDuplicateUndirectedLinks() {
        val missingAsset = fixture.copy(
            activities = fixture.activities.mapIndexed { index, activity ->
                if (index == 0) activity.copy(assetId = "A-missing") else activity
            },
        )
        assertThrows(IllegalArgumentException::class.java) { DatasetRules.validate(missingAsset) }

        val missingRegion = fixture.copy(
            facilities = fixture.facilities.map { facility ->
                if (facility.id == fixture.facilities.first().id) facility.copy(regionCode = "ID-XX")
                else facility
            },
        )
        assertThrows(IllegalArgumentException::class.java) { DatasetRules.validate(missingRegion) }

        val duplicateLink = fixture.copy(
            relationships = fixture.relationships + fixture.relationships.first().let { original ->
                Relationship(
                    id = "R-duplicate",
                    source = original.target,
                    target = original.source,
                    kind = original.kind,
                    weight = original.weight,
                )
            },
        )
        assertThrows(IllegalArgumentException::class.java) { DatasetRules.validate(duplicateLink) }
    }

    @Test
    fun validatesFilterWindowAndSlugRules() {
        val regions = fixture.regions.keys
        FilterRules.validate(Filter(categories = listOf("inspection"), regionCodes = listOf("ID-JK")), regions)
        assertThrows(IllegalArgumentException::class.java) {
            FilterRules.validate(
                Filter(
                    startInclusive = LocalDate.of(2025, 7, 1),
                    endExclusive = LocalDate.of(2025, 7, 1),
                ),
                regions,
            )
        }
        assertThrows(IllegalArgumentException::class.java) {
            FilterRules.validate(Filter(categories = listOf("Inspection")), regions)
        }
        assertThrows(IllegalArgumentException::class.java) {
            FilterRules.validate(Filter(regionCodes = listOf("ID-JK", "ID-JK")), regions)
        }
    }
}
