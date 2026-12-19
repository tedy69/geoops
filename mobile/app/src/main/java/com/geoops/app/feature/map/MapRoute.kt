package com.geoops.app.feature.map

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.geoops.app.domain.model.Selection
import com.geoops.app.domain.model.WorkspaceSnapshot
import com.geoops.app.feature.nearby.NearbySheet
import com.geoops.app.feature.nearby.NearbyViewModel
import com.geoops.app.feature.workspace.WorkspaceContentState

@Composable
fun MapRoute(
    state: WorkspaceContentState,
    preserveCamera: Boolean,
    onOpenFilters: () -> Unit,
    onClearFilters: () -> Unit,
    onOpenSelection: (Selection) -> Unit,
    onRetryWorkspace: () -> Unit,
) {
    val mapViewModel: MapViewModel = hiltViewModel()
    val nearbyViewModel: NearbyViewModel = hiltViewModel()
    val mapState by mapViewModel.state.collectAsStateWithLifecycle()
    val nearbyState by nearbyViewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    var nearbyOpen by rememberSaveable { mutableStateOf(false) }
    var focusSequence by remember { mutableIntStateOf(0) }
    var focusRequest by remember { mutableStateOf<MapFocusRequest?>(null) }
    var focusedAsset by remember { mutableStateOf<MapFocusedAsset?>(null) }

    LaunchedEffect(state.filter) {
        focusedAsset = null
        nearbyViewModel.onFilterChanged(state.filter)
    }
    LaunchedEffect(state.dataset?.revision) {
        if (state.dataset?.revision != null) {
            focusedAsset = null
            focusRequest = null
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        val fine = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarse = grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        when {
            fine -> nearbyViewModel.requestLocation(approximateOnly = false)
            coarse -> nearbyViewModel.requestLocation(approximateOnly = true)
            else -> nearbyViewModel.onPermissionDenied(canAskAgain = activity.canAskLocationAgain())
        }
    }

    val useLocation: () -> Unit = {
        val fine = context.hasPermission(Manifest.permission.ACCESS_FINE_LOCATION)
        val coarse = context.hasPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
        when {
            fine -> nearbyViewModel.requestLocation(approximateOnly = false)
            coarse -> nearbyViewModel.requestLocation(approximateOnly = true)
            else -> permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            )
        }
    }

    val retryPermission: () -> Unit = {
        val fine = context.hasPermission(Manifest.permission.ACCESS_FINE_LOCATION)
        val coarse = context.hasPermission(Manifest.permission.ACCESS_COARSE_LOCATION)
        when {
            fine -> nearbyViewModel.requestLocation(approximateOnly = false)
            coarse -> nearbyViewModel.requestLocation(approximateOnly = true)
            activity.canAskLocationAgain() -> permissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            )
            else -> nearbyViewModel.onPermissionDenied(canAskAgain = false)
        }
    }

    MapScreen(
        state = state,
        mapState = mapState,
        preserveCamera = preserveCamera,
        focusRequest = focusRequest,
        focusedAsset = focusedAsset,
        onWorkspaceChanged = mapViewModel::onWorkspaceChanged,
        onOpenFilters = onOpenFilters,
        onClearFilters = onClearFilters,
        onOpenNearby = { nearbyOpen = true },
        onOpenSelection = onOpenSelection,
        onLayerChange = { layer ->
            focusedAsset = null
            mapViewModel.setLayer(layer)
        },
        onActivitySelected = { activityId ->
            focusedAsset = null
            mapViewModel.selectActivity(activityId)
        },
        onRegionSelected = { code, name, count ->
            focusedAsset = null
            mapViewModel.selectRegion(code, name, count)
        },
        onClearSelection = {
            focusedAsset = null
            mapViewModel.clearSelection()
        },
        onClearFocusedAsset = { focusedAsset = null },
        onRetrySelection = mapViewModel::retrySelection,
        onFit = {
            focusedAsset = null
            mapViewModel.fitToScope()
        },
        onUserCameraMove = mapViewModel::onUserCameraMove,
        onCameraIdle = mapViewModel::onCameraIdle,
        onMapError = mapViewModel::onRendererError,
        onRetryRenderer = mapViewModel::retryRenderer,
        onRetryBase = mapViewModel::loadBaseStyle,
        onRetryScene = mapViewModel::retryScene,
        onRetryWorkspace = onRetryWorkspace,
        onFocusHandled = { focusRequest = null },
    )

    if (nearbyOpen) {
        NearbySheet(
            state = nearbyState,
            onDismiss = {
                nearbyOpen = false
                nearbyViewModel.onSheetDismissed()
            },
            onUseLocation = useLocation,
            onRetryPermission = retryPermission,
            onOpenAppSettings = {
                context.startActivity(
                    Intent(
                        Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", context.packageName, null),
                    ).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) },
                )
            },
            onOpenLocationSettings = {
                context.startActivity(
                    Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    },
                )
            },
            onCancel = nearbyViewModel::cancelLocating,
            onOpenAsset = { assetId ->
                nearbyOpen = false
                focusedAsset = null
                onOpenSelection(Selection.Asset(assetId))
            },
            onShowOnMap = { ranked ->
                nearbyOpen = false
                mapViewModel.onUserCameraMove()
                focusSequence += 1
                focusedAsset = MapFocusedAsset(
                    id = ranked.asset.id,
                    name = ranked.asset.name,
                    coordinates = ranked.asset.coordinates,
                )
                focusRequest = MapFocusRequest(
                    id = focusSequence,
                    latitude = ranked.asset.coordinates.latitude,
                    longitude = ranked.asset.coordinates.longitude,
                    zoom = 14.0,
                )
            },
        )
    }
}

private fun Context.hasPermission(permission: String): Boolean =
    ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

private fun Activity?.canAskLocationAgain(): Boolean {
    val owner = this ?: return true
    return owner.shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION) ||
        owner.shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_COARSE_LOCATION)
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
