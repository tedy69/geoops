# GeoOps architecture

GeoOps helps an operations manager, geospatial analyst and field officer inspect facility activity, asset footprints and explicit operational relationships across Indonesia. Both applications open the same deterministic synthetic demo locally. Desktop supports exploratory analysis and file exchange. Android emphasizes nearby work and continuity on weak connections. See [requirements](REQUIREMENTS.md) and [exploration](EXPLORATION.md).

Phase 01 defines the [shared data and resource contracts](../shared/README.md) and supplies the two buildable metadata shells. The sections below describe the target application. Use the [progress tracker](PROGRESS.md) for the implementation status of individual capabilities.

## Repository and stack

| Boundary | Ownership and selected stack |
| --- | --- |
| `desktop/src/` | React, TypeScript and Vite on pnpm. Feature views for dashboard, map, network, table and inspector. Zustand holds workspace filters/selection, service adapters invoke Rust and Zod checks data at the web boundary. Tailwind CSS, tailored shadcn/ui primitives as needed and Lucide outline icons consume semantic tokens. ECharts owns charts, TanStack Table and Virtual support the activity table, MapLibre GL JS renders the map, and Sigma.js renders a Graphology graph with the `graphology-layout-forceatlas2` worker as needed. |
| `desktop/src-tauri/` | Tauri v2 and Rust. Thin `commands` adapt DTOs to `application` queries, `domain` invariants and `infrastructure` for files and repository state. One immutable active dataset revision in process. Use `serde`, `serde_json`, `csv`, `geojson`, `geo`, `chrono`, `petgraph` and `thiserror` where needed. Use the native dialog plugin. Consider Rayon only if measured CPU cost justifies it. |
| `mobile/app/` | One native Kotlin Gradle module. Compose and custom Material 3, Navigation Compose, MVVM, StateFlow and Coroutines. Hilt wires Room, repositories and ViewModels. Kotlinx Serialization reads shared fixtures. Compose hosts MapLibre Native's Android view with lifecycle integration, and Android location APIs provide foreground fixes. Draw the graph with Compose Canvas and deterministic initial coordinates. Prefer Compose Canvas for the two basic charts, with Vico available if a compatibility and styling check justifies it. |
| `shared/` | `schemas`, `datasets`, `design-tokens`, `map-styles` and `fonts`. Versioned contract, deterministic fixture/demo/benchmark inputs, locally licensed geography/attribution, font/license, and token source. Both builds consume shared files and generate platform resources where needed. |
| `scripts/`, `docs/`, `.github/workflows/` | Deterministic data, schema, resource and token checks as needed, project decisions and verification, and later CI. |

