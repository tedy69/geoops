package com.geoops.app.feature.data

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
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
import com.geoops.app.core.designsystem.component.GeoLoadingState
import com.geoops.app.core.designsystem.component.GeoSearchField
import com.geoops.app.core.designsystem.component.GeoTopBar
import com.geoops.app.core.designsystem.theme.GeoDimens
import com.geoops.app.core.designsystem.theme.GeoIcons
import com.geoops.app.core.designsystem.theme.GeoLight
import com.geoops.app.core.designsystem.theme.GeoRadius
import com.geoops.app.core.designsystem.theme.GeoSpace
import com.geoops.app.domain.model.Activity
import com.geoops.app.domain.model.ActivityPage
import com.geoops.app.domain.model.Filter
import com.geoops.app.domain.model.SortColumn
import com.geoops.app.domain.model.SortDirection
import com.geoops.app.domain.model.TableSort
import com.geoops.app.feature.common.StatusBadge
import com.geoops.app.feature.filters.FilterToolbar
import com.geoops.app.feature.workspace.DatasetUiState
import com.geoops.app.feature.workspace.TableContentState
import com.geoops.app.feature.workspace.WorkspaceViewModel

@Composable
fun DataScreen(
    datasetState: DatasetUiState,
    filter: Filter,
    tableState: TableContentState,
    onOpenFilters: () -> Unit,
    onSearchChange: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    onClearSearch: () -> Unit,
    onSort: (SortColumn) -> Unit,
    onToggleSortDirection: () -> Unit,
    onPage: (Int) -> Unit,
    onRetry: () -> Unit,
    onOpenRecord: (Activity) -> Unit,
) {
    Column(Modifier.fillMaxSize().background(GeoLight.SurfaceCanvas)) {
        GeoTopBar(
            title = stringResource(R.string.data_title),
            modifier = Modifier.statusBarsPadding(),
        )
        when {
            datasetState.initializing && datasetState.dataset == null -> DataLoadingContent(
                message = stringResource(R.string.loading_workspace),
            )
            datasetState.initializationError != null -> Box(
                modifier = Modifier.fillMaxSize().padding(horizontal = GeoSpace.S16),
                contentAlignment = Alignment.Center,
            ) {
                GeoErrorState(
                    title = stringResource(R.string.workspace_unavailable),
                    message = datasetState.initializationError,
                    onRetry = onRetry,
                )
            }
            else -> {
                FilterToolbar(
                    filter = filter,
                    dataset = datasetState.dataset,
                    onOpenFilters = onOpenFilters,
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = GeoSpace.S16)
                        .padding(bottom = GeoSpace.S8),
                    verticalArrangement = Arrangement.spacedBy(GeoSpace.S8),
                ) {
                    GeoSearchField(
                        value = tableState.searchDraft,
                        onValueChange = onSearchChange,
                        placeholder = stringResource(R.string.search_records),
                        contentDescription = stringResource(R.string.search_records),
                        clearContentDescription = stringResource(R.string.clear_record_search),
                        onClear = onClearSearch,
                        onSubmit = onSubmitSearch,
                        testTag = "record_search",
                        maxLength = WorkspaceViewModel.MAX_SEARCH_LENGTH,
                    )
                    SortToolbar(
                        sort = tableState.tableOptions.sort,
                        onSort = onSort,
                        onToggleDirection = onToggleSortDirection,
                    )
                }
                if (tableState.tableError != null) {
                    GeoInlineError(
                        message = tableState.tableError,
                        onRetry = onRetry,
                        modifier = Modifier.padding(horizontal = GeoSpace.S16).padding(bottom = GeoSpace.S8),
                    )
                }
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    when {
                        tableState.table == null && tableState.tableLoading -> ListLoadingSkeleton()
                        tableState.table == null && tableState.tableError == null ->
                            GeoLoadingState(stringResource(R.string.loading_workspace))
                        else -> {
                            val table = tableState.table
                            if (table != null && table.items.isEmpty()) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .verticalScroll(rememberScrollState())
                                        .padding(horizontal = GeoSpace.S16, vertical = GeoSpace.S12),
                                ) {
                                    if (tableState.tableOptions.search.isNotBlank()) {
                                        GeoEmptyState(
                                            title = stringResource(R.string.no_records_search),
                                            description = stringResource(R.string.no_records_search_desc),
                                            actionLabel = stringResource(R.string.clear_search),
                                            onAction = onClearSearch,
                                        )
                                    } else {
                                        GeoEmptyState(
                                            title = stringResource(R.string.no_records_scope),
                                            description = stringResource(R.string.no_records_scope_desc),
                                            actionLabel = stringResource(R.string.filters),
                                            onAction = onOpenFilters,
                                        )
                                    }
                                }
                            } else if (table != null) {
                                LazyColumn(
                                    modifier = Modifier.fillMaxSize(),
                                    contentPadding = PaddingValues(horizontal = GeoSpace.S16),
                                ) {
                                    itemsIndexed(table.items, key = { _, item -> item.id }) { index, activity ->
                                        val assetName = table.assetNames[activity.assetId] ?: activity.assetId
                                        val regionName = datasetState.dataset?.regionNames?.get(activity.regionCode)
                                            ?: activity.regionCode
                                        RecordRow(
                                            activity = activity,
                                            assetName = assetName,
                                            regionName = regionName,
                                            onClick = { onOpenRecord(activity) },
                                        )
                                        if (index < table.items.lastIndex) {
                                            GeoDivider()
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                PaginationFooter(
                    table = tableState.table,
                    tableLoading = tableState.tableLoading,
                    tableError = tableState.tableError,
                    onPage = onPage,
                )
            }
        }
    }
}

@Composable
private fun DataLoadingContent(message: String) {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = GeoSpace.S16, vertical = GeoSpace.S12),
        verticalArrangement = Arrangement.spacedBy(GeoSpace.S12),
    ) {
        GeoLoadingRow(message = message)
        GeoLoadingBlock(Modifier.fillMaxWidth(0.55f).height(18.dp))
        GeoLoadingBlock(Modifier.fillMaxWidth().height(GeoDimens.TouchTarget))
        GeoLoadingBlock(Modifier.fillMaxWidth().height(GeoDimens.TouchTarget))
        Column(verticalArrangement = Arrangement.spacedBy(GeoSpace.S4)) {
            repeat(5) {
                LoadingRecordRow()
            }
        }
    }
}

@Composable
private fun ListLoadingSkeleton() {
    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = GeoSpace.S16).padding(top = GeoSpace.S4),
        verticalArrangement = Arrangement.spacedBy(GeoSpace.S4),
    ) {
        GeoLoadingRow(
            message = stringResource(R.string.loading_records),
            modifier = Modifier.padding(bottom = GeoSpace.S4),
        )
        repeat(5) {
            LoadingRecordRow()
        }
    }
}

