package com.geoops.app.feature.playback

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.geoops.app.R
import com.geoops.app.core.designsystem.component.GeoIconButton
import com.geoops.app.core.designsystem.component.GeoPrimaryButton
import com.geoops.app.core.designsystem.theme.GeoDimens
import com.geoops.app.core.designsystem.theme.GeoLight
import com.geoops.app.core.designsystem.theme.GeoRadius
import com.geoops.app.core.designsystem.theme.GeoSpace
import com.geoops.app.domain.model.PlaybackSpeed
import kotlin.math.roundToInt

private val PlaybackThumbSize: Dp = 20.dp
private val PlaybackThumbInset: Dp = 3.dp
private val PlaybackTrackHeight: Dp = 4.dp
private val PlaybackTrackOffset = GeoSpace.S4

@Stable
private class PlaybackProgressState(initial: Float) {
    var value by mutableFloatStateOf(initial)
}

@Composable
fun PlaybackPanel(
    state: PlaybackUiState,
    actions: PlaybackUiActions,
    modifier: Modifier = Modifier,
) {
    val start = state.windowStart()
    val end = state.windowEndInclusive()
    val dates = rememberPlaybackDates()
    val rangeLabel = if (start != null && end != null) dates.range(start, end) else stringResource(R.string.all_dates)
    val windowDescription = stringResource(R.string.playback_window_description, state.windowDays)
    val stateText = stringResource(
        R.string.playback_position_state,
        state.positionIndex + 1,
        state.maxStep + 1,
        rangeLabel,
    )
    val positionLabel = stringResource(R.string.playback_position_label)
    val sliderInteraction = remember { MutableInteractionSource() }
    val sliderFocused by sliderInteraction.collectIsFocusedAsState()
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(GeoLight.SurfacePanel, RoundedCornerShape(GeoRadius.R4))
            .border(GeoDimens.Hairline, GeoLight.Divider, RoundedCornerShape(GeoRadius.R4))
            .padding(start = GeoSpace.S12, top = GeoSpace.S4, end = GeoSpace.S12, bottom = GeoSpace.S8),
        verticalArrangement = Arrangement.spacedBy(GeoSpace.S4),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.playback_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = GeoLight.TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = windowDescription,
                    style = MaterialTheme.typography.labelMedium,
                    color = GeoLight.TextSecondary,
                )
            }
            GeoIconButton(
                icon = Icons.Outlined.Close,
                contentDescription = stringResource(R.string.playback_close),
                onClick = actions.onClose,
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = rangeLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = GeoLight.TextPrimary,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(GeoSpace.S8))
                Text(
                    text = stringResource(R.string.playback_progress, state.positionIndex + 1, state.maxStep + 1),
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = GeoLight.TextSecondary,
                    maxLines = 1,
                )
            }
            if (state.maxStep > 0) {
                PlaybackSlider(
                    positionIndex = state.positionIndex,
                    maxStep = state.maxStep,
                    playing = state.playing,
                    speedMillis = state.speed.intervalMillis,
                    sliderFocused = sliderFocused,
                    sliderInteraction = sliderInteraction,
                    positionLabel = positionLabel,
                    stateText = stateText,
                    onSeek = actions.onSeek,
                )
            } else {
                Text(
                    text = stringResource(R.string.playback_single_window),
                    style = MaterialTheme.typography.bodySmall,
                    color = GeoLight.TextSecondary,
                    modifier = Modifier.padding(top = GeoSpace.S4),
                )
            }
            val rangeStart = state.rangeStart
            val rangeEnd = state.rangeEndInclusive
            if (state.maxStep > 0 && rangeStart != null && rangeEnd != null) {
                val startLabel = remember(dates, rangeStart) { dates.endpoint(rangeStart) }
                val endLabel = remember(dates, rangeEnd) { dates.endpoint(rangeEnd) }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(GeoSpace.S8),
                ) {
                    Text(
                        text = startLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = GeoLight.TextSecondary,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        text = endLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = GeoLight.TextSecondary,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        PlaybackToolbar(state.playing, state.maxStep > 0, state.speed, actions)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlaybackSlider(
    positionIndex: Int,
    maxStep: Int,
    playing: Boolean,
    speedMillis: Long,
    sliderFocused: Boolean,
    sliderInteraction: MutableInteractionSource,
    positionLabel: String,
    stateText: String,
    onSeek: (Int) -> Unit,
) {
    var dragValue by remember { mutableStateOf<Float?>(null) }
    val progress = remember { PlaybackProgressState(positionIndex.coerceIn(0, maxStep).toFloat()) }
    LaunchedEffect(playing, positionIndex, speedMillis, maxStep) {
        val start = positionIndex.coerceIn(0, maxStep).toFloat()
        progress.value = start
        if (!playing || positionIndex >= maxStep) return@LaunchedEffect
        var firstFrame = 0L
        while (true) {
            var finished = false
            withFrameNanos { frameTime ->
                if (firstFrame == 0L) firstFrame = frameTime
                val elapsedMs = (frameTime - firstFrame) / 1_000_000f
                val fraction = (elapsedMs / speedMillis.toFloat()).coerceIn(0f, 1f)
                progress.value = (start + fraction).coerceAtMost(maxStep.toFloat())
                finished = fraction >= 1f
            }
            if (finished) break
        }
    }
    val sliderColors = SliderDefaults.colors(
        thumbColor = GeoLight.ActionPrimary,
        activeTrackColor = GeoLight.IconPrimary,
        inactiveTrackColor = GeoLight.BorderControl,
        activeTickColor = GeoLight.ActionOnPrimary,
        inactiveTickColor = GeoLight.TextSecondary,
    )
    val value = dragValue ?: positionIndex.toFloat()
    Slider(
        value = value,
        onValueChange = { dragValue = it },
        onValueChangeFinished = {
            val pending = dragValue ?: positionIndex.toFloat()
            val index = pending.roundToInt().coerceIn(0, maxStep)
            dragValue = null
            if (index != positionIndex) onSeek(index)
        },
        valueRange = 0f..maxStep.toFloat(),
        colors = sliderColors,
        interactionSource = sliderInteraction,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = GeoDimens.TouchTarget)
            .semantics {
                contentDescription = positionLabel
                stateDescription = stateText
            },
        thumb = {
            Box(Modifier.size(PlaybackThumbSize))
        },
        track = { sliderState ->
            val dragging = dragValue != null
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(GeoDimens.TouchTarget),
            ) {
                val maxStepValue = maxStep.toFloat()
                val rawFraction = if (dragging) {
                    sliderState.value / maxStepValue
                } else {
                    progress.value / maxStepValue
                }
                val fraction = rawFraction.coerceIn(0f, 1f)
                val trackWidth = size.width
                val trackHeight = PlaybackTrackHeight.toPx()
                val centerY = size.height / 2f + PlaybackTrackOffset.toPx()
                val trackTop = centerY - trackHeight / 2f
                val corner = CornerRadius(trackHeight / 2f, trackHeight / 2f)
                drawRoundRect(
                    color = GeoLight.BorderControl,
                    topLeft = Offset(0f, trackTop),
                    size = Size(trackWidth, trackHeight),
                    cornerRadius = corner,
                )
                if (fraction > 0f) {
                    val completedWidth = trackWidth * fraction
                    val completedLeft = if (layoutDirection == LayoutDirection.Rtl) {
                        trackWidth - completedWidth
                    } else {
                        0f
                    }
                    drawRoundRect(
                        color = GeoLight.IconPrimary,
                        topLeft = Offset(completedLeft, trackTop),
                        size = Size(completedWidth, trackHeight),
                        cornerRadius = corner,
                    )
                }
                val thumbX = if (layoutDirection == LayoutDirection.Rtl) {
                    trackWidth - trackWidth * fraction
                } else {
                    trackWidth * fraction
                }
                val thumbCenter = Offset(thumbX, centerY)
                drawCircle(
                    color = GeoLight.ActionPrimary,
                    radius = PlaybackThumbSize.toPx() / 2f - PlaybackThumbInset.toPx(),
                    center = thumbCenter,
                )
                if (sliderFocused) {
                    val ringWidth = GeoDimens.FocusRing.toPx()
                    drawCircle(
                        color = GeoLight.FocusRing,
                        radius = PlaybackThumbSize.toPx() / 2f - ringWidth / 2f,
                        center = thumbCenter,
                        style = Stroke(width = ringWidth),
                    )
                }
            }
        },
    )
}

