package com.geoops.app.feature.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.geoops.app.R
import com.geoops.app.core.common.Formatters
import com.geoops.app.core.designsystem.component.GeoDivider
import com.geoops.app.core.designsystem.component.GeoErrorState
import com.geoops.app.core.designsystem.component.GeoLoadingState
import com.geoops.app.core.designsystem.component.GeoMetaRow
import com.geoops.app.core.designsystem.component.GeoNavigationRow
import com.geoops.app.core.designsystem.component.GeoTopBar
import com.geoops.app.core.designsystem.theme.GeoLight
import com.geoops.app.core.designsystem.theme.GeoSpace
import com.geoops.app.domain.model.RecordDetail
import com.geoops.app.domain.model.Selection
import com.geoops.app.feature.common.StatusBadge

@Composable
fun DetailScreen(
    state: DetailUiState,
    onBack: () -> Unit,
    onOpenSelection: (Selection) -> Unit,
    onRetry: () -> Unit,
) {
    Column(Modifier.fillMaxSize().background(GeoLight.SurfaceCanvas)) {
        GeoTopBar(
            title = stringResource(R.string.detail_title),
            modifier = Modifier.statusBarsPadding(),
            navigationIcon = Icons.AutoMirrored.Outlined.ArrowBack,
            navigationContentDescription = stringResource(R.string.back),
            onNavigate = onBack,
        )
        when (state) {
            DetailUiState.Loading -> Box(
                modifier = Modifier.fillMaxWidth().weight(1f),
                contentAlignment = Alignment.Center,
            ) {
                GeoLoadingState(message = stringResource(R.string.loading_details))
            }
            is DetailUiState.Error -> Box(
                modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = GeoSpace.S16),
                contentAlignment = Alignment.Center,
            ) {
                GeoErrorState(
                    title = stringResource(R.string.details_unavailable),
                    message = state.message,
                    onRetry = onRetry,
                )
            }
            is DetailUiState.Ready -> DetailContent(
                detail = state.detail,
                regionNames = state.regionNames,
                onOpenSelection = onOpenSelection,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun DetailContent(
    detail: RecordDetail,
    regionNames: Map<String, String>,
    onOpenSelection: (Selection) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = GeoSpace.S16)
            .padding(top = GeoSpace.S12, bottom = GeoSpace.S24),
    ) {
        when (detail) {
            is RecordDetail.ActivityDetail -> ActivityDetailContent(
                detail = detail,
                regionNames = regionNames,
                onOpenSelection = onOpenSelection,
            )
            is RecordDetail.AssetDetail -> AssetDetailContent(
                detail = detail,
                regionNames = regionNames,
                onOpenSelection = onOpenSelection,
            )
            is RecordDetail.FacilityDetail -> FacilityDetailContent(
                detail = detail,
                regionNames = regionNames,
            )
        }
    }
}

@Composable
private fun ActivityDetailContent(
    detail: RecordDetail.ActivityDetail,
    regionNames: Map<String, String>,
    onOpenSelection: (Selection) -> Unit,
) {
    val activity = detail.activity
    Column(verticalArrangement = Arrangement.spacedBy(GeoSpace.S16)) {
        DetailHeader(
            eyebrow = stringResource(R.string.activity),
            title = activity.id,
            trailing = {
                StatusBadge(
                    status = activity.status,
                    emphasized = true,
                    modifier = Modifier.padding(top = 2.dp),
                )
            },
        )
        GeoDivider()
        DetailSection(title = stringResource(R.string.activity_information)) {
            MetaRowList(
                rows = listOf(
                    stringResource(R.string.time) to Formatters.wibTimestamp(activity.timestamp),
                    stringResource(R.string.category) to Formatters.categoryLabel(activity.category),
                    stringResource(R.string.value) to "${Formatters.value(activity.value)} ${activity.unit}",
                    stringResource(R.string.region) to (regionNames[activity.regionCode] ?: activity.regionCode),
                ),
            )
        }
        GeoDivider()
        DetailSection(title = stringResource(R.string.linked_records)) {
            GeoNavigationRow(
                label = stringResource(R.string.asset),
                title = detail.asset.name,
                icon = Icons.Outlined.Build,
                onClick = { onOpenSelection(Selection.Asset(detail.asset.id)) },
                onClickLabel = stringResource(R.string.open_asset),
                modifier = Modifier.testTag("linked_asset_row"),
            )
            GeoDivider()
            GeoNavigationRow(
                label = stringResource(R.string.facility),
                title = detail.facility.name,
                icon = Icons.Outlined.Business,
                onClick = { onOpenSelection(Selection.Facility(detail.facility.id)) },
                onClickLabel = stringResource(R.string.open_facility),
                modifier = Modifier.testTag("linked_facility_row"),
            )
        }
    }
}

@Composable
private fun AssetDetailContent(
    detail: RecordDetail.AssetDetail,
    regionNames: Map<String, String>,
    onOpenSelection: (Selection) -> Unit,
) {
    val asset = detail.asset
    Column(verticalArrangement = Arrangement.spacedBy(GeoSpace.S16)) {
        DetailHeader(
            eyebrow = stringResource(R.string.asset),
            title = asset.name,
        )
        GeoDivider()
        DetailSection(title = stringResource(R.string.asset_information)) {
            MetaRowList(
                rows = listOf(
                    stringResource(R.string.asset) to asset.id,
                    stringResource(R.string.region) to (regionNames[asset.regionCode] ?: asset.regionCode),
                    stringResource(R.string.coordinates) to
                        "${Formatters.coordinate(asset.coordinates.latitude)}, " +
                        Formatters.coordinate(asset.coordinates.longitude),
                ),
            )
        }
        GeoDivider()
        DetailSection(title = stringResource(R.string.linked_records)) {
            GeoNavigationRow(
                label = stringResource(R.string.facility),
                title = detail.facility.name,
                icon = Icons.Outlined.Business,
                onClick = { onOpenSelection(Selection.Facility(detail.facility.id)) },
                onClickLabel = stringResource(R.string.open_facility),
                modifier = Modifier.testTag("linked_facility_row"),
            )
        }
    }
}

@Composable
private fun FacilityDetailContent(
    detail: RecordDetail.FacilityDetail,
    regionNames: Map<String, String>,
) {
    val facility = detail.facility
    Column(verticalArrangement = Arrangement.spacedBy(GeoSpace.S16)) {
        DetailHeader(
            eyebrow = stringResource(R.string.facility),
            title = facility.name,
        )
        GeoDivider()
        DetailSection(title = stringResource(R.string.facility_information)) {
            MetaRowList(
                rows = listOf(
                    stringResource(R.string.facility) to facility.id,
                    stringResource(R.string.region) to (regionNames[facility.regionCode] ?: facility.regionCode),
                    stringResource(R.string.coordinates) to
                        "${Formatters.coordinate(facility.coordinates.latitude)}, " +
                        Formatters.coordinate(facility.coordinates.longitude),
                ),
            )
        }
    }
}

@Composable
private fun DetailHeader(
    eyebrow: String,
    title: String,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(GeoSpace.S8),
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = eyebrow,
                style = MaterialTheme.typography.labelMedium,
                color = GeoLight.TextSecondary,
            )
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(top = 2.dp).semantics { heading() },
            )
        }
        trailing?.invoke()
    }
}

@Composable
private fun DetailSection(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = GeoLight.TextPrimary,
            modifier = Modifier.semantics { heading() },
        )
        Column(modifier = Modifier.padding(top = GeoSpace.S4)) {
            content()
        }
    }
}

@Composable
private fun MetaRowList(rows: List<Pair<String, String>>) {
    Column(modifier = Modifier.fillMaxWidth()) {
        rows.forEachIndexed { index, (label, value) ->
            if (index > 0) GeoDivider()
            GeoMetaRow(
                label = label,
                value = value,
                emphasizeValue = true,
            )
        }
    }
}
