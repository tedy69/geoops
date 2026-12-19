package com.geoops.app.feature.navigation

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.TableChart
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.geoops.app.R
import com.geoops.app.core.designsystem.component.GeoDivider
import com.geoops.app.core.designsystem.theme.GeoDimens
import com.geoops.app.core.designsystem.theme.GeoIcons
import com.geoops.app.core.designsystem.theme.GeoLight
import com.geoops.app.core.designsystem.theme.GeoRadius
import com.geoops.app.core.designsystem.theme.GeoSpace
import com.geoops.app.domain.model.Selection
import com.geoops.app.domain.model.ThemeMode
import com.geoops.app.feature.comparison.ComparisonSheet
import com.geoops.app.feature.comparison.ComparisonViewModel
import com.geoops.app.feature.dashboard.DashboardScreen
import com.geoops.app.feature.data.DataScreen
import com.geoops.app.feature.detail.DetailScreen
import com.geoops.app.feature.detail.DetailViewModel
import com.geoops.app.feature.filters.FilterSheet
import com.geoops.app.feature.map.MapRoute
import com.geoops.app.feature.network.NetworkRoute
import com.geoops.app.feature.playback.LocalPlaybackBinding
import com.geoops.app.feature.playback.PlaybackBinding
import com.geoops.app.feature.playback.PlaybackUiActions
import com.geoops.app.feature.settings.SettingsScreen
import com.geoops.app.feature.workspace.WorkspaceViewModel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private object GeoRoutes {
    const val Home = "home"
    const val Map = "map"
    const val Network = "network"
    const val Data = "data"
    const val Settings = "settings"
    const val DetailPattern = "detail/{selectionType}/{id}"
}

private data class BottomDestination(val route: String, val label: Int, val icon: ImageVector)

private val topLevelRoutes = setOf(
    GeoRoutes.Home,
    GeoRoutes.Map,
    GeoRoutes.Network,
    GeoRoutes.Data,
)

@Composable
fun GeoOpsApp(
    themeMode: ThemeMode = ThemeMode.System,
    onThemeModeChange: (ThemeMode) -> Unit = {},
) {
    val navController = rememberNavController()
    val viewModel: WorkspaceViewModel = hiltViewModel()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val showBottomBar = currentRoute in topLevelRoutes
    var filtersOpen by rememberSaveable { mutableStateOf(false) }
    var comparisonOpen by rememberSaveable { mutableStateOf(false) }
    val comparisonViewModel: ComparisonViewModel = hiltViewModel()
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_PAUSE || event == Lifecycle.Event.ON_STOP) {
                viewModel.pausePlayback()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(currentRoute) {
        if (currentRoute !in topLevelRoutes) viewModel.pausePlayback()
    }
    val playbackBinding = remember(viewModel) {
        PlaybackBinding(
            state = viewModel.playbackState,
            actions = PlaybackUiActions(
                onToggleOpen = viewModel::togglePlaybackPanel,
                onPlayPause = viewModel::togglePlayback,
                onReset = viewModel::resetPlayback,
                onSeek = viewModel::seekPlayback,
                onSpeed = viewModel::setPlaybackSpeed,
                onClose = viewModel::closePlayback,
            ),
        )
    }

    val navigateTop: (String) -> Unit = { target ->
        navController.navigate(target) {
            popUpTo(GeoRoutes.Home) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }
    val openDetail: (Selection) -> Unit = { selection ->
        navController.navigate(detailRoute(selection))
    }
    val openFilters = { filtersOpen = true }

    CompositionLocalProvider(LocalPlaybackBinding provides playbackBinding) {
        Column(Modifier.fillMaxSize().background(GeoLight.SurfaceCanvas).imePadding()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                NavHost(
                    navController = navController,
                    startDestination = GeoRoutes.Home,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    composable(GeoRoutes.Home) {
                        val content by viewModel.workspaceState.collectAsStateWithLifecycle()
                        DashboardScreen(
                            state = content,
                            onOpenFilters = openFilters,
                            onClearFilters = viewModel::clearFilters,
                            onRetry = viewModel::retryWorkspace,
                            onOpenSettings = { navController.navigate(GeoRoutes.Settings) },
                            onOpenComparison = { comparisonOpen = true },
                        )
                    }
                    composable(GeoRoutes.Map) {
                        val content by viewModel.workspaceState.collectAsStateWithLifecycle()
                        val playbackOpen by remember(viewModel) {
                            viewModel.playbackState.map { it.open }.distinctUntilChanged()
                        }.collectAsStateWithLifecycle(initialValue = false)
                        MapRoute(
                            state = content,
                            preserveCamera = playbackOpen,
                            onOpenFilters = openFilters,
                            onClearFilters = viewModel::clearFilters,
                            onOpenSelection = openDetail,
                            onRetryWorkspace = viewModel::retryWorkspace,
                        )
                    }
                    composable(GeoRoutes.Network) {
                        val content by viewModel.workspaceState.collectAsStateWithLifecycle()
                        NetworkRoute(
                            state = content,
                            onOpenFilters = openFilters,
                            onClearFilters = viewModel::clearFilters,
                            onOpenData = { navigateTop(GeoRoutes.Data) },
                            onOpenSelection = openDetail,
                            onRetryWorkspace = viewModel::retryWorkspace,
                        )
                    }
                    composable(GeoRoutes.Data) {
                        val datasetState by viewModel.datasetState.collectAsStateWithLifecycle()
                        val filter by viewModel.filterState.collectAsStateWithLifecycle()
                        val tableState by viewModel.tableState.collectAsStateWithLifecycle()
                        DataScreen(
                            datasetState = datasetState,
                            filter = filter,
                            tableState = tableState,
                            onOpenFilters = openFilters,
                            onSearchChange = viewModel::onSearchChange,
                            onSubmitSearch = viewModel::submitSearch,
                            onClearSearch = viewModel::clearSearch,
                            onSort = viewModel::sortBy,
                            onToggleSortDirection = viewModel::toggleSortDirection,
                            onPage = viewModel::requestPage,
                            onRetry = viewModel::retryTable,
                            onOpenRecord = { activity -> openDetail(Selection.Activity(activity.id)) },
                        )
                    }
                    composable(GeoRoutes.Settings) {
                        val datasetState by viewModel.datasetState.collectAsStateWithLifecycle()
                        SettingsScreen(
                            dataset = datasetState.dataset,
                            themeMode = themeMode,
                            onThemeModeChange = onThemeModeChange,
                            onBack = { navController.popBackStack() },
                        )
                    }
                    composable(
                        route = GeoRoutes.DetailPattern,
                        arguments = listOf(
                            navArgument("selectionType") { type = NavType.StringType },
                            navArgument("id") { type = NavType.StringType },
                        ),
                    ) { entry ->
                        val detailViewModel: DetailViewModel = hiltViewModel(entry)
                        val detailState by detailViewModel.state.collectAsStateWithLifecycle()
                        DetailScreen(
                            state = detailState,
                            onBack = { navController.popBackStack() },
                            onOpenSelection = openDetail,
                            onRetry = detailViewModel::retry,
                        )
                    }
                }
            }
            if (showBottomBar) {
                GeoBottomBar(
                    currentRoute = currentRoute,
                    onSelect = navigateTop,
                )
            }
        }
    }

    if (filtersOpen) {
        FilterSheetHost(viewModel = viewModel, onDismiss = { filtersOpen = false })
    }
    if (comparisonOpen) {
        ComparisonSheetHost(
            viewModel = viewModel,
            comparisonViewModel = comparisonViewModel,
            onDismiss = {
                comparisonOpen = false
                comparisonViewModel.clear()
            },
        )
    }
}