@Composable
private fun PlaybackToolbar(
    playing: Boolean,
    canPlay: Boolean,
    speed: PlaybackSpeed,
    actions: PlaybackUiActions,
) {
    val play = stringResource(R.string.playback_play)
    val pause = stringResource(R.string.playback_pause)
    Layout(
        modifier = Modifier.fillMaxWidth(),
        content = {
            GeoPrimaryButton(
                text = if (playing) pause else play,
                alternateLabel = if (playing) play else pause,
                onClick = actions.onPlayPause,
                leadingIcon = if (playing) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                enabled = canPlay,
                fillWidth = true,
            )
            GeoIconButton(
                icon = Icons.Outlined.Refresh,
                contentDescription = stringResource(R.string.playback_reset),
                onClick = actions.onReset,
            )
            PlaybackSpeeds(speed, actions.onSpeed)
        },
    ) { (playButton, resetButton, speeds), constraints ->
        val width = constraints.maxWidth
        val gap = GeoSpace.S8.roundToPx()
        val playWidth = playButton.maxIntrinsicWidth(Constraints.Infinity)
        val resetWidth = GeoDimens.TouchTarget.roundToPx()
        val speedsWidth = speeds.maxIntrinsicWidth(Constraints.Infinity)
        val inline = playWidth + resetWidth + speedsWidth + gap * 2 <= width
        val playPlaceable = playButton.measure(Constraints.fixedWidth(if (inline) playWidth else width - resetWidth - gap))
        val resetPlaceable = resetButton.measure(Constraints.fixedWidth(resetWidth))
        val speedsPlaceable = speeds.measure(Constraints.fixedWidth(if (inline) speedsWidth else width))
        val actionsHeight = maxOf(playPlaceable.height, resetPlaceable.height)
        val rowGap = GeoSpace.S4.roundToPx()
        val firstRowHeight = if (inline) maxOf(actionsHeight, speedsPlaceable.height) else actionsHeight
        val height = if (inline) firstRowHeight else firstRowHeight + rowGap + speedsPlaceable.height

        layout(width, height) {
            playPlaceable.placeRelative(0, (firstRowHeight - playPlaceable.height) / 2)
            val resetX = if (inline) playWidth + gap else width - resetWidth
            resetPlaceable.placeRelative(resetX, (firstRowHeight - resetPlaceable.height) / 2)
            val speedsY = if (inline) (firstRowHeight - speedsPlaceable.height) / 2 else firstRowHeight + rowGap
            speedsPlaceable.placeRelative(width - speedsPlaceable.width, speedsY)
        }
    }
}

