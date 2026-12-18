package com.geoops.app.feature.nearby

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.LocationOff
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.geoops.app.R
import com.geoops.app.core.common.Formatters
import com.geoops.app.core.designsystem.component.GeoDivider
import com.geoops.app.core.designsystem.component.GeoIconButton
import com.geoops.app.core.designsystem.component.GeoPrimaryButton
import com.geoops.app.core.designsystem.component.GeoSheetDragHandle
import com.geoops.app.core.designsystem.component.GeoTextButton
import com.geoops.app.core.designsystem.theme.GeoIcons
import com.geoops.app.core.designsystem.theme.GeoLight
import com.geoops.app.core.designsystem.theme.GeoRadius
import com.geoops.app.core.designsystem.theme.GeoSpace
import com.geoops.app.domain.geo.RankedAsset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NearbySheet(
    state: NearbyUiState,
    onDismiss: () -> Unit,
    onUseLocation: () -> Unit,
    onRetryPermission: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onOpenLocationSettings: () -> Unit,
    onCancel: () -> Unit,
    onOpenAsset: (String) -> Unit,
    onShowOnMap: (RankedAsset) -> Unit,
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
                .testTag("nearby_sheet"),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = GeoSpace.S16),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.nearby_title),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.weight(1f).semantics { heading() },
                )
                GeoIconButton(
                    icon = Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.close_nearby),
                    onClick = onDismiss,
                )
            }
            when (state) {
                NearbyUiState.Idle -> NearbyMessageState(
                    title = stringResource(R.string.nearby_idle_title),
                    message = stringResource(R.string.nearby_message),
                    primaryLabel = stringResource(R.string.use_my_location),
                    onPrimary = onUseLocation,
                    icon = Icons.Outlined.LocationOn,
                )
                is NearbyUiState.PermissionDenied -> NearbyMessageState(
                    title = stringResource(R.string.nearby_permission_title),
                    message = stringResource(
                        if (state.canAskAgain) R.string.nearby_permission_denied_message
                        else R.string.nearby_permission_settings_message,
                    ),
                    primaryLabel = stringResource(
                        if (state.canAskAgain) R.string.try_again else R.string.open_app_settings,
                    ),
                    onPrimary = if (state.canAskAgain) onUseLocation else onOpenAppSettings,
                    secondaryLabel = if (state.canAskAgain) null else stringResource(R.string.nearby_permission_check),
                    onSecondary = if (state.canAskAgain) null else onRetryPermission,
                    icon = Icons.Outlined.LocationOff,
                )
                NearbyUiState.ServicesDisabled -> NearbyMessageState(
                    title = stringResource(R.string.nearby_services_title),
                    message = stringResource(R.string.nearby_services_message),
                    primaryLabel = stringResource(R.string.open_location_settings),
                    onPrimary = onOpenLocationSettings,
                    secondaryLabel = stringResource(R.string.try_again),
                    onSecondary = onRetryPermission,
                    icon = Icons.Outlined.LocationOff,
                )
                NearbyUiState.Locating -> NearbyLocating(onCancel = onCancel)
                NearbyUiState.Unavailable -> NearbyMessageState(
                    title = stringResource(R.string.nearby_unavailable_title),
                    message = stringResource(R.string.nearby_unavailable_message),
                    primaryLabel = stringResource(R.string.try_again),
                    onPrimary = onRetryPermission,
                    icon = Icons.Outlined.LocationOff,
                )
                is NearbyUiState.Error -> NearbyMessageState(
                    title = stringResource(R.string.nearby_error_title),
                    message = state.message,
                    primaryLabel = stringResource(R.string.try_again),
                    onPrimary = onRetryPermission,
                    icon = Icons.Outlined.ErrorOutline,
                )
                is NearbyUiState.NoMatches -> NearbyMessageState(
                    title = stringResource(R.string.nearby_no_matches_title),
                    message = if (state.activeAssetCount == 0) {
                        stringResource(R.string.nearby_no_active_assets)
                    } else {
                        stringResource(
                            R.string.nearby_no_matches_message,
                            Formatters.distance(state.radiusMeters),
                        )
                    },
                    primaryLabel = stringResource(R.string.try_again),
                    onPrimary = onRetryPermission,
                    icon = Icons.Outlined.LocationOff,
                )
                is NearbyUiState.Results -> NearbyResults(
                    state = state,
                    onOpenAsset = onOpenAsset,
                    onShowOnMap = onShowOnMap,
                )
            }
        }
    }
}

