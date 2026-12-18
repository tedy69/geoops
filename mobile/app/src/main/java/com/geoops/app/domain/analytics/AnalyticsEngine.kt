package com.geoops.app.domain.analytics

import com.geoops.app.domain.model.Activity
import com.geoops.app.domain.model.ActivityPage
import com.geoops.app.domain.model.Asset
import com.geoops.app.domain.model.Comparison
import com.geoops.app.domain.model.DatasetRecords
import com.geoops.app.domain.model.Endpoint
import com.geoops.app.domain.model.EntityType
import com.geoops.app.domain.model.Facility
import com.geoops.app.domain.model.Filter
import com.geoops.app.domain.model.FilterRules
import com.geoops.app.domain.model.GraphEdge
import com.geoops.app.domain.model.GraphNode
import com.geoops.app.domain.model.GraphSnapshot
import com.geoops.app.domain.model.GroupCount
import com.geoops.app.domain.model.Marker
import com.geoops.app.domain.model.NodeDetail
import com.geoops.app.domain.model.Relationship
import com.geoops.app.domain.model.SortColumn
import com.geoops.app.domain.model.SortDirection
import com.geoops.app.domain.model.Summary
import com.geoops.app.domain.model.TableOptions
import com.geoops.app.domain.model.TrendBucket
import com.geoops.app.domain.model.ValueTotal
import com.geoops.app.domain.model.WorkspaceSnapshot
import java.time.LocalDate
import java.time.temporal.ChronoUnit

object AnalyticsEngine {
    private const val MAX_DENSE_DAYS = 3660L

    fun coverageOf(activities: List<Activity>): Pair<LocalDate, LocalDate>? {
        if (activities.isEmpty()) return null
        var first = activities.first().localDate
        var last = first
        for (activity in activities) {
            if (activity.localDate.isBefore(first)) first = activity.localDate
            if (activity.localDate.isAfter(last)) last = activity.localDate
        }
        return first to last
    }

    fun matchesFacets(filter: Filter, activity: Activity): Boolean =
        (filter.categories.isEmpty() || activity.category in filter.categories) &&
            (filter.regionCodes.isEmpty() || activity.regionCode in filter.regionCodes)

    fun matchesDay(filter: Filter, date: LocalDate): Boolean =
        (filter.startInclusive == null || !date.isBefore(filter.startInclusive)) &&
            (filter.endExclusive == null || date.isBefore(filter.endExclusive))

    fun matches(filter: Filter, activity: Activity): Boolean =
        matchesFacets(filter, activity) && matchesDay(filter, activity.localDate)

    fun workspaceFromDataset(dataset: DatasetRecords, filter: Filter): WorkspaceSnapshot {
        FilterRules.validate(filter, dataset.regions.keys)
        val matching = dataset.activities.filter { matches(filter, it) }.sortedBy { it.sourceOrder }
        val coverage = coverageOf(dataset.activities)
        val previousCount = FilterRules.previousPeriod(filter, coverage)?.let { (start, end) ->
            dataset.activities.count { activity ->
                matchesFacets(filter, activity) &&
                    !activity.localDate.isBefore(start) && activity.localDate.isBefore(end)
            }
        }
        return buildWorkspace(
            filter = filter,
            matchingActivities = matching,
            previousCount = previousCount,
            assetsById = dataset.assets.associateBy { it.id },
            facilitiesById = dataset.facilities.associateBy { it.id },
            relationships = dataset.relationships,
            regions = dataset.regions,
            coverage = coverage,
        )
    }

