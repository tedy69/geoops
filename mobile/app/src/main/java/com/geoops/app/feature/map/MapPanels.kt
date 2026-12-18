package com.geoops.app.feature.map

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.graphics.toColorInt
import com.geoops.app.R
import com.geoops.app.core.common.Formatters
import com.geoops.app.core.designsystem.component.GeoDivider
import com.geoops.app.core.designsystem.component.GeoErrorState
import com.geoops.app.core.designsystem.component.GeoIconButton
import com.geoops.app.core.designsystem.component.GeoLoadingState
import com.geoops.app.core.designsystem.component.GeoMetaRow
import com.geoops.app.core.designsystem.component.GeoOutlinedButton
import com.geoops.app.core.designsystem.component.GeoPrimaryButton
import com.geoops.app.core.designsystem.component.GeoSheetDragHandle
import com.geoops.app.core.designsystem.component.GeoTextButton
import com.geoops.app.core.designsystem.theme.GeoDimens
import com.geoops.app.core.designsystem.theme.GeoIcons
import com.geoops.app.core.designsystem.theme.GeoLight
import com.geoops.app.core.designsystem.theme.GeoRadius
import com.geoops.app.core.designsystem.theme.GeoSpace
import com.geoops.app.domain.model.RecordDetail
import com.geoops.app.domain.model.Selection
import com.geoops.app.feature.common.StatusBadge

