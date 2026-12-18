package com.geoops.app.feature.filters

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.geoops.app.R
import com.geoops.app.core.common.Formatters
import com.geoops.app.core.designsystem.component.GeoDivider
import com.geoops.app.core.designsystem.component.GeoPrimaryButton
import com.geoops.app.core.designsystem.component.GeoSheetDragHandle
import com.geoops.app.core.designsystem.component.GeoSheetHeader
import com.geoops.app.core.designsystem.component.GeoTextButton
import com.geoops.app.core.designsystem.component.geoTextFieldColors
import com.geoops.app.core.designsystem.theme.GeoDimens
import com.geoops.app.core.designsystem.theme.GeoIcons
import com.geoops.app.core.designsystem.theme.GeoLight
import com.geoops.app.core.designsystem.theme.GeoRadius
import com.geoops.app.core.designsystem.theme.GeoSpace
import com.geoops.app.domain.model.DatasetInfo
import com.geoops.app.domain.model.Filter
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FilterSheet(
    dataset: DatasetInfo,
    currentFilter: Filter,
    onDismiss: () -> Unit,
    onApply: (Filter) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var fromText by rememberSaveable(dataset.revision) {
        mutableStateOf((currentFilter.startInclusive ?: dataset.firstDate)?.toString().orEmpty())
    }
    var throughText by rememberSaveable(dataset.revision) {
        mutableStateOf((currentFilter.endExclusive?.minusDays(1) ?: dataset.lastDate)?.toString().orEmpty())
    }
    var category by rememberSaveable(dataset.revision) {
        mutableStateOf(currentFilter.categories.firstOrNull().orEmpty())
    }
    var region by rememberSaveable(dataset.revision) {
        mutableStateOf(currentFilter.regionCodes.firstOrNull().orEmpty())
    }
    var pickerTarget by remember { mutableStateOf<String?>(null) }
    var dateError by remember { mutableStateOf<String?>(null) }

    val allCategoriesLabel = stringResource(R.string.all_categories)
    val allRegionsLabel = stringResource(R.string.all_regions)
    val categories = remember(dataset.categories, allCategoriesLabel) {
        listOf("" to allCategoriesLabel) + dataset.categories.map { it to Formatters.categoryLabel(it) }
    }
    val regions = remember(dataset.regionNames, allRegionsLabel) {
        listOf("" to allRegionsLabel) + dataset.regionNames.entries
            .sortedBy { it.value.lowercase() }
            .map { it.key to it.value }
    }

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
                .imePadding()
                .navigationBarsPadding(),
        ) {
            GeoSheetHeader(
                title = stringResource(R.string.filters),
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
                verticalArrangement = Arrangement.spacedBy(GeoSpace.S16),
            ) {
                DateRangeSection(
                    fromText = fromText,
                    throughText = throughText,
                    onFromClick = { pickerTarget = "from" },
                    onThroughClick = { pickerTarget = "through" },
                )
                ChoiceField(
                    label = stringResource(R.string.filter_category_label),
                    value = category,
                    options = categories,
                    onSelect = { category = it },
                )
                ChoiceField(
                    label = stringResource(R.string.filter_region_label),
                    value = region,
                    options = regions,
                    onSelect = { region = it },
                )
                dateError?.let { error ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { liveRegion = LiveRegionMode.Assertive },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(GeoSpace.S8),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ErrorOutline,
                            contentDescription = null,
                            tint = GeoLight.TextPrimary,
                            modifier = Modifier.size(GeoIcons.Medium),
                        )
                        Text(
                            text = error,
                            style = MaterialTheme.typography.bodyMedium,
                            color = GeoLight.TextPrimary,
                        )
                    }
                }
            }
            GeoDivider()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = GeoSpace.S16, vertical = GeoSpace.S8),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(GeoSpace.S8),
            ) {
                val dateErrorMessage = stringResource(R.string.date_error)
                GeoTextButton(
                    text = stringResource(R.string.reset_filters),
                    onClick = { onApply(Filter.All) },
                    modifier = Modifier.weight(1f),
                )
                GeoPrimaryButton(
                    text = stringResource(R.string.apply_filters),
                    onClick = {
                        val from = fromText.takeIf { it.isNotBlank() }?.let(LocalDate::parse)
                        val through = throughText.takeIf { it.isNotBlank() }?.let(LocalDate::parse)
                        if (from != null && through != null && through.isBefore(from)) {
                            dateError = dateErrorMessage
                        } else {
                            dateError = null
                            onApply(
                                Filter(
                                    startInclusive = from,
                                    endExclusive = through?.plusDays(1),
                                    categories = category.takeIf { it.isNotBlank() }?.let(::listOf).orEmpty(),
                                    regionCodes = region.takeIf { it.isNotBlank() }?.let(::listOf).orEmpty(),
                                ),
                            )
                        }
                    },
                    modifier = Modifier.weight(1f),
                    fillWidth = true,
                )
            }
        }
    }

    if (pickerTarget != null) {
        val initialDate = when (pickerTarget) {
            "from" -> fromText.takeIf { it.isNotBlank() }?.let(LocalDate::parse)
            else -> throughText.takeIf { it.isNotBlank() }?.let(LocalDate::parse)
        }
        GeoDatePickerDialog(
            initialDate = initialDate,
            onDismiss = { pickerTarget = null },
            onSelect = { selected ->
                if (pickerTarget == "from") fromText = selected.toString() else throughText = selected.toString()
                dateError = null
                pickerTarget = null
            },
        )
    }
}