    fun buildWorkspace(
        filter: Filter,
        matchingActivities: List<Activity>,
        previousCount: Int?,
        assetsById: Map<String, Asset>,
        facilitiesById: Map<String, Facility>,
        relationships: List<Relationship>,
        regions: Map<String, String>,
        coverage: Pair<LocalDate, LocalDate>?,
    ): WorkspaceSnapshot {
        val trendCounts = sortedMapOf<LocalDate, Int>()
        val categoryCounts = sortedMapOf<String, Int>()
        val regionCounts = sortedMapOf<String, Int>()
        val unitTotals = sortedMapOf<String, Double>()
        val markers = ArrayList<Marker>(matchingActivities.size)

        for (activity in matchingActivities.sortedBy { it.sourceOrder }) {
            val date = activity.localDate
            trendCounts[date] = (trendCounts[date] ?: 0) + 1
            categoryCounts[activity.category] = (categoryCounts[activity.category] ?: 0) + 1
            regionCounts[activity.regionCode] = (regionCounts[activity.regionCode] ?: 0) + 1
            unitTotals[activity.unit] = (unitTotals[activity.unit] ?: 0.0) + activity.value
            markers += Marker(activity.id, activity.coordinates)
        }
        denseWindow(filter, coverage)?.let { (start, end) ->
            var date = start
            while (date.isBefore(end)) {
                if (!trendCounts.containsKey(date)) trendCounts[date] = 0
                date = date.plusDays(1)
            }
        }

        val graph = buildGraph(matchingActivities, assetsById, facilitiesById, relationships)
        val summary = Summary(
            activityCount = matchingActivities.size,
            activeAssetCount = matchingActivities.map { it.assetId }.filter { it in assetsById }.distinct().size,
            regionCount = regionCounts.size,
            relationshipCount = graph.edges.size,
            comparison = previousCount?.let { count ->
                val absolute = matchingActivities.size - count
                Comparison(
                    previousCount = count,
                    absoluteChange = absolute,
                    percentChange = if (count != 0) 100.0 * absolute / count else null,
                )
            },
        )
        return WorkspaceSnapshot(
            filter = filter,
            summary = summary,
            trend = trendCounts.map { TrendBucket(it.key, it.value) },
            categories = categoryCounts.map { GroupCount(it.key, it.value) },
            regions = regionCounts.map { GroupCount(it.key, it.value) },
            valueTotals = unitTotals.map { ValueTotal(it.key, it.value.takeIf(Double::isFinite)) },
            markers = markers,
            graph = graph,
            activityPage = pageFromFiltered(
                matchingActivities = matchingActivities,
                assetsById = assetsById,
                regions = regions,
                options = TableOptions(),
            ),
        )
    }

    fun pageFromFiltered(
        matchingActivities: List<Activity>,
        assetsById: Map<String, Asset>,
        regions: Map<String, String>,
        options: TableOptions,
    ): ActivityPage {
        FilterRules.validateTable(options)
        val search = options.search.trim().lowercase()
        val filtered = if (search.isEmpty()) {
            matchingActivities
        } else {
            matchingActivities.filter { activity ->
                val assetName = assetsById[activity.assetId]?.name.orEmpty()
                val regionName = regions[activity.regionCode].orEmpty()
                listOf(
                    activity.id,
                    assetName,
                    activity.category,
                    activity.regionCode,
                    regionName,
                    activity.category.replace('-', ' '),
                ).any { it.lowercase().contains(search) }
            }
        }
        val sorted = filtered.sortedWith(comparator(options.sort, assetsById, regions))
        val first = options.page * options.pageSize
        val items = if (first >= sorted.size) emptyList() else sorted.drop(first).take(options.pageSize)
        return ActivityPage(
            page = options.page,
            pageSize = options.pageSize,
            totalCount = sorted.size,
            items = items,
            assetNames = items.associate { activity ->
                activity.assetId to assetsById[activity.assetId]?.name.orEmpty()
            },
        )
    }

    fun activityPageFromDataset(
        dataset: DatasetRecords,
        filter: Filter,
        options: TableOptions,
    ): ActivityPage {
        FilterRules.validate(filter, dataset.regions.keys)
        val matching = dataset.activities.filter { matches(filter, it) }
        return pageFromFiltered(
            matchingActivities = matching,
            assetsById = dataset.assets.associateBy { it.id },
            regions = dataset.regions,
            options = options,
        )
    }

    fun nodeDetail(graph: GraphSnapshot, endpoint: Endpoint): NodeDetail? {
        val nodeId = endpoint.nodeId
        val nodesById = graph.nodes.associateBy { it.id }
        val node = nodesById[nodeId] ?: return null
        val adjacency = mutableMapOf<String, MutableList<String>>()
        for (edge in graph.edges) {
            adjacency.getOrPut(edge.source) { mutableListOf() }.add(edge.target)
            adjacency.getOrPut(edge.target) { mutableListOf() }.add(edge.source)
        }
        val neighbors = adjacency[nodeId].orEmpty().sorted().mapNotNull(nodesById::get)
        val seen = mutableSetOf(node.id)
        val queue = ArrayDeque<String>()
        queue.add(node.id)
        while (queue.isNotEmpty()) {
            val current = queue.removeFirst()
            for (next in adjacency[current].orEmpty()) {
                if (seen.add(next)) queue.add(next)
            }
        }
        return NodeDetail(node = node, neighbors = neighbors, componentSize = seen.size)
    }

