# GeoOps desktop IPC

Phase 02 provides the Rust command handlers and native file dialogs. Phase 03 connects them to the desktop workbench and adds chart PNG output. Phase 04 wires `get_node_detail` to the network node inspector and map/graph selection. Phase 07 adds read-only `compare_workspaces` for cohort comparison. The shared [v1 schema](../shared/schemas/geoops-v1.schema.json) defines the data and workspace response shapes. Tauri command arguments and serialized records use camelCase unless a tagged value is shown otherwise.

## Dataset lifecycle and files

| Invoke command | Arguments | Result |
| --- | --- | --- |
| `dataset_info` | None | `{ datasetRevision, summary, categories, regionNames }` for the active in-memory dataset. The full dataset facet lists remain available when a filter returns no matches. The packaged synthetic demo starts at revision 1. |
| `load_default_dataset` | `{ expectedRevision }` | Activates the packaged demo under a new revision after checking the caller's revision. Returns dataset info. |
| `preview_import` | `{ expectedRevision }` | Opens the system file picker. Returns `{ status: "cancelled" }` or `{ status: "ready", previewId, baseRevision, summary }`. The active dataset stays usable during preview. |
| `commit_import` | `{ previewId, baseRevision }` | Activates the fully validated staged dataset once and returns dataset info at the next revision. A new staged selection or stale base revision invalidates the previous preview. |
| `discard_import` | `{ previewId, baseRevision }` | Releases the current staged dataset and returns info for the active revision. |
| `export_csv` | `{ scope, options }` | Opens the system save dialog. Returns `{ status: "cancelled" }` or `{ status: "saved", rowCount, scope }`. Options accept `search` and `sort`. Send `{}` to export all globally matching activities. |
| `save_chart_png` | `{ scope, chart, bytes }` | Validates the ECharts PNG and opens the system save dialog. `chart` is `trend` or `categories`. Returns `{ status: "cancelled" }` or `{ status: "saved" }`. |

Dataset summaries contain `metadata`, activity/asset/facility/relationship counts, and `firstDate` and `lastDate` in `Asia/Jakarta`, with `null` dates when there are no activities.

Use the [CSV and GeoJSON samples](../shared/README.md#import-samples) as the import format. Native commands accept no caller-supplied filesystem path. Import accepts `.csv` and `.geojson` local regular files, up to 32 MiB, with UTF-8 BOM accepted if present. Export writes a `.csv` local regular file. File validation or cancellation leaves the active dataset unchanged. CSV export writes a temporary file in the selected directory and replaces the destination only after writing succeeds. The command checks the query again before publishing. Export includes the full scope by default and escapes formula-like text in entity names. Validated numeric coordinates and values remain numeric. [Tauri dialog API](https://v2.tauri.app/plugin/dialog/), [OWASP CSV injection](https://owasp.org/www-community/attacks/CSV_Injection).

PNG export uses the live chart's canvas, including its title, count label and date range. The Rust command accepts a byte array, decodes the PNG under size limits (8 MiB, up to 4,096 pixels per side), and checks the scope before writing through the same atomic file publishing path.

Errors returned by command handlers use `{ code, message }`. `code` is one of `invalid_input`, `file_type`, `read_file`, `write_file`, `stale_revision`, `stale_query`, `stale_preview`, `not_found`, or `internal`. Messages omit file paths and raw parser errors. Tauri can also reject a structurally malformed invoke before the command handler runs. Discard a stale query response and reload dataset info when the revision changes.

## Workspace and detail requests

```json
{
  "scope": {
    "datasetRevision": 1,
    "queryId": "request-12",
    "filter": {
      "startInclusive": "2025-06-01",
      "endExclusive": "2025-07-01",
      "categories": [],
      "regionCodes": []
    }
  }
}
```

| Invoke command | Arguments | Result |
| --- | --- | --- |
| `query_workspace` | `{ scope }` | The scope fields at the root of `WorkspaceSnapshot`, along with summary, trend, group counts, `valueTotals`, markers, graph, and the first 25 activity rows sorted newest first. |
| `compare_workspaces` | `{ datasetRevision, requestId, primary, secondary }` | `{ datasetRevision, requestId, primary, secondary }`. Each side contains summary, trend, categories, regions, and `valueTotals` computed with the existing workspace rules for one filter; markers, graph, and rows are omitted. The command is read-only and does not register or replace the active workspace query. |
| `query_activity_page` | `{ scope, options }` | `{ scope, result: { page, pageSize, totalCount, items, assetNames } }`. The name lookup covers the page's assets. Send `{}` for default options. |
| `get_record_detail` | `{ scope, selection }` | `{ scope, result }`. Use `{ type: "activity", id }`, `{ type: "asset", id }` or `{ type: "facility", id }`. Activity details include its asset and facility. Asset details include its facility. |
| `get_node_detail` | `{ scope, node }` | `{ scope, result: { node, neighbors, componentSize } }` for a visible `{ type: "asset" \| "facility", id }` endpoint. |

Register a unique `queryId` for each workspace request. Reuse the exact `scope` returned by the workspace when requesting pages, details or exports. Rust rejects work whose revision or registered query has changed. When applying each response, match its revision and query ID to the current UI request. Also use a table request counter for changes to table search, sort or page within one scope.

For comparison, send the active `datasetRevision` plus a unique `requestId` and two filters. Rust validates both filters and the request ID and rejects an unknown revision. The UI increments its comparison request counter on each request and clear, discards stale responses, and verifies the returned `datasetRevision` and `requestId` before showing a result. Comparison failures do not replace the active workspace.

`options` for a page accepts zero-based `page`, `pageSize` from 1 to 100, optional `search`, and `sort` with `column` and `direction` (`asc` or `desc`). Columns are `timestamp`, `activityId`, `asset`, `region`, `category`, `status`, and `value`. Default is `timestamp` descending, with ID ascending as the tie-breaker for every sort. `value` groups by unit first. `region` sorts by catalog name. Status order is completed, scheduled, then needs-review for ascending sorts. Search is case-insensitive across activity ID, asset name, category, and region name/code. An out-of-range page returns no rows with the original total.

One activity contributes one marker and one count to its day, category and region. `valueTotals` contains `{ unit, total }` entries by unit, with `null` when a sum exceeds the numeric range. Date bounds apply to each instant's `Asia/Jakarta` local date. `null` opens either side of the range and `[]` selects all for a facet. Daily trends include zero buckets for spans up to 3,660 days. Wider ranges return days with activity to bound the response. Coverage for an equal-length prior comparison is the dataset's earliest through latest local activity date, inclusive. With no prior window coverage, comparison is `null`. With a zero prior count, absolute change is still available and `percentChange` is `null`.

Graph nodes include matching assets and their owning facilities. Only explicit undirected links between visible endpoints become edges. Weight has no effect on degree or centrality. Isolated nodes have degree zero. The detail command returns direct neighbors and the size of the connected component containing the node. Graph seeds use the same coordinates for retained nodes as filters change. The Phase 04 desktop store calls `get_node_detail` when an asset or facility is selected and ignores a response whose request identity was superseded; node selection, neighbor buttons and the network inspector all reuse that same revisioned scope.
