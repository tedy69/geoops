package com.geoops.app.feature.map

import android.graphics.PointF
import android.graphics.RectF
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.core.graphics.toColorInt
import com.geoops.app.core.designsystem.theme.GeoLight
import com.geoops.app.data.local.geo.MapPalette
import com.geoops.app.domain.geo.GeoBounds
import com.geoops.app.domain.model.Coordinates
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.geometry.LatLngBounds
import org.maplibre.android.MapLibre
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.style.expressions.Expression
import org.maplibre.android.style.layers.CircleLayer
import org.maplibre.android.style.layers.FillLayer
import org.maplibre.android.style.layers.Property
import org.maplibre.android.style.layers.PropertyFactory
import org.maplibre.android.style.sources.GeoJsonOptions
import org.maplibre.android.style.sources.GeoJsonSource
import org.maplibre.geojson.Point

data class MapFocusRequest(
    val id: Int,
    val latitude: Double,
    val longitude: Double,
    val zoom: Double = 12.5,
)

data class MapZoomRequest(
    val id: Int,
    val zoomIn: Boolean,
)

private data class MapClusterLabel(
    val x: Float,
    val y: Float,
    val count: Int,
)

@Composable
fun MapLibreMapHost(
    rendererKey: Int,
    styleJson: String,
    scene: MapScene?,
    preserveCamera: Boolean,
    layer: MapLayer,
    selectedActivityId: String?,
    selectedCoordinates: Coordinates?,
    fitRequest: Int,
    followScope: Boolean,
    savedCamera: MapCameraSnapshot?,
    focusRequest: MapFocusRequest?,
    zoomRequest: MapZoomRequest?,
    onCameraIdle: (MapCameraSnapshot) -> Unit,
    onUserCameraMove: () -> Unit,
    onMapError: (String) -> Unit,
    onActivityTap: (String) -> Unit,
    onRegionTap: (String, String, Int) -> Unit,
    onEmptyMapTap: () -> Unit,
    onFocusHandled: () -> Unit,
    mapDescription: String,
    modifier: Modifier = Modifier,
) {
    key(rendererKey) {
        MapHostContent(
            styleJson = styleJson,
            scene = scene,
            preserveCamera = preserveCamera,
            layer = layer,
            selectedActivityId = selectedActivityId,
            selectedCoordinates = selectedCoordinates,
            fitRequest = fitRequest,
            followScope = followScope,
            savedCamera = savedCamera,
            focusRequest = focusRequest,
            zoomRequest = zoomRequest,
            onCameraIdle = onCameraIdle,
            onUserCameraMove = onUserCameraMove,
            onMapError = onMapError,
            onActivityTap = onActivityTap,
            onRegionTap = onRegionTap,
            onEmptyMapTap = onEmptyMapTap,
            onFocusHandled = onFocusHandled,
            mapDescription = mapDescription,
            modifier = modifier,
        )
    }
}