@Composable
private fun LoadingRecordRow() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = GeoSpace.S12),
        verticalArrangement = Arrangement.spacedBy(GeoSpace.S8),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GeoLoadingBlock(Modifier.width(64.dp).height(12.dp))
            Spacer(Modifier.weight(1f))
            GeoLoadingBlock(Modifier.width(40.dp).height(10.dp))
        }
        GeoLoadingBlock(Modifier.fillMaxWidth(0.62f).height(14.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GeoLoadingBlock(Modifier.width(120.dp).height(10.dp))
            Spacer(Modifier.weight(1f))
            GeoLoadingBlock(Modifier.width(56.dp).height(10.dp))
        }
        GeoDivider()
    }
}

@Composable
private fun SortToolbar(
    sort: TableSort,
    onSort: (SortColumn) -> Unit,
    onToggleDirection: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(GeoRadius.R4)
    val sortDescription = stringResource(R.string.sort_by, sort.column.label)
    val fontScale = LocalDensity.current.fontScale
    val ascending = sort.direction == SortDirection.Asc
    val visibleLabel = stringResource(if (ascending) R.string.ascending else R.string.descending)
    val directionDescription = stringResource(
        if (ascending) R.string.sort_ascending else R.string.sort_descending,
    )
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val stacked = maxWidth < 320.dp || fontScale > 1.45f
        val sortField: @Composable (Modifier) -> Unit = { fieldModifier ->
            Box(modifier = fieldModifier) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = GeoDimens.TouchTarget)
                        .clip(shape)
                        .background(GeoLight.SurfacePanel)
                        .border(GeoDimens.Hairline, GeoLight.BorderControl, shape)
                        .clickable(role = Role.Button, onClick = { expanded = true })
                        .semantics(mergeDescendants = true) {
                            contentDescription = sortDescription
                        }
                        .padding(horizontal = GeoSpace.S12, vertical = GeoSpace.S8),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Sort,
                        contentDescription = null,
                        tint = GeoLight.TextSecondary,
                        modifier = Modifier.size(GeoIcons.Small),
                    )
                    Spacer(Modifier.width(GeoSpace.S8))
                    Text(
                        text = sort.column.label,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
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
                    SortColumn.entries.forEach { column ->
                        DropdownMenuItem(
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(GeoSpace.S8),
                                ) {
                                    Text(
                                        text = column.label,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (column == sort.column) FontWeight.SemiBold else FontWeight.Normal,
                                    )
                                    if (column == sort.column) {
                                        Icon(
                                            imageVector = Icons.Outlined.Check,
                                            contentDescription = null,
                                            modifier = Modifier.size(GeoIcons.Small),
                                        )
                                    }
                                }
                            },
                            onClick = {
                                onSort(column)
                                expanded = false
                            },
                        )
                    }
                }
            }
        }
        val directionToggle: @Composable () -> Unit = {
            Row(
                modifier = Modifier
                    .heightIn(min = GeoDimens.TouchTarget)
                    .clip(shape)
                    .background(GeoLight.SurfacePanel)
                    .border(GeoDimens.Hairline, GeoLight.BorderControl, shape)
                    .clickable(role = Role.Button, onClickLabel = directionDescription, onClick = onToggleDirection)
                    .semantics(mergeDescendants = true) {
                        contentDescription = directionDescription
                    }
                    .padding(horizontal = GeoSpace.S8, vertical = GeoSpace.S8),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(GeoSpace.S4),
            ) {
                Icon(
                    imageVector = if (ascending) Icons.Outlined.ArrowUpward else Icons.Outlined.ArrowDownward,
                    contentDescription = null,
                    tint = GeoLight.TextPrimary,
                    modifier = Modifier.size(GeoIcons.Small),
                )
                Text(
                    text = visibleLabel,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                )
            }
        }
        if (stacked) {
            Column(verticalArrangement = Arrangement.spacedBy(GeoSpace.S8)) {
                sortField(Modifier.fillMaxWidth())
                directionToggle()
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(GeoSpace.S8),
            ) {
                sortField(Modifier.weight(1f))
                directionToggle()
            }
        }
    }
}

