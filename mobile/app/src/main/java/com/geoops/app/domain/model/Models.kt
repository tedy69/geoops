package com.geoops.app.domain.model

import java.time.Instant
import java.time.LocalDate

enum class EntityType(val wire: String) {
    Asset("asset"),
    Facility("facility");

    companion object {
        fun fromWire(value: String): EntityType = entries.firstOrNull { it.wire == value }
            ?: error("Unknown entity type: $value")
    }
}

enum class RelationshipKind(val wire: String) {
    SharedService("shared-service"),
    Coordination("coordination");

    companion object {
        fun fromWire(value: String): RelationshipKind = entries.firstOrNull { it.wire == value }
            ?: error("Unknown relationship kind: $value")
    }
}

enum class ActivityStatus(val wire: String) {
    Completed("completed"),
    Scheduled("scheduled"),
    NeedsReview("needs-review");

    companion object {
        fun fromWire(value: String): ActivityStatus = entries.firstOrNull { it.wire == value }
            ?: error("Unknown status: $value")
    }
}

enum class SortColumn(val label: String) {
    Timestamp("Date (WIB)"),
    ActivityId("Record"),
    Asset("Asset"),
    Region("Region"),
    Category("Category"),
    Status("Status"),
    Value("Value"),
}

enum class SortDirection(val wire: String) {
    Asc("asc"),
    Desc("desc");

    fun toggled(): SortDirection = if (this == Asc) Desc else Asc
}

data class GraphPosition(val x: Double, val y: Double)

data class Coordinates(val longitude: Double, val latitude: Double)

data class DatasetMetadata(
    val schemaVersion: Int,
    val datasetId: String,
    val datasetVersion: Int,
    val label: String,
    val synthetic: Boolean,
    val provenance: String,
    val timeZone: String,
)

data class Facility(
    val id: String,
    val name: String,
    val regionCode: String,
    val coordinates: Coordinates,
    val position: GraphPosition,
)

data class ActiveAsset(
    val id: String,
    val name: String,
    val facilityId: String,
    val regionCode: String,
    val regionName: String,
    val coordinates: Coordinates,
)

data class Asset(
    val id: String,
    val name: String,
    val facilityId: String,
    val regionCode: String,
    val coordinates: Coordinates,
    val position: GraphPosition,
)

data class Activity(
    val id: String,
    val assetId: String,
    val timestamp: Instant,
    val localDate: LocalDate,
    val regionCode: String,
    val category: String,
    val status: ActivityStatus,
    val coordinates: Coordinates,
    val value: Double,
    val unit: String,
    val sourceOrder: Int,
)

data class Endpoint(val type: EntityType, val id: String) {
    val nodeId: String get() = "${type.wire}:$id"
}

data class Relationship(
    val id: String,
    val source: Endpoint,
    val target: Endpoint,
    val kind: RelationshipKind,
    val weight: Double,
)

data class Region(val code: String, val name: String)

data class DatasetRecords(
    val metadata: DatasetMetadata,
    val facilities: List<Facility>,
    val assets: List<Asset>,
    val activities: List<Activity>,
    val relationships: List<Relationship>,
    val regions: Map<String, String>,
)

data class DatasetInfo(
    val revision: Int,
    val metadata: DatasetMetadata,
    val activityCount: Int,
    val assetCount: Int,
    val facilityCount: Int,
    val relationshipCount: Int,
    val firstDate: LocalDate?,
    val lastDate: LocalDate?,
    val categories: List<String>,
    val regionNames: Map<String, String>,
    val totalEntityCount: Int,
)

data class Filter(
    val startInclusive: LocalDate? = null,
    val endExclusive: LocalDate? = null,
    val categories: List<String> = emptyList(),
    val regionCodes: List<String> = emptyList(),
) {
    companion object {
        val All = Filter()
    }
}

data class TableSort(
    val column: SortColumn = SortColumn.Timestamp,
    val direction: SortDirection = SortDirection.Desc,
)

data class TableOptions(
    val page: Int = 0,
    val pageSize: Int = 25,
    val search: String = "",
    val sort: TableSort = TableSort(),
)

sealed interface Selection {
    data class Activity(val id: String) : Selection
    data class Asset(val id: String) : Selection
    data class Facility(val id: String) : Selection
}

data class Comparison(
    val previousCount: Int,
    val absoluteChange: Int,
    val percentChange: Double?,
)

data class Summary(
    val activityCount: Int,
    val activeAssetCount: Int,
    val regionCount: Int,
    val relationshipCount: Int,
    val comparison: Comparison?,
)

data class TrendBucket(val date: LocalDate, val count: Int)

data class GroupCount(val key: String, val count: Int)

data class ValueTotal(val unit: String, val total: Double?)

data class Marker(val activityId: String, val coordinates: Coordinates)

data class GraphNode(
    val id: String,
    val entity: Endpoint,
    val label: String,
    val degree: Int,
    val degreeCentrality: Double,
    val position: GraphPosition,
)

data class GraphEdge(
    val id: String,
    val source: String,
    val target: String,
    val kind: RelationshipKind,
    val weight: Double,
)

data class GraphSnapshot(
    val nodes: List<GraphNode>,
    val edges: List<GraphEdge>,
)

data class NodeDetail(
    val node: GraphNode,
    val neighbors: List<GraphNode>,
    val componentSize: Int,
)

data class WorkspaceSnapshot(
    val filter: Filter,
    val summary: Summary,
    val trend: List<TrendBucket>,
    val categories: List<GroupCount>,
    val regions: List<GroupCount>,
    val valueTotals: List<ValueTotal>,
    val markers: List<Marker>,
    val graph: GraphSnapshot,
    val activityPage: ActivityPage,
)

data class ActivityPage(
    val page: Int,
    val pageSize: Int,
    val totalCount: Int,
    val items: List<Activity>,
    val assetNames: Map<String, String>,
)

data class ActivityRow(
    val activity: Activity,
    val assetName: String,
    val regionName: String,
)

sealed interface RecordDetail {
    data class ActivityDetail(
        val activity: Activity,
        val asset: Asset,
        val facility: Facility,
    ) : RecordDetail

    data class AssetDetail(
        val asset: Asset,
        val facility: Facility,
    ) : RecordDetail

    data class FacilityDetail(
        val facility: Facility,
    ) : RecordDetail
}