@Composable
private fun MapHostContent(
    styleJson: String,
    scene: MapScene?,
    preserveCamera: Boolean,
    layer: MapLayer,
    selectedActivityId: String?,
    selectedCoordinates: Coordinates?,
    fitRequest: Int,
    followScope: Boolean,
    savedCamera: MapCameraSnapshot?,
    focusRequest: MapFocusRequest?,
    zoomRequest: MapZoomRequest?,
    onCameraIdle: (MapCameraSnapshot) -> Unit,
    onUserCameraMove: () -> Unit,
    onMapError: (String) -> Unit,
    onActivityTap: (String) -> Unit,
    onRegionTap: (String, String, Int) -> Unit,
    onEmptyMapTap: () -> Unit,
    onFocusHandled: () -> Unit,
    mapDescription: String,
    modifier: Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mapView = remember {
        MapLibre.getInstance(context.applicationContext)
        MapView(context).apply { onCreate(null) }
    }
    var map by remember { mutableStateOf<MapLibreMap?>(null) }
    var style by remember { mutableStateOf<Style?>(null) }
    var clusterMarkers by remember { mutableStateOf<List<MapClusterLabel>>(emptyList()) }
    var clusterRefreshToken by remember { mutableIntStateOf(0) }
    val currentLayer by rememberUpdatedState(layer)
    val currentOnCameraIdle by rememberUpdatedState(onCameraIdle)
    val currentOnUserCameraMove by rememberUpdatedState(onUserCameraMove)
    val currentOnMapError by rememberUpdatedState(onMapError)
    val currentOnActivityTap by rememberUpdatedState(onActivityTap)
    val currentOnRegionTap by rememberUpdatedState(onRegionTap)
    val currentOnEmptyMapTap by rememberUpdatedState(onEmptyMapTap)
    val currentOnFocusHandled by rememberUpdatedState(onFocusHandled)

    DisposableEffect(lifecycleOwner, mapView) {
        var destroyed = false
        fun destroyMapView() {
            if (destroyed || mapView.isDestroyed) return
            destroyed = true
            mapView.onPause()
            mapView.onStop()
            mapView.onDestroy()
        }
        val observer = LifecycleEventObserver { _, event ->
            if (destroyed) return@LifecycleEventObserver
            when (event) {
                Lifecycle.Event.ON_START -> mapView.onStart()
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                Lifecycle.Event.ON_STOP -> mapView.onStop()
                Lifecycle.Event.ON_DESTROY -> destroyMapView()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) mapView.onStart()
        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) mapView.onResume()
        mapView.addOnDidFailLoadingMapListener {
            currentOnMapError("The map could not render. Retry to reload the local map.")
        }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            destroyMapView()
        }
    }

    LaunchedEffect(mapView) {
        mapView.getMapAsync { readyMap ->
            map = readyMap
            readyMap.uiSettings.apply {
                setCompassEnabled(false)
                setLogoEnabled(false)
                setAttributionEnabled(false)
                setRotateGesturesEnabled(false)
                setTiltGesturesEnabled(false)
                setZoomGesturesEnabled(true)
                setScrollGesturesEnabled(true)
                setDoubleTapGesturesEnabled(true)
                setQuickZoomGesturesEnabled(true)
            }
            readyMap.setMinZoomPreference(2.4)
            readyMap.setMaxZoomPreference(16.0)
            readyMap.addOnCameraMoveStartedListener { reason ->
                clusterRefreshToken += 1
                clusterMarkers = emptyList()
                if (reason == MapLibreMap.OnCameraMoveStartedListener.REASON_API_GESTURE) {
                    currentOnUserCameraMove()
                }
            }
            readyMap.addOnCameraIdleListener {
                val target = readyMap.cameraPosition.target ?: return@addOnCameraIdleListener
                currentOnCameraIdle(
                    MapCameraSnapshot(
                        latitude = target.latitude,
                        longitude = target.longitude,
                        zoom = readyMap.cameraPosition.zoom,
                    ),
                )
                val token = clusterRefreshToken + 1
                clusterRefreshToken = token
                listOf(140L, 360L, 720L).forEach { delayMs ->
                    mapView.postDelayed({
                        if (!mapView.isDestroyed && token == clusterRefreshToken) {
                            val currentStyle = style
                            val markers = if (currentStyle != null && currentLayer == MapLayer.Markers) {
                                queryClusterMarkers(readyMap)
                            } else {
                                emptyList()
                            }
                            if (markers.isNotEmpty() || delayMs == 720L) clusterMarkers = markers
                        }
                    }, delayMs)
                }
            }
            readyMap.addOnMapClickListener { latLng ->
                handleMapTap(
                    map = readyMap,
                    style = style,
                    mapView = mapView,
                    layer = currentLayer,
                    latLng = latLng,
                    onActivityTap = currentOnActivityTap::invoke,
                    onRegionTap = currentOnRegionTap::invoke,
                    onEmptyMapTap = currentOnEmptyMapTap::invoke,
                    onUserCameraMove = currentOnUserCameraMove::invoke,
                )
                true
            }
        }
    }

    LaunchedEffect(map, styleJson) {
        val readyMap = map ?: return@LaunchedEffect
        if (style != null || styleJson.isBlank()) return@LaunchedEffect
        readyMap.setStyle(Style.Builder().fromJson(styleJson)) { loaded ->
            style = loaded
            recreateClusteredSource(loaded)
            applyLayerVisibility(loaded, currentLayer)
            loaded.getSourceAs<GeoJsonSource>("activities")?.setGeoJson(MapSceneBuilder.activityFeaturesJson(emptyList()))
            loaded.getSourceAs<GeoJsonSource>("activityPoints")?.setGeoJson(MapSceneBuilder.activityFeaturesJson(emptyList()))
            loaded.getSourceAs<GeoJsonSource>("selectedActivity")
                ?.setGeoJson(MapSceneBuilder.selectedActivityJson(null, null))
        }
    }

    LaunchedEffect(style, scene) {
        val loadedStyle = style ?: return@LaunchedEffect
        val loadedScene = scene ?: return@LaunchedEffect
        loadedStyle.getSourceAs<GeoJsonSource>("activities")?.setGeoJson(loadedScene.activityFeaturesJson)
        loadedStyle.getSourceAs<GeoJsonSource>("activityPoints")?.setGeoJson(loadedScene.activityFeaturesJson)
        loadedStyle.getSourceAs<GeoJsonSource>("regions")?.setGeoJson(loadedScene.regionFeaturesJson)
        loadedStyle.getLayerAs<FillLayer>("region-fill")
            ?.setProperties(PropertyFactory.fillColor(regionFillExpression(loadedScene.regionBins)))
        kotlinx.coroutines.delay(300)
        val readyMap = map ?: return@LaunchedEffect
        clusterMarkers = queryClusterMarkers(readyMap)
    }

    LaunchedEffect(style, layer) {
        val loadedStyle = style ?: return@LaunchedEffect
        applyLayerVisibility(loadedStyle, layer)
        if (layer == MapLayer.Markers) {
            listOf(140L, 360L, 720L).forEach { delayMs ->
                kotlinx.coroutines.delay(delayMs)
                map?.let { readyMap ->
                    val markers = queryClusterMarkers(readyMap)
                    if (markers.isNotEmpty()) clusterMarkers = markers
                }
            }
        } else {
            clusterMarkers = emptyList()
        }
    }

    LaunchedEffect(style, selectedActivityId, selectedCoordinates) {
        val loadedStyle = style ?: return@LaunchedEffect
        loadedStyle.getSourceAs<GeoJsonSource>("selectedActivity")
            ?.setGeoJson(MapSceneBuilder.selectedActivityJson(selectedActivityId, selectedCoordinates))
    }

    var handledFitRequest by remember { mutableIntStateOf(-1) }
    var handledScene by remember { mutableStateOf<MapScene?>(null) }
    var restoredCamera by remember { mutableStateOf(false) }
    LaunchedEffect(style, scene, fitRequest, followScope, preserveCamera) {
        val readyMap = map ?: return@LaunchedEffect
        if (style == null) return@LaunchedEffect
        val loadedScene = scene ?: return@LaunchedEffect
        if (!restoredCamera && !followScope && savedCamera != null) {
            readyMap.moveCamera(
                CameraUpdateFactory.newCameraPosition(
                    CameraPosition.Builder()
                        .target(LatLng(savedCamera.latitude, savedCamera.longitude))
                        .zoom(savedCamera.zoom)
                        .build(),
                ),
            )
            restoredCamera = true
            handledFitRequest = fitRequest
            handledScene = loadedScene
        } else if (fitRequest != handledFitRequest || (followScope && !preserveCamera && loadedScene !== handledScene)) {
            fitToBounds(readyMap, loadedScene.bounds, mapView)
            handledFitRequest = fitRequest
            handledScene = loadedScene
            restoredCamera = true
        } else {
            handledScene = loadedScene
        }
    }

    var handledFocusRequest by remember { mutableIntStateOf(-1) }
    LaunchedEffect(style, focusRequest) {
        val readyMap = map ?: return@LaunchedEffect
        if (style == null) return@LaunchedEffect
        val request = focusRequest ?: return@LaunchedEffect
        if (request.id == handledFocusRequest) return@LaunchedEffect
        handledFocusRequest = request.id
        readyMap.animateCamera(
            CameraUpdateFactory.newLatLngZoom(LatLng(request.latitude, request.longitude), request.zoom),
            420,
        )
        currentOnFocusHandled()
    }

    var handledZoomRequest by remember { mutableIntStateOf(-1) }
    LaunchedEffect(style, zoomRequest) {
        val readyMap = map ?: return@LaunchedEffect
        if (style == null) return@LaunchedEffect
        val request = zoomRequest ?: return@LaunchedEffect
        if (request.id == handledZoomRequest) return@LaunchedEffect
        handledZoomRequest = request.id
        readyMap.animateCamera(
            if (request.zoomIn) CameraUpdateFactory.zoomIn() else CameraUpdateFactory.zoomOut(),
            220,
        )
    }

    Box(modifier = modifier.semantics { contentDescription = mapDescription }) {
        AndroidView(
            factory = { mapView },
            modifier = Modifier.fillMaxSize(),
        )
        if (layer == MapLayer.Markers && clusterMarkers.isNotEmpty()) {
            val textMeasurer = rememberTextMeasurer()
            val fontScale = LocalDensity.current.fontScale.takeIf { it.isFinite() && it > 0f } ?: 1f
            val renderedScale = fontScale.coerceIn(1f, 1.3f)
            val labelStyle = MaterialTheme.typography.labelSmall.copy(
                color = GeoLight.MapCanvas,
                fontWeight = FontWeight.SemiBold,
                fontSize = (11f * renderedScale / fontScale).sp,
            )
            Canvas(Modifier.matchParentSize()) {
                clusterMarkers.forEach { marker ->
                    val layout = textMeasurer.measure(
                        text = marker.count.toString(),
                        style = labelStyle,
                    )
                    drawText(
                        textLayoutResult = layout,
                        topLeft = Offset(
                            x = marker.x - layout.size.width / 2f,
                            y = marker.y - layout.size.height / 2f,
                        ),
                    )
                }
            }
        }
    }
}