    private fun denseWindow(
        filter: Filter,
        coverage: Pair<LocalDate, LocalDate>?,
    ): Pair<LocalDate, LocalDate>? {
        val start = filter.startInclusive ?: coverage?.first ?: return null
        val end = filter.endExclusive ?: coverage?.second?.plusDays(1) ?: return null
        val days = ChronoUnit.DAYS.between(start, end)
        return if (days in 0..MAX_DENSE_DAYS) start to end else null
    }

    private fun buildGraph(
        activities: List<Activity>,
        assetsById: Map<String, Asset>,
        facilitiesById: Map<String, Facility>,
        relationships: List<Relationship>,
    ): GraphSnapshot {
        val activeAssetIds = activities.map { it.assetId }.filter { it in assetsById }.toSortedSet()
        val activeFacilityIds = activeAssetIds.mapNotNull { assetsById[it]?.facilityId }
            .filter { it in facilitiesById }
            .toSortedSet()
        val activeNodes = buildSet {
            activeAssetIds.forEach { add("${EntityType.Asset.wire}:$it") }
            activeFacilityIds.forEach { add("${EntityType.Facility.wire}:$it") }
        }
        val edges = relationships.mapNotNull { relationship ->
            val source = relationship.source.nodeId
            val target = relationship.target.nodeId
            if (source !in activeNodes || target !in activeNodes) return@mapNotNull null
            val ordered = if (source <= target) source to target else target to source
            GraphEdge(
                id = relationship.id,
                source = ordered.first,
                target = ordered.second,
                kind = relationship.kind,
                weight = relationship.weight,
            )
        }.sortedBy { it.id }
        val degrees = mutableMapOf<String, Int>()
        for (edge in edges) {
            degrees[edge.source] = (degrees[edge.source] ?: 0) + 1
            degrees[edge.target] = (degrees[edge.target] ?: 0) + 1
        }
        val total = activeNodes.size
        val nodes = buildList {
            for (id in activeAssetIds) {
                val asset = assetsById.getValue(id)
                val nodeId = "${EntityType.Asset.wire}:$id"
                val degree = degrees[nodeId] ?: 0
                add(
                    GraphNode(
                        id = nodeId,
                        entity = Endpoint(EntityType.Asset, id),
                        label = asset.name,
                        degree = degree,
                        degreeCentrality = if (total > 1) degree.toDouble() / (total - 1) else 0.0,
                        position = asset.position,
                    ),
                )
            }
            for (id in activeFacilityIds) {
                val facility = facilitiesById.getValue(id)
                val nodeId = "${EntityType.Facility.wire}:$id"
                val degree = degrees[nodeId] ?: 0
                add(
                    GraphNode(
                        id = nodeId,
                        entity = Endpoint(EntityType.Facility, id),
                        label = facility.name,
                        degree = degree,
                        degreeCentrality = if (total > 1) degree.toDouble() / (total - 1) else 0.0,
                        position = facility.position,
                    ),
                )
            }
        }
        return GraphSnapshot(nodes = nodes, edges = edges)
    }

    private fun comparator(
        sort: com.geoops.app.domain.model.TableSort,
        assetsById: Map<String, Asset>,
        regions: Map<String, String>,
    ): Comparator<Activity> = Comparator { left, right ->
        if (sort.column == SortColumn.Value) {
            val unitOrder = left.unit.compareTo(right.unit)
            if (unitOrder != 0) return@Comparator unitOrder
            val valueOrder = left.value.compareTo(right.value)
            val directed = if (sort.direction == SortDirection.Desc) -valueOrder else valueOrder
            if (directed != 0) return@Comparator directed
            return@Comparator left.id.compareTo(right.id)
        }
        val order = when (sort.column) {
            SortColumn.Timestamp -> left.timestamp.compareTo(right.timestamp)
            SortColumn.ActivityId -> left.id.compareTo(right.id)
            SortColumn.Asset -> {
                val leftName = assetsById[left.assetId]?.name.orEmpty()
                val rightName = assetsById[right.assetId]?.name.orEmpty()
                leftName.compareTo(rightName)
            }
            SortColumn.Region -> {
                val leftName = regions[left.regionCode].orEmpty()
                val rightName = regions[right.regionCode].orEmpty()
                leftName.compareTo(rightName)
            }
            SortColumn.Category -> left.category.compareTo(right.category)
            SortColumn.Status -> left.status.ordinal.compareTo(right.status.ordinal)
            SortColumn.Value -> error("Handled above")
        }
        val directed = if (sort.direction == SortDirection.Desc) -order else order
        if (directed != 0) directed else left.id.compareTo(right.id)
    }
}
