package com.geoops.app.feature.playback

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.geoops.app.R
import com.geoops.app.core.common.Formatters
import com.geoops.app.core.designsystem.component.GeoIconButton
import com.geoops.app.core.designsystem.component.GeoPrimaryButton
import com.geoops.app.core.designsystem.theme.GeoDimens
import com.geoops.app.core.designsystem.theme.GeoLight
import com.geoops.app.core.designsystem.theme.GeoRadius
import com.geoops.app.core.designsystem.theme.GeoSpace
import com.geoops.app.domain.model.PlaybackSpeed
import kotlin.math.roundToInt

private val PlaybackThumbSize: Dp = 20.dp
private val PlaybackTrackHeight: Dp = 4.dp

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun PlaybackPanel(
    state: PlaybackUiState,
    actions: PlaybackUiActions,
    modifier: Modifier = Modifier,
) {
    val start = state.windowStart()
    val end = state.windowEndInclusive()
    val rangeLabel = Formatters.compactDateRange(start, end) ?: stringResource(R.string.all_dates)
    val windowDescription = stringResource(R.string.playback_window_description, state.windowDays)
    val stateText = stringResource(
        R.string.playback_position_state,
        state.positionIndex + 1,
        state.maxStep + 1,
        rangeLabel,
    )
    val selectedDescription = stringResource(R.string.theme_selected)
    val positionLabel = stringResource(R.string.playback_position_label)
    var sliderValue by remember { mutableFloatStateOf(state.positionIndex.toFloat()) }
    LaunchedEffect(state.positionIndex) { sliderValue = state.positionIndex.toFloat() }
    val sliderInteraction = remember { MutableInteractionSource() }
    val sliderFocused by sliderInteraction.collectIsFocusedAsState()
    val sliderColors = SliderDefaults.colors(
        thumbColor = GeoLight.ActionPrimary,
        activeTrackColor = GeoLight.IconPrimary,
        inactiveTrackColor = GeoLight.BorderControl,
        activeTickColor = GeoLight.ActionOnPrimary,
        inactiveTickColor = GeoLight.TextSecondary,
    )
    val segmentedColors = SegmentedButtonDefaults.colors(
        activeContainerColor = GeoLight.SurfaceSelected,
        activeContentColor = GeoLight.TextPrimary,
        activeBorderColor = GeoLight.BorderSelected,
        inactiveContainerColor = GeoLight.SurfacePanel,
        inactiveContentColor = GeoLight.TextPrimary,
        inactiveBorderColor = GeoLight.BorderControl,
        disabledActiveContainerColor = GeoLight.SurfaceDisabled,
        disabledActiveContentColor = GeoLight.TextDisabled,
        disabledActiveBorderColor = GeoLight.Divider,
        disabledInactiveContainerColor = GeoLight.SurfacePanel,
        disabledInactiveContentColor = GeoLight.TextDisabled,
        disabledInactiveBorderColor = GeoLight.Divider,
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(GeoLight.SurfaceSubtle, RoundedCornerShape(GeoRadius.R4))
            .border(GeoDimens.Hairline, GeoLight.Divider, RoundedCornerShape(GeoRadius.R4))
            .padding(horizontal = GeoSpace.S16, vertical = GeoSpace.S16),
        verticalArrangement = Arrangement.spacedBy(GeoSpace.S8),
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
            verticalArrangement = Arrangement.spacedBy(GeoSpace.S4),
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
                    maxLines = 2,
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
                Slider(
                    value = sliderValue,
                    onValueChange = { sliderValue = it },
                    onValueChangeFinished = {
                        val index = sliderValue.roundToInt().coerceIn(0, state.maxStep)
                        if (index != state.positionIndex) actions.onSeek(index)
                    },
                    valueRange = 0f..state.maxStep.toFloat(),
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
                        Box(
                            modifier = Modifier
                                .size(PlaybackThumbSize)
                                .border(
                                    GeoDimens.FocusRing,
                                    if (sliderFocused) GeoLight.FocusRing else Color.Transparent,
                                    CircleShape,
                                )
                                .padding(3.dp)
                                .background(GeoLight.ActionPrimary, CircleShape),
                        )
                    },
                    track = { sliderState ->
                        val maxStep = state.maxStep.toFloat()
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(GeoDimens.TouchTarget),
                        ) {
                            val fraction = if (maxStep > 0f) {
                                (sliderState.value / maxStep).coerceIn(0f, 1f)
                            } else {
                                0f
                            }
                            val trackWidth = size.width
                            val trackHeight = PlaybackTrackHeight.toPx()
                            val y = size.height / 2f - trackHeight / 2f
                            val corner = CornerRadius(trackHeight / 2f, trackHeight / 2f)
                            drawRoundRect(
                                color = GeoLight.BorderControl,
                                topLeft = Offset(0f, y),
                                size = Size(trackWidth, trackHeight),
                                cornerRadius = corner,
                            )
                            if (fraction > 0f) {
                                drawRoundRect(
                                    color = GeoLight.IconPrimary,
                                    topLeft = Offset(0f, y),
                                    size = Size(trackWidth * fraction, trackHeight),
                                    cornerRadius = corner,
                                )
                            }
                        }
                    },
                )
            } else {
                Text(
                    text = stringResource(R.string.playback_single_window),
                    style = MaterialTheme.typography.bodySmall,
                    color = GeoLight.TextSecondary,
                )
            }
            val rangeStart = state.rangeStart
            val rangeEnd = state.rangeEndInclusive
            if (rangeStart != null && rangeEnd != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = Formatters.fullDay(rangeStart),
                        style = MaterialTheme.typography.labelMedium,
                        color = GeoLight.TextSecondary,
                        maxLines = 1,
                    )
                    Text(
                        text = Formatters.fullDay(rangeEnd),
                        style = MaterialTheme.typography.labelMedium,
                        color = GeoLight.TextSecondary,
                        maxLines = 1,
                    )
                }
            }
        }

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(GeoSpace.S8),
            verticalArrangement = Arrangement.spacedBy(GeoSpace.S4),
        ) {
            GeoPrimaryButton(
                text = stringResource(if (state.playing) R.string.playback_pause else R.string.playback_play),
                onClick = actions.onPlayPause,
                leadingIcon = if (state.playing) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                enabled = state.maxStep > 0,
            )
            GeoIconButton(
                icon = Icons.Outlined.Refresh,
                contentDescription = stringResource(R.string.playback_reset),
                onClick = actions.onReset,
            )
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier.heightIn(min = GeoDimens.TouchTarget),
            ) {
                PlaybackSpeed.entries.forEachIndexed { index, speed ->
                    val selected = state.speed == speed
                    val speedLabel = stringResource(R.string.playback_speed_option, speed.label)
                    SegmentedButton(
                        selected = selected,
                        onClick = { actions.onSpeed(speed) },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = PlaybackSpeed.entries.size,
                            baseShape = RoundedCornerShape(GeoRadius.R4),
                        ),
                        modifier = Modifier
                            .heightIn(min = GeoDimens.TouchTarget)
                            .widthIn(min = GeoDimens.TouchTarget)
                            .semantics {
                                contentDescription = speedLabel
                                if (selected) stateDescription = selectedDescription
                            },
                        colors = segmentedColors,
                        border = BorderStroke(
                            GeoDimens.Hairline,
                            if (selected) GeoLight.ActionPrimary else GeoLight.BorderControl,
                        ),
                        contentPadding = PaddingValues(0.dp),
                        icon = {},
                    ) {
                        Text(
                            text = speed.label,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
