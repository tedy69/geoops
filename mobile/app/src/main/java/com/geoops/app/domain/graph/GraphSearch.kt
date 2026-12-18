package com.geoops.app.domain.graph

import com.geoops.app.domain.model.GraphNode

object GraphSearch {
    fun matchNodes(nodes: List<GraphNode>, query: String): List<GraphNode> {
        val text = query.trim().lowercase()
        if (text.isEmpty()) return emptyList()
        val terms = text.split(Regex("\\s+")).filter { it.isNotEmpty() }
        val exact = mutableListOf<GraphNode>()
        val partial = mutableListOf<GraphNode>()
        val combined = mutableListOf<GraphNode>()
        for (node in nodes) {
            val fields = listOf(node.label, node.id, node.entity.id, node.entity.type.wire)
                .map { it.lowercase() }
            when {
                fields.any { it == text } -> exact += node
                fields.any { it.contains(text) } -> partial += node
                terms.isNotEmpty() && terms.all { term -> fields.any { it.contains(term) } } -> combined += node
            }
        }
        return if (exact.isNotEmpty() || partial.isNotEmpty()) exact + partial else combined
    }
}
