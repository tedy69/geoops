package com.geoops.app.feature.network

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.geoops.app.R
import com.geoops.app.core.designsystem.theme.GeoLight
import com.geoops.app.domain.graph.GraphInsets
import com.geoops.app.domain.graph.GraphPoint
import com.geoops.app.domain.graph.GraphProjection
import com.geoops.app.domain.graph.GraphSize
import com.geoops.app.domain.graph.GraphViewport
import com.geoops.app.domain.model.EntityType
import com.geoops.app.domain.model.RelationshipKind
import kotlin.math.roundToInt
import kotlin.math.sqrt

private data class EdgeStroke(
    val widthDp: Float,
    val dashed: Boolean,
    val emphasized: Boolean,
)

private class EdgeBatch(val stroke: EdgeStroke, val edges: List<GraphRenderEdge>)

private class EdgeGeometryCache {
    private var width = 0f
    private var height = 0f
    private var zoom = Float.NaN
    private var insets: GraphInsets? = null
    private val paths = LinkedHashMap<EdgeStroke, Path>()

    fun matches(width: Float, height: Float, zoom: Float, insets: GraphInsets): Boolean =
        this.width == width && this.height == height && this.zoom == zoom && this.insets == insets

    fun rebuild(
        batches: List<EdgeBatch>,
        width: Float,
        height: Float,
        zoom: Float,
        insets: GraphInsets,
        canvasSize: GraphSize,
        positions: Map<String, GraphPoint>,
        nodeIds: List<String>,
    ) {
        this.width = width
        this.height = height
        this.zoom = zoom
        this.insets = insets
        val baseViewport = GraphViewport(zoom = zoom, panX = 0f, panY = 0f)
        val screenX = FloatArray(nodeIds.size)
        val screenY = FloatArray(nodeIds.size)
        nodeIds.forEachIndexed { index, id ->
            val point = positions[id]
            if (point != null) {
                screenX[index] = GraphProjection.projectX(point.x, canvasSize, baseViewport, insets)
                screenY[index] = GraphProjection.projectY(point.y, canvasSize, baseViewport, insets)
            }
        }
        for (batch in batches) {
            val path = paths.getOrPut(batch.stroke) { Path() }
            path.rewind()
            for (edge in batch.edges) {
                path.moveTo(screenX[edge.sourceIndex], screenY[edge.sourceIndex])
                path.lineTo(screenX[edge.targetIndex], screenY[edge.targetIndex])
            }
        }
    }

    fun path(stroke: EdgeStroke): Path = paths.getValue(stroke)
}

