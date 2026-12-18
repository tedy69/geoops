package com.geoops.app.domain.graph

import kotlin.math.max
import kotlin.math.min

data class GraphSize(val width: Float, val height: Float)

data class GraphInsets(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
)

data class GraphViewport(
    val zoom: Float = 1f,
    val panX: Float = 0f,
    val panY: Float = 0f,
)

object GraphProjection {
    const val MIN_ZOOM = 1f
    const val MAX_ZOOM = 8f
    const val FOCUS_ZOOM = 2.8f

    fun clamp(viewport: GraphViewport, size: GraphSize, insets: GraphInsets): GraphViewport {
        val safe = safeInsets(size, insets)
        val zoom = viewport.zoom.takeIf(Float::isFinite)?.coerceIn(MIN_ZOOM, MAX_ZOOM) ?: MIN_ZOOM
        val maxPanX = max(0f, (zoom - 1f) * spanX(size, safe) / 2f)
        val maxPanY = max(0f, (zoom - 1f) * spanY(size, safe) / 2f)
        return GraphViewport(
            zoom = zoom,
            panX = viewport.panX.takeIf(Float::isFinite)?.coerceIn(-maxPanX, maxPanX) ?: 0f,
            panY = viewport.panY.takeIf(Float::isFinite)?.coerceIn(-maxPanY, maxPanY) ?: 0f,
        )
    }

    fun project(
        point: GraphPoint,
        size: GraphSize,
        viewport: GraphViewport,
        insets: GraphInsets,
    ): GraphPoint = GraphPoint(
        x = projectX(point.x, size, viewport, insets),
        y = projectY(point.y, size, viewport, insets),
    )

    fun projectX(
        worldX: Float,
        size: GraphSize,
        viewport: GraphViewport,
        insets: GraphInsets,
    ): Float {
        val safe = safeInsets(size, insets)
        val span = spanX(size, safe)
        val center = (safe.left + (size.width - safe.right)) / 2f
        return center + (worldX - 0.5f) * span * viewport.zoom + viewport.panX
    }

    fun projectY(
        worldY: Float,
        size: GraphSize,
        viewport: GraphViewport,
        insets: GraphInsets,
    ): Float {
        val safe = safeInsets(size, insets)
        val span = spanY(size, safe)
        val center = (safe.top + (size.height - safe.bottom)) / 2f
        return center - (worldY - 0.5f) * span * viewport.zoom + viewport.panY
    }

    fun unproject(
        screen: GraphPoint,
        size: GraphSize,
        viewport: GraphViewport,
        insets: GraphInsets,
    ): GraphPoint {
        val safe = safeInsets(size, insets)
        val spanX = spanX(size, safe) * viewport.zoom
        val spanY = spanY(size, safe) * viewport.zoom
        val centerX = (safe.left + (size.width - safe.right)) / 2f
        val centerY = (safe.top + (size.height - safe.bottom)) / 2f
        return GraphPoint(
            x = ((screen.x - centerX - viewport.panX) / spanX + 0.5f).coerceIn(0f, 1f),
            y = (-(screen.y - centerY - viewport.panY) / spanY + 0.5f).coerceIn(0f, 1f),
        )
    }

    fun panBy(
        viewport: GraphViewport,
        deltaX: Float,
        deltaY: Float,
        size: GraphSize,
        insets: GraphInsets,
    ): GraphViewport = clamp(
        viewport.copy(panX = viewport.panX + deltaX, panY = viewport.panY + deltaY),
        size,
        insets,
    )

    fun zoomAround(
        viewport: GraphViewport,
        factor: Float,
        focus: GraphPoint,
        size: GraphSize,
        insets: GraphInsets,
    ): GraphViewport {
        if (!factor.isFinite() || factor <= 0f) return viewport
        val clippedFactor = factor.coerceIn(0.5f, 2f)
        val nextZoom = (viewport.zoom * clippedFactor).coerceIn(MIN_ZOOM, MAX_ZOOM)
        val world = unproject(focus, size, viewport, insets)
        val safe = safeInsets(size, insets)
        val spanX = spanX(size, safe)
        val spanY = spanY(size, safe)
        val centerX = (safe.left + (size.width - safe.right)) / 2f
        val centerY = (safe.top + (size.height - safe.bottom)) / 2f
        val panX = focus.x - centerX - (world.x - 0.5f) * spanX * nextZoom
        val panY = focus.y - centerY + (world.y - 0.5f) * spanY * nextZoom
        return clamp(
            GraphViewport(zoom = nextZoom, panX = panX, panY = panY),
            size,
            insets,
        )
    }

    fun focusOn(
        world: GraphPoint,
        viewport: GraphViewport,
        size: GraphSize,
        insets: GraphInsets,
        targetZoom: Float = FOCUS_ZOOM,
    ): GraphViewport {
        val safe = safeInsets(size, insets)
        val zoom = max(viewport.zoom, targetZoom).coerceIn(MIN_ZOOM, MAX_ZOOM)
        val panX = -(world.x - 0.5f) * spanX(size, safe) * zoom
        val panY = (world.y - 0.5f) * spanY(size, safe) * zoom
        return clamp(GraphViewport(zoom = zoom, panX = panX, panY = panY), size, insets)
    }

    fun hitTest(
        positions: Map<String, GraphPoint>,
        screenPoint: GraphPoint,
        size: GraphSize,
        viewport: GraphViewport,
        insets: GraphInsets,
        hitRadiusPx: Float,
    ): String? {
        var bestId: String? = null
        var bestDistanceSquared = hitRadiusPx * hitRadiusPx
        for ((id, world) in positions) {
            val x = projectX(world.x, size, viewport, insets)
            val y = projectY(world.y, size, viewport, insets)
            val dx = x - screenPoint.x
            val dy = y - screenPoint.y
            val distanceSquared = dx * dx + dy * dy
            if (distanceSquared < bestDistanceSquared ||
                (distanceSquared == bestDistanceSquared && bestId != null && id < bestId)
            ) {
                bestDistanceSquared = distanceSquared
                bestId = id
            }
        }
        return bestId
    }

    private fun safeInsets(size: GraphSize, insets: GraphInsets): GraphInsets {
        val maxWidth = max(0f, size.width - 2f)
        val maxHeight = max(0f, size.height - 2f)
        val left = insets.left.coerceAtLeast(0f).takeIf(Float::isFinite) ?: 0f
        val right = insets.right.coerceAtLeast(0f).takeIf(Float::isFinite) ?: 0f
        val top = insets.top.coerceAtLeast(0f).takeIf(Float::isFinite) ?: 0f
        val bottom = insets.bottom.coerceAtLeast(0f).takeIf(Float::isFinite) ?: 0f
        val widthTotal = left + right
        val heightTotal = top + bottom
        val scaleX = if (widthTotal > maxWidth && widthTotal > 0f) maxWidth / widthTotal else 1f
        val scaleY = if (heightTotal > maxHeight && heightTotal > 0f) maxHeight / heightTotal else 1f
        return GraphInsets(
            left = left * scaleX,
            top = top * scaleY,
            right = right * scaleX,
            bottom = bottom * scaleY,
        )
    }

    private fun spanX(size: GraphSize, insets: GraphInsets): Float =
        max(1f, size.width - insets.left - insets.right)

    private fun spanY(size: GraphSize, insets: GraphInsets): Float =
        max(1f, size.height - insets.top - insets.bottom)
}
