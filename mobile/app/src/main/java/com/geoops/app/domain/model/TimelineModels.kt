package com.geoops.app.domain.model

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.max
import kotlin.math.min

enum class PlaybackSpeed(val label: String, val intervalMillis: Long) {
    Half("0.5×", 1400L),
    Normal("1×", 700L),
    Double("2×", 350L),
}

data class TimelineRange(
    val start: LocalDate,
    val endInclusive: LocalDate,
    val windowDays: Int,
) {
    val maxStep: Int
        get() = max(0, ChronoUnit.DAYS.between(start, endInclusive).toInt() + 1 - windowDays)

    fun windowStart(index: Int): LocalDate = start.plusDays(index.coerceIn(0, maxStep).toLong())

    fun windowEndInclusive(index: Int): LocalDate {
        val candidate = windowStart(index).plusDays((windowDays - 1).toLong())
        return if (endInclusive.isBefore(candidate)) endInclusive else candidate
    }

    fun indexFor(date: LocalDate?): Int {
        if (date == null) return 0
        val raw = ChronoUnit.DAYS.between(start, date).toInt()
        return raw.coerceIn(0, maxStep)
    }
}

object TimelineEngine {
    const val WINDOW_DAYS = 7

    fun range(filter: Filter, dataset: DatasetInfo): TimelineRange? {
        val start = filter.startInclusive ?: dataset.firstDate ?: return null
        val endInclusive = filter.endExclusive?.minusDays(1) ?: dataset.lastDate ?: return null
        if (endInclusive.isBefore(start)) return null
        val totalDays = ChronoUnit.DAYS.between(start, endInclusive).toInt() + 1
        return TimelineRange(start, endInclusive, min(WINDOW_DAYS, totalDays))
    }

    fun initialStep(baseFilter: Filter, range: TimelineRange): Int = range.indexFor(baseFilter.startInclusive)

    fun windowFilter(baseFilter: Filter, range: TimelineRange, index: Int): Filter = Filter(
        startInclusive = range.windowStart(index),
        endExclusive = range.windowEndInclusive(index).plusDays(1),
        categories = baseFilter.categories,
        regionCodes = baseFilter.regionCodes,
    )
}