private fun queryClusterMarkers(map: MapLibreMap): List<MapClusterLabel> {
    val viewport = RectF(0f, 0f, map.width.toFloat(), map.height.toFloat())
    val features = runCatching { map.queryRenderedFeatures(viewport, "clusters") }.getOrNull().orEmpty()
    val labels = mutableListOf<MapClusterLabel>()
    val seen = mutableSetOf<Pair<Int, Int>>()
    features.forEach { feature ->
        if (!feature.hasProperty("point_count")) return@forEach
        val point = feature.geometry() as? Point ?: return@forEach
        val count = feature.getNumberProperty("point_count")?.toInt() ?: return@forEach
        val screen = map.projection.toScreenLocation(LatLng(point.latitude(), point.longitude()))
        if (screen.x < -40f || screen.y < -40f || screen.x > map.width + 40f || screen.y > map.height + 40f) {
            return@forEach
        }
        val cell = Pair((screen.x / 12f).toInt(), (screen.y / 12f).toInt())
        if (seen.add(cell)) labels += MapClusterLabel(screen.x, screen.y, count)
    }
    return labels.take(60)
}

private fun recreateClusteredSource(style: Style) {
    listOf("cluster-count", "clusters", "unclustered-point").forEach { id ->
        if (style.getLayer(id) != null) style.removeLayer(id)
    }
    if (style.getSource("activities") != null) style.removeSource("activities")
    val source = GeoJsonSource(
        "activities",
        MapStyleBuilder.emptyFeatureCollectionJson(),
        GeoJsonOptions()
            .withCluster(true)
            .withClusterRadius(42)
            .withClusterMaxZoom(13),
    )
    style.addSource(source)
    val unclustered = CircleLayer("unclustered-point", "activities")
        .withFilter(Expression.not(Expression.has("point_count")))
        .withProperties(
            PropertyFactory.circleRadius(
                Expression.interpolate(
                    Expression.linear(),
                    Expression.zoom(),
                    Expression.stop(3, 2.5),
                    Expression.stop(10, 4.5),
                ),
            ),
            PropertyFactory.circleColor(MapPalette.support.toColorInt()),
            PropertyFactory.circleStrokeColor(MapPalette.canvas.toColorInt()),
            PropertyFactory.circleStrokeWidth(1f),
        )
    style.addLayerBelow(unclustered, "selected-ring")
    val clusters = CircleLayer("clusters", "activities")
        .withFilter(Expression.has("point_count"))
        .withProperties(
            PropertyFactory.circleColor(
                Expression.step(
                    Expression.get("point_count"),
                    Expression.color(MapPalette.ink.toColorInt()),
                    Expression.stop(20, Expression.color(MapPalette.densityMid.toColorInt())),
                    Expression.stop(100, Expression.color(MapPalette.support.toColorInt())),
                ),
            ),
            PropertyFactory.circleRadius(
                Expression.step(
                    Expression.get("point_count"),
                    Expression.literal(10),
                    Expression.stop(20, Expression.literal(13)),
                    Expression.stop(100, Expression.literal(17)),
                ),
            ),
            PropertyFactory.circleStrokeColor(MapPalette.canvas.toColorInt()),
            PropertyFactory.circleStrokeWidth(2f),
        )
    style.addLayerBelow(clusters, "unclustered-point")
}