@Composable
private fun DateRangeSection(
    fromText: String,
    throughText: String,
    onFromClick: () -> Unit,
    onThroughClick: () -> Unit,
) {
    val fontScale = LocalDensity.current.fontScale
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.date_range),
            style = MaterialTheme.typography.titleSmall,
            color = GeoLight.TextPrimary,
        )
        BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(top = GeoSpace.S8)) {
            val sideBySide = maxWidth >= 360.dp && fontScale <= 1.15f
            if (sideBySide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(GeoSpace.S12),
                ) {
                    DateField(
                        label = stringResource(R.string.from),
                        value = fromText,
                        onClick = onFromClick,
                        modifier = Modifier.weight(1f),
                    )
                    DateField(
                        label = stringResource(R.string.through),
                        value = throughText,
                        onClick = onThroughClick,
                        modifier = Modifier.weight(1f),
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(GeoSpace.S12)) {
                    DateField(
                        label = stringResource(R.string.from),
                        value = fromText,
                        onClick = onFromClick,
                    )
                    DateField(
                        label = stringResource(R.string.through),
                        value = throughText,
                        onClick = onThroughClick,
                    )
                }
            }
        }
    }
}

@Composable
internal fun DateField(
    label: String,
    value: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val display = value.takeIf { it.isNotBlank() }?.let { LocalDate.parse(it) }?.let(Formatters::fullDay)
        ?: stringResource(R.string.choose_date)
    val shape = RoundedCornerShape(GeoRadius.R4)
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = GeoLight.TextSecondary,
            modifier = Modifier.padding(bottom = GeoSpace.S4),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = GeoDimens.TouchTarget)
                .clip(shape)
                .background(GeoLight.SurfacePanel)
                .border(GeoDimens.Hairline, GeoLight.BorderControl, shape)
                .clickable(role = Role.Button, onClick = onClick)
                .padding(horizontal = GeoSpace.S12, vertical = GeoSpace.S8),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(GeoSpace.S8),
        ) {
            Icon(
                imageVector = Icons.Outlined.CalendarMonth,
                contentDescription = null,
                tint = GeoLight.TextSecondary,
                modifier = Modifier.size(GeoIcons.Small),
            )
            Text(
                text = display,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ChoiceField(
    label: String,
    value: String,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val selectedLabel = options.firstOrNull { it.first == value }?.second ?: options.first().second
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = GeoLight.TextPrimary,
            modifier = Modifier.padding(bottom = GeoSpace.S8),
        )
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = !expanded },
        ) {
            OutlinedTextField(
                value = selectedLabel,
                onValueChange = {},
                readOnly = true,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium,
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                colors = geoTextFieldColors(),
                shape = RoundedCornerShape(GeoRadius.R4),
                modifier = Modifier
                    .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
            )
            ExposedDropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                containerColor = GeoLight.SurfacePanel,
            ) {
                options.forEach { (optionValue, optionLabel) ->
                    DropdownMenuItem(
                        text = { Text(optionLabel, style = MaterialTheme.typography.bodyMedium) },
                        onClick = {
                            onSelect(optionValue)
                            expanded = false
                        },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun GeoDatePickerDialog(
    initialDate: LocalDate?,
    onDismiss: () -> Unit,
    onSelect: (LocalDate) -> Unit,
) {
    val initialMillis = initialDate
        ?.atStartOfDay(ZoneOffset.UTC)
        ?.toInstant()
        ?.toEpochMilli()
    val state = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = state.selectedDateMillis
                    if (millis != null) {
                        onSelect(Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate())
                    } else {
                        onDismiss()
                    }
                },
            ) { Text(stringResource(R.string.apply_date)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    ) {
        DatePicker(
            state = state,
            title = {
                Text(
                    text = stringResource(R.string.select_date),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = GeoSpace.S24, top = GeoSpace.S16),
                )
            },
        )
    }
}