@Composable
private fun NearbyMessageState(
    title: String,
    message: String,
    primaryLabel: String,
    onPrimary: () -> Unit,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = GeoSpace.S16)
            .padding(top = GeoSpace.S8, bottom = GeoSpace.S24),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(GeoSpace.S12),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = GeoLight.TextSecondary,
            modifier = Modifier.padding(top = GeoSpace.S8).size(GeoIcons.Large),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = GeoLight.TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        Spacer(Modifier.size(GeoSpace.S4))
        GeoPrimaryButton(
            text = primaryLabel,
            onClick = onPrimary,
            modifier = Modifier.fillMaxWidth(),
            fillWidth = true,
        )
        if (secondaryLabel != null && onSecondary != null) {
            GeoTextButton(
                text = secondaryLabel,
                onClick = onSecondary,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun NearbyLocating(onCancel: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = GeoSpace.S16)
            .padding(top = GeoSpace.S16, bottom = GeoSpace.S24),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(GeoSpace.S12),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(GeoSpace.S8),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        ) {
            CircularProgressIndicator(
                color = GeoLight.TextSecondary,
                trackColor = GeoLight.Divider,
                strokeWidth = 2.dp,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = stringResource(R.string.nearby_locating),
                style = MaterialTheme.typography.bodyMedium,
                color = GeoLight.TextSecondary,
            )
        }
        GeoTextButton(text = stringResource(R.string.cancel), onClick = onCancel)
    }
}

@Composable
private fun ColumnScope.NearbyResults(
    state: NearbyUiState.Results,
    onOpenAsset: (String) -> Unit,
    onShowOnMap: (RankedAsset) -> Unit,
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = GeoSpace.S16)
                .padding(top = GeoSpace.S4, bottom = GeoSpace.S8),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            val locationLabel = if (state.location.isApproximate) {
                stringResource(R.string.nearby_approximate_location)
            } else {
                stringResource(R.string.nearby_current_location)
            }
            val accuracy = Formatters.accuracy(state.location.accuracyMeters)
            Text(
                text = if (accuracy != null) {
                    stringResource(R.string.nearby_location_with_accuracy, locationLabel, accuracy)
                } else {
                    locationLabel
                },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
            )
            Text(
                text = stringResource(
                    R.string.nearby_results_summary,
                    Formatters.count(state.items.size),
                    Formatters.count(state.activeAssetCount),
                    Formatters.distance(state.radiusMeters),
                ),
                style = MaterialTheme.typography.labelMedium,
                color = GeoLight.TextSecondary,
            )
        }
        GeoDivider()
        LazyColumn(
            modifier = Modifier.fillMaxWidth().heightIn(max = 380.dp).testTag("nearby_results"),
            contentPadding = PaddingValues(vertical = GeoSpace.S4),
        ) {
            itemsIndexed(state.items, key = { _, item -> item.asset.id }) { index, item ->
                NearbyAssetRow(
                    item = item,
                    onOpenAsset = { onOpenAsset(item.asset.id) },
                    onShowOnMap = { onShowOnMap(item) },
                )
                if (index < state.items.lastIndex) {
                    Box(Modifier.padding(horizontal = GeoSpace.S16)) { GeoDivider() }
                }
            }
        }
    }
}

@Composable
private fun NearbyAssetRow(
    item: RankedAsset,
    onOpenAsset: () -> Unit,
    onShowOnMap: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(
                role = Role.Button,
                onClickLabel = stringResource(R.string.open_asset_named, item.asset.name),
                onClick = onOpenAsset,
            )
            .padding(start = GeoSpace.S16, end = GeoSpace.S4, top = GeoSpace.S4, bottom = GeoSpace.S4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Outlined.Build,
            contentDescription = null,
            tint = GeoLight.TextSecondary,
            modifier = Modifier.size(GeoIcons.Medium),
        )
        Spacer(Modifier.size(GeoSpace.S12))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.asset.name,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(
                    R.string.nearby_asset_meta,
                    item.asset.regionName,
                    Formatters.distance(item.distanceMeters),
                ),
                style = MaterialTheme.typography.labelMedium,
                color = GeoLight.TextSecondary,
            )
        }
        GeoIconButton(
            icon = Icons.Outlined.Map,
            contentDescription = stringResource(R.string.show_asset_on_map, item.asset.name),
            onClick = onShowOnMap,
        )
    }
}
