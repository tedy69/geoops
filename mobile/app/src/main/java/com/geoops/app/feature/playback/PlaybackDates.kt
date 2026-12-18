package com.geoops.app.feature.playback

import android.icu.text.DateFormat
import android.icu.text.DateIntervalFormat
import android.icu.util.DateInterval
import android.icu.util.TimeZone
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import java.text.FieldPosition
import java.time.LocalDate
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

@Composable
internal fun rememberPlaybackDates(): PlaybackDates {
    val locale = LocalConfiguration.current.locales[0]
    return remember(locale) { PlaybackDates(locale) }
}

internal class PlaybackDates(locale: Locale) {
    private val rangeFormat = DateIntervalFormat.getInstance("yMMMd", locale).apply {
        timeZone = TimeZone.GMT_ZONE
    }
    private val endpointFormat = DateFormat.getInstanceForSkeleton("yMMMd", locale).apply {
        timeZone = TimeZone.GMT_ZONE
    }

    fun range(start: LocalDate, end: LocalDate): String = rangeFormat.format(
        DateInterval(start.utcMillis(), end.utcMillis()),
        StringBuffer(),
        FieldPosition(0),
    ).toString()

    fun endpoint(date: LocalDate): String = endpointFormat.format(Date(date.utcMillis()))

    private fun LocalDate.utcMillis(): Long = TimeUnit.DAYS.toMillis(toEpochDay())
}
