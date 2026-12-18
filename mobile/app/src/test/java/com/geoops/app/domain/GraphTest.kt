package com.geoops.app.domain

import com.geoops.app.TestDatasets
import com.geoops.app.domain.analytics.AnalyticsEngine
import com.geoops.app.domain.graph.GraphInsets
import com.geoops.app.domain.graph.GraphLayout
import com.geoops.app.domain.graph.GraphPoint
import com.geoops.app.domain.graph.GraphProjection
import com.geoops.app.domain.graph.GraphSearch
import com.geoops.app.domain.graph.GraphSize
import com.geoops.app.domain.graph.GraphViewport
import com.geoops.app.domain.model.Endpoint
import com.geoops.app.domain.model.EntityType
import com.geoops.app.domain.model.Filter
import com.geoops.app.domain.model.GraphNode
import com.geoops.app.domain.model.GraphPosition
import com.geoops.app.domain.model.GraphSnapshot
import com.geoops.app.feature.network.GraphStyleRules
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GraphTest {
    private val fixture = TestDatasets.loadDataset("fixture")
    private val graph = AnalyticsEngine.workspaceFromDataset(fixture, Filter.All).graph

    @Test
    fun layoutIsDeterministicNormalizedAndPreservesSharedPositionsForIsolatedNodes() {
        val first = GraphLayout.compute(graph)
        val second = GraphLayout.compute(graph)
        assertEquals(first, second)
        assertEquals(graph.nodes.map { it.id }.toSet(), first.keys)
        assertTrue(first.values.all { it.x in 0f..1f && it.y in 0f..1f })

        val isolated = GraphSnapshot(
            nodes = listOf(
                GraphNode(
                    id = "asset:A-1",
                    entity = Endpoint(EntityType.Asset, "A-1"),
                    label = "One",
                    degree = 0,
                    degreeCentrality = 0.0,
                    position = GraphPosition(1.0, 0.0),
                ),
                GraphNode(
                    id = "asset:A-2",
                    entity = Endpoint(EntityType.Asset, "A-2"),
                    label = "Two",
                    degree = 0,
                    degreeCentrality = 0.0,
                    position = GraphPosition(-1.0, 0.0),
                ),
            ),
            edges = emptyList(),
        )
        val positions = GraphLayout.compute(isolated)
        assertEquals(GraphPoint(1f, 0.5f), positions.getValue("asset:A-1"))
        assertEquals(GraphPoint(0f, 0.5f), positions.getValue("asset:A-2"))
        assertEquals(emptyMap<String, GraphPoint>(), GraphLayout.compute(GraphSnapshot(emptyList(), emptyList())))
    }

    @Test
    fun searchMatchesExactIdTypeLabelAndCombinedTerms() {
        val nodes = graph.nodes
        val firstAsset = nodes.first { it.entity.type == EntityType.Asset }
        val exactFirst = GraphSearch.matchNodes(nodes, firstAsset.entity.id)
        assertEquals(firstAsset.id, exactFirst.first().id)
        assertTrue(GraphSearch.matchNodes(nodes, "asset").isNotEmpty())
        assertTrue(GraphSearch.matchNodes(nodes, "facility").isNotEmpty())
        assertTrue(GraphSearch.matchNodes(nodes, " ").isEmpty())
        assertTrue(GraphSearch.matchNodes(nodes, "no-such-node").isEmpty())
        val labelTerms = firstAsset.label.lowercase().split(" ").take(2).joinToString(" ")
        assertTrue(GraphSearch.matchNodes(nodes, labelTerms).any { it.id == firstAsset.id })
    }

    @Test
    fun projectionUsesInsetsZoomFocalInvariantAndClampsPan() {
        val size = GraphSize(400f, 600f)
        val insets = GraphInsets(left = 20f, top = 60f, right = 20f, bottom = 80f)
        val viewport = GraphViewport()
        val bottomLeft = GraphProjection.project(GraphPoint(0f, 0f), size, viewport, insets)
        assertEquals(20f, bottomLeft.x, 0.001f)
        assertEquals(520f, bottomLeft.y, 0.001f)
        val topRight = GraphProjection.project(GraphPoint(1f, 1f), size, viewport, insets)
        assertEquals(380f, topRight.x, 0.001f)
        assertEquals(60f, topRight.y, 0.001f)

        val focus = GraphPoint(250f, 300f)
        val worldBefore = GraphProjection.unproject(focus, size, viewport, insets)
        val zoomed = GraphProjection.zoomAround(viewport, 2f, focus, size, insets)
        assertEquals(2f, zoomed.zoom, 0.0001f)
        val worldAfter = GraphProjection.unproject(focus, size, zoomed, insets)
        assertEquals(worldBefore.x, worldAfter.x, 0.001f)
        assertEquals(worldBefore.y, worldAfter.y, 0.001f)

        val clamped = GraphProjection.clamp(
            GraphViewport(zoom = 2f, panX = 10_000f, panY = -10_000f),
            size,
            insets,
        )
        assertEquals(180f, clamped.panX, 0.001f)
        assertEquals(-230f, clamped.panY, 0.001f)
        assertEquals(1f, GraphProjection.clamp(GraphViewport(zoom = 0.1f), size, insets).zoom, 0f)
        assertEquals(8f, GraphProjection.clamp(GraphViewport(zoom = 100f), size, insets).zoom, 0f)
    }

    @Test
    fun focusAndHitTestLocateTheNearestTransformedNode() {
        val size = GraphSize(400f, 600f)
        val insets = GraphInsets(20f, 60f, 20f, 80f)
        val target = GraphPoint(0.25f, 0.75f)
        val focused = GraphProjection.focusOn(target, GraphViewport(), size, insets)
        val centered = GraphProjection.project(target, size, focused, insets)
        assertEquals(200f, centered.x, 0.01f)
        assertEquals(290f, centered.y, 0.01f)

        val positions = mapOf(
            "asset:A" to GraphPoint(0.5f, 0.5f),
            "asset:B" to GraphPoint(0.6f, 0.5f),
        )
        val center = GraphProjection.project(GraphPoint(0.5f, 0.5f), size, GraphViewport(), insets)
        assertEquals(
            "asset:A",
            GraphProjection.hitTest(
                positions,
                center,
                size,
                GraphViewport(),
                insets,
                hitRadiusPx = 30f,
            ),
        )
        assertEquals(
            "asset:B",
            GraphProjection.hitTest(
                positions,
                GraphProjection.project(GraphPoint(0.6f, 0.5f), size, GraphViewport(), insets),
                size,
                GraphViewport(),
                insets,
                hitRadiusPx = 30f,
            ),
        )
        assertNull(
            GraphProjection.hitTest(
                positions,
                GraphPoint(0f, 0f),
                size,
                GraphViewport(),
                insets,
                hitRadiusPx = 10f,
            ),
        )
    }

    @Test
    fun styleRulesIncreaseNodeSizeWithDegreeAndFacilityType() {
        val low = GraphStyleRules.nodeRadiusDp(0, EntityType.Asset)
        val high = GraphStyleRules.nodeRadiusDp(25, EntityType.Asset)
        val facility = GraphStyleRules.nodeRadiusDp(0, EntityType.Facility)
        assertTrue(high > low)
        assertTrue(facility > low)
        assertEquals(9.5f, GraphStyleRules.nodeRadiusDp(500, EntityType.Facility), 0.001f)
        assertEquals(2.4f, GraphStyleRules.edgeWidthDp(100.0), 0.001f)
        assertTrue(GraphStyleRules.densityScale(360f, 400f, 1000) < GraphStyleRules.densityScale(360f, 400f, 10))
        assertTrue(GraphLayout.naturalCompare("F-2", "F-10") < 0)
        assertTrue(GraphLayout.naturalCompare("F-10", "F-10") == 0)
    }
}
