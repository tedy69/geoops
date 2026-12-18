package com.geoops.app.feature.dashboard

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CompareArrows
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.geoops.app.R
import com.geoops.app.core.common.Formatters
import com.geoops.app.core.designsystem.component.GeoDivider
import com.geoops.app.core.designsystem.component.GeoEmptyState
import com.geoops.app.core.designsystem.component.GeoErrorState
import com.geoops.app.core.designsystem.component.GeoIconButton
import com.geoops.app.core.designsystem.component.GeoInlineError
import com.geoops.app.core.designsystem.component.GeoLoadingBlock
import com.geoops.app.core.designsystem.component.GeoLoadingRow
import com.geoops.app.core.designsystem.component.GeoSectionHeader
import com.geoops.app.core.designsystem.component.GeoTopBar
import com.geoops.app.core.designsystem.theme.GeoChartDimens
import com.geoops.app.core.designsystem.theme.GeoDimens
import com.geoops.app.core.designsystem.theme.GeoIcons
import com.geoops.app.core.designsystem.theme.GeoLight
import com.geoops.app.core.designsystem.theme.GeoRadius
import com.geoops.app.core.designsystem.theme.GeoSpace
import com.geoops.app.domain.model.Comparison
import com.geoops.app.domain.model.GroupCount
import com.geoops.app.domain.model.TrendBucket
import com.geoops.app.domain.model.WorkspaceSnapshot
import com.geoops.app.feature.filters.FilterToolbar
import com.geoops.app.feature.workspace.WorkspaceUiState

@Composable
fun DashboardScreen(
    state: WorkspaceUiState,
    onOpenFilters: () -> Unit,
    onClearFilters: () -> Unit,
    onRetry: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenComparison: () -> Unit,
) {
    val dataset = state.dataset
    val subtitle = dataset?.let {
        if (it.metadata.synthetic) stringResource(R.string.synthetic_dataset)
        else stringResource(R.string.local_dataset)
    }
    Column(Modifier.fillMaxSize().background(GeoLight.SurfaceCanvas)) {
        GeoTopBar(
            title = stringResource(R.string.app_name),
            subtitle = subtitle,
            modifier = Modifier.statusBarsPadding(),
            actions = {
                GeoIconButton(
                    icon = Icons.Outlined.CompareArrows,
                    contentDescription = stringResource(R.string.compare_open),
                    onClick = onOpenComparison,
                    enabled = dataset != null,
                )
                GeoIconButton(
                    icon = Icons.Outlined.Settings,
                    contentDescription = stringResource(R.string.open_settings),
                    onClick = onOpenSettings,
                )
            },
        )
        when {
            state.initializing -> DashboardLoading()
            state.initializationError != null -> Box(
                modifier = Modifier.fillMaxSize().padding(horizontal = GeoSpace.S16),
                contentAlignment = Alignment.Center,
            ) {
                GeoErrorState(
                    title = stringResource(R.string.workspace_unavailable),
                    message = state.initializationError,
                    onRetry = onRetry,
                )
            }
            else -> DashboardContent(
                state = state,
                onOpenFilters = onOpenFilters,
                onClearFilters = onClearFilters,
                onRetry = onRetry,
            )
        }
    }
}

