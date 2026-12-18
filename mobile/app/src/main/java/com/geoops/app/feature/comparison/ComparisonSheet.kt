package com.geoops.app.feature.comparison

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Remove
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.geoops.app.R
import com.geoops.app.core.common.Formatters
import com.geoops.app.core.designsystem.component.GeoDivider
import com.geoops.app.core.designsystem.component.GeoOutlinedButton
import com.geoops.app.core.designsystem.component.GeoPrimaryButton
import com.geoops.app.core.designsystem.component.GeoSheetDragHandle
import com.geoops.app.core.designsystem.component.GeoSheetHeader
import com.geoops.app.core.designsystem.theme.GeoDimens
import com.geoops.app.core.designsystem.theme.GeoIcons
import com.geoops.app.core.designsystem.theme.GeoLight
import com.geoops.app.core.designsystem.theme.GeoRadius
import com.geoops.app.core.designsystem.theme.GeoSpace
import com.geoops.app.domain.model.ComparisonCategoryRow
import com.geoops.app.domain.model.ComparisonChange
import com.geoops.app.domain.model.ComparisonDateRange
import com.geoops.app.domain.model.ComparisonEngine
import com.geoops.app.domain.model.ComparisonMetric
import com.geoops.app.domain.model.ComparisonMode
import com.geoops.app.domain.model.ComparisonSelectionState
import com.geoops.app.domain.model.ComparisonSnapshot
import com.geoops.app.domain.model.ComparisonUnitRow
import com.geoops.app.domain.model.DatasetInfo
import com.geoops.app.domain.model.Filter
import com.geoops.app.feature.filters.ChoiceField
import com.geoops.app.feature.filters.DateField
import com.geoops.app.feature.filters.GeoDatePickerDialog
import java.time.LocalDate
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComparisonSheet(
    dataset: DatasetInfo,
    appliedFilter: Filter,
    state: ComparisonUiState,
    onCompare: (Filter, Filter) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selection by remember(dataset.revision, appliedFilter) {
        mutableStateOf(ComparisonEngine.defaultSelection(dataset, appliedFilter))
    }
    var pickerTarget by remember { mutableStateOf<String?>(null) }
    var formError by remember { mutableStateOf<String?>(null) }
    var submittedKey by remember { mutableStateOf<String?>(null) }
    val currentFilters = ComparisonEngine.buildFilters(selection, appliedFilter)
    val currentKey = "${selection.mode}:${currentFilters.first}:${currentFilters.second}"
    val regions = remember(dataset.regionNames) {
        dataset.regionNames.entries
            .sortedBy { it.value.lowercase() }
            .map { it.key to it.value }
            .let { listOf("" to "All regions") + it }
    }
    val mode = selection.mode
    val changeSelection = { next: ComparisonSelectionState ->
        selection = next
        submittedKey = null
        formError = null
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = GeoRadius.R8, topEnd = GeoRadius.R8),
        containerColor = GeoLight.SurfacePanel,
        scrimColor = GeoLight.TextPrimary.copy(alpha = 0.32f),
        dragHandle = { GeoSheetDragHandle() },
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().testTag("comparison_sheet")) {
            GeoSheetHeader(
                title = stringResource(R.string.compare_title),
                onClose = onDismiss,
                closeContentDescription = stringResource(R.string.close_filters),
                modifier = Modifier.padding(horizontal = GeoSpace.S16),
            )
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = GeoSpace.S16)
                    .padding(top = GeoSpace.S8, bottom = GeoSpace.S16),
                verticalArrangement = Arrangement.spacedBy(GeoSpace.S12),
            ) {
                Text(
                    text = stringResource(R.string.compare_prompt),
                    style = MaterialTheme.typography.bodySmall,
                    color = GeoLight.TextSecondary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(GeoSpace.S8)) {
                    val selected = mode == ComparisonMode.Periods
                    if (selected) {
                        GeoPrimaryButton(
                            text = stringResource(R.string.compare_periods),
                            onClick = { changeSelection(selection.copy(mode = ComparisonMode.Periods)) },
                            modifier = Modifier.weight(1f),
                            fillWidth = true,
                        )
                    } else {
                        GeoOutlinedButton(
                            text = stringResource(R.string.compare_periods),
                            onClick = { changeSelection(selection.copy(mode = ComparisonMode.Periods)) },
                            modifier = Modifier.weight(1f),
                            fillWidth = true,
                        )
                    }
                    if (mode == ComparisonMode.Regions) {
                        GeoPrimaryButton(
                            text = stringResource(R.string.compare_regions),
                            onClick = { changeSelection(selection.copy(mode = ComparisonMode.Regions)) },
                            modifier = Modifier.weight(1f),
                            fillWidth = true,
                        )
                    } else {
                        GeoOutlinedButton(
                            text = stringResource(R.string.compare_regions),
                            onClick = { changeSelection(selection.copy(mode = ComparisonMode.Regions)) },
                            modifier = Modifier.weight(1f),
                            fillWidth = true,
                        )
                    }
                }
                if (mode == ComparisonMode.Periods) {
                    PeriodCohortFields(
                        title = stringResource(R.string.compare_cohort_a),
                        range = selection.primary,
                        onFieldClick = { field -> pickerTarget = "primary-$field" },
                    )
                    PeriodCohortFields(
                        title = stringResource(R.string.compare_cohort_b),
                        range = selection.secondary,
                        onFieldClick = { field -> pickerTarget = "secondary-$field" },
                    )
                } else {
                    Text(
                        text = stringResource(R.string.compare_cohort_a),
                        style = MaterialTheme.typography.titleSmall,
                        color = GeoLight.TextPrimary,
                    )
                    ChoiceField(
                        label = stringResource(R.string.compare_cohort_a_region),
                        value = selection.primaryRegion,
                        options = regions,
                        onSelect = { changeSelection(selection.copy(primaryRegion = it)) },
                    )
                    Text(
                        text = stringResource(R.string.compare_cohort_b),
                        style = MaterialTheme.typography.titleSmall,
                        color = GeoLight.TextPrimary,
                    )
                    ChoiceField(
                        label = stringResource(R.string.compare_cohort_b_region),
                        value = selection.secondaryRegion,
                        options = regions,
                        onSelect = { changeSelection(selection.copy(secondaryRegion = it)) },
                    )
                }
                if (formError != null) {
                    Text(
                        text = formError.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = GeoLight.TextPrimary,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive },
                    )
                }
                state.error?.let { error ->
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodyMedium,
                        color = GeoLight.TextPrimary,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Assertive },
                    )
                }
                if (state.loading) {
                    Text(
                        text = stringResource(R.string.compare_loading),
                        style = MaterialTheme.typography.bodyMedium,
                        color = GeoLight.TextSecondary,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    )
                } else if (state.result != null && submittedKey == currentKey) {
                    ComparisonResults(
                        result = state.result,
                        dataset = dataset,
                        selection = selection,
                    )
                } else if (submittedKey != currentKey) {
                    Text(
                        text = stringResource(R.string.compare_no_results),
                        style = MaterialTheme.typography.bodySmall,
                        color = GeoLight.TextSecondary,
                    )
                }
            }
            GeoDivider()
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = GeoSpace.S16, vertical = GeoSpace.S8),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GeoPrimaryButton(
                    text = if (state.loading) {
                        stringResource(R.string.compare_loading)
                    } else {
                        stringResource(R.string.compare_action)
                    },
                    onClick = {
                        val validation = ComparisonEngine.validateSelection(selection, mode)
                        if (validation != null) {
                            formError = validation
                        } else {
                            formError = null
                            submittedKey = currentKey
                            onCompare(currentFilters.first, currentFilters.second)
                        }
                    },
                    enabled = !state.loading,
                    modifier = Modifier.fillMaxWidth(),
                    fillWidth = true,
                )
            }
        }
    }

    if (pickerTarget != null) {
        val initial = when (pickerTarget) {
            "primary-from" -> selection.primary.from
            "primary-through" -> selection.primary.through
            "secondary-from" -> selection.secondary.from
            else -> selection.secondary.through
        }
        GeoDatePickerDialog(
            initialDate = initial,
            onDismiss = { pickerTarget = null },
            onSelect = { selected ->
                val next = when (pickerTarget) {
                    "primary-from" -> selection.copy(primary = selection.primary.copy(from = selected))
                    "primary-through" -> selection.copy(primary = selection.primary.copy(through = selected))
                    "secondary-from" -> selection.copy(secondary = selection.secondary.copy(from = selected))
                    else -> selection.copy(secondary = selection.secondary.copy(through = selected))
                }
                changeSelection(next)
                pickerTarget = null
            },
        )
    }
}

