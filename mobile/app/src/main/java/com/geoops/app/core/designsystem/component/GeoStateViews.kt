package com.geoops.app.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.geoops.app.R
import com.geoops.app.core.designsystem.theme.GeoIcons
import com.geoops.app.core.designsystem.theme.GeoLight
import com.geoops.app.core.designsystem.theme.GeoRadius
import com.geoops.app.core.designsystem.theme.GeoSpace

@Composable
fun GeoLoadingState(message: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(GeoSpace.S24)
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(GeoSpace.S12),
    ) {
        CircularProgressIndicator(
            color = GeoLight.TextSecondary,
            trackColor = GeoLight.Divider,
            strokeWidth = 2.dp,
            modifier = Modifier.size(24.dp),
        )
        Text(
            message,
            style = MaterialTheme.typography.bodyMedium,
            color = GeoLight.TextSecondary,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun GeoLoadingRow(message: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(GeoSpace.S8),
    ) {
        CircularProgressIndicator(
            color = GeoLight.TextSecondary,
            trackColor = GeoLight.Divider,
            strokeWidth = 2.dp,
            modifier = Modifier.size(GeoIcons.Small),
        )
        Text(
            text = message,
            style = MaterialTheme.typography.labelMedium,
            color = GeoLight.TextSecondary,
        )
    }
}

@Composable
fun GeoLoadingBlock(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.background(
            GeoLight.SurfaceSubtle,
            RoundedCornerShape(GeoRadius.R4),
        ),
    )
}

@Composable
fun GeoErrorState(
    title: String,
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    retryLabel: String? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(GeoSpace.S24)
            .semantics { liveRegion = LiveRegionMode.Assertive },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(GeoSpace.S8),
    ) {
        Icon(
            Icons.Outlined.ErrorOutline,
            contentDescription = null,
            tint = GeoLight.TextSecondary,
            modifier = Modifier.size(GeoIcons.Large),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = GeoSpace.S4).semantics { heading() },
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = GeoLight.TextSecondary,
            textAlign = TextAlign.Center,
        )
        GeoPrimaryButton(
            text = retryLabel ?: stringResource(R.string.retry),
            onClick = onRetry,
            modifier = Modifier.padding(top = GeoSpace.S8),
        )
    }
}

@Composable
fun GeoEmptyState(
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(GeoSpace.S24),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(GeoSpace.S8),
    ) {
        Icon(
            Icons.Outlined.Info,
            contentDescription = null,
            tint = GeoLight.TextSecondary,
            modifier = Modifier.size(GeoIcons.Large),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium,
            color = GeoLight.TextSecondary,
            textAlign = TextAlign.Center,
        )
        if (actionLabel != null && onAction != null) {
            GeoOutlinedButton(
                text = actionLabel,
                onClick = onAction,
                modifier = Modifier.padding(top = GeoSpace.S8),
            )
        }
    }
}

@Composable
fun GeoInlineError(
    message: String,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null,
    retryLabel: String? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(GeoLight.SurfaceSubtle, RoundedCornerShape(GeoRadius.R4))
            .padding(horizontal = GeoSpace.S12, vertical = GeoSpace.S8)
            .semantics { liveRegion = LiveRegionMode.Assertive },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(GeoSpace.S8),
    ) {
        Icon(
            Icons.Outlined.ErrorOutline,
            contentDescription = null,
            tint = GeoLight.TextSecondary,
            modifier = Modifier.size(GeoIcons.Medium),
        )
        Text(
            message,
            style = MaterialTheme.typography.bodyMedium,
            color = GeoLight.TextPrimary,
            modifier = Modifier.weight(1f),
        )
        if (onRetry != null) {
            GeoTextButton(
                text = retryLabel ?: stringResource(R.string.retry),
                onClick = onRetry,
            )
        }
    }
}