@Composable
internal fun MapLayerSelector(
    layer: MapLayer,
    onSelect: (MapLayer) -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(GeoRadius.R4)
    val label = layerLabel(layer)
    val description = stringResource(R.string.map_layer_description, label)
    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .heightIn(min = GeoDimens.TouchTarget)
                .clip(shape)
                .background(GeoLight.SurfacePanel)
                .border(GeoDimens.Hairline, GeoLight.BorderControl, shape)
                .clickable(role = Role.Button) { expanded = true }
                .semantics(mergeDescendants = true) { contentDescription = description }
                .padding(horizontal = GeoSpace.S12, vertical = GeoSpace.S8)
                .testTag("map_layer_selector"),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Outlined.Layers,
                contentDescription = null,
                tint = GeoLight.TextSecondary,
                modifier = Modifier.size(GeoIcons.Medium),
            )
            Spacer(Modifier.width(GeoSpace.S8))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = GeoLight.TextPrimary,
                maxLines = 1,
            )
            Spacer(Modifier.width(2.dp))
            Icon(
                imageVector = Icons.Outlined.ArrowDropDown,
                contentDescription = null,
                tint = GeoLight.TextSecondary,
                modifier = Modifier.size(GeoIcons.Medium),
            )
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            containerColor = GeoLight.SurfacePanel,
        ) {
            MapLayer.entries.forEach { entry ->
                DropdownMenuItem(
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(GeoSpace.S8),
                        ) {
                            Text(
                                text = layerLabel(entry),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (entry == layer) FontWeight.SemiBold else FontWeight.Normal,
                            )
                            if (entry == layer) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(GeoIcons.Small),
                                )
                            }
                        }
                    },
                    onClick = {
                        onSelect(entry)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
internal fun MapBottomOverlay(
    scene: MapScene?,
    layer: MapLayer,
    activityCount: Int,
    focusedAssetName: String?,
    onClearFocusedAsset: () -> Unit,
    onOpenNearby: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(GeoSpace.S8),
    ) {
        if (focusedAssetName != null) {
            val shape = RoundedCornerShape(GeoRadius.R4)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(GeoLight.SurfacePanel)
                    .border(GeoDimens.Hairline, GeoLight.BorderControl, shape)
                    .testTag("map_focus_banner")
                    .padding(start = GeoSpace.S12),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.LocationOn,
                    contentDescription = null,
                    tint = GeoLight.TextSecondary,
                    modifier = Modifier.size(GeoIcons.Medium),
                )
                Spacer(Modifier.width(GeoSpace.S8))
                Text(
                    text = stringResource(R.string.map_focus_banner, focusedAssetName),
                    style = MaterialTheme.typography.labelLarge,
                    color = GeoLight.TextPrimary,
                    maxLines = 2,
                    modifier = Modifier.weight(1f),
                )
                GeoIconButton(
                    icon = Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.clear_map_focus),
                    onClick = onClearFocusedAsset,
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(GeoSpace.S8),
        ) {
            MapLegendPanel(
                scene = scene,
                layer = layer,
                activityCount = activityCount,
                modifier = Modifier.weight(1f),
            )
            GeoOutlinedButton(
                text = stringResource(R.string.nearby),
                onClick = onOpenNearby,
                leadingIcon = Icons.Outlined.LocationOn,
            )
        }
        Text(
            text = stringResource(R.string.map_attribution),
            style = MaterialTheme.typography.labelSmall,
            color = GeoLight.TextSecondary,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MapLegendPanel(
    scene: MapScene?,
    layer: MapLayer,
    activityCount: Int,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(GeoRadius.R4)
    Column(
        modifier = modifier
            .clip(shape)
            .background(GeoLight.SurfaceCanvas.copy(alpha = 0.94f))
            .border(GeoDimens.Hairline, GeoLight.Divider, shape)
            .padding(horizontal = GeoSpace.S8, vertical = GeoSpace.S4),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        when (layer) {
            MapLayer.Markers -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(GeoSpace.S8),
                ) {
                    Box(Modifier.size(10.dp).background(GeoLight.VizSupport, CircleShape))
                    Text(
                        text = stringResource(R.string.map_activity_locations),
                        style = MaterialTheme.typography.labelMedium,
                        color = GeoLight.TextPrimary,
                    )
                }
                Text(
                    text = stringResource(R.string.map_density_count, Formatters.count(activityCount)),
                    style = MaterialTheme.typography.labelSmall,
                    color = GeoLight.TextSecondary,
                )
            }
            MapLayer.Density -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(GeoSpace.S8),
                ) {
                    Canvas(Modifier.width(52.dp).height(8.dp)) {
                        drawRect(
                            brush = Brush.horizontalGradient(
                                listOf(
                                    GeoLight.MapDensityLow,
                                    GeoLight.MapDensityMid,
                                    GeoLight.MapDensityHigh,
                                ),
                            ),
                        )
                    }
                    Text(
                        text = stringResource(R.string.map_density_low),
                        style = MaterialTheme.typography.labelSmall,
                        color = GeoLight.TextSecondary,
                    )
                    Text(
                        text = stringResource(R.string.map_density_high),
                        style = MaterialTheme.typography.labelSmall,
                        color = GeoLight.TextSecondary,
                    )
                }
                Text(
                    text = stringResource(R.string.map_density_count, Formatters.count(activityCount)),
                    style = MaterialTheme.typography.labelSmall,
                    color = GeoLight.TextSecondary,
                )
            }
            MapLayer.Regions -> {
                if (scene == null || scene.regionBins.isEmpty()) {
                    Text(
                        text = stringResource(R.string.map_no_region_activity),
                        style = MaterialTheme.typography.labelMedium,
                        color = GeoLight.TextSecondary,
                    )
                } else {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(GeoSpace.S8),
                        verticalArrangement = Arrangement.spacedBy(GeoSpace.S4),
                    ) {
                        RegionLegendItem(
                            color = GeoLight.MapLand,
                            label = stringResource(R.string.map_region_zero),
                        )
                        scene.regionBins.forEach { bin ->
                            RegionLegendItem(
                                color = Color(bin.colorHex.toColorInt()),
                                label = stringResource(R.string.map_region_bin, bin.start, bin.end),
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.map_density_count, Formatters.count(activityCount)),
                        style = MaterialTheme.typography.labelSmall,
                        color = GeoLight.TextSecondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun RegionLegendItem(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(GeoSpace.S4),
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(color, RoundedCornerShape(GeoRadius.R0))
                .border(GeoDimens.Hairline, GeoLight.Divider, RoundedCornerShape(GeoRadius.R0)),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = GeoLight.TextSecondary,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MapSelectionSheet(
    selection: MapSelectionState,
    regionNames: Map<String, String>,
    onDismiss: () -> Unit,
    onRetrySelection: () -> Unit,
    onOpenSelection: (Selection) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = GeoRadius.R8, topEnd = GeoRadius.R8),
        containerColor = GeoLight.SurfacePanel,
        scrimColor = GeoLight.TextPrimary.copy(alpha = 0.32f),
        dragHandle = { GeoSheetDragHandle() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .testTag(if (selection is MapSelectionState.Region) "map_region_sheet" else "map_activity_sheet"),
        ) {
            when (selection) {
                is MapSelectionState.ActivityLoading -> {
                    MapSheetHeader(
                        eyebrow = stringResource(R.string.activity),
                        title = stringResource(R.string.loading_activity),
                        onDismiss = onDismiss,
                    )
                    GeoLoadingState(message = stringResource(R.string.loading_activity))
                    Spacer(Modifier.height(GeoSpace.S8))
                }
                is MapSelectionState.ActivityReady -> {
                    val detail = selection.detail
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = GeoSpace.S16),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.activity),
                                style = MaterialTheme.typography.labelMedium,
                                color = GeoLight.TextSecondary,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(GeoSpace.S8),
                            ) {
                                Text(
                                    text = detail.activity.id,
                                    style = MaterialTheme.typography.titleLarge,
                                    modifier = Modifier.semantics { heading() },
                                )
                                StatusBadge(status = detail.activity.status, emphasized = true)
                            }
                        }
                        GeoIconButton(
                            icon = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.close),
                            onClick = onDismiss,
                        )
                    }
                    Spacer(Modifier.height(GeoSpace.S8))
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = GeoSpace.S16),
                    ) {
                        GeoMetaRow(
                            label = stringResource(R.string.time),
                            value = Formatters.wibTimestamp(detail.activity.timestamp),
                            emphasizeValue = true,
                        )
                        GeoDivider()
                        GeoMetaRow(
                            label = stringResource(R.string.asset),
                            value = detail.asset.name,
                            emphasizeValue = true,
                        )
                        GeoDivider()
                        GeoMetaRow(
                            label = stringResource(R.string.category),
                            value = Formatters.categoryLabel(detail.activity.category),
                        )
                        GeoDivider()
                        GeoMetaRow(
                            label = stringResource(R.string.value),
                            value = "${Formatters.value(detail.activity.value)} ${detail.activity.unit}",
                        )
                        GeoDivider()
                        GeoMetaRow(
                            label = stringResource(R.string.region),
                            value = regionNames[detail.activity.regionCode] ?: detail.activity.regionCode,
                        )
                    }
                    GeoDivider(Modifier.padding(top = GeoSpace.S8))
                    Box(modifier = Modifier.fillMaxWidth().padding(GeoSpace.S16)) {
                        GeoPrimaryButton(
                            text = stringResource(R.string.open_record_button),
                            onClick = {
                                onOpenSelection(Selection.Activity(detail.activity.id))
                            },
                            modifier = Modifier.fillMaxWidth(),
                            fillWidth = true,
                        )
                    }
                }
                is MapSelectionState.ActivityError -> {
                    MapSheetHeader(
                        eyebrow = stringResource(R.string.activity),
                        title = selection.activityId,
                        onDismiss = onDismiss,
                    )
                    GeoErrorState(
                        title = stringResource(R.string.details_unavailable),
                        message = selection.message,
                        onRetry = onRetrySelection,
                    )
                }
                is MapSelectionState.Region -> {
                    MapSheetHeader(
                        eyebrow = stringResource(R.string.region),
                        title = selection.name,
                        onDismiss = onDismiss,
                    )
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = GeoSpace.S16),
                    ) {
                        GeoMetaRow(
                            label = stringResource(R.string.region_code),
                            value = selection.code,
                            emphasizeValue = true,
                        )
                        GeoDivider()
                        GeoMetaRow(
                            label = stringResource(R.string.activity_count_settings),
                            value = Formatters.count(selection.count),
                            emphasizeValue = true,
                        )
                        Text(
                            text = stringResource(R.string.map_region_note),
                            style = MaterialTheme.typography.bodyMedium,
                            color = GeoLight.TextSecondary,
                            modifier = Modifier.padding(top = GeoSpace.S8),
                        )
                        GeoTextButton(
                            text = stringResource(R.string.close),
                            onClick = onDismiss,
                            modifier = Modifier.fillMaxWidth().padding(top = GeoSpace.S8),
                        )
                    }
                    Spacer(Modifier.height(GeoSpace.S16))
                }
            }
        }
    }
}

@Composable
private fun MapSheetHeader(
    eyebrow: String,
    title: String,
    onDismiss: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = GeoSpace.S16),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = eyebrow,
                style = MaterialTheme.typography.labelMedium,
                color = GeoLight.TextSecondary,
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.semantics { heading() },
            )
        }
        GeoIconButton(
            icon = Icons.Outlined.Close,
            contentDescription = stringResource(R.string.close),
            onClick = onDismiss,
        )
    }
}

@Composable
internal fun layerLabel(layer: MapLayer): String = when (layer) {
    MapLayer.Markers -> stringResource(R.string.map_layer_markers)
    MapLayer.Density -> stringResource(R.string.map_layer_density)
    MapLayer.Regions -> stringResource(R.string.map_layer_regions)
}
