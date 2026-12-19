package com.geoops.app.feature.filters

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.geoops.app.R
import com.geoops.app.core.common.Formatters
import com.geoops.app.core.designsystem.component.GeoIconButton
import com.geoops.app.core.designsystem.theme.GeoDimens
import com.geoops.app.core.designsystem.theme.GeoIcons
import com.geoops.app.core.designsystem.theme.GeoLight
import com.geoops.app.core.designsystem.theme.GeoRadius
import com.geoops.app.core.designsystem.theme.GeoSpace
import com.geoops.app.domain.model.DatasetInfo
import com.geoops.app.domain.model.Filter
import com.geoops.app.feature.playback.EmptyPlaybackState
import com.geoops.app.feature.playback.LocalPlaybackBinding
import com.geoops.app.feature.playback.PlaybackBinding
import com.geoops.app.feature.playback.PlaybackHeaderState
import com.geoops.app.feature.playback.PlaybackPanel
import com.geoops.app.feature.playback.rememberPlaybackDates
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

@Composable
fun FilterToolbar(
    filter: Filter,
    dataset: DatasetInfo?,
    onOpenFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val playbackBinding = LocalPlaybackBinding.current
    val playbackHeaderFlow = remember(playbackBinding) {
        (playbackBinding?.state ?: EmptyPlaybackState)
            .map { PlaybackHeaderState(it.open, it.rangeStart, it.rangeEndInclusive) }
            .distinctUntilChanged()
    }
    val initialHeader = remember(playbackBinding) {
        playbackBinding?.state?.value?.let {
            PlaybackHeaderState(it.open, it.rangeStart, it.rangeEndInclusive)
        } ?: PlaybackHeaderState()
    }
    val header by playbackHeaderFlow.collectAsStateWithLifecycle(initialValue = initialHeader)
    val openPlayback = header.takeIf { playbackBinding != null && it.open }
    val fullStart = dataset?.firstDate
    val fullEnd = dataset?.lastDate
    val effectiveStart = openPlayback?.rangeStart ?: filter.startInclusive ?: fullStart
    val effectiveEnd = openPlayback?.rangeEndInclusive ?: filter.endExclusive?.minusDays(1) ?: fullEnd
    val dateRange = if (openPlayback != null && effectiveStart != null && effectiveEnd != null) {
        rememberPlaybackDates().range(effectiveStart, effectiveEnd)
    } else {
        Formatters.compactDateRange(effectiveStart, effectiveEnd) ?: stringResource(R.string.all_dates)
    }
    val dateActive = effectiveStart != null &&
        effectiveEnd != null &&
        fullStart != null &&
        fullEnd != null &&
        (effectiveStart != fullStart || effectiveEnd != fullEnd)
    val categoryActive = filter.categories.isNotEmpty()
    val regionActive = filter.regionCodes.isNotEmpty()
    val activeCount = (if (dateActive) 1 else 0) +
        (if (categoryActive) 1 else 0) +
        (if (regionActive) 1 else 0)
    val activeSummary = buildList {
        filter.categories.firstOrNull()?.let { add(Formatters.categoryLabel(it)) }
        filter.regionCodes.firstOrNull()?.let { code ->
            add(dataset?.regionNames?.get(code) ?: code)
        }
    }.joinToString(" · ")

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = GeoSpace.S16, vertical = GeoSpace.S8),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(GeoSpace.S8),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarMonth,
                        contentDescription = null,
                        tint = GeoLight.TextSecondary,
                        modifier = Modifier.size(GeoIcons.Small),
                    )
                    Spacer(Modifier.width(GeoSpace.S8))
                    Text(
                        text = dateRange,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = GeoLight.TextPrimary,
                    )
                }
                if (activeSummary.isNotEmpty()) {
                    Text(
                        text = activeSummary,
                        style = MaterialTheme.typography.bodySmall,
                        color = GeoLight.TextSecondary,
                        maxLines = 2,
                        modifier = Modifier.padding(start = GeoIcons.Small + GeoSpace.S8, top = 2.dp),
                    )
                }
            }
            if (playbackBinding != null) {
                GeoIconButton(
                    icon = Icons.Outlined.PlayCircle,
                    contentDescription = stringResource(R.string.playback_title),
                    onClick = playbackBinding.actions.onToggleOpen,
                    enabled = dataset != null,
                    selected = header.open,
                )
            }
            FilterButton(
                activeCount = activeCount,
                enabled = dataset != null,
                onClick = onOpenFilters,
            )
        }
        if (playbackBinding != null && header.open) {
            PlaybackPanelHost(
                binding = playbackBinding,
                modifier = Modifier.padding(horizontal = GeoSpace.S16).padding(bottom = GeoSpace.S8),
            )
        }
    }
}

@Composable
private fun PlaybackPanelHost(
    binding: PlaybackBinding,
    modifier: Modifier = Modifier,
) {
    val state by binding.state.collectAsStateWithLifecycle()
    if (state.open) {
        PlaybackPanel(state = state, actions = binding.actions, modifier = modifier)
    }
}

@Composable
private fun FilterButton(
    activeCount: Int,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(GeoRadius.R4)
    val activeState = stringResource(R.string.active_filters, activeCount)
    Row(
        modifier = Modifier
            .heightIn(min = GeoDimens.TouchTarget)
            .clip(shape)
            .background(GeoLight.SurfacePanel)
            .border(
                GeoDimens.Hairline,
                if (enabled) GeoLight.BorderControl else GeoLight.Divider,
                shape,
            )
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) {
                if (activeCount > 0) stateDescription = activeState
            }
            .padding(horizontal = GeoSpace.S12, vertical = GeoSpace.S8),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(GeoSpace.S8),
    ) {
        Icon(
            imageVector = Icons.Outlined.FilterList,
            contentDescription = null,
            tint = if (enabled) GeoLight.IconPrimary else GeoLight.TextDisabled,
            modifier = Modifier.size(GeoIcons.Medium),
        )
        Text(
            text = stringResource(R.string.filters),
            style = MaterialTheme.typography.labelLarge,
            color = if (enabled) GeoLight.TextPrimary else GeoLight.TextDisabled,
            maxLines = 1,
        )
        if (activeCount > 0) {
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = 20.dp, minHeight = 20.dp)
                    .background(GeoLight.ActionPrimary, RoundedCornerShape(GeoRadius.R4))
                    .padding(horizontal = GeoSpace.S4),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = activeCount.toString(),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = GeoLight.ActionOnPrimary,
                    maxLines = 1,
                )
            }
        }
    }
}
