package com.geoops.app.core.designsystem.component

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.geoops.app.R
import com.geoops.app.core.designsystem.theme.GeoDimens
import com.geoops.app.core.designsystem.theme.GeoIcons
import com.geoops.app.core.designsystem.theme.GeoLight
import com.geoops.app.core.designsystem.theme.GeoRadius
import com.geoops.app.core.designsystem.theme.GeoSpace

@Composable
fun GeoPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    fillWidth: Boolean = false,
    alternateLabel: String? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = RoundedCornerShape(GeoRadius.R4)
    val labelStyle = MaterialTheme.typography.labelLarge
    val labelModifier = if (alternateLabel == null) {
        Modifier
    } else {
        val measurer = rememberTextMeasurer()
        val labelWidth = maxOf(
            measurer.measure(text, labelStyle).size.width,
            measurer.measure(alternateLabel, labelStyle).size.width,
        )
        Modifier.widthIn(min = with(LocalDensity.current) { labelWidth.toDp() })
    }
    Box(
        modifier = modifier
            .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
            .border(
                GeoDimens.FocusRing,
                if (focused) GeoLight.FocusRing else Color.Transparent,
                RoundedCornerShape(GeoRadius.R8),
            )
            .padding(GeoDimens.FocusRing),
    ) {
        Button(
            onClick = onClick,
            enabled = enabled,
            interactionSource = interaction,
            shape = shape,
            modifier = Modifier
                .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
                .heightIn(min = GeoDimens.TouchTarget),
            contentPadding = PaddingValues(horizontal = GeoSpace.S12, vertical = GeoSpace.S8),
            colors = ButtonDefaults.buttonColors(
                containerColor = GeoLight.ActionPrimary,
                contentColor = GeoLight.ActionOnPrimary,
                disabledContainerColor = GeoLight.SurfaceDisabled,
                disabledContentColor = GeoLight.TextDisabled,
            ),
            border = BorderStroke(GeoDimens.Hairline, if (enabled) GeoLight.ActionPrimary else GeoLight.BorderControl),
        ) {
            if (leadingIcon != null) {
                Icon(leadingIcon, contentDescription = null, modifier = Modifier.size(GeoIcons.Small))
                Spacer(Modifier.width(GeoSpace.S8))
            }
            Text(text, modifier = labelModifier, style = labelStyle, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun GeoOutlinedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    fillWidth: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = RoundedCornerShape(GeoRadius.R4)
    Box(
        modifier = modifier
            .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
            .border(
                GeoDimens.FocusRing,
                if (focused) GeoLight.FocusRing else Color.Transparent,
                RoundedCornerShape(GeoRadius.R8),
            )
            .padding(GeoDimens.FocusRing),
    ) {
        OutlinedButton(
            onClick = onClick,
            enabled = enabled,
            interactionSource = interaction,
            shape = shape,
            modifier = Modifier
                .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
                .heightIn(min = GeoDimens.TouchTarget),
            contentPadding = PaddingValues(horizontal = GeoSpace.S12, vertical = GeoSpace.S8),
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = GeoLight.TextPrimary,
                disabledContentColor = GeoLight.TextDisabled,
                containerColor = GeoLight.SurfacePanel,
                disabledContainerColor = GeoLight.SurfaceDisabled,
            ),
            border = BorderStroke(
                GeoDimens.Hairline,
                if (enabled) GeoLight.BorderControl else GeoLight.Divider,
            ),
        ) {
            if (leadingIcon != null) {
                Icon(leadingIcon, contentDescription = null, modifier = Modifier.size(GeoIcons.Small))
                Spacer(Modifier.width(GeoSpace.S8))
            }
            Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
fun GeoIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    selected: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = RoundedCornerShape(GeoRadius.R8)
    Box(
        modifier = modifier
            .size(GeoDimens.TouchTarget)
            .background(
                if (selected) GeoLight.SurfaceSelected else Color.Transparent,
                shape,
            )
            .border(
                GeoDimens.FocusRing,
                if (focused) GeoLight.FocusRing else Color.Transparent,
                shape,
            ),
        contentAlignment = Alignment.Center,
    ) {
        IconButton(
            onClick = onClick,
            enabled = enabled,
            interactionSource = interaction,
            modifier = Modifier.fillMaxSize(),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = if (enabled) GeoLight.IconPrimary else GeoLight.Divider,
                modifier = Modifier.size(GeoIcons.Action),
            )
        }
    }
}

@Composable
fun GeoTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    TextButton(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interaction,
        shape = RoundedCornerShape(GeoRadius.R4),
        modifier = modifier.heightIn(min = GeoDimens.TouchTarget),
        contentPadding = PaddingValues(horizontal = GeoSpace.S12, vertical = GeoSpace.S8),
        colors = ButtonDefaults.textButtonColors(
            contentColor = GeoLight.TextPrimary,
            disabledContentColor = GeoLight.TextDisabled,
        ),
        border = BorderStroke(
            GeoDimens.FocusRing.takeIf { focused } ?: GeoDimens.Hairline,
            if (focused) GeoLight.FocusRing else Color.Transparent,
        ),
    ) {
        if (leadingIcon != null) {
            Icon(leadingIcon, contentDescription = null, modifier = Modifier.size(GeoIcons.Small))
            Spacer(Modifier.width(GeoSpace.S8))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun GeoSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    supporting: String? = null,
) {
    val fontScale = LocalDensity.current.fontScale
    if (supporting != null && fontScale >= 1.6f) {
        Column(modifier = modifier.fillMaxWidth()) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = GeoLight.TextPrimary,
                modifier = Modifier.semantics { heading() },
            )
            Text(
                text = supporting,
                style = MaterialTheme.typography.labelMedium,
                color = GeoLight.TextSecondary,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
    } else {
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = GeoLight.TextPrimary,
                modifier = Modifier
                    .weight(1f)
                    .semantics { heading() },
            )
            if (supporting != null) {
                Spacer(Modifier.width(GeoSpace.S8))
                Text(
                    text = supporting,
                    style = MaterialTheme.typography.labelMedium,
                    color = GeoLight.TextSecondary,
                    maxLines = 2,
                )
            }
        }
    }
}

@Composable
fun GeoDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(modifier = modifier, thickness = GeoDimens.Hairline, color = GeoLight.Divider)
}

