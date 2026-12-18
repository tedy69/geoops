use std::collections::BTreeMap;

use chrono::NaiveDate;
use serde::{Deserialize, Serialize};

use crate::domain::{
    Activity, Asset, Coordinates, Dataset, Endpoint, Facility, Metadata, RelationshipKind,
};

#[derive(Clone, Debug, Default, Deserialize, Eq, PartialEq, Serialize)]
#[serde(default, deny_unknown_fields, rename_all = "camelCase")]
pub(crate) struct Filter {
    pub(crate) start_inclusive: Option<String>,
    pub(crate) end_exclusive: Option<String>,
    pub(crate) categories: Vec<String>,
    pub(crate) region_codes: Vec<String>,
}

#[derive(Clone, Debug, Deserialize, Eq, PartialEq, Serialize)]
#[serde(deny_unknown_fields, rename_all = "camelCase")]
pub(crate) struct Scope {
    pub(crate) dataset_revision: u64,
    pub(crate) query_id: String,
    pub(crate) filter: Filter,
}

#[derive(Clone, Copy, Debug, Default, Deserialize)]
#[serde(rename_all = "camelCase")]
pub(crate) enum SortColumn {
    #[default]
    Timestamp,
    ActivityId,
    Asset,
    Region,
    Category,
    Status,
    Value,
}

#[derive(Clone, Copy, Debug, Default, Deserialize)]
#[serde(rename_all = "lowercase")]
pub(crate) enum SortDirection {
    Asc,
    #[default]
    Desc,
}

#[derive(Clone, Copy, Debug, Default, Deserialize)]
#[serde(default, deny_unknown_fields, rename_all = "camelCase")]
pub(crate) struct Sort {
    pub(crate) column: SortColumn,
    pub(crate) direction: SortDirection,
}

#[derive(Clone, Debug, Deserialize)]
#[serde(default, deny_unknown_fields, rename_all = "camelCase")]
pub(crate) struct TableOptions {
    pub(crate) page: usize,
    pub(crate) page_size: usize,
    pub(crate) search: String,
    pub(crate) sort: Sort,
}

impl Default for TableOptions {
    fn default() -> Self {
        Self {
            page: 0,
            page_size: 25,
            search: String::new(),
            sort: Sort::default(),
        }
    }
}

#[derive(Debug, Default, Deserialize)]
#[serde(default, deny_unknown_fields, rename_all = "camelCase")]
pub(crate) struct ExportOptions {
    pub(crate) search: String,
    pub(crate) sort: Sort,
}

#[derive(Debug, Deserialize)]
#[serde(tag = "type", rename_all = "lowercase", deny_unknown_fields)]
pub(crate) enum Selection {
    Activity { id: String },
    Asset { id: String },
    Facility { id: String },
}

#[derive(Debug, Serialize)]
#[serde(tag = "type", rename_all = "lowercase")]
pub(crate) enum RecordDetail {
    Activity {
        activity: Activity,
        asset: Asset,
        facility: Facility,
    },
    Asset {
        asset: Asset,
        facility: Facility,
    },
    Facility {
        facility: Facility,
    },
}

#[derive(Debug, Serialize)]
#[serde(rename_all = "camelCase")]
pub(crate) struct DatasetSummary {
    pub(crate) metadata: Metadata,
    pub(crate) activity_count: usize,
    pub(crate) asset_count: usize,
    pub(crate) facility_count: usize,
    pub(crate) relationship_count: usize,
    pub(crate) first_date: Option<NaiveDate>,
    pub(crate) last_date: Option<NaiveDate>,
}

impl From<&Dataset> for DatasetSummary {
    fn from(dataset: &Dataset) -> Self {
        let records = dataset.records();
        Self {
            metadata: records.metadata.clone(),
            activity_count: records.activities.len(),
            asset_count: records.assets.len(),
            facility_count: records.facilities.len(),
            relationship_count: records.relationships.len(),
            first_date: dataset.coverage.map(|(first, _)| first),
            last_date: dataset.coverage.map(|(_, last)| last),
        }
    }
}

#[derive(Debug, Serialize)]
#[serde(rename_all = "camelCase")]
pub(crate) struct DatasetInfo {
    pub(crate) dataset_revision: u64,
    pub(crate) summary: DatasetSummary,
    pub(crate) categories: Vec<String>,
    pub(crate) region_names: BTreeMap<String, String>,
}

#[derive(Clone, Copy, Deserialize)]
#[serde(rename_all = "lowercase")]
pub(crate) enum ChartKind {
    Trend,
    Categories,
}

#[derive(Serialize)]
#[serde(tag = "status", rename_all = "lowercase")]
pub(crate) enum ChartExportResult {
    Cancelled,
    Saved,
}

#[derive(Debug, Serialize)]
#[serde(
    tag = "status",
    rename_all = "camelCase",
    rename_all_fields = "camelCase"
)]
pub(crate) enum ImportResult {
    Cancelled,
    Ready {
        preview_id: u64,
        base_revision: u64,
        summary: DatasetSummary,
    },
}