private fun applyLayerVisibility(style: Style, layer: MapLayer) {
    val markers = layer == MapLayer.Markers
    val density = layer == MapLayer.Density
    val regions = layer == MapLayer.Regions
    listOf("clusters", "cluster-count", "unclustered-point", "selected-ring", "selected-point").forEach { id ->
        style.getLayer(id)?.setProperties(
            PropertyFactory.visibility(if (markers) Property.VISIBLE else Property.NONE),
        )
    }
    style.getLayer("density")?.setProperties(
        PropertyFactory.visibility(if (density) Property.VISIBLE else Property.NONE),
    )
    style.getLayer("region-fill")?.setProperties(
        PropertyFactory.visibility(if (regions) Property.VISIBLE else Property.NONE),
    )
}

private fun regionFillExpression(bins: List<MapRegionBin>): Expression {
    val defaultColor = Expression.color(MapPalette.land.toColorInt())
    if (bins.isEmpty()) return defaultColor
    val stops = bins
        .filter { it.start > 0 }
        .map { bin -> Expression.stop(bin.start, Expression.color(bin.colorHex.toColorInt())) }
        .toTypedArray()
    return Expression.step(
        Expression.coalesce(Expression.get("activityCount"), Expression.literal(0)),
        defaultColor,
        *stops,
    )
}

