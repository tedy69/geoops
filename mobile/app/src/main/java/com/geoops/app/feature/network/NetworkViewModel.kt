package com.geoops.app.feature.network

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.geoops.app.di.DefaultDispatcher
import com.geoops.app.domain.analytics.AnalyticsEngine
import com.geoops.app.domain.graph.GraphLayout
import com.geoops.app.domain.graph.GraphPoint
import com.geoops.app.domain.graph.GraphSearch
import com.geoops.app.domain.model.GraphNode
import com.geoops.app.domain.model.GraphSnapshot
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class NetworkUiState(
    val query: String = "",
    val searchResults: List<GraphNode> = emptyList(),
    val selectedNodeId: String? = null,
    val selectedNode: GraphNode? = null,
    val neighbors: List<GraphNode> = emptyList(),
    val componentSize: Int = 0,
    val nodeCount: Int = 0,
    val edgeCount: Int = 0,
    val positions: Map<String, GraphPoint> = emptyMap(),
    val layoutLoading: Boolean = false,
    val layoutError: String? = null,
)

@HiltViewModel
class NetworkViewModel @Inject constructor(
    @param:DefaultDispatcher private val defaultDispatcher: CoroutineDispatcher,
) : ViewModel() {
    private val mutableState = MutableStateFlow(NetworkUiState())
    val state: StateFlow<NetworkUiState> = mutableState.asStateFlow()

    private var graph: GraphSnapshot? = null
    private var nodes: List<GraphNode> = emptyList()
    private var graphVersion = 0L
    private var layoutJob: Job? = null
    private val positionCache = mutableMapOf<String, GraphPoint>()

    fun updateGraph(snapshot: GraphSnapshot?) {
        val nextNodes = snapshot?.nodes.orEmpty()
        nodes = nextNodes
        val previousSelection = mutableState.value.selectedNodeId
        val selectedNode = previousSelection?.let { id -> nextNodes.firstOrNull { it.id == id } }
        val detail = selectedNode?.let { node ->
            snapshot?.let { AnalyticsEngine.nodeDetail(it, node.entity) }
        }
        val query = mutableState.value.query
        val results = GraphSearch.matchNodes(nextNodes, query)
        graph = snapshot
        graphVersion += 1
        val version = graphVersion
        val selectedId = if (detail != null) selectedNode?.id else null
        val nodeCount = nextNodes.size
        val edgeCount = snapshot?.edges?.size ?: 0
        val neighbors = detail?.neighbors.orEmpty()
        val componentSize = detail?.componentSize ?: 0
        if (snapshot == null || nextNodes.isEmpty()) {
            layoutJob?.cancel()
            mutableState.update {
                it.copy(
                    searchResults = results,
                    nodeCount = nodeCount,
                    edgeCount = edgeCount,
                    selectedNodeId = selectedId,
                    selectedNode = detail?.node,
                    neighbors = neighbors,
                    componentSize = componentSize,
                    positions = emptyMap(),
                    layoutLoading = false,
                    layoutError = null,
                )
            }
            return
        }
        val missing = nextNodes.any { it.id !in positionCache }
        if (!missing) {
            val positions = nextNodes.associate { it.id to positionCache.getValue(it.id) }
            mutableState.update {
                it.copy(
                    searchResults = results,
                    nodeCount = nodeCount,
                    edgeCount = edgeCount,
                    selectedNodeId = selectedId,
                    selectedNode = detail?.node,
                    neighbors = neighbors,
                    componentSize = componentSize,
                    positions = positions,
                    layoutLoading = false,
                    layoutError = null,
                )
            }
            return
        }
        layoutJob?.cancel()
        mutableState.update {
            it.copy(
                searchResults = results,
                nodeCount = nodeCount,
                edgeCount = edgeCount,
                selectedNodeId = selectedId,
                selectedNode = detail?.node,
                neighbors = neighbors,
                componentSize = componentSize,
                layoutLoading = true,
                layoutError = null,
            )
        }
        layoutJob = viewModelScope.launch {
            try {
                val computed = withContext(defaultDispatcher) { GraphLayout.compute(snapshot) }
                if (version != graphVersion) return@launch
                positionCache.putAll(computed)
                val currentIds = graph?.nodes.orEmpty().map { it.id }
                val visible = currentIds.mapNotNull { id -> computed[id]?.let { id to it } }.toMap()
                mutableState.update {
                    it.copy(positions = visible, layoutLoading = false, layoutError = null)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                if (version == graphVersion) {
                    mutableState.update {
                        it.copy(
                            layoutLoading = false,
                            layoutError = "The network layout could not be prepared. Retry to recalculate it.",
                        )
                    }
                }
            }
        }
    }

    fun retryLayout() {
        val snapshot = graph ?: return
        positionCache.clear()
        updateGraph(snapshot)
    }

    fun onQueryChange(text: String) {
        val query = text.take(MAX_QUERY_LENGTH)
        mutableState.update {
            it.copy(
                query = query,
                searchResults = GraphSearch.matchNodes(nodes, query),
            )
        }
    }

    fun clearQuery() {
        mutableState.update { it.copy(query = "", searchResults = emptyList()) }
    }

    fun selectNode(nodeId: String) {
        val snapshot = graph ?: return
        val node = snapshot.nodes.firstOrNull { it.id == nodeId } ?: return
        val detail = AnalyticsEngine.nodeDetail(snapshot, node.entity) ?: return
        mutableState.update {
            it.copy(
                selectedNodeId = node.id,
                selectedNode = detail.node,
                neighbors = detail.neighbors,
                componentSize = detail.componentSize,
            )
        }
    }

    fun clearSelection() {
        mutableState.update {
            it.copy(
                selectedNodeId = null,
                selectedNode = null,
                neighbors = emptyList(),
                componentSize = 0,
            )
        }
    }

    private companion object {
        const val MAX_QUERY_LENGTH = 80
    }
}