@Composable
private fun FilterSheetHost(
    viewModel: WorkspaceViewModel,
    onDismiss: () -> Unit,
) {
    val datasetState by viewModel.datasetState.collectAsStateWithLifecycle()
    val filter by viewModel.filterState.collectAsStateWithLifecycle()
    val dataset = datasetState.dataset ?: return
    FilterSheet(
        dataset = dataset,
        currentFilter = filter,
        onDismiss = onDismiss,
        onApply = { next ->
            viewModel.applyFilter(next)
            onDismiss()
        },
    )
}

@Composable
private fun ComparisonSheetHost(
    viewModel: WorkspaceViewModel,
    comparisonViewModel: ComparisonViewModel,
    onDismiss: () -> Unit,
) {
    val datasetState by viewModel.datasetState.collectAsStateWithLifecycle()
    val filter by viewModel.filterState.collectAsStateWithLifecycle()
    val comparisonState by comparisonViewModel.state.collectAsStateWithLifecycle()
    val dataset = datasetState.dataset ?: return
    ComparisonSheet(
        dataset = dataset,
        appliedFilter = filter,
        state = comparisonState,
        onCompare = comparisonViewModel::compare,
        onDismiss = onDismiss,
    )
}

private fun detailRoute(selection: Selection): String {
    val type: String
    val id: String
    when (selection) {
        is Selection.Activity -> {
            type = "activity"
            id = selection.id
        }
        is Selection.Asset -> {
            type = "asset"
            id = selection.id
        }
        is Selection.Facility -> {
            type = "facility"
            id = selection.id
        }
    }
    return "detail/$type/${Uri.encode(id)}"
}

@Composable
private fun GeoBottomBar(currentRoute: String?, onSelect: (String) -> Unit) {
    val destinations = listOf(
        BottomDestination(GeoRoutes.Home, R.string.nav_home, Icons.Outlined.Home),
        BottomDestination(GeoRoutes.Map, R.string.nav_map, Icons.Outlined.Map),
        BottomDestination(GeoRoutes.Network, R.string.nav_network, Icons.Outlined.Hub),
        BottomDestination(GeoRoutes.Data, R.string.nav_data, Icons.Outlined.TableChart),
    )
    val fontScale = LocalDensity.current.fontScale
    // Four equal destinations stay single-line; cap label scale so large accessibility fonts fit without clipping.
    val labelScaleFactor = minOf(1f, 1.5f / fontScale.coerceAtLeast(1f))
    val baseLabelStyle = MaterialTheme.typography.labelMedium.copy(
        fontSize = 12.sp * labelScaleFactor,
        lineHeight = 16.sp * labelScaleFactor,
    )
    Column(Modifier.fillMaxWidth().background(GeoLight.SurfaceCanvas)) {
        GeoDivider()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = GeoSpace.S4),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            destinations.forEach { destination ->
                val selected = currentRoute == destination.route
                val label = stringResource(destination.label)
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = GeoDimens.BottomNavMinHeight)
                        .selectable(
                            selected = selected,
                            role = Role.Tab,
                            onClick = { onSelect(destination.route) },
                        )
                        .testTag("nav_${destination.route}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 20.dp, height = 2.dp)
                            .background(
                                if (selected) GeoLight.BorderSelected else Color.Transparent,
                                RoundedCornerShape(GeoRadius.R4),
                            ),
                    )
                    Spacer(Modifier.height(GeoSpace.S8))
                    Icon(
                        imageVector = destination.icon,
                        contentDescription = null,
                        tint = if (selected) GeoLight.TextPrimary else GeoLight.TextSecondary,
                        modifier = Modifier.size(GeoIcons.Action),
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = label,
                        style = baseLabelStyle,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) GeoLight.TextPrimary else GeoLight.TextSecondary,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