private fun handleMapTap(
    map: MapLibreMap,
    style: Style?,
    mapView: MapView,
    layer: MapLayer,
    latLng: LatLng,
    onActivityTap: (String) -> Unit,
    onRegionTap: (String, String, Int) -> Unit,
    onEmptyMapTap: () -> Unit,
    onUserCameraMove: () -> Unit,
) {
    val density = mapView.resources.displayMetrics.density
    val screen = map.projection.toScreenLocation(latLng)
    val radius = 22f * density
    val rect = RectF(screen.x - radius, screen.y - radius, screen.x + radius, screen.y + radius)
    when (layer) {
        MapLayer.Markers -> {
            val features = map.queryRenderedFeatures(rect, "clusters", "cluster-count", "unclustered-point")
            val cluster = features.firstOrNull { it.hasProperty("point_count") }
            if (cluster != null) {
                val point = cluster.geometry() as? Point
                val target = if (point != null) LatLng(point.latitude(), point.longitude()) else latLng
                val source = style?.getSourceAs<GeoJsonSource>("activities")
                val expansion = runCatching { source?.getClusterExpansionZoom(cluster) }.getOrNull()
                val zoom = (expansion?.toDouble() ?: (map.cameraPosition.zoom + 2.0)).coerceAtMost(16.0)
                onUserCameraMove()
                map.animateCamera(CameraUpdateFactory.newLatLngZoom(target, zoom), 420)
            } else {
                val pointFeature = features.firstOrNull { it.hasProperty("activityId") }
                val activityId = pointFeature?.getStringProperty("activityId")
                if (activityId != null) onActivityTap(activityId) else onEmptyMapTap()
            }
        }
        MapLayer.Regions -> {
            val features = map.queryRenderedFeatures(rect, "region-fill")
            val region = features.firstOrNull { it.hasProperty("code") }
            val code = region?.getStringProperty("code")
            if (code != null) {
                val name = region.getStringProperty("name") ?: code
                val count = region.getNumberProperty("activityCount")?.toInt() ?: 0
                onRegionTap(code, name, count)
            } else {
                onEmptyMapTap()
            }
        }
        MapLayer.Density -> onEmptyMapTap()
    }
}

private fun fitToBounds(map: MapLibreMap, bounds: GeoBounds, mapView: MapView) {
    val spanLon = bounds.east - bounds.west
    val spanLat = bounds.north - bounds.south
    if (spanLon < 0.0001 || spanLat < 0.0001) {
        map.animateCamera(
            CameraUpdateFactory.newLatLngZoom(LatLng(bounds.north, bounds.west), 9.0),
            450,
        )
        return
    }
    val density = mapView.resources.displayMetrics.density
    val sidePadding = (44f * density).toInt().coerceAtLeast(24)
    val topPadding = (68f * density).toInt().coerceAtLeast(32)
    val bottomPadding = (104f * density).toInt().coerceAtLeast(48)
    val latLngBounds = LatLngBounds.Builder()
        .include(LatLng(bounds.north, bounds.west))
        .include(LatLng(bounds.north, bounds.east))
        .include(LatLng(bounds.south, bounds.west))
        .include(LatLng(bounds.south, bounds.east))
        .build()
    map.animateCamera(
        CameraUpdateFactory.newLatLngBounds(
            latLngBounds,
            sidePadding,
            topPadding,
            sidePadding,
            bottomPadding,
        ),
        450,
    )
}