@Composable
private fun PeriodCohortFields(
    title: String,
    range: ComparisonDateRange,
    onFieldClick: (String) -> Unit,
) {
    val fontScale = LocalDensity.current.fontScale
    Column(verticalArrangement = Arrangement.spacedBy(GeoSpace.S4)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = GeoLight.TextPrimary,
            modifier = Modifier.semantics { heading() },
        )
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val sideBySide = maxWidth >= 360.dp && fontScale <= 1.15f
            if (sideBySide) {
                Row(horizontalArrangement = Arrangement.spacedBy(GeoSpace.S8)) {
                    DateField(
                        label = stringResource(R.string.from),
                        value = range.from?.toString().orEmpty(),
                        onClick = { onFieldClick("from") },
                        modifier = Modifier.weight(1f),
                    )
                    DateField(
                        label = stringResource(R.string.through),
                        value = range.through?.toString().orEmpty(),
                        onClick = { onFieldClick("through") },
                        modifier = Modifier.weight(1f),
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(GeoSpace.S8)) {
                    DateField(
                        label = stringResource(R.string.from),
                        value = range.from?.toString().orEmpty(),
                        onClick = { onFieldClick("from") },
                    )
                    DateField(
                        label = stringResource(R.string.through),
                        value = range.through?.toString().orEmpty(),
                        onClick = { onFieldClick("through") },
                    )
                }
            }
        }
    }
}

