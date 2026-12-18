package com.geoops.app.domain.model

import java.time.LocalDate

data class ComparisonChange(val absolute: Double, val percentChange: Double?) {
    val direction: String
        get() = when {
            absolute > 0.0 -> "Higher"
            absolute < 0.0 -> "Lower"
            else -> "Unchanged"
        }
}

enum class ComparisonMetricKind(val key: String, val label: String) {
    Activities("activities", "Activities"),
    ActiveAssets("activeAssets", "Active assets"),
    Regions("regions", "Covered regions"),
    Relationships("relationships", "Relationships"),
}

data class ComparisonMetric(
    val kind: ComparisonMetricKind,
    val primary: Int,
    val secondary: Int,
) {
    val change: ComparisonChange get() = ComparisonEngine.change(primary.toDouble(), secondary.toDouble())
}

data class ComparisonTrendPoint(
    val date: LocalDate,
    val primary: Int?,
    val secondary: Int?,
)

data class ComparisonCategoryRow(
    val key: String,
    val primary: Int,
    val secondary: Int,
) {
    val change: ComparisonChange get() = ComparisonEngine.change(primary.toDouble(), secondary.toDouble())
}

data class ComparisonUnitRow(
    val unit: String,
    val primary: Double?,
    val secondary: Double?,
) {
    val change: ComparisonChange?
        get() = if (primary != null && secondary != null) ComparisonEngine.change(primary, secondary) else null
}

data class ComparisonSnapshot(
    val metrics: List<ComparisonMetric>,
    val trend: List<ComparisonTrendPoint>,
    val categories: List<ComparisonCategoryRow>,
    val units: List<ComparisonUnitRow>,
    val maxCount: Int,
)

enum class ComparisonMode(val label: String) {
    Periods("Periods"),
    Regions("Regions"),
}

data class ComparisonDateRange(val from: LocalDate?, val through: LocalDate?)

data class ComparisonSelectionState(
    val mode: ComparisonMode = ComparisonMode.Periods,
    val primary: ComparisonDateRange,
    val secondary: ComparisonDateRange,
    val primaryRegion: String,
    val secondaryRegion: String,
)

object ComparisonEngine {
    fun change(primary: Double, secondary: Double): ComparisonChange {
        val absolute = primary - secondary
        val percent = if (secondary == 0.0) null else (absolute / secondary) * 100.0
        return ComparisonChange(absolute, percent)
    }

    fun compare(primary: WorkspaceSnapshot, secondary: WorkspaceSnapshot): ComparisonSnapshot {
        val metrics = listOf(
            ComparisonMetric(ComparisonMetricKind.Activities, primary.summary.activityCount, secondary.summary.activityCount),
            ComparisonMetric(ComparisonMetricKind.ActiveAssets, primary.summary.activeAssetCount, secondary.summary.activeAssetCount),
            ComparisonMetric(ComparisonMetricKind.Regions, primary.summary.regionCount, secondary.summary.regionCount),
            ComparisonMetric(ComparisonMetricKind.Relationships, primary.summary.relationshipCount, secondary.summary.relationshipCount),
        )
        val primaryTrend = primary.trend.associate { it.date to it.count }
        val secondaryTrend = secondary.trend.associate { it.date to it.count }
        val primaryRange = primary.trend.firstOrNull()?.date?.let { it..primary.trend.last().date }
        val secondaryRange = secondary.trend.firstOrNull()?.date?.let { it..secondary.trend.last().date }
        val dates = (primaryTrend.keys + secondaryTrend.keys).toSortedSet()
        val trend = dates.map { date ->
            ComparisonTrendPoint(
                date = date,
                primary = primaryRange?.let { if (date in it) primaryTrend[date] ?: 0 else null },
                secondary = secondaryRange?.let { if (date in it) secondaryTrend[date] ?: 0 else null },
            )
        }
        val primaryCategories = primary.categories.associate { it.key to it.count }
        val secondaryCategories = secondary.categories.associate { it.key to it.count }
        val categories = (primaryCategories.keys + secondaryCategories.keys).toSortedSet().map { key ->
            ComparisonCategoryRow(key, primaryCategories[key] ?: 0, secondaryCategories[key] ?: 0)
        }
        val primaryUnits = primary.valueTotals.associate { it.unit to it.total }
        val secondaryUnits = secondary.valueTotals.associate { it.unit to it.total }
        val units = (primaryUnits.keys + secondaryUnits.keys).toSortedSet().map { unit ->
            ComparisonUnitRow(unit, primaryUnits[unit] ?: null, secondaryUnits[unit] ?: null)
        }
        val maxCount = trend.maxOfOrNull { maxOf(it.primary ?: 0, it.secondary ?: 0) } ?: 0
        return ComparisonSnapshot(metrics, trend, categories, units, maxCount)
    }