@Composable
fun GeoSheetDragHandle(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = GeoSpace.S8, bottom = GeoSpace.S4),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(GeoDimens.SheetHandleWidth, GeoDimens.SheetHandleHeight)
                .background(GeoLight.Divider, RoundedCornerShape(GeoRadius.R4)),
        )
    }
}

@Composable
fun GeoSheetHeader(
    title: String,
    modifier: Modifier = Modifier,
    onClose: (() -> Unit)? = null,
    closeContentDescription: String = stringResource(R.string.close),
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
        )
        if (onClose != null) {
            GeoIconButton(
                icon = Icons.Outlined.Close,
                contentDescription = closeContentDescription,
                onClick = onClose,
            )
        }
    }
}

@Composable
fun GeoMetaRow(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    emphasizeValue: Boolean = false,
    forceStacked: Boolean = false,
) {
    val fontScale = LocalDensity.current.fontScale
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val inline = !forceStacked && maxWidth >= 310.dp && fontScale <= 1.2f
        val valueStyle = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum")
        val weight = if (emphasizeValue) FontWeight.Medium else FontWeight.Normal
        if (inline) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = GeoSpace.S8),
                verticalAlignment = Alignment.Top,
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = GeoLight.TextSecondary,
                    modifier = Modifier.width(112.dp).padding(top = 2.dp),
                )
                Text(
                    text = value,
                    style = valueStyle,
                    fontWeight = weight,
                    modifier = Modifier.weight(1f),
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = GeoSpace.S8),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = GeoLight.TextSecondary,
                )
                Text(
                    text = value,
                    style = valueStyle,
                    fontWeight = weight,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }
        }
    }
}

@Composable
fun GeoNavigationRow(
    label: String,
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    onClickLabel: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClickLabel = onClickLabel, onClick = onClick)
            .padding(vertical = GeoSpace.S8),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = GeoLight.TextSecondary,
            modifier = Modifier.size(GeoIcons.Medium),
        )
        Spacer(Modifier.width(GeoSpace.S12))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = GeoLight.TextSecondary,
            )
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        Spacer(Modifier.width(GeoSpace.S8))
        Icon(
            imageVector = Icons.Outlined.ChevronRight,
            contentDescription = null,
            tint = GeoLight.TextSecondary,
            modifier = Modifier.size(GeoIcons.Medium),
        )
    }
}

@Composable
fun GeoTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    navigationIcon: ImageVector? = null,
    navigationContentDescription: String? = null,
    onNavigate: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Column(modifier = modifier.fillMaxWidth().background(GeoLight.SurfaceCanvas)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = GeoDimens.TopBarMinHeight)
                .padding(horizontal = GeoSpace.S8, vertical = GeoSpace.S4),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (navigationIcon != null && onNavigate != null) {
                GeoIconButton(
                    icon = navigationIcon,
                    contentDescription = navigationContentDescription ?: stringResource(R.string.back),
                    onClick = onNavigate,
                )
            } else {
                Spacer(Modifier.width(GeoSpace.S8))
            }
            Column(modifier = Modifier.weight(1f).padding(start = GeoSpace.S4)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { heading() },
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = GeoLight.TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, content = actions)
        }
        Spacer(Modifier.width(GeoSpace.S8))
    }
}

@Composable
fun geoTextFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedTextColor = GeoLight.TextPrimary,
    unfocusedTextColor = GeoLight.TextPrimary,
    disabledTextColor = GeoLight.TextDisabled,
    focusedContainerColor = GeoLight.SurfacePanel,
    unfocusedContainerColor = GeoLight.SurfacePanel,
    disabledContainerColor = GeoLight.SurfaceDisabled,
    cursorColor = GeoLight.TextPrimary,
    focusedBorderColor = GeoLight.TextPrimary,
    unfocusedBorderColor = GeoLight.BorderControl,
    disabledBorderColor = GeoLight.Divider,
    focusedLabelColor = GeoLight.TextSecondary,
    unfocusedLabelColor = GeoLight.TextSecondary,
    disabledLabelColor = GeoLight.TextDisabled,
    focusedPlaceholderColor = GeoLight.TextPlaceholder,
    unfocusedPlaceholderColor = GeoLight.TextPlaceholder,
    focusedLeadingIconColor = GeoLight.TextSecondary,
    unfocusedLeadingIconColor = GeoLight.TextSecondary,
    focusedTrailingIconColor = GeoLight.TextSecondary,
    unfocusedTrailingIconColor = GeoLight.TextSecondary,
)