@Composable
private fun ComparisonResults(
    result: ComparisonSnapshot,
    dataset: DatasetInfo,
    selection: ComparisonSelectionState,
) {
    val fontScale = LocalDensity.current.fontScale
    val primaryLabel = cohortLabel(selection.primary, selection.mode, selection.primaryRegion, dataset)
    val secondaryLabel = cohortLabel(selection.secondary, selection.mode, selection.secondaryRegion, dataset)
    val primaryMetric = result.metrics.first { it.kind.key == "activities" }
    val primaryActivities = primaryMetric.primary
    val secondaryActivities = primaryMetric.secondary
    val primaryAssets = result.metrics.first { it.kind.key == "activeAssets" }.primary
    val secondaryAssets = result.metrics.first { it.kind.key == "activeAssets" }.secondary
    Column(
        modifier = Modifier.fillMaxWidth().testTag("comparison_results"),
        verticalArrangement = Arrangement.spacedBy(GeoSpace.S12),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val sideBySide = maxWidth >= 340.dp && fontScale <= 1.4f
            val first: @Composable () -> Unit = {
                CohortCard(
                    title = stringResource(R.string.compare_cohort_a),
                    detail = primaryLabel,
                    activityCount = primaryActivities,
                    activeAssetCount = primaryAssets,
                )
            }
            val second: @Composable () -> Unit = {
                CohortCard(
                    title = stringResource(R.string.compare_cohort_b),
                    detail = secondaryLabel,
                    activityCount = secondaryActivities,
                    activeAssetCount = secondaryAssets,
                )
            }
            if (sideBySide) {
                Row(horizontalArrangement = Arrangement.spacedBy(GeoSpace.S8)) {
                    Column(modifier = Modifier.weight(1f)) { first() }
                    Column(modifier = Modifier.weight(1f)) { second() }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(GeoSpace.S8)) {
                    first()
                    second()
                }
            }
        }
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val twoColumns = maxWidth >= 320.dp && fontScale <= 1.45f
            if (twoColumns) {
                Column(verticalArrangement = Arrangement.spacedBy(GeoSpace.S8)) {
                    result.metrics.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(GeoSpace.S8)) {
                            pair.forEach { metric ->
                                MetricCard(metric, Modifier.weight(1f))
                            }
                        }
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(GeoSpace.S8)) {
                    result.metrics.forEach { metric -> MetricCard(metric) }
                }
            }
        }
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(GeoSpace.S4),
        ) {
            Text(
                text = stringResource(R.string.compare_daily_title),
                style = MaterialTheme.typography.titleSmall,
                color = GeoLight.TextPrimary,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = stringResource(R.string.compare_daily_description),
                style = MaterialTheme.typography.bodySmall,
                color = GeoLight.TextSecondary,
            )
            ComparisonTrendChart(
                result = result,
                primaryDescription = primaryLabel,
                secondaryDescription = secondaryLabel,
                modifier = Modifier.fillMaxWidth().height(188.dp),
            )
        }
        ComparisonRowSection(
            title = stringResource(R.string.compare_categories_title),
            rows = result.categories.map { row ->
                ComparisonRow(
                    label = categoryLabel(row),
                    primary = row.primary,
                    secondary = row.secondary,
                    change = row.change,
                )
            },
        )
        ComparisonRowSection(
            title = stringResource(R.string.compare_units_title),
            rows = result.units.map { unit ->
                val change = unit.change
                ComparisonRow(
                    label = unit.unit,
                    primaryText = unit.primary?.let(Formatters::value) ?: stringResource(R.string.compare_no_data),
                    secondaryText = unit.secondary?.let(Formatters::value) ?: stringResource(R.string.compare_no_data),
                    changeText = if (change == null) stringResource(R.string.compare_not_comparable) else changeText(change),
                    change = change,
                )
            },
        )
    }
}