    fun defaultSelection(dataset: DatasetInfo, applied: Filter): ComparisonSelectionState {
        val first = dataset.firstDate
        val last = dataset.lastDate
        val custom = applied.startInclusive != null || applied.endExclusive != null
        val primaryRange: ComparisonDateRange
        val secondaryRange: ComparisonDateRange
        if (first != null && last != null && !custom) {
            val total = java.time.temporal.ChronoUnit.DAYS.between(first, last).toInt() + 1
            val later = maxOf(1, (total + 1) / 2)
            val primaryFrom = last.minusDays((later - 1).toLong())
            primaryRange = ComparisonDateRange(primaryFrom, last)
            val earlierThrough = primaryFrom.minusDays(1)
            secondaryRange = ComparisonDateRange(first, if (!earlierThrough.isBefore(first)) earlierThrough else last)
        } else {
            val primaryFrom = applied.startInclusive ?: first
            val primaryThrough = applied.endExclusive?.minusDays(1) ?: last
            primaryRange = ComparisonDateRange(primaryFrom, primaryThrough)
            val span = if (primaryFrom != null && primaryThrough != null) {
                maxOf(1, java.time.temporal.ChronoUnit.DAYS.between(primaryFrom, primaryThrough).toInt() + 1)
            } else {
                1
            }
            val earlierThrough = primaryFrom?.minusDays(1)
            secondaryRange = ComparisonDateRange(
                earlierThrough?.minusDays((span - 1).toLong()),
                earlierThrough,
            )
        }
        val regionNames = dataset.regionNames.entries.sortedWith(
            compareBy<Map.Entry<String, String>> { it.value.lowercase() }.thenBy { it.key },
        )
        val primaryRegion = applied.regionCodes.firstOrNull() ?: regionNames.firstOrNull()?.key.orEmpty()
        val secondaryRegion = regionNames.firstOrNull { it.key != primaryRegion }?.key ?: primaryRegion
        return ComparisonSelectionState(
            primary = primaryRange,
            secondary = secondaryRange,
            primaryRegion = primaryRegion,
            secondaryRegion = secondaryRegion,
        )
    }

    fun buildFilters(
        selection: ComparisonSelectionState,
        applied: Filter,
        mode: ComparisonMode = selection.mode,
    ): Pair<Filter, Filter> = when (mode) {
        ComparisonMode.Periods -> Pair(
            Filter(
                startInclusive = selection.primary.from,
                endExclusive = selection.primary.through?.plusDays(1),
                categories = applied.categories,
                regionCodes = applied.regionCodes,
            ),
            Filter(
                startInclusive = selection.secondary.from,
                endExclusive = selection.secondary.through?.plusDays(1),
                categories = applied.categories,
                regionCodes = applied.regionCodes,
            ),
        )
        ComparisonMode.Regions -> Pair(
            applied.copy(regionCodes = selection.primaryRegion.takeIf { it.isNotBlank() }?.let(::listOf).orEmpty()),
            applied.copy(regionCodes = selection.secondaryRegion.takeIf { it.isNotBlank() }?.let(::listOf).orEmpty()),
        )
    }

    fun validateSelection(selection: ComparisonSelectionState, mode: ComparisonMode = selection.mode): String? {
        if (mode == ComparisonMode.Regions) {
            if (selection.primaryRegion.isBlank() || selection.secondaryRegion.isBlank()) {
                return "Choose a region for both cohorts."
            }
            return null
        }
        listOf(selection.primary, selection.secondary).forEach { range ->
            if (range.from == null || range.through == null) return "Choose a from and through date for both cohorts."
            if (range.through.isBefore(range.from)) return "Each through date must be on or after its from date."
        }
        return null
    }
}
