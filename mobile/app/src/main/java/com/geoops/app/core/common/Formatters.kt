package com.geoops.app.core.common

import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object Formatters {
    private val zone: ZoneId = ZoneId.of("Asia/Jakarta")
    private val fullDayFormatter = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
    private val shortDayFormatter = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH)
    private val wibFormatter = DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm", Locale.ENGLISH).withZone(zone)
    private val compactWibFormatter = DateTimeFormatter.ofPattern("d MMM, HH:mm", Locale.ENGLISH).withZone(zone)
    private val countFormat = NumberFormat.getIntegerInstance(Locale.US)
    private val valueFormat = NumberFormat.getNumberInstance(Locale.US).apply {
        minimumFractionDigits = 0
        maximumFractionDigits = 2
    }

    fun count(value: Int): String = countFormat.format(value)
    fun value(value: Double): String = valueFormat.format(value)
    fun signed(value: Int): String = if (value > 0) "+${count(value)}" else count(value)
    fun signedPercent(value: Double): String {
        val formatted = valueFormat.format(kotlin.math.abs(value))
        return if (value > 0) "+$formatted%" else "${if (value < 0) "-" else ""}$formatted%"
    }

    fun fullDay(date: LocalDate): String = fullDayFormatter.format(date)
    fun shortDay(date: LocalDate): String = shortDayFormatter.format(date)
    fun shortTimestamp(instant: Instant): String = compactWibFormatter.format(instant)
    fun wibTimestamp(instant: Instant): String = "${wibFormatter.format(instant)} WIB"
    fun coordinate(value: Double): String = String.format(Locale.US, "%.5f", value)
    fun distance(meters: Double): String {
        if (!meters.isFinite() || meters < 0.0) return "Unavailable"
        return if (meters < 1000.0) {
            "${kotlin.math.round(meters).toLong()} m"
        } else {
            val km = kotlin.math.round(meters / 100.0) / 10.0
            if (km == kotlin.math.floor(km)) "${km.toLong()} km" else String.format(Locale.US, "%.1f km", km)
        }
    }

    fun accuracy(accuracyMeters: Float?): String? =
        accuracyMeters?.takeIf { it.isFinite() && it >= 0f }?.let {
            "±${kotlin.math.round(it).toInt()} m"
        }

    fun centrality(value: Double): String =
        String.format(Locale.US, "%.1f%%", value.coerceIn(0.0, 1.0) * 100.0)

    fun categoryLabel(slug: String): String {
        val text = slug.replace('-', ' ')
        return text.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ENGLISH) else it.toString() }
    }

    fun compactDateRange(start: LocalDate?, endInclusive: LocalDate?): String? {
        if (start == null || endInclusive == null) return null
        return when {
            start == endInclusive -> fullDay(start)
            start.year == endInclusive.year -> "${shortDay(start)} – ${fullDay(endInclusive)}"
            else -> "${fullDay(start)} – ${fullDay(endInclusive)}"
        }
    }
}