@Composable
fun GraphCanvas(
    model: GraphRenderModel,
    positions: Map<String, GraphPoint>,
    viewportState: GraphViewportState,
    selectedNodeId: String?,
    contentDescription: String,
    onNodeTap: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val composeDensity = LocalDensity.current
    val pxPerDp = composeDensity.density
    val insets = rememberGraphViewportInsets()
    val hitRadiusPx = with(composeDensity) { 24.dp.toPx() }
    val dashEffect = remember(pxPerDp) {
        PathEffect.dashPathEffect(floatArrayOf(6f * pxPerDp, 4f * pxPerDp), 0f)
    }
    val textMeasurer = rememberTextMeasurer(cacheSize = model.nodes.size.coerceIn(8, 256))
    val labelStyle = MaterialTheme.typography.labelSmall.copy(
        color = GeoLight.TextPrimary,
        fontWeight = FontWeight.Medium,
    )
    val selectedLabelStyle = labelStyle.copy(fontWeight = FontWeight.SemiBold)
    val buffers = remember(model) { GraphRenderBuffers(model.nodes.size) }
    val selectedIndex = selectedNodeId
        ?.let { model.nodeIndexById[it] }
        ?.takeIf { it in model.nodes.indices }
    val edgeGeometry = remember(model, selectedIndex) { EdgeGeometryCache() }
    val nodeIds = remember(model) { model.nodes.map { it.id } }
    val edgeBatches = remember(model, selectedIndex) {
        model.edges.groupBy { edge ->
            val emphasized = edge.sourceIndex == selectedIndex || edge.targetIndex == selectedIndex
            EdgeStroke(
                widthDp = GraphStyleRules.edgeWidthDp(edge.edge.weight) * if (emphasized) 1.9f else 1f,
                dashed = edge.edge.kind == RelationshipKind.Coordination,
                emphasized = emphasized,
            )
        }.entries.sortedBy { it.key.emphasized }.map { (stroke, edges) -> EdgeBatch(stroke, edges) }
    }
    val neighborMask = remember(model, selectedIndex) {
        BooleanArray(model.nodes.size).also { mask ->
            if (selectedIndex != null) {
                for (edge in model.edges) {
                    if (edge.sourceIndex == selectedIndex) mask[edge.targetIndex] = true
                    if (edge.targetIndex == selectedIndex) mask[edge.sourceIndex] = true
                }
            }
        }
    }
    val zoomPercent by remember(viewportState) {
        derivedStateOf { (viewportState.viewport.zoom * 100f).roundToInt() }
    }
    val zoomState = stringResource(R.string.network_zoom_state, zoomPercent)
    val gestureModifier = Modifier.graphGestures(
        onTap = { offset ->
            val hit = GraphProjection.hitTest(
                positions = positions,
                screenPoint = GraphPoint(offset.x, offset.y),
                size = viewportState.canvasSize,
                viewport = viewportState.viewport,
                insets = insets,
                hitRadiusPx = hitRadiusPx,
            )
            onNodeTap(hit)
        },
        onPan = { delta -> viewportState.panBy(delta.x, delta.y, insets) },
        onTransform = { centroid, pan, zoomChange ->
            if (zoomChange != 1f && zoomChange.isFinite()) {
                viewportState.zoomAround(GraphPoint(centroid.x, centroid.y), zoomChange, insets)
            }
            if (pan != Offset.Zero) {
                viewportState.panBy(pan.x, pan.y, insets)
            }
        },
    )

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .testTag("network_canvas")
            .semantics {
                this.contentDescription = contentDescription
                stateDescription = zoomState
            }
            .then(gestureModifier)
            .onSizeChanged { size ->
                viewportState.updateCanvasSize(
                    GraphSize(size.width.toFloat(), size.height.toFloat()),
                    insets,
                )
            },
    ) {
        if (model.nodes.isEmpty() || positions.isEmpty()) return@Canvas
        val canvasSize = GraphSize(size.width, size.height)
        val viewport = viewportState.viewport
        for (index in model.nodes.indices) {
            val point = positions[model.nodes[index].id]
            if (point == null) {
                buffers.screenX[index] = -10_000f
                buffers.screenY[index] = -10_000f
            } else {
                buffers.screenX[index] = GraphProjection.projectX(point.x, canvasSize, viewport, insets)
                buffers.screenY[index] = GraphProjection.projectY(point.y, canvasSize, viewport, insets)
            }
        }

        val margin = 40f * pxPerDp
        if (!edgeGeometry.matches(size.width, size.height, viewport.zoom, insets)) {
            edgeGeometry.rebuild(
                batches = edgeBatches,
                width = size.width,
                height = size.height,
                zoom = viewport.zoom,
                insets = insets,
                canvasSize = canvasSize,
                positions = positions,
                nodeIds = nodeIds,
            )
        }
        withTransform({ translate(viewport.panX, viewport.panY) }) {
            for (batch in edgeBatches) {
                val stroke = batch.stroke
                val alpha = when {
                    stroke.emphasized -> 1f
                    selectedIndex != null -> 0.12f
                    stroke.dashed -> 0.58f
                    else -> 0.72f
                }
                val color = if (stroke.emphasized) GeoLight.VizInk else GeoLight.VizSupport
                drawPath(
                    path = edgeGeometry.path(stroke),
                    color = color.copy(alpha = alpha),
                    style = Stroke(
                        width = stroke.widthDp * pxPerDp,
                        cap = StrokeCap.Butt,
                        pathEffect = if (stroke.dashed) dashEffect else null,
                    ),
                )
            }
        }

        val densityScale = GraphStyleRules.densityScale(
            widthDp = size.width / pxPerDp,
            heightDp = size.height / pxPerDp,
            nodeCount = model.nodes.size,
        )
        val zoomBoost = sqrt(viewport.zoom).coerceIn(0.85f, 1.35f)
        val radiusByIndex = buffers.radius
        for (index in model.nodes.indices) {
            val node = model.nodes[index]
            val x = buffers.screenX[index]
            val y = buffers.screenY[index]
            if (x < -margin || x > size.width + margin || y < -margin || y > size.height + margin) {
                radiusByIndex[index] = 0f
                continue
            }
            val radiusDp = GraphStyleRules.nodeRadiusDp(node.degree, node.entity.type) * densityScale * zoomBoost
            val radiusPx = radiusDp * pxPerDp
            radiusByIndex[index] = radiusPx
            val isSelected = selectedIndex == index
            val isNeighbor = neighborMask[index]
            val dimmed = selectedIndex != null && !isSelected && !isNeighbor
            val center = Offset(x, y)
            if (isSelected) {
                drawCircle(
                    color = GeoLight.VizInk,
                    radius = radiusPx + 5f * pxPerDp,
                    center = center,
                    style = Stroke(width = 2f * pxPerDp),
                )
            } else if (isNeighbor) {
                drawCircle(
                    color = GeoLight.VizSupport,
                    radius = radiusPx + 3f * pxPerDp,
                    center = center,
                    style = Stroke(width = 1.5f * pxPerDp),
                )
            }
            val fill = when {
                dimmed -> GeoLight.Divider.copy(alpha = 0.55f)
                node.entity.type == EntityType.Facility -> GeoLight.VizInk
                else -> GeoLight.VizSupport
            }
            if (node.entity.type == EntityType.Facility) {
                val topLeft = Offset(x - radiusPx, y - radiusPx)
                val nodeSize = Size(radiusPx * 2f, radiusPx * 2f)
                drawRect(color = fill, topLeft = topLeft, size = nodeSize)
                if (!dimmed) {
                    drawRect(
                        color = GeoLight.SurfaceCanvas,
                        topLeft = topLeft,
                        size = nodeSize,
                        style = Stroke(width = 0.8f * pxPerDp),
                    )
                }
            } else {
                drawCircle(color = fill, radius = radiusPx, center = center)
                if (!dimmed) {
                    drawCircle(
                        color = GeoLight.SurfaceCanvas,
                        radius = radiusPx,
                        center = center,
                        style = Stroke(width = 0.8f * pxPerDp),
                    )
                }
            }
        }

        val placed = ArrayList<FloatArray>(32)
        val labelled = BooleanArray(model.nodes.size)
        val maxLabels = 30
        val gap = 4f * pxPerDp
        val edgePad = 2f * pxPerDp
        val leftLimit = insets.left.coerceAtLeast(edgePad)
        val rightLimit = (size.width - insets.right).coerceAtLeast(leftLimit + 1f)
        val topLimit = insets.top.coerceAtLeast(edgePad)
        val bottomLimit = (size.height - insets.bottom).coerceAtLeast(topLimit + 1f)
        fun placeLabel(index: Int, emphasized: Boolean) {
            if (labelled[index] || placed.size >= maxLabels) return
            val x = buffers.screenX[index]
            val y = buffers.screenY[index]
            if (x < -margin || x > size.width + margin || y < -margin || y > size.height + margin) return
            val node = model.nodes[index]
            val radiusPx = radiusByIndex.getOrNull(index)?.takeIf { it > 0f }
                ?: (GraphStyleRules.nodeRadiusDp(node.degree, node.entity.type) * densityScale * zoomBoost * pxPerDp)
            val style: TextStyle = if (emphasized) selectedLabelStyle else labelStyle
            val layout = textMeasurer.measure(text = node.label, style = style)
            val width = layout.size.width.toFloat()
            val height = layout.size.height.toFloat()
            if (width > rightLimit - leftLimit) return
            val top = (y - height / 2f).coerceIn(topLimit, (bottomLimit - height).coerceAtLeast(topLimit))
            val candidates = floatArrayOf(
                x + radiusPx + gap,
                x - radiusPx - gap - width,
            )
            var chosen: Float? = null
            var chosenRect: FloatArray? = null
            for (left in candidates) {
                if (left < leftLimit || left + width > rightLimit) continue
                val rect = floatArrayOf(
                    left - gap,
                    top - edgePad,
                    left + width + gap,
                    top + height + edgePad,
                )
                val overlaps = placed.any { other ->
                    rect[0] < other[2] && rect[2] > other[0] &&
                        rect[1] < other[3] && rect[3] > other[1]
                }
                if (!overlaps) {
                    chosen = left
                    chosenRect = rect
                    break
                }
            }
            val left = chosen ?: return
            val rect = chosenRect ?: return
            placed += rect
            labelled[index] = true
            val pad = 3f * pxPerDp
            drawRoundRect(
                color = GeoLight.SurfaceCanvas.copy(alpha = 0.86f),
                topLeft = Offset(left - pad, top - pad / 2f),
                size = Size(width + 2f * pad, height + pad),
                cornerRadius = CornerRadius(4f * pxPerDp),
            )
            drawText(layout, topLeft = Offset(left, top))
        }

        if (selectedIndex != null) placeLabel(selectedIndex, true)
        if (selectedIndex != null) {
            for (index in model.nodes.indices) {
                if (neighborMask[index]) placeLabel(index, false)
            }
        }
        if (viewport.zoom >= 1f) {
            for (index in model.nodes.indices) {
                if (model.nodes[index].entity.type == EntityType.Facility) placeLabel(index, false)
            }
        }
        if (viewport.zoom >= 2f) {
            for (index in model.nodes.indices) {
                if (model.nodes[index].entity.type == EntityType.Asset) placeLabel(index, false)
            }
        }
    }
}