private fun categoryLabel(row: ComparisonCategoryRow): String = row.key.replace('-', ' ').replaceFirstChar { it.uppercase() }

@Composable
private fun cohortLabel(
    range: ComparisonDateRange,
    mode: ComparisonMode,
    region: String,
    dataset: DatasetInfo,
): String = when (mode) {
    ComparisonMode.Periods -> if (range.from != null && range.through != null) {
        stringResource(R.string.compare_period_range, Formatters.fullDay(range.from), Formatters.fullDay(range.through))
    } else {
        stringResource(R.string.all_dates)
    }
    ComparisonMode.Regions -> if (region.isBlank()) {
        stringResource(R.string.compare_all_regions)
    } else {
        dataset.regionNames[region] ?: region
    }
}

@Composable
private fun CohortCard(title: String, detail: String, activityCount: Int, activeAssetCount: Int) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .border(GeoDimens.Hairline, GeoLight.Divider, RoundedCornerShape(GeoRadius.R4))
            .background(GeoLight.SurfaceSubtle, RoundedCornerShape(GeoRadius.R4))
            .padding(GeoSpace.S12),
        verticalArrangement = Arrangement.spacedBy(GeoSpace.S4),
    ) {
        Text(text = title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = GeoLight.TextSecondary)
        Text(text = detail, style = MaterialTheme.typography.bodySmall, color = GeoLight.TextSecondary)
        Text(
            text = stringResource(R.string.compare_activity_count, Formatters.count(activityCount), Formatters.count(activeAssetCount)),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = GeoLight.TextPrimary,
        )
        if (activityCount == 0) {
            Text(
                text = stringResource(R.string.compare_empty_cohort),
                style = MaterialTheme.typography.bodySmall,
                color = GeoLight.TextSecondary,
            )
        }
    }
}