@Composable
private fun PlaybackSpeeds(selectedSpeed: PlaybackSpeed, onSpeed: (PlaybackSpeed) -> Unit) {
    val shape = RoundedCornerShape(GeoRadius.R4)
    Row(
        modifier = Modifier
            .selectableGroup()
            .background(GeoLight.SurfaceSubtle, shape),
        horizontalArrangement = Arrangement.spacedBy(GeoSpace.S4),
    ) {
        PlaybackSpeed.entries.forEach { speed ->
            val selected = selectedSpeed == speed
            val label = stringResource(R.string.playback_speed_option, speed.label)
            val interaction = remember { MutableInteractionSource() }
            val focused by interaction.collectIsFocusedAsState()
            Box(
                modifier = Modifier
                    .weight(1f)
                    .widthIn(min = GeoDimens.TouchTarget)
                    .heightIn(min = GeoDimens.TouchTarget)
                    .clip(shape)
                    .background(if (selected) GeoLight.SurfaceSelected else Color.Transparent)
                    .border(GeoDimens.FocusRing, if (focused) GeoLight.FocusRing else Color.Transparent, shape)
                    .selectable(
                        selected = selected,
                        interactionSource = interaction,
                        indication = ripple(),
                        role = Role.RadioButton,
                        onClick = { onSpeed(speed) },
                    )
                    .semantics { contentDescription = label },
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = speed.label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = GeoLight.TextPrimary,
                    modifier = Modifier.padding(horizontal = GeoSpace.S12, vertical = GeoSpace.S8),
                )
                if (selected) {
                    Box(
                        Modifier.align(Alignment.BottomCenter)
                            .padding(bottom = GeoSpace.S4)
                            .size(width = GeoSpace.S16, height = GeoDimens.FocusRing)
                            .background(GeoLight.IconPrimary, shape),
                    )
                }
            }
        }
    }
}