@Composable
private fun RecordRow(
    activity: Activity,
    assetName: String,
    regionName: String,
    onClick: () -> Unit,
) {
    val openLabel = stringResource(R.string.open_record, activity.id)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = openLabel, role = Role.Button, onClick = onClick)
            .padding(vertical = GeoSpace.S8),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = activity.id,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(GeoSpace.S8))
            Text(
                text = Formatters.shortDay(activity.localDate),
                style = MaterialTheme.typography.labelMedium,
                color = GeoLight.TextSecondary,
                maxLines = 1,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(GeoSpace.S8),
        ) {
            Text(
                text = assetName,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            StatusBadge(activity.status)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(GeoSpace.S8),
        ) {
            Text(
                text = "${Formatters.categoryLabel(activity.category)} · $regionName",
                style = MaterialTheme.typography.bodySmall,
                color = GeoLight.TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "${Formatters.value(activity.value)} ${activity.unit}",
                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.End,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun PaginationFooter(
    table: ActivityPage?,
    tableLoading: Boolean,
    tableError: String?,
    onPage: (Int) -> Unit,
) {
    val first = if (table != null && table.totalCount > 0 && table.items.isNotEmpty()) {
        table.page * table.pageSize + 1
    } else {
        0
    }
    val last = if (first > 0 && table != null) first + table.items.size - 1 else 0
    val pageCount = table?.let { maxOf(1, (it.totalCount + it.pageSize - 1) / it.pageSize) } ?: 1
    val displayPage = minOf((table?.page ?: 0) + 1, pageCount)
    val displayPageCount = Formatters.count(pageCount)
    val pageDescription = stringResource(R.string.page_of, displayPage, displayPageCount)
    val busy = tableLoading || tableError != null
    Column(Modifier.fillMaxWidth().background(GeoLight.SurfaceCanvas)) {
        GeoDivider()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = GeoDimens.TouchTarget)
                .padding(horizontal = GeoSpace.S16, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = when {
                    tableLoading -> stringResource(R.string.updating_records)
                    first > 0 && table != null -> stringResource(
                        R.string.records_range,
                        Formatters.count(first),
                        Formatters.count(last),
                        Formatters.count(table.totalCount),
                    )
                    else -> stringResource(R.string.zero_records)
                },
                style = MaterialTheme.typography.labelMedium,
                color = GeoLight.TextSecondary,
                maxLines = 2,
                modifier = Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
            )
            Spacer(Modifier.width(GeoSpace.S8))
            if (table != null && table.totalCount > 0) {
                Text(
                    text = stringResource(R.string.page_of_compact, displayPage, displayPageCount),
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = GeoLight.TextSecondary,
                    maxLines = 1,
                    modifier = Modifier.semantics {
                        contentDescription = pageDescription
                    },
                )
            }
            GeoIconButton(
                icon = Icons.Outlined.ChevronLeft,
                contentDescription = stringResource(R.string.previous_page),
                enabled = !busy && (table?.page ?: 0) > 0,
                onClick = { onPage((table?.page ?: 0) - 1) },
            )
            GeoIconButton(
                icon = Icons.Outlined.ChevronRight,
                contentDescription = stringResource(R.string.next_page),
                enabled = !busy && table != null && last < table.totalCount,
                onClick = { onPage((table?.page ?: 0) + 1) },
            )
        }
    }
}
