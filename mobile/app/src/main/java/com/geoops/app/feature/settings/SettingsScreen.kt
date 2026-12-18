package com.geoops.app.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.geoops.app.R
import com.geoops.app.core.common.Formatters
import com.geoops.app.core.designsystem.component.GeoDivider
import com.geoops.app.core.designsystem.component.GeoMetaRow
import com.geoops.app.core.designsystem.component.GeoTopBar
import com.geoops.app.core.designsystem.theme.GeoIcons
import com.geoops.app.core.designsystem.theme.GeoLight
import com.geoops.app.core.designsystem.theme.GeoSpace
import com.geoops.app.domain.model.DatasetInfo
import com.geoops.app.domain.model.ThemeMode

@Composable
fun SettingsScreen(
    dataset: DatasetInfo?,
    onBack: () -> Unit,
    themeMode: ThemeMode = ThemeMode.System,
    onThemeModeChange: (ThemeMode) -> Unit = {},
) {
    Column(Modifier.fillMaxSize().background(GeoLight.SurfaceCanvas)) {
        GeoTopBar(
            title = stringResource(R.string.settings_title),
            modifier = Modifier.statusBarsPadding(),
            navigationIcon = Icons.AutoMirrored.Outlined.ArrowBack,
            navigationContentDescription = stringResource(R.string.back),
            onNavigate = onBack,
        )
        if (dataset == null) {
            Column(
                modifier = Modifier.fillMaxSize().padding(GeoSpace.S24),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = stringResource(R.string.settings_unavailable),
                    style = MaterialTheme.typography.bodyMedium,
                    color = GeoLight.TextSecondary,
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = GeoSpace.S16)
                    .padding(top = GeoSpace.S8, bottom = GeoSpace.S24),
                verticalArrangement = Arrangement.spacedBy(GeoSpace.S24),
            ) {
                SettingsSection(title = stringResource(R.string.settings_offline_section)) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = GeoSpace.S8),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CloudOff,
                            contentDescription = null,
                            tint = GeoLight.TextSecondary,
                            modifier = Modifier.size(GeoIcons.Medium),
                        )
                        Spacer(Modifier.width(GeoSpace.S8))
                        Text(
                            text = stringResource(R.string.offline_note),
                            style = MaterialTheme.typography.bodyMedium,
                            color = GeoLight.TextSecondary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                SettingsSection(title = stringResource(R.string.settings_appearance_section)) {
                    ThemeMode.entries.forEachIndexed { index, mode ->
                        if (index > 0) GeoDivider()
                        val label = stringResource(
                            when (mode) {
                                ThemeMode.System -> R.string.theme_system
                                ThemeMode.Light -> R.string.theme_light
                                ThemeMode.Dark -> R.string.theme_dark
                            },
                        )
                        val description = when (mode) {
                            ThemeMode.System -> stringResource(R.string.theme_system_desc)
                            ThemeMode.Light -> stringResource(R.string.theme_light_desc)
                            ThemeMode.Dark -> stringResource(R.string.theme_dark_desc)
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .selectable(
                                    selected = mode == themeMode,
                                    role = Role.RadioButton,
                                    onClick = { onThemeModeChange(mode) },
                                )
                                .semantics(mergeDescendants = true) {},
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(GeoSpace.S8),
                        ) {
                            RadioButton(
                                selected = mode == themeMode,
                                onClick = null,
                                colors = RadioButtonDefaults.colors(
                                    selectedColor = GeoLight.IconPrimary,
                                    unselectedColor = GeoLight.BorderControl,
                                ),
                            )
                            Column(modifier = Modifier.weight(1f).padding(vertical = GeoSpace.S4)) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = GeoLight.TextPrimary,
                                )
                                Text(
                                    text = description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = GeoLight.TextSecondary,
                                )
                            }
                        }
                    }
                }
                SettingsSection(title = stringResource(R.string.dataset_details)) {
                    GeoMetaRow(
                        label = stringResource(R.string.source),
                        value = if (dataset.metadata.synthetic) {
                            stringResource(R.string.synthetic_dataset)
                        } else {
                            stringResource(R.string.local_dataset)
                        },
                        emphasizeValue = true,
                    )
                    GeoDivider()
                    GeoMetaRow(
                        label = stringResource(R.string.provenance),
                        value = dataset.metadata.provenance,
                        forceStacked = true,
                    )
                    GeoDivider()
                    GeoMetaRow(
                        label = stringResource(R.string.schema_version),
                        value = dataset.metadata.schemaVersion.toString(),
                    )
                    GeoDivider()
                    GeoMetaRow(
                        label = stringResource(R.string.dataset_version),
                        value = dataset.metadata.datasetVersion.toString(),
                    )
                    GeoDivider()
                    GeoMetaRow(
                        label = stringResource(R.string.entity_counts),
                        value = stringResource(
                            R.string.entity_counts_value,
                            Formatters.count(dataset.assetCount),
                            Formatters.count(dataset.facilityCount),
                        ),
                    )
                    GeoDivider()
                    GeoMetaRow(
                        label = stringResource(R.string.activity_count_settings),
                        value = Formatters.count(dataset.activityCount),
                    )
                    GeoDivider()
                    GeoMetaRow(
                        label = stringResource(R.string.relationship_count_settings),
                        value = Formatters.count(dataset.relationshipCount),
                    )
                }
                SettingsSection(title = stringResource(R.string.settings_regional_section)) {
                    GeoMetaRow(
                        label = stringResource(R.string.display_time),
                        value = stringResource(R.string.display_zone, dataset.metadata.timeZone),
                    )
                    GeoDivider()
                    GeoMetaRow(
                        label = stringResource(R.string.first_date),
                        value = dataset.firstDate?.let(Formatters::fullDay) ?: stringResource(R.string.selected_none),
                    )
                    GeoDivider()
                    GeoMetaRow(
                        label = stringResource(R.string.last_date),
                        value = dataset.lastDate?.let(Formatters::fullDay) ?: stringResource(R.string.selected_none),
                    )
                }
                SettingsSection(title = stringResource(R.string.settings_attribution_section)) {
                    GeoMetaRow(
                        label = stringResource(R.string.attribution),
                        value = stringResource(R.string.attribution_value),
                    )
                    GeoDivider()
                    GeoMetaRow(
                        label = stringResource(R.string.font_license_label),
                        value = stringResource(R.string.font_license),
                    )
                }
                SettingsSection(title = stringResource(R.string.settings_application_section)) {
                    GeoMetaRow(
                        label = stringResource(R.string.app_version),
                        value = stringResource(R.string.app_version_value),
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsSection(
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
