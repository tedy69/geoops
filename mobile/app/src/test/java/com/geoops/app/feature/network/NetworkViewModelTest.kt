package com.geoops.app.feature.network

import com.geoops.app.TestRepository
import com.geoops.app.domain.analytics.AnalyticsEngine
import com.geoops.app.domain.model.Filter
import com.geoops.app.domain.model.GraphSnapshot
import com.geoops.app.feature.workspace.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NetworkViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun layoutSearchSelectionAndFilterExclusionStayConsistent() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = TestRepository()
        val graph = AnalyticsEngine.workspaceFromDataset(repository.dataset, Filter.All).graph
        val viewModel = NetworkViewModel(dispatcher)
        viewModel.updateGraph(graph)
        assertTrue(viewModel.state.value.layoutLoading)
        advanceUntilIdle()
        val state = viewModel.state.value
        assertFalse(state.layoutLoading)
        assertEquals(graph.nodes.size, state.nodeCount)
        assertEquals(graph.edges.size, state.edgeCount)
        assertEquals(graph.nodes.map { it.id }.toSet(), state.positions.keys)

        val target = graph.nodes.first()
        viewModel.onQueryChange(target.label)
        assertTrue(viewModel.state.value.searchResults.any { it.id == target.id })
        viewModel.clearQuery()
        assertTrue(viewModel.state.value.searchResults.isEmpty())

        viewModel.selectNode(target.id)
        assertEquals(target.id, viewModel.state.value.selectedNodeId)
        assertNotNull(viewModel.state.value.selectedNode)
        assertEquals(
            AnalyticsEngine.nodeDetail(graph, target.entity)?.componentSize,
            viewModel.state.value.componentSize,
        )
        val expectedNeighbors = graph.edges
            .filter { it.source == target.id || it.target == target.id }
            .map { if (it.source == target.id) it.target else it.source }
            .toSet()
        assertEquals(expectedNeighbors, viewModel.state.value.neighbors.map { it.id }.toSet())

        viewModel.onQueryChange("no-such-node")
        assertTrue(viewModel.state.value.searchResults.isEmpty())
        viewModel.selectNode("missing")
        assertEquals(target.id, viewModel.state.value.selectedNodeId)

        val filteredNodes = graph.nodes.filter { it.id != target.id }
        val filteredEdges = graph.edges.filter { it.source != target.id && it.target != target.id }
        val filteredGraph = GraphSnapshot(filteredNodes, filteredEdges)
        viewModel.updateGraph(filteredGraph)
        advanceUntilIdle()
        assertNull(viewModel.state.value.selectedNodeId)
        assertNull(viewModel.state.value.selectedNode)
        assertTrue(viewModel.state.value.neighbors.isEmpty())
        assertEquals(filteredNodes.size, viewModel.state.value.nodeCount)
        assertEquals(filteredNodes.map { it.id }.toSet(), viewModel.state.value.positions.keys)
    }

    @Test
    fun playbackWindowGraphUpdatesReuseCachedPositionsWithoutStartingLayout() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = TestRepository()
        val graph = AnalyticsEngine.workspaceFromDataset(repository.dataset, Filter.All).graph
        val viewModel = NetworkViewModel(dispatcher)
        viewModel.updateGraph(graph)
        advanceUntilIdle()
        val initialPositions = viewModel.state.value.positions

        val visibleIds = graph.nodes.take(graph.nodes.size / 2).map { it.id }.toSet()
        val windowGraph = GraphSnapshot(
            nodes = graph.nodes.filter { it.id in visibleIds },
            edges = graph.edges.filter { it.source in visibleIds && it.target in visibleIds },
        )
        viewModel.updateGraph(windowGraph)

        assertFalse(viewModel.state.value.layoutLoading)
        assertEquals(visibleIds, viewModel.state.value.positions.keys)
        visibleIds.forEach { id ->
            assertEquals(initialPositions[id], viewModel.state.value.positions[id])
        }
    }

    @Test
    fun retryLayoutAndEmptyGraphResetState() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        val repository = TestRepository()
        val graph = AnalyticsEngine.workspaceFromDataset(repository.dataset, Filter.All).graph
        val viewModel = NetworkViewModel(dispatcher)
        viewModel.updateGraph(graph)
        advanceUntilIdle()
        val firstPositions = viewModel.state.value.positions
        viewModel.retryLayout()
        advanceUntilIdle()
        assertEquals(firstPositions.keys, viewModel.state.value.positions.keys)
        assertEquals(firstPositions, viewModel.state.value.positions)

        viewModel.updateGraph(GraphSnapshot(emptyList(), emptyList()))
        advanceUntilIdle()
        assertTrue(viewModel.state.value.positions.isEmpty())
        assertEquals(0, viewModel.state.value.nodeCount)
        assertEquals(0, viewModel.state.value.edgeCount)
    }
}
