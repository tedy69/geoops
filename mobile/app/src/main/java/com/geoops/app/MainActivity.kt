package com.geoops.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val surface = GeoLight.SurfaceCanvas.toArgb()
        val barStyle = SystemBarStyle.light(surface, GeoLight.TextPrimary.toArgb())
        enableEdgeToEdge(statusBarStyle = barStyle, navigationBarStyle = barStyle)
        setContent { GeoOpsTheme { DatasetScreen() } }
    }
}

@Serializable
private data class DatasetMetadata(
    val schemaVersion: Int,
    val datasetId: String,
    val datasetVersion: Int,
    val label: String,
    val synthetic: Boolean,
    val provenance: String,
    val timeZone: String,
)

private sealed interface DatasetState {
    data object Loading : DatasetState
    data object Error : DatasetState
    data class Ready(val dataset: DatasetMetadata) : DatasetState
}

@Composable
private fun DatasetScreen() {
    val assets = LocalContext.current.assets
    var attempt by rememberSaveable { mutableIntStateOf(0) }
    val state by produceState<DatasetState>(DatasetState.Loading, attempt) {
        value = DatasetState.Loading
        value = withContext(Dispatchers.IO) {
            try {
                val metadata = assets.open("geoops/datasets/demo.metadata.json").bufferedReader().use {
                    Json.decodeFromString<DatasetMetadata>(it.readText())
                }
                require(metadata.schemaVersion == 1 && metadata.datasetVersion > 0)
                require(metadata.label.isNotBlank() && metadata.timeZone == "Asia/Jakarta")
                require(metadata.datasetId.isNotBlank() && metadata.provenance.isNotBlank())
                DatasetState.Ready(metadata)
            } catch (_: IOException) {
                DatasetState.Error
            } catch (_: IllegalArgumentException) {
                DatasetState.Error
            }
        }
    }

    Surface(color = GeoLight.SurfaceCanvas, modifier = Modifier.fillMaxSize()) {
        Column(Modifier.windowInsetsPadding(WindowInsets.safeDrawing).verticalScroll(rememberScrollState())) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = GeoSpace.S16, vertical = GeoSpace.S12),
                horizontalArrangement = Arrangement.spacedBy(GeoSpace.S12),
            ) {
                Text(stringResource(R.string.app_name), fontWeight = FontWeight.Bold, modifier = Modifier.alignByBaseline())
                Text(
                    stringResource(R.string.workspace),
                    style = MaterialTheme.typography.bodyMedium,
                    color = GeoLight.TextSecondary,
                    modifier = Modifier.alignByBaseline(),
                )
            }
            HorizontalDivider(color = GeoLight.Divider)

            Column(Modifier.fillMaxWidth().padding(horizontal = GeoSpace.S16, vertical = GeoSpace.S24)) {
                HorizontalDivider(thickness = 2.dp, color = GeoLight.BorderSelected)
                Text(
                    text = stringResource(R.string.bundled_dataset),
                    style = MaterialTheme.typography.bodyMedium,
                    color = GeoLight.TextSecondary,
                    modifier = Modifier.padding(top = GeoSpace.S16, bottom = GeoSpace.S4),
                )
                when (val current = state) {
                    is DatasetState.Ready -> DatasetDetails(current.dataset)
                    DatasetState.Loading -> DatasetMessage(R.string.loading_dataset)
                    DatasetState.Error -> {
                        DatasetMessage(R.string.dataset_error)
                        DatasetButton(R.string.retry, onClick = { attempt++ }, modifier = Modifier.padding(top = GeoSpace.S8))
                    }
                }
            }
        }
    }
}

@Composable
private fun DatasetMessage(message: Int) {
    Text(
        stringResource(message),
        modifier = Modifier.padding(vertical = GeoSpace.S12).semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
private fun DatasetDetails(dataset: DatasetMetadata) {
    var expanded by rememberSaveable(dataset.datasetId) { mutableStateOf(false) }
    Text(dataset.label, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.semantics { heading() })
    Column(Modifier.padding(top = GeoSpace.S16)) {
        MetadataField(R.string.source, stringResource(if (dataset.synthetic) R.string.synthetic_dataset else R.string.local_dataset))
        MetadataField(R.string.display_time, stringResource(R.string.display_zone, dataset.timeZone))
    }
    DatasetButton(
        label = if (expanded) R.string.hide_provenance else R.string.data_provenance,
        onClick = { expanded = !expanded },
        modifier = Modifier.padding(top = GeoSpace.S12),
    )
    if (expanded) {
        Text(dataset.provenance, color = GeoLight.TextSecondary, modifier = Modifier.padding(top = GeoSpace.S8))
    }
}

@Composable
private fun DatasetButton(label: Int, onClick: () -> Unit, modifier: Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val border = if (focused) BorderStroke(2.dp, GeoLight.FocusRing) else BorderStroke(1.dp, GeoLight.BorderControl)
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        interactionSource = interaction,
        colors = ButtonDefaults.outlinedButtonColors(contentColor = GeoLight.TextPrimary),
        border = border,
        shape = RoundedCornerShape(GeoRadius.R4),
    ) { Text(stringResource(label)) }
}

@Composable
private fun MetadataField(label: Int, value: String) {
    Column(Modifier.fillMaxWidth().padding(vertical = GeoSpace.S12)) {
        Text(stringResource(label), style = MaterialTheme.typography.bodyMedium, color = GeoLight.TextSecondary)
        Text(value, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = GeoSpace.S4))
    }
    HorizontalDivider(color = GeoLight.Divider)
}