@Composable
private fun DashboardContent(
    state: WorkspaceUiState,
    onOpenFilters: () -> Unit,
    onClearFilters: () -> Unit,
    onRetry: () -> Unit,
) {
    val workspace = state.workspace
    Column(Modifier.fillMaxSize()) {
        FilterToolbar(
            filter = state.filter,
            dataset = state.dataset,
            onOpenFilters = onOpenFilters,
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = GeoSpace.S16)
                .padding(top = GeoSpace.S4, bottom = GeoSpace.S24),
            verticalArrangement = Arrangement.spacedBy(GeoSpace.S24),
        ) {
            if (state.workspaceLoading && workspace != null) {
                GeoLoadingRow(
                    message = stringResource(R.string.updating_previous),
                    modifier = Modifier.padding(top = GeoSpace.S4),
                )
            }
            if (state.workspaceError != null) {
                GeoInlineError(message = state.workspaceError, onRetry = onRetry)
            }
            if (workspace == null) {
                if (state.workspaceLoading) {
                    WorkspaceSkeleton()
                }
            } else {
                KpiGrid(workspace)
                if (workspace.summary.activityCount == 0) {
                    GeoEmptyState(
                        title = stringResource(
                            if (state.dataset?.activityCount == 0) R.string.dataset_no_activities
                            else R.string.no_activities_match,
                        ),
                        description = stringResource(
                            if (state.dataset?.activityCount == 0) R.string.dataset_no_activities_desc
                            else R.string.no_activities_match_desc,
                        ),
                        actionLabel = if (state.dataset?.activityCount != 0) {
                            stringResource(R.string.clear_filters)
                        } else {
                            null
                        },
                        onAction = onClearFilters,
                    )
                } else {
                    TrendSection(workspace)
                    CategorySection(workspace)
                    if (workspace.valueTotals.isNotEmpty()) {
                        GeoDivider()
                        ValueTotalsSection(workspace)
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardLoading() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = GeoSpace.S16, vertical = GeoSpace.S12),
        verticalArrangement = Arrangement.spacedBy(GeoSpace.S16),
    ) {
        GeoLoadingRow(message = stringResource(R.string.loading_workspace))
        GeoLoadingBlock(Modifier.fillMaxWidth(0.62f).height(18.dp))
        Column(verticalArrangement = Arrangement.spacedBy(GeoSpace.S8)) {
            repeat(2) {
                Row(horizontalArrangement = Arrangement.spacedBy(GeoSpace.S8)) {
                    repeat(2) {
                        GeoLoadingBlock(Modifier.weight(1f).height(82.dp))
                    }
                }
            }
        }
        GeoLoadingBlock(Modifier.fillMaxWidth().height(200.dp))
        GeoLoadingBlock(Modifier.fillMaxWidth(0.42f).height(18.dp))
        Column(verticalArrangement = Arrangement.spacedBy(GeoSpace.S12)) {
            repeat(4) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(GeoSpace.S8),
                ) {
                    GeoLoadingBlock(Modifier.width(88.dp).height(12.dp))
                    GeoLoadingBlock(Modifier.weight(1f).height(8.dp))
                    GeoLoadingBlock(Modifier.width(32.dp).height(12.dp))
                }
            }
        }
    }
}

@Composable
private fun WorkspaceSkeleton() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = GeoSpace.S4),
        verticalArrangement = Arrangement.spacedBy(GeoSpace.S16),
    ) {
        GeoLoadingRow(message = stringResource(R.string.loading_workspace))
        Column(verticalArrangement = Arrangement.spacedBy(GeoSpace.S8)) {
            repeat(2) {
                Row(horizontalArrangement = Arrangement.spacedBy(GeoSpace.S8)) {
                    repeat(2) {
                        GeoLoadingBlock(Modifier.weight(1f).height(82.dp))
                    }
                }
            }
        }
        GeoLoadingBlock(Modifier.fillMaxWidth().height(200.dp))
    }
}