These paths describe the intended structure. Introduce folders with their first working contents. Keep build tooling independent with pnpm and Cargo lockfiles, one Gradle wrapper and pinned Android dependencies. Choose compatible stable versions in Phase 01 or when a dependency first lands. Verify the native packaging and rendering paths directly. [Vite compatibility](https://vite.dev/guide/), [Tauri prerequisites](https://v2.tauri.app/start/prerequisites/), [Android Gradle Plugin compatibility](https://developer.android.com/build/releases/agp-8-13-0-release-notes), [MapLibre Android GeoJSON](https://maplibre.org/maplibre-native/android/examples/geojson-guide/), [Sigma rendering](https://www.sigmajs.org/concepts/rendering/), [Graphology ForceAtlas2](https://graphology.github.io/standard-library/layout-forceatlas2.html).

## Shared data and query rules

Phase 01 will encode these contracts and create a deterministic shared fixture of 20–100 activities, a synthetic demo of about 2,000 activities and 200 assets, and a benchmark above 10,000 activities and 1,000 asset nodes with explicit edges. Serialized IDs are stable strings and coordinate objects use named `longitude` and `latitude` fields. GeoJSON `Point` coordinates follow `[longitude, latitude]` in WGS 84, with longitude in −180…180 and latitude in −90…90.

| Contract | Planned shape and invariants |
| --- | --- |
| `DatasetMetadata` | Schema version, dataset ID/version, display label, synthetic/source indicator, provenance and attribution. Dataset version describes the source payload. Runtime revision identifies a successful activation. |
| `Facility` | Stable ID, name, region code and coordinates. |
| `Asset` | Stable ID, name, facility ID, region code and coordinates. References identify an existing facility. Asset coordinates drive Nearby. |
| `Activity` | Stable ID, asset ID, timestamp in UTC ISO 8601, region code, category, status, coordinates, finite numeric value and unit. Its location and region describe the occurrence. Source entities and recognized administrative codes must resolve. |
| `Relationship` | Stable ID, two entity endpoints (`asset` or `facility` plus ID), relationship kind and positive finite weight. Undirected, explicit source records only. Self-links and duplicate unordered endpoint pairs are invalid in v1. Weight informs rendering and layout. Degree counts distinct neighboring entities. An asset's owning facility alone establishes membership in the dataset. A graph edge requires a relationship record. |
| `Filter` and `Selection` | One committed date range, optional category set and optional region set. The initial scope is the active dataset's date range and all categories and regions. Include all values when a selector is cleared. Conjoin date, category and region, with OR inside a category or region set. Selection uses a typed activity/asset/facility ID and can coordinate highlights. |
| `WorkspaceSnapshot` | Dataset revision, filter/query identity, KPI summary, trend buckets, category/region counts, filtered marker input, graph nodes/edges, and a bounded first activity page. Separate table requests add search, sort, page and page size. Expose stable IDs and counts in result DTOs. |

- Interpret UI dates in `Asia/Jakarta`. Convert to an inclusive lower and exclusive upper instant at local midnight. The displayed last day is inclusive in the date picker and converts to the next day's midnight as the query upper bound. Store UTC and format/bucket in Jakarta time on both platforms. Start with daily buckets and include zero-count buckets within the displayed range.
- Use activity counts for trend, category, region and cluster totals. KPI summary tracks matching activities, distinct asset IDs, distinct activity region codes and the number of visible explicit relationships. Compare activity count with the immediately preceding equal-length calendar window under the same category/region filters when both windows are covered. For zero prior count, show absolute change and omit percent change. Use totals by unit only. Reject required-field omissions, invalid values or inconsistent references at ingest. Optional fields stay absent and use an em dash in the UI where a field label is useful.
- Derive graph nodes from assets with matching activities and those assets' owning facilities. Retain explicit edges whose endpoints both appear. Display isolated nodes. Degree is the number of adjacent nodes and degree centrality is `degree / (n - 1)` in the visible graph, with zero for a one-node graph. A cluster represents matching activities. Nearby uses distinct active assets and device distance to their stored asset coordinates.
- Keep record rows stably sorted with an ID tie-breaker. Start with newest timestamp first. Apply table-local text search to record ID, asset name, category and region label, independent of the filters driving the chart, map and graph. Reset the table page when global filters or table search/sort change.

## Desktop data flow and native I/O

```text
React controls → Zustand filter + request identity → typed Tauri invoke
    → Rust captures immutable revision → filter, aggregate, page, compute graph
    → validated WorkspaceSnapshot → commit if revision and request still match
    → dashboard / map / graph / table

Map marker / graph node / table row → typed selection → detail command → inspector
```

Start with `dataset_info`, `query_workspace`, `query_activity_page`, `get_record_detail`, `preview_import`, `commit_import`, `export_csv` and `save_chart_png`. Include `datasetRevision` and query identity when paging, fetching details or exporting. Reject stale revisions and use latest-request checks for both workspace and table responses. Run expensive parse and query work off the UI thread. Swap the immutable dataset only after the complete preview validates and the prepared import matches the expected base revision. Keep the previous committed snapshot on failed or superseded requests. Map and graph instances persist while their source and selection change.

Use native open/save dialogs and narrowly scoped file operations for user-selected destinations. Validate size, format, references and coordinate ranges before activating a dataset. Cancel cleanly and report actionable validation errors. Support explicit links in GeoJSON through a documented `relationships` foreign member with activity `Point` features. CSV is tabular activity input with stable entity references and entity fields sufficient to reconstruct facilities and assets. It can legitimately yield a graph with isolated nodes. Phase 01 will pin column/property names and supply editable samples. CSV export includes all globally matching activity rows by default, independent of table pagination, and escapes spreadsheet formulas. ECharts renders the selected chart and Rust writes PNG bytes to the chosen destination. [Tauri native dialog](https://v2.tauri.app/plugin/dialog/).

## Android data flow and offline behavior

On launch, the repository transactionally seeds Room from bundled validated data by dataset version. Index timestamps, regions, categories and asset references for filter and join paths. Keep the last valid dataset if seeding fails and distinguish seed failure from an empty result. Use Room queries and Kotlin functions off the main thread to assemble one consistent snapshot per filter. Workspace ViewModel state survives tab changes. Use structured cancellation/latest-result semantics for filter and table queries.

Bundle the administrative geometry, map style and fonts as local resources so dashboards, activity details, filtering, clustering, density and graph remain available from Room and local files. A licensed optional online basemap may add detail. Failed online layers fall back to the local administrative map with attribution intact. Request foreground location on demand and handle approximate permission, denial, disabled services or an unavailable fix. Use location only to order nearby assets and keep browsing available under all permission states.

Scale mobile graphs with stable initial coordinates, native pointer handling and drawing only visible labels where needed. Record edges and nodes that are actually tested. Maintain similar computations with shared fixture parity, while allowing each platform to use its native rendering and storage. Desktop imports are session-scoped for the required workflow. Android persists its last valid bundled dataset in Room. There is no server or cross-device dataset synchronization in scope.

## Trade-offs and build gates

- Rust and Kotlin each implement compact query rules so platform-specific persistence stays simple. Use fixture-driven parity tests for UTC boundaries, aggregates, graph endpoints and edges, mixed units, and empty results.
- JSON IPC simplifies inspection. Profile vector payloads, timing and WebView rendering before adding batching or parallelism. Use actual native Windows/macOS evidence for any platform claim.
- Prefer a grayscale density heatmap alongside clustered markers as the minimum map overlay. Resolve local style loading and usable density/legend behavior in both renderers before considering a second overlay.
- Verify native graphics with MapLibre/Sigma on a real Tauri WebView and MapLibre/Canvas on Android. Verify offline cold start, persisted relaunch, permission handling, and valid/invalid import plus CSV and PNG outputs during their corresponding phases.
- Track the supporting choices in [architecture decision records](adr/README.md) and actual build status in [progress](PROGRESS.md).
