package com.geoops.app.feature.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.FitScreen
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import com.geoops.app.R
import com.geoops.app.core.designsystem.component.GeoIconButton
import com.geoops.app.core.designsystem.theme.GeoDimens
import com.geoops.app.core.designsystem.theme.GeoLight
import com.geoops.app.core.designsystem.theme.GeoRadius

@Composable
fun ViewportControls(
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onFit: () -> Unit,
    fitDescription: String,
    testTagPrefix: String,
    modifier: Modifier = Modifier,
    zoomInEnabled: Boolean = true,
    zoomOutEnabled: Boolean = true,
    fitEnabled: Boolean = true,
) {
    val shape = RoundedCornerShape(GeoRadius.R4)
    Column(
        modifier = modifier
            .width(GeoDimens.TouchTarget)
            .clip(shape)
            .background(GeoLight.SurfacePanel)
            .border(GeoDimens.Hairline, GeoLight.BorderControl, shape),
    ) {
        GeoIconButton(
            icon = Icons.Outlined.Add,
            contentDescription = stringResource(R.string.zoom_in),
            onClick = onZoomIn,
            enabled = zoomInEnabled,
            modifier = Modifier.testTag("${testTagPrefix}_zoom_in"),
        )
        HorizontalDivider(thickness = GeoDimens.Hairline, color = GeoLight.Divider)
        GeoIconButton(
            icon = Icons.Outlined.Remove,
            contentDescription = stringResource(R.string.zoom_out),
            onClick = onZoomOut,
            enabled = zoomOutEnabled,
            modifier = Modifier.testTag("${testTagPrefix}_zoom_out"),
        )
        HorizontalDivider(thickness = GeoDimens.Hairline, color = GeoLight.Divider)
        GeoIconButton(
            icon = Icons.Outlined.FitScreen,
            contentDescription = fitDescription,
            onClick = onFit,
            enabled = fitEnabled,
            modifier = Modifier.testTag("${testTagPrefix}_fit"),
        )
    }
}
