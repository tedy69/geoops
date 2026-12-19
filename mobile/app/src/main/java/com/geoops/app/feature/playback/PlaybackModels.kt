package com.geoops.app.feature.playback

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import com.geoops.app.domain.model.PlaybackSpeed
import java.time.LocalDate
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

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

@Immutable
data class PlaybackHeaderState(
    val open: Boolean = false,
    val rangeStart: LocalDate? = null,
    val rangeEndInclusive: LocalDate? = null,
)

data class PlaybackUi(
    val state: PlaybackUiState,
    val actions: PlaybackUiActions,
)

data class PlaybackBinding(
    val state: StateFlow<PlaybackUiState>,
    val actions: PlaybackUiActions,
)

internal val EmptyPlaybackState: StateFlow<PlaybackUiState> = MutableStateFlow(PlaybackUiState())

val LocalPlaybackBinding = staticCompositionLocalOf<PlaybackBinding?> { null }
