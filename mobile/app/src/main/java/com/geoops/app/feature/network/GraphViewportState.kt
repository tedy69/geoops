package com.geoops.app.feature.network

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.geoops.app.domain.graph.GraphInsets
import com.geoops.app.domain.graph.GraphPoint
import com.geoops.app.domain.graph.GraphProjection
import com.geoops.app.domain.graph.GraphSize
import com.geoops.app.domain.graph.GraphViewport

@Stable
class GraphViewportState(initial: GraphViewport = GraphViewport()) {
    var viewport by mutableStateOf(initial)
        private set
    var canvasSize by mutableStateOf(GraphSize(1f, 1f))
        private set

    fun updateCanvasSize(size: GraphSize, insets: GraphInsets) {
        if (size.width <= 0f || size.height <= 0f) return
        canvasSize = size
        viewport = GraphProjection.clamp(viewport, canvasSize, insets)
    }

    fun panBy(deltaX: Float, deltaY: Float, insets: GraphInsets) {
        viewport = GraphProjection.panBy(viewport, deltaX, deltaY, canvasSize, insets)
    }

    fun zoomAround(focus: GraphPoint, factor: Float, insets: GraphInsets) {
        viewport = GraphProjection.zoomAround(viewport, factor, focus, canvasSize, insets)
    }

    fun fit(insets: GraphInsets) {
        viewport = GraphProjection.clamp(GraphViewport(), canvasSize, insets)
    }

    fun focusOn(point: GraphPoint, insets: GraphInsets) {
        viewport = GraphProjection.focusOn(point, viewport, canvasSize, insets)
    }

    fun center(): GraphPoint = GraphPoint(canvasSize.width / 2f, canvasSize.height / 2f)

    companion object {
        val Saver = listSaver<GraphViewportState, Float>(
            save = { state -> listOf(state.viewport.zoom, state.viewport.panX, state.viewport.panY) },
            restore = { values ->
                GraphViewportState(GraphViewport(zoom = values[0], panX = values[1], panY = values[2]))
            },
        )
    }
}

@Composable
fun rememberGraphViewportState(): GraphViewportState =
    rememberSaveable(saver = GraphViewportState.Saver) { GraphViewportState() }

@Composable
fun rememberGraphViewportInsets(): GraphInsets {
    val density = LocalDensity.current
    return remember(density) {
        with(density) {
            val fontScale = fontScale.takeIf { it.isFinite() && it > 0f } ?: 1f
            val legendExtra = (fontScale.coerceIn(1f, 2f) - 1f) * 68f
            GraphInsets(
                left = 16.dp.toPx(),
                top = 72.dp.toPx(),
                right = 72.dp.toPx(),
                bottom = (96f + legendExtra).dp.toPx(),
            )
        }
    }
}