@Composable
private fun MetricCard(metric: ComparisonMetric, modifier: Modifier = Modifier) {
    val change = metric.change
    val (label, icon) = changeLabel(change)
    Column(
        modifier = modifier
            .border(GeoDimens.Hairline, GeoLight.Divider, RoundedCornerShape(GeoRadius.R4))
            .padding(GeoSpace.S12),
        verticalArrangement = Arrangement.spacedBy(GeoSpace.S4),
    ) {
        Text(
            text = metric.kind.label,
            style = MaterialTheme.typography.labelMedium,
            color = GeoLight.TextSecondary,
            fontWeight = FontWeight.SemiBold,
        )
        Text(
            text = stringResource(
                R.string.compare_inline_values,
                Formatters.count(metric.primary),
                Formatters.count(metric.secondary),
            ),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = GeoLight.TextPrimary,
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(GeoSpace.S4)) {
            Icon(icon, contentDescription = null, tint = GeoLight.TextSecondary, modifier = Modifier.size(GeoIcons.Small))
            Text(
                text = "$label · ${formatChange(change)}",
                style = MaterialTheme.typography.labelMedium,
                color = GeoLight.TextSecondary,
            )
        }
    }
}

private fun formatChange(change: ComparisonChange): String {
    val absolute = if (change.absolute % 1.0 == 0.0) change.absolute.toLong().toString() else Formatters.value(change.absolute)
    val signedAbsolute = if (change.absolute > 0) "+$absolute" else absolute
    val percent = change.percentChange?.let {
        if (it == 0.0) "0.0%" else String.format(Locale.US, "%+.1f%%", it)
    } ?: "baseline 0"
    return "$signedAbsolute · $percent"
}

private fun changeText(change: ComparisonChange): String =
    "${change.direction} · ${formatChange(change)}"

@Composable
private fun changeLabel(change: ComparisonChange): Pair<String, androidx.compose.ui.graphics.vector.ImageVector> {
    val label = when {
        change.absolute > 0 -> stringResource(R.string.compare_change_higher)
        change.absolute < 0 -> stringResource(R.string.compare_change_lower)
        else -> stringResource(R.string.compare_change_unchanged)
    }
    val icon = when {
        change.absolute > 0 -> Icons.Outlined.ArrowUpward
        change.absolute < 0 -> Icons.Outlined.ArrowDownward
        else -> Icons.Outlined.Remove
    }
    return label to icon
}

private data class ComparisonRow(
    val label: String,
    val primary: Int = 0,
    val secondary: Int = 0,
    val primaryText: String = Formatters.count(primary),
    val secondaryText: String = Formatters.count(secondary),
    val changeText: String = "",
    val change: ComparisonChange? = null,
)