@Composable
private fun KpiGrid(workspace: WorkspaceSnapshot) {
    val summary = workspace.summary
    val fontScale = LocalDensity.current.fontScale
    val metrics = listOf(
        Triple(stringResource(R.string.activities), Formatters.count(summary.activityCount), summary.comparison),
        Triple(stringResource(R.string.active_assets), Formatters.count(summary.activeAssetCount), null),
        Triple(stringResource(R.string.covered_regions), Formatters.count(summary.regionCount), null),
        Triple(stringResource(R.string.relationships), Formatters.count(summary.relationshipCount), null),
    )
    if (fontScale >= 1.6f) {
        Column(verticalArrangement = Arrangement.spacedBy(GeoSpace.S8)) {
            metrics.forEachIndexed { index, (label, value, comparison) ->
                MetricCard(
                    label = label,
                    value = value,
                    comparison = comparison,
                    primary = index == 0,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(GeoSpace.S8)) {
            metrics.chunked(2).forEachIndexed { rowIndex, rowMetrics ->
                Row(
                    modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(GeoSpace.S8),
                ) {
                    rowMetrics.forEachIndexed { columnIndex, (label, value, comparison) ->
                        MetricCard(
                            label = label,
                            value = value,
                            comparison = comparison,
                            primary = rowIndex == 0 && columnIndex == 0,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    comparison: Comparison? = null,
) {
    val shape = RoundedCornerShape(GeoRadius.R4)
    Column(
        modifier = modifier
            .background(if (primary) GeoLight.SurfaceSubtle else GeoLight.SurfacePanel, shape)
            .border(GeoDimens.Hairline, GeoLight.Divider, shape)
            .padding(GeoDimens.CardPadding),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = GeoLight.TextSecondary,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.displaySmall,
            modifier = Modifier.padding(top = GeoSpace.S4),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (comparison != null) {
            val text = if (comparison.percentChange != null) {
                stringResource(R.string.comparison_percent, Formatters.signedPercent(comparison.percentChange))
            } else {
                stringResource(R.string.comparison_absolute, Formatters.signed(comparison.absoluteChange))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = GeoLight.TextSecondary,
                modifier = Modifier.padding(top = GeoSpace.S4),
            )
        }
    }
}

@Composable
private fun TrendSection(workspace: WorkspaceSnapshot) {
    val peak = workspace.trend.maxByOrNull { it.count }
    Column(Modifier.fillMaxWidth()) {
        GeoSectionHeader(
            title = stringResource(R.string.activity_trend),
            supporting = stringResource(R.string.activity_trend_supporting),
        )
        if (peak != null) {
            Text(
                text = stringResource(
                    R.string.peak_day,
                    Formatters.count(peak.count),
                    Formatters.fullDay(peak.date),
                ),
                style = MaterialTheme.typography.labelMedium,
                color = GeoLight.TextSecondary,
                modifier = Modifier.padding(top = GeoSpace.S4),
            )
        }
        if (workspace.trend.isEmpty() || workspace.summary.activityCount == 0) {
            Text(
                text = stringResource(R.string.no_activities_chart),
                style = MaterialTheme.typography.bodyMedium,
                color = GeoLight.TextSecondary,
                modifier = Modifier.padding(top = GeoSpace.S12),
            )
        } else {
            TrendChart(
                trend = workspace.trend,
                modifier = Modifier.fillMaxWidth().padding(top = GeoSpace.S8),
            )
        }
    }
}

@Composable
private fun TrendChart(trend: List<TrendBucket>, modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    val fontScale = density.fontScale
    val windowHeightDp = with(density) {
        LocalWindowInfo.current.containerSize.height.toDp()
    }
    val baseHeight = when {
        windowHeightDp < 700.dp -> 132.dp
        windowHeightDp >= 860.dp -> 164.dp
        else -> 152.dp
    }
    val chartHeight = baseHeight + ((fontScale - 1f).coerceAtLeast(0f) * 28f).dp
    val maxCount = trend.maxOf { it.count }.coerceAtLeast(1)
    val total = trend.sumOf { it.count }
    val peak = trend.maxByOrNull { it.count } ?: trend.first()
    val peakIndex = trend.indexOf(peak)
    val intervals = if (fontScale >= 1.6f) 3 else 4
    val step = niceStep(maxCount / intervals.toDouble())
    val axisMax = maxOf(step, ((maxCount + step - 1) / step) * step)
    val tickValues = (0..(axisMax / step)).map { axisMax - it * step }
    val description = stringResource(
        R.string.trend_chart_description,
        Formatters.count(trend.size),
        Formatters.count(total),
        Formatters.count(peak.count),
        Formatters.fullDay(peak.date),
    )
    val labelStyle = MaterialTheme.typography.labelMedium.copy(color = GeoLight.TextSecondary)
    val textMeasurer = rememberTextMeasurer()

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(chartHeight)
            .semantics { contentDescription = description },
    ) {
        val yLayouts = tickValues.map { value ->
            textMeasurer.measure(text = Formatters.count(value), style = labelStyle)
        }
        val xLabelIndexes = when {
            trend.size <= 1 -> listOf(0)
            trend.size == 2 -> listOf(0, 1)
            else -> listOf(0, (trend.size - 1) / 2, trend.lastIndex).distinct()
        }
        val xLayouts = xLabelIndexes.map { index ->
            textMeasurer.measure(text = Formatters.shortDay(trend[index].date), style = labelStyle)
        }
        val maxYWidth = yLayouts.maxOf { it.size.width }.toFloat()
        val maxYHeight = yLayouts.maxOf { it.size.height }.toFloat()
        val maxXHeight = xLayouts.maxOf { it.size.height }.toFloat()
        val plotLeft = maxYWidth + 10.dp.toPx()
        val plotRight = size.width
        val plotTop = maxYHeight / 2f + 3.dp.toPx()
        val plotBottom = size.height - maxXHeight - 6.dp.toPx()
        val plotHeight = (plotBottom - plotTop).coerceAtLeast(1f)
        val plotWidth = (plotRight - plotLeft).coerceAtLeast(1f)

        tickValues.forEachIndexed { index, value ->
            val y = plotBottom - (value.toFloat() / axisMax) * plotHeight
            drawLine(
                color = if (value == 0) GeoLight.BorderControl else GeoLight.Divider,
                start = Offset(plotLeft, y),
                end = Offset(plotRight, y),
                strokeWidth = GeoChartDimens.GridLineWidth.toPx(),
            )
            val layout = yLayouts[index]
            drawText(
                textLayoutResult = layout,
                topLeft = Offset(
                    x = plotLeft - 8.dp.toPx() - layout.size.width,
                    y = y - layout.size.height / 2f,
                ),
            )
        }

        val points = trend.mapIndexed { index, bucket ->
            val x = if (trend.size == 1) {
                plotLeft + plotWidth / 2f
            } else {
                plotLeft + plotWidth * index / (trend.size - 1).toFloat()
            }
            val y = plotBottom - (bucket.count.toFloat() / axisMax) * plotHeight
            Offset(x, y)
        }

        if (trend.size == 1) {
            drawCircle(GeoLight.VizInk, GeoChartDimens.PointRadius.toPx() * 1.4f, points.first())
        } else {
            val path = Path().apply {
                moveTo(points.first().x, points.first().y)
                points.drop(1).forEach { lineTo(it.x, it.y) }
            }
            drawPath(
                path = path,
                color = GeoLight.VizInk,
                style = Stroke(
                    width = GeoChartDimens.LineWidth.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                ),
            )
            if (trend.size <= 14) {
                points.forEach { point ->
                    drawCircle(GeoLight.VizInk, GeoChartDimens.PointRadius.toPx(), point)
                }
            }
        }
        if (peakIndex in points.indices) {
            val peakPoint = points[peakIndex]
            drawCircle(
                color = GeoLight.SurfaceCanvas,
                radius = GeoChartDimens.PeakHaloRadius.toPx(),
                center = peakPoint,
            )
            drawCircle(
                color = GeoLight.VizInk,
                radius = GeoChartDimens.PeakRadius.toPx(),
                center = peakPoint,
            )
        }

        xLabelIndexes.forEachIndexed { position, index ->
            val layout = xLayouts[position]
            val pointX = points[index].x
            val left = when (index) {
                0 -> plotLeft
                trend.lastIndex -> plotRight - layout.size.width
                else -> pointX - layout.size.width / 2f
            }
            drawText(
                textLayoutResult = layout,
                topLeft = Offset(left, plotBottom + 6.dp.toPx()),
            )
        }
    }
}

private fun niceStep(raw: Double): Int {
    if (raw <= 1.0) return 1
    var magnitude = 1.0
    while (magnitude * 10.0 <= raw) magnitude *= 10.0
    val normalized = raw / magnitude
    val nice = when {
        normalized <= 1.0 -> 1.0
        normalized <= 2.0 -> 2.0
        normalized <= 5.0 -> 5.0
        else -> 10.0
    }
    return (nice * magnitude).toInt().coerceAtLeast(1)
}

@Composable
private fun CategorySection(workspace: WorkspaceSnapshot) {
    Column(Modifier.fillMaxWidth()) {
        GeoSectionHeader(
            title = stringResource(R.string.activity_by_category),
            supporting = stringResource(R.string.activity_count_supporting),
        )
        if (workspace.categories.isEmpty()) {
            Text(
                text = stringResource(R.string.no_activities_chart),
                style = MaterialTheme.typography.bodyMedium,
                color = GeoLight.TextSecondary,
                modifier = Modifier.padding(top = GeoSpace.S12),
            )
        } else {
            CategoryBars(workspace.categories, Modifier.padding(top = GeoSpace.S12))
        }
    }
}

@Composable
private fun CategoryBars(categories: List<GroupCount>, modifier: Modifier = Modifier) {
    val fontScale = LocalDensity.current.fontScale
    val maxCount = categories.maxOf { it.count }.coerceAtLeast(1)
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(GeoSpace.S12)) {
        categories.forEach { group ->
            val label = Formatters.categoryLabel(group.key)
            val count = Formatters.count(group.count)
            val description = stringResource(R.string.category_description, label, count)
            val fraction = group.count.toFloat() / maxCount
            if (fontScale >= 1.6f) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics(mergeDescendants = true) { contentDescription = description },
                    verticalArrangement = Arrangement.spacedBy(GeoSpace.S4),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(GeoSpace.S8))
                        Text(
                            text = count,
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.End,
                            maxLines = 1,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(GeoChartDimens.CategoryBarHeight),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction)
                                .fillMaxHeight()
                                .background(GeoLight.VizSupport, RoundedCornerShape(GeoRadius.R0)),
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 28.dp)
                        .semantics(mergeDescendants = true) { contentDescription = description },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 2,
                        modifier = Modifier.weight(0.40f),
                    )
                    Spacer(Modifier.width(GeoSpace.S8))
                    Box(
                        modifier = Modifier
                            .weight(0.42f)
                            .height(GeoChartDimens.CategoryBarHeight),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction)
                                .fillMaxHeight()
                                .background(GeoLight.VizSupport, RoundedCornerShape(GeoRadius.R0)),
                        )
                    }
                    Spacer(Modifier.width(GeoSpace.S8))
                    Text(
                        text = count,
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.End,
                        maxLines = 1,
                        modifier = Modifier.width(44.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ValueTotalsSection(workspace: WorkspaceSnapshot) {
    Column(Modifier.fillMaxWidth()) {
        GeoSectionHeader(title = stringResource(R.string.value_totals))
        Column(modifier = Modifier.padding(top = GeoSpace.S4)) {
            workspace.valueTotals.forEachIndexed { index, total ->
                if (index > 0) GeoDivider()
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = GeoSpace.S8),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = Formatters.categoryLabel(total.unit),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(GeoSpace.S8))
                    Text(
                        text = total.total?.let(Formatters::value) ?: "–",
                        style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