#[derive(Debug, Serialize)]
#[serde(
    tag = "status",
    rename_all = "camelCase",
    rename_all_fields = "camelCase"
)]
pub(crate) enum ExportResult {
    Cancelled,
    Saved { row_count: usize, scope: Scope },
}

#[derive(Debug, Serialize)]
#[serde(rename_all = "camelCase")]
pub(crate) struct Comparison {
    pub(crate) previous_count: usize,
    pub(crate) absolute_change: i64,
    pub(crate) percent_change: Option<f64>,
}

#[derive(Debug, Serialize)]
#[serde(rename_all = "camelCase")]
pub(crate) struct Summary {
    pub(crate) activity_count: usize,
    pub(crate) active_asset_count: usize,
    pub(crate) region_count: usize,
    pub(crate) relationship_count: usize,
    pub(crate) comparison: Option<Comparison>,
}

#[derive(Debug, Serialize)]
pub(crate) struct TrendBucket {
    pub(crate) date: NaiveDate,
    pub(crate) count: usize,
}

#[derive(Debug, Serialize)]
pub(crate) struct GroupCount {
    pub(crate) key: String,
    pub(crate) count: usize,
}

#[derive(Debug, Serialize)]
pub(crate) struct ValueTotal {
    pub(crate) unit: String,
    pub(crate) total: Option<f64>,
}

#[derive(Debug, Serialize)]
#[serde(rename_all = "camelCase")]
pub(crate) struct Marker {
    pub(crate) activity_id: String,
    pub(crate) coordinates: Coordinates,
}

#[derive(Debug, Serialize)]
pub(crate) struct Position {
    pub(crate) x: f64,
    pub(crate) y: f64,
}

#[derive(Debug, Serialize)]
#[serde(rename_all = "camelCase")]
pub(crate) struct GraphNode {
    pub(crate) id: String,
    pub(crate) entity: Endpoint,
    pub(crate) label: String,
    pub(crate) degree: usize,
    pub(crate) degree_centrality: f64,
    pub(crate) position: Position,
}

#[derive(Debug, Serialize)]
pub(crate) struct GraphEdge {
    pub(crate) id: String,
    pub(crate) source: String,
    pub(crate) target: String,
    pub(crate) kind: RelationshipKind,
    pub(crate) weight: f64,
}

#[derive(Debug, Serialize)]
pub(crate) struct GraphSnapshot {
    pub(crate) nodes: Vec<GraphNode>,
    pub(crate) edges: Vec<GraphEdge>,
}

#[derive(Debug, Serialize)]
#[serde(rename_all = "camelCase")]
pub(crate) struct NodeDetail {
    pub(crate) node: GraphNode,
    pub(crate) neighbors: Vec<GraphNode>,
    pub(crate) component_size: usize,
}

#[derive(Debug, Serialize)]
#[serde(rename_all = "camelCase")]
pub(crate) struct ActivityPage {
    pub(crate) page: usize,
    pub(crate) page_size: usize,
    pub(crate) total_count: usize,
    pub(crate) items: Vec<Activity>,
    pub(crate) asset_names: BTreeMap<String, String>,
}

#[derive(Debug, Serialize)]
#[serde(rename_all = "camelCase")]
pub(crate) struct WorkspaceSnapshot {
    #[serde(flatten)]
    pub(crate) scope: Scope,
    pub(crate) summary: Summary,
    pub(crate) trend: Vec<TrendBucket>,
    pub(crate) categories: Vec<GroupCount>,
    pub(crate) regions: Vec<GroupCount>,
    pub(crate) value_totals: Vec<ValueTotal>,
    pub(crate) markers: Vec<Marker>,
    pub(crate) graph: GraphSnapshot,
    pub(crate) activity_page: ActivityPage,
}

#[derive(Debug, Serialize)]
pub(crate) struct Scoped<T> {
    pub(crate) scope: Scope,
    pub(crate) result: T,
}

#[derive(Debug, Serialize)]
#[serde(rename_all = "camelCase")]
pub(crate) struct ComparisonSide {
    pub(crate) summary: Summary,
    pub(crate) trend: Vec<TrendBucket>,
    pub(crate) categories: Vec<GroupCount>,
    pub(crate) regions: Vec<GroupCount>,
    pub(crate) value_totals: Vec<ValueTotal>,
}

impl From<WorkspaceSnapshot> for ComparisonSide {
    fn from(snapshot: WorkspaceSnapshot) -> Self {
        Self {
            summary: snapshot.summary,
            trend: snapshot.trend,
            categories: snapshot.categories,
            regions: snapshot.regions,
            value_totals: snapshot.value_totals,
        }
    }
}

#[derive(Debug, Serialize)]
#[serde(rename_all = "camelCase")]
pub(crate) struct ComparisonResponse {
    pub(crate) dataset_revision: u64,
    pub(crate) request_id: String,
    pub(crate) primary: ComparisonSide,
    pub(crate) secondary: ComparisonSide,
}
