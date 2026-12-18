package com.geoops.app.feature.network

import com.geoops.app.domain.model.GraphEdge
import com.geoops.app.domain.model.GraphNode
import com.geoops.app.domain.model.GraphSnapshot

data class GraphRenderEdge(
    val edge: GraphEdge,
    val sourceIndex: Int,
    val targetIndex: Int,
)

data class GraphRenderModel(
    val nodes: List<GraphNode>,
    val edges: List<GraphRenderEdge>,
    val nodeIndexById: Map<String, Int>,
) {
    companion object {
        fun build(graph: GraphSnapshot): GraphRenderModel {
            val nodes = graph.nodes
            val indexById = nodes.mapIndexed { index, node -> node.id to index }.toMap()
            val edges = graph.edges.mapNotNull { edge ->
                val source = indexById[edge.source] ?: return@mapNotNull null
                val target = indexById[edge.target] ?: return@mapNotNull null
                GraphRenderEdge(edge = edge, sourceIndex = source, targetIndex = target)
            }
            return GraphRenderModel(nodes = nodes, edges = edges, nodeIndexById = indexById)
        }
    }
}

class GraphRenderBuffers(nodeCount: Int) {
    val screenX = FloatArray(nodeCount)
    val screenY = FloatArray(nodeCount)
    val radius = FloatArray(nodeCount)
}
