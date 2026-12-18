package com.geoops.app.domain.graph

import com.geoops.app.domain.model.EntityType
import com.geoops.app.domain.model.GraphSnapshot
import com.geoops.app.domain.model.RelationshipKind
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class GraphPoint(val x: Float, val y: Float)

object GraphLayout {
    private const val DEFAULT_ASPECT_RATIO = 0.85f
    private val numericChunk = Regex("\\d+|\\D+")

    fun compute(
        graph: GraphSnapshot,
        aspectRatio: Float = DEFAULT_ASPECT_RATIO,
    ): Map<String, GraphPoint> {
        if (graph.nodes.isEmpty()) return emptyMap()
        if (graph.edges.isEmpty()) {
            val shared = sharedPositions(graph)
            if (shared.values.distinct().size > 1 || graph.nodes.size == 1) return shared
        }
        val sorted = graph.nodes.sortedWith { left, right -> naturalCompare(left.id, right.id) }
        val facilityIds = sorted.filter { it.entity.type == EntityType.Facility }.mapTo(mutableSetOf()) { it.id }
        val assetIds = sorted.filter { it.entity.type == EntityType.Asset }.mapTo(mutableSetOf()) { it.id }
        val serviceLinks = mutableMapOf<String, String?>()
        for (edge in graph.edges) {
            if (edge.kind != RelationshipKind.SharedService) continue
            val facility = when {
                edge.source in facilityIds -> edge.source
                edge.target in facilityIds -> edge.target
                else -> null
            }
            val asset = when {
                edge.source in assetIds -> edge.source
                edge.target in assetIds -> edge.target
                else -> null
            }
            if (facility == null || asset == null) continue
            serviceLinks[asset] = when {
                !serviceLinks.containsKey(asset) -> facility
                else -> null
            }
        }

        val groups = linkedMapOf<String, MutableList<String>>()
        for (node in sorted) {
            val anchor = serviceLinks[node.id] ?: node.id
            val members = groups.getOrPut(anchor) { mutableListOf() }
            if (anchor != node.id) members += node.id
        }

        val links = groups.keys.associateWith { mutableMapOf<String, Int>() }
        for (edge in graph.edges) {
            val left = serviceLinks[edge.source] ?: edge.source
            val right = serviceLinks[edge.target] ?: edge.target
            if (left == right) continue
            val from = links[left] ?: continue
            val to = links[right] ?: continue
            from[right] = (from[right] ?: 0) + 1
            to[left] = (to[left] ?: 0) + 1
        }

        val remaining = groups.keys.toMutableSet()
        val ordered = mutableListOf<String>()
        var next: String? = null
        while (remaining.isNotEmpty()) {
            val anchor = next?.takeIf { it in remaining }
                ?: remaining.minWith { left, right -> naturalCompare(left, right) }
            remaining.remove(anchor)
            ordered += anchor
            next = links[anchor].orEmpty().entries
                .filter { it.key in remaining }
                .sortedWith(
                    compareByDescending<Map.Entry<String, Int>> { it.value }
                        .thenComparator { left, right -> naturalCompare(left.key, right.key) },
                )
                .firstOrNull()
                ?.key
        }

        val safeAspect = if (aspectRatio.isFinite() && aspectRatio > 0f) aspectRatio else DEFAULT_ASPECT_RATIO
        val columns = max(1, min(ordered.size, sqrt(ordered.size * safeAspect.toDouble()).roundToInt()))
        val rows = max(1, ceil(ordered.size.toDouble() / columns.toDouble()).toInt())
        val cellWidth = 1f / columns
        val cellHeight = 1f / rows
        val positions = linkedMapOf<String, GraphPoint>()
        ordered.forEachIndexed { index, anchor ->
            val row = index / columns
            val rowCount = min(columns, ordered.size - row * columns)
            val offset = index % columns
            val column = if (row % 2 == 1) rowCount - offset - 1 else offset
            val x = (column + (columns - rowCount) / 2f + 0.5f) * cellWidth
            val y = 1f - (row + 0.5f) * cellHeight
            positions[anchor] = GraphPoint(x, y)
            val members = groups.getValue(anchor)
            if (members.isNotEmpty()) {
                val rings = max(1, ceil((sqrt(1.0 + 4.0 * members.size / 6.0) - 1.0) / 2.0).toInt())
                var start = 0
                var ring = 1
                while (start < members.size) {
                    val length = min(12 * ring, members.size - start)
                    val radius = 0.39f * ring / rings
                    val direction = if (column % 2 == 1) -1f else 1f
                    for (slot in 0 until length) {
                        val angle = (PI / 2.0).toFloat() + direction * (2f * PI.toFloat() * slot / length)
                        val worldX = x + cos(angle) * cellWidth * radius
                        val worldY = y + sin(angle) * cellHeight * radius
                        positions[members[start + slot]] = GraphPoint(worldX, worldY)
                    }
                    start += length
                    ring += 1
                }
            }
        }
        return normalizePositions(positions)
    }

    fun normalizePositions(positions: Map<String, GraphPoint>): Map<String, GraphPoint> {
        if (positions.isEmpty()) return emptyMap()
        var minX = Float.MAX_VALUE
        var maxX = -Float.MAX_VALUE
        var minY = Float.MAX_VALUE
        var maxY = -Float.MAX_VALUE
        for (point in positions.values) {
            minX = min(minX, point.x)
            maxX = max(maxX, point.x)
            minY = min(minY, point.y)
            maxY = max(maxY, point.y)
        }
        val spanX = maxX - minX
        val spanY = maxY - minY
        return positions.mapValues { (_, point) ->
            GraphPoint(
                x = if (spanX == 0f) 0.5f else (point.x - minX) / spanX,
                y = if (spanY == 0f) 0.5f else (point.y - minY) / spanY,
            )
        }
    }

    private fun sharedPositions(graph: GraphSnapshot): Map<String, GraphPoint> =
        normalizePositions(
            graph.nodes.associate { node ->
                node.id to GraphPoint(
                    x = ((node.position.x + 1.0) / 2.0).toFloat(),
                    y = ((node.position.y + 1.0) / 2.0).toFloat(),
                )
            },
        )

    fun naturalCompare(left: String, right: String): Int {
        val leftChunks = numericChunk.findAll(left).map { it.value }.toList()
        val rightChunks = numericChunk.findAll(right).map { it.value }.toList()
        val shared = min(leftChunks.size, rightChunks.size)
        for (index in 0 until shared) {
            val a = leftChunks[index]
            val b = rightChunks[index]
            val aNumeric = a.firstOrNull()?.isDigit() == true
            val bNumeric = b.firstOrNull()?.isDigit() == true
            val result = when {
                aNumeric && bNumeric -> {
                    val numberCompare = a.toLongOrNull()?.compareTo(b.toLongOrNull() ?: 0L)
                        ?: a.compareTo(b)
                    if (numberCompare != 0) numberCompare else a.length.compareTo(b.length)
                }
                else -> a.compareTo(b)
            }
            if (result != 0) return result
        }
        return leftChunks.size.compareTo(rightChunks.size)
    }
}
