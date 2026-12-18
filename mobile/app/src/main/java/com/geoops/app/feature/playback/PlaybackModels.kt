package com.geoops.app.feature.playback

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import com.geoops.app.domain.model.PlaybackSpeed
import java.time.LocalDate

@Immutable
data class PlaybackUiState(
    val open: Boolean = false,
    val playing: Boolean = false,
    val positionIndex: Int = 0,
    val maxStep: Int = 0,
    val rangeStart: LocalDate? = null,
    val rangeEndInclusive: LocalDate? = null,
    val windowDays: Int = 7,
    val speed: PlaybackSpeed = PlaybackSpeed.Normal,
) {
    fun windowStart(): LocalDate? = rangeStart?.plusDays(positionIndex.toLong())
    fun windowEndInclusive(): LocalDate? = windowStart()?.plusDays((windowDays - 1).toLong())
        ?.let { minOf(it, rangeEndInclusive ?: it) }
}

data class PlaybackUiActions(
    val onToggleOpen: () -> Unit,
    val onPlayPause: () -> Unit,
    val onReset: () -> Unit,
    val onSeek: (Int) -> Unit,
    val onSpeed: (PlaybackSpeed) -> Unit,
    val onClose: () -> Unit,
)

data class PlaybackUi(
    val state: PlaybackUiState,
    val actions: PlaybackUiActions,
)

val LocalPlaybackUi = compositionLocalOf<PlaybackUi?> { null }
