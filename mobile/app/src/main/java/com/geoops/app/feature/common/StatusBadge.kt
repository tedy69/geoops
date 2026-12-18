package com.geoops.app.feature.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.geoops.app.R
import com.geoops.app.core.designsystem.theme.GeoLight
import com.geoops.app.core.designsystem.theme.GeoSpace
import com.geoops.app.domain.model.ActivityStatus

@Composable
fun StatusBadge(
    status: ActivityStatus,
    modifier: Modifier = Modifier,
    emphasized: Boolean = false,
) {
    val (icon, label) = when (status) {
        ActivityStatus.Completed -> Icons.Outlined.CheckCircle to stringResource(R.string.completed)
        ActivityStatus.Scheduled -> Icons.Outlined.Schedule to stringResource(R.string.scheduled)
        ActivityStatus.NeedsReview -> Icons.Outlined.ErrorOutline to stringResource(R.string.needs_review)
    }
    val color = if (emphasized) GeoLight.TextPrimary else GeoLight.TextSecondary
    Row(
        modifier = modifier
            .semantics(mergeDescendants = true) {}
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(GeoSpace.S4),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (emphasized) FontWeight.SemiBold else FontWeight.Medium,
            color = color,
            maxLines = 1,
        )
    }
}