@Composable
private fun ComparisonRowSection(title: String, rows: List<ComparisonRow>) {
    if (rows.isEmpty()) return
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(GeoSpace.S4)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = GeoLight.TextPrimary,
            modifier = Modifier.semantics { heading() },
        )
        rows.forEachIndexed { index, row ->
            if (index > 0) GeoDivider()
            Column(modifier = Modifier.fillMaxWidth().padding(vertical = GeoSpace.S4)) {
                Text(
                    text = row.label,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = GeoLight.TextPrimary,
                )
                Text(
                    text = stringResource(
                        R.string.compare_inline_values,
                        row.primaryText,
                        row.secondaryText,
                    ) + if (row.changeText.isNotEmpty()) " · ${row.changeText}" else "",
                    style = MaterialTheme.typography.labelMedium,
                    color = GeoLight.TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun ComparisonTrendChart(
    result: ComparisonSnapshot,
    primaryDescription: String,
    secondaryDescription: String,
    modifier: Modifier = Modifier,
) {
    val trend = result.trend
    val maxCount = result.maxCount.coerceAtLeast(1)
    val niceMax = ((maxCount + 3) / 4) * 4
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer(cacheSize = 16)
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = GeoLight.TextSecondary, fontSize = 10.sp)
    val dashEffect = remember(density) {
        with(density) { PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 4.dp.toPx()), 0f) }
    }
    val description = stringResource(
        R.string.compare_daily_description,
    ) + " $primaryDescription; $secondaryDescription. Maximum count axis $niceMax."
    if (trend.isEmpty()) {
        Text(
            text = stringResource(R.string.compare_no_results),
            style = MaterialTheme.typography.bodySmall,
            color = GeoLight.TextSecondary,
        )
        return
    }
    Canvas(
        modifier = modifier
            .semantics { contentDescription = description }
            .testTag("comparison_trend_chart"),
    ) {
        val left = 42.dp.toPx()
        val right = 12.dp.toPx()
        val top = 8.dp.toPx()
        val bottom = 26.dp.toPx()
        val plotWidth = (size.width - left - right).coerceAtLeast(1f)
        val plotHeight = (size.height - top - bottom).coerceAtLeast(1f)
        fun xAt(index: Int): Float = if (trend.size <= 1) left + plotWidth / 2f else left + plotWidth * index / (trend.size - 1)
        fun yAt(value: Int): Float = top + plotHeight * (1f - value.toFloat() / niceMax)
        for (tick in 0..4) {
            val value = niceMax * tick / 4
            val y = yAt(value)
            drawLine(
                color = GeoLight.VizGrid,
                start = Offset(left, y),
                end = Offset(left + plotWidth, y),
                strokeWidth = 1.dp.toPx(),
            )
            val layout = textMeasurer.measure(value.toString(), style = labelStyle)
            drawText(layout, topLeft = Offset(left - layout.size.width - 6.dp.toPx(), y - layout.size.height / 2f))
        }
        val xLabelIndices = listOf(0, trend.size / 2, trend.size - 1).distinct()
        xLabelIndices.forEach { index ->
            val layout = textMeasurer.measure(Formatters.shortDay(trend[index].date), style = labelStyle)
            val rawX = xAt(index) - layout.size.width / 2f
            val x = rawX.coerceIn(left, (size.width - right - layout.size.width).coerceAtLeast(left))
            drawText(layout, topLeft = Offset(x, size.height - layout.size.height - 2.dp.toPx()))
        }
        fun drawSeries(primary: Boolean) {
            val path = Path()
            var hasPoint = false
            trend.forEachIndexed { index, point ->
                val value = if (primary) point.primary else point.secondary
                if (value == null) {
                    hasPoint = false
                    return@forEachIndexed
                }
                val x = xAt(index)
                val y = yAt(value)
                if (hasPoint) path.lineTo(x, y) else {
                    path.moveTo(x, y)
                    hasPoint = true
                }
            }
            val color = if (primary) GeoLight.VizInk else GeoLight.VizSupport
            drawPath(
                path = path,
                color = color,
                style = Stroke(
                    width = 2.dp.toPx(),
                    cap = StrokeCap.Butt,
                    pathEffect = if (primary) null else dashEffect,
                ),
            )
            val markerRadius = 3.dp.toPx()
            trend.forEachIndexed { index, point ->
                val value = (if (primary) point.primary else point.secondary) ?: return@forEachIndexed
                val center = Offset(xAt(index), yAt(value))
                if (primary) {
                    drawCircle(color = color, radius = markerRadius, center = center)
                    drawCircle(color = GeoLight.SurfacePanel, radius = markerRadius, center = center, style = Stroke(1.dp.toPx()))
                } else {
                    val diamond = Path().apply {
                        moveTo(center.x, center.y - markerRadius)
                        lineTo(center.x + markerRadius, center.y)
                        lineTo(center.x, center.y + markerRadius)
                        lineTo(center.x - markerRadius, center.y)
                        close()
                    }
                    drawPath(diamond, color = color)
                }
            }
        }
        drawSeries(false)
        drawSeries(true)
    }
}
