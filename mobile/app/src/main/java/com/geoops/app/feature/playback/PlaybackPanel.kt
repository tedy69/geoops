package com.geoops.app.feature.playback

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.geoops.app.R
import com.geoops.app.core.common.Formatters
import com.geoops.app.core.designsystem.component.GeoIconButton
import com.geoops.app.core.designsystem.component.GeoOutlinedButton
import com.geoops.app.core.designsystem.theme.GeoDimens
import com.geoops.app.core.designsystem.theme.GeoIcons
import com.geoops.app.core.designsystem.theme.GeoLight
import com.geoops.app.core.designsystem.theme.GeoRadius
import com.geoops.app.core.designsystem.theme.GeoSpace
import com.geoops.app.domain.model.PlaybackSpeed
import kotlin.math.roundToInt

@Composable
fun PlaybackPanel(
    state: PlaybackUiState,
    actions: PlaybackUiActions,
    modifier: Modifier = Modifier,
) {
    val start = state.windowStart()
    val end = state.windowEndInclusive()
    val rangeLabel = Formatters.compactDateRange(start, end) ?: stringResource(R.string.all_dates)
    val windowDescription = stringResource(R.string.playback_window_description, state.windowDays, rangeLabel)
    var sliderValue by remember { mutableFloatStateOf(state.positionIndex.toFloat()) }
    LaunchedEffect(state.positionIndex) { sliderValue = state.positionIndex.toFloat() }
    val stateText = stringResource(
        R.string.playback_position_state,
        state.positionIndex + 1,
        state.maxStep + 1,
        rangeLabel,
    )
    val selectedDescription = stringResource(R.string.theme_selected)
    val positionLabel = stringResource(R.string.playback_position_label)
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(GeoLight.SurfaceSubtle, RoundedCornerShape(GeoRadius.R4))
            .border(GeoDimens.Hairline, GeoLight.Divider, RoundedCornerShape(GeoRadius.R4))
            .padding(horizontal = GeoSpace.S12, vertical = GeoSpace.S8),
        verticalArrangement = Arrangement.spacedBy(GeoSpace.S4),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.playback_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = GeoLight.TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = windowDescription,
                    style = MaterialTheme.typography.bodySmall,
                    color = GeoLight.TextSecondary,
                )
            }
            GeoIconButton(
                icon = Icons.Outlined.Close,
                contentDescription = stringResource(R.string.playback_close),
                onClick = actions.onClose,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(GeoSpace.S8),
        ) {
            GeoOutlinedButton(
                text = stringResource(if (state.playing) R.string.playback_pause else R.string.playback_play),
                onClick = actions.onPlayPause,
                leadingIcon = if (state.playing) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                enabled = state.maxStep > 0,
                modifier = Modifier.weight(1f),
            )
            GeoOutlinedButton(
                text = stringResource(R.string.playback_reset),
                onClick = actions.onReset,
                leadingIcon = Icons.Outlined.Refresh,
                modifier = Modifier.weight(1f),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(GeoSpace.S8),
        ) {
            Text(
                text = stringResource(R.string.playback_speed_label),
                style = MaterialTheme.typography.labelMedium,
                color = GeoLight.TextSecondary,
            )
            PlaybackSpeed.entries.forEach { speed ->
                val selected = state.speed == speed
                val shape = RoundedCornerShape(GeoRadius.R4)
                Row(
                    modifier = Modifier
                        .heightIn(min = GeoDimens.TouchTarget)
                        .clip(shape)
                        .background(if (selected) GeoLight.SurfaceSelected else GeoLight.SurfacePanel)
                        .border(GeoDimens.Hairline, if (selected) GeoLight.BorderSelected else GeoLight.BorderControl, shape)
                        .clickable(role = Role.Button) { actions.onSpeed(speed) }
                        .semantics(mergeDescendants = true) {
                            contentDescription = speed.label
                            if (selected) stateDescription = selectedDescription
                        }
                        .padding(horizontal = GeoSpace.S12),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = speed.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = GeoLight.TextPrimary,
                    )
                }
            }
            Spacer(Modifier.weight(1f))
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
                colors = SliderDefaults.colors(
                    thumbColor = GeoLight.IconPrimary,
                    activeTrackColor = GeoLight.IconPrimary,
                    inactiveTrackColor = GeoLight.Divider,
                    activeTickColor = GeoLight.ActionOnPrimary,
                    inactiveTickColor = GeoLight.TextSecondary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .semantics {
                        contentDescription = positionLabel
                        stateDescription = stateText
                    },
            )
        } else {
            Text(
                text = stringResource(R.string.playback_single_window),
                style = MaterialTheme.typography.bodySmall,
                color = GeoLight.TextSecondary,
            )
        }
    }
}
