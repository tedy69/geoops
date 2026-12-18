# Phase 04 desktop map and network delivery gate

Phase 04 adds MapLibre GL JS and Sigma.js/Graphology rendering to the existing monochrome workbench. Anti-Slop 4.1.1 core, UI, Human, Copywriting and Code were loaded and applied in `during` mode. The existing Phase 03 layout, controls, data flow and styling were preserved and extended. Ruflo MCP tools were unavailable in this session.

## Requirement trace

| Requirement | Evidence |
| --- | --- |
| P0-04 | MapLibre renders the local Natural Earth fallback and the filtered activity source. Markers mode shows count-labeled clusters and single features; clicking a cluster expands it (`clusters 3 -> 4` in the native run, `4 -> 9` in Chrome); clicking a marker opens the activity popup and inspector; Density switches to a grayscale heatmap with a labeled “Relative activity density” legend and Low/High anchors; Regions switches to a province choropleth with count-range legend and zero class; zoom in/out and Fit activity locations use the same map instance; attribution “Boundaries: Made with Natural Earth.” stays visible. Native and browser tests exercise real filtered data and zero-match empty state. |
| P0-05 | Sigma.js renders the Rust graph: assets are circles and facilities are squares, node size is bounded and encodes degree, edges are solid for shared service and dashed for coordination with thickness by weight. Search jumps to and selects a node; selection adds a contrast ring, emphasizes incident edges and highlights immediate neighbors while de-emphasizing others; the node inspector shows degree, centrality, component size and connected entity IDs. An imported fixture with no relationships renders isolated nodes with “No explicit links in this scope.” |
| P0-06 | The same committed date/category/region filter in Zustand updates KPIs, charts, map, graph and table in the same revision. The map source data and Sigma graph update in place without recreating either canvas. A selection that the new scope excludes is cleared; switching to Bali + Inspection removed the selected Jakarta asset and both inspectors. |
| P0-13 | The 1440×900 and 1024×768 views keep map, network, both charts and records visible. Compact chart spacing keeps the trend and category axes legible at 1024×768; at 480×820 the overview panels stack with no document overflow. Maximize Charts or Records hides the overview row with `hidden` and restores the same map/graph instances. |
| P0-15 | `get_node_detail` is wired through the typed desktop service. The store rejects superseded node detail responses and uses the same revision/request identity rules as record details. Rust remains authoritative for degree, centrality, components and visible edges; the frontend only maps attributes to rendering sizes and colors. |
| P0-17, P0-18 | Map, density, choropleth, graph nodes, edges and legends use semantic design tokens and monochrome semantic mapping only. Non-color encodings: cluster counts, circle/square shape, solid/dashed edges, node/edge thickness, selected ring, and text plus icons for status. Legend rows are visible for map and network. |
| P1-04 | Added unit tests for map adapters and graph model (`src/features/geospatial/mapData.test.ts`, `src/features/network-graph/graphModel.test.ts`) and store node-detail staleness; integration tests cover layers, cluster expansion, marker click, popup, network search/selection/neighbors, filtering, isolated nodes, compact width, benchmark smoke and worker cleanup. |

## Anti-Slop delivery gate

### Hard gate

| Rule | Result and evidence |
| --- | --- |
| R-02 | Pass. Interface labels use plain sentences and punctuation; no em dashes were added. |
| R-03 | Pass. Chrome verified 1440×900, 1024×768 and 480×820 with no document horizontal overflow; panes reflow and map/network panels stack appropriately. Map footer controls stay inside panel bounds. |
| R-17 | Pass. Every displayed count comes from the revisioned Rust snapshot or deterministic synthetic fixture; no fabricated metrics or FPS are shown. |
| R-18 | Pass. No testimonials or human profile content exists. |
| R-23 | Pass. Reuses the existing GeoOps mark, bundled Plus Jakarta Sans and Lucide outline action icons; rendered geographic boundaries are licensed Natural Earth data. |
| R-24 | Pass. No dead navigation was added; map layer buttons, controls, search results and close controls perform local actions. |
| R-25 | Pass. Text and icons use existing token pairs; primary black on white 21:1, secondary gray.700 on white 10.4:1, gray.500 borders on white 4.74:1, white cluster labels on gray.700/black above 10:1; selected rings use black/white contrast against shape fill and panel. |
| R-26 | Pass. Every new control is wired: layer modes, zoom in/out, fit, cluster buttons, popup close, node search results, neighbor buttons, network inspector close and network controls. No placebo controls remain. |
| R-27 | Pass. Map and network have loading overlays, explicit empty states for filtered or zero-activity data, renderer failure states with Retry, and network zero-link note. Existing workspace loading/error/recovery states remain. |
| R-28 | Not applicable. There is no FAQ. |
| R-32 | Pass. Layer buttons, map/network control buttons, search box, result buttons, neighbor buttons and inspectors are native buttons/inputs with labels; Escape closes the network inspector and existing dialogs; focus outlines target controls. MapLibre canvas exposes an accessible region label and keyboard pan/zoom; records remain the key-accessible detail equivalent. |
| R-33 | Pass. All rendering and state logic is in source files; no script patching is used. |
| R-34 | Not applicable. Phase 04 ships the prescribed light theme; semantic tokens keep dark mapping ready for P1. |
| R-35 | Pass. Browser integration suite passed 8 tests; unit suite passed 16 tests; native macOS app launched, rendered WebGL map and network under production CSP, and was exercised for layers, cluster expansion, search, selection, neighbor detail and resize. |
| R-36 | Pass. Reported checks and captures are actual; performance/FPS numbers are not claimed. |
| R-37 | Pass. Direction comes from DESIGN.md; dials remain Energy 1 / Rhythm 2 / Motion 1 with immediate, reduced-motion-aware transitions. |
| R-38 | Pass. Map clusters, heatmap density, region bins, graph nodes/edges and neighbors derive from the active snapshot and explicit legends. |
| R-39 | Pass. New interactive elements are semantic buttons/inputs with visible text or aria-labels, tooltips/titles, pointer cursor, hover/disabled/focus states; icons are aria-hidden; motion respects `prefers-reduced-motion`; no zoom blocking was added. |
| R-40 | Pass. Map and graph containers have explicit CSS dimensions; no third-party scripts are loaded; map data and fonts are bundled; no late content shifts are introduced. |

### Purpose gate

| Rule | Result and evidence |
| --- | --- |
| R-01 | Pass. Greys only; the density ramp is a data legend encoding relative magnitude with labeled Low/High anchors, not decoration. |
| R-04 | Pass. Plus, minus, scan, search, close and network icons match their actions. |
| R-06 | Pass. Plus Jakarta Sans is the supplied brand typeface; tabular numerals are retained. |
| R-07 | Pass. Map grid does not exist; chart gridlines remain data support. |
| R-08 | Pass. No decorative arrows were added. |
| R-09 | Pass. Mode buttons and legends carry real state labels; no decorative badges. |
| R-10 | Pass. Popup and inspector surfaces are opaque monochrome fills. |
| R-12 | Pass. Shadow is limited to elevated popups/inspectors. |
| R-13 | Pass. No glow; focus uses a solid outline. |
| R-14 | Pass. Map/graph panels share one row with distinct data roles; records/charts keep their compositions. |
| R-19 | Pass. Transitions are short camera/selection changes and disabled for reduced motion; no looping decorative animation. |
| R-22 | Pass. Meaningful visuals are the data map, density/choropleth, network graph and charts. |

### Liveliness

| Check | Result and evidence |
| --- | --- |
| Dials | Pass. Energy 1, rhythm 2, motion 1. |
| Match | Pass. Quiet ledger surfaces, dense data marks and small purposeful camera movements. |
| Focal point | Pass. Activity total still leads; the raised map/network row is the primary visual workspace without overpowering charts or records. |
| Structural spacing | Pass. Filters, KPI band, overview row and lower analysis row follow the 4/8/12/24 spacing scale and 60/40 map/network split. |
| Accent | Pass. Dark KPI rule remains the single structural accent; selected rings are state signals. |
| Motif | Pass. Ruled analytical panels and aligned tabular numerals extend to map/network footers and inspectors. |
| Design read | Pass. Operations workbench for analysts, not a marketing page. |

### Craftsmanship and quality locks

| Rule | Result and evidence |
| --- | --- |
| C-1 | Pass. Every control has a data, scope or file purpose. |
| C-2 | Pass. MapLibre/Sigma render live snapshots; native IPC drives graph metrics and details. |
| C-3 | Pass. Layers, legends, neighbors and popups derive from the same activity/entity records as the table and inspector. |
| C-4 | Pass. Loading, empty, error, isolated, dense, compact and native states were exercised; map height reflows without losing legibility. |
| C-5 | Pass. Synthetic provenance and Natural Earth attribution remain visible. |
| R-05 | Pass. A single filter strip, KPI band, raised overview row and lower analysis row serve the content. |
| R-11 | Pass. Controls use 4px, elevated overlays 4px; map clusters are semantic data circles. |
| R-15 | Pass. Actions are specific: Apply filters, Fit activity locations, Zoom in, Find node. |
| R-16 | Pass. Copy uses plain operational terms. |
| R-20 | Pass. WIB scope, Indonesian place names, local boundaries and relationship kinds define the product. |
| R-21 | Pass. Prescribed light theme. |
| R-29 | Pass. Only the eight monochrome tokens and semantic aliases are used. |
| R-30 | Pass. Layout and rendering follow GeoOps DESIGN.md and exploration. |
| R-31 | Pass. Every visual choice has a stated data or hierarchy purpose. |

## Actual verification results

Commands run from `desktop/` unless noted:

- `pnpm install --frozen-lockfile` passed with the existing lockfile.
- `pnpm typecheck` and `pnpm lint` passed.
- `pnpm test` passed: 3 files, 16 tests (workbench 7, map adapters 4, graph model 5).
- `pnpm build` passed; Vite emitted the existing upstream `"use client"` warnings and large chunk advisory. Map, network, charts and app chunks are split; local GeoJSON and MapLibre worker are emitted as assets.
- `GEOOPS_CAPTURE=$PWD/../docs/screenshots/phase-04 pnpm test:integration` passed: 8 Playwright tests (4 Phase 04 + 4 existing workbench) covering map layers/cluster/marker/popup/filter sync/empty, network search/selection/neighbors/filter exclusion/isolated import, benchmark smoke (12,000 activities; 1,284 entities; 2,399 links; rendered map/network), compact 1024×768 and 480×820, worker termination on remount, existing workbench interactions, plus screenshots.
- In `desktop/src-tauri/`: `cargo fmt --check`, `cargo check --locked`, `cargo clippy --locked --all-targets -- -D warnings`, `cargo test --locked` (15 tests) passed.
- Shared checks in repository root: dataset generation drift, token/style drift, dataset/resource validation, 5 Node contract tests and Python CSV round-trip passed (36 fixture rows).
- `CARGO_PROFILE_DEV_DEBUG=0 CARGO_INCREMENTAL=0 pnpm tauri build --debug --bundles app -- --locked` produced `GeoOps.app (32.44 MiB)` after the diagnostic hook was removed; final launch created the native window.

## Native Tauri evidence

The final app was launched with the locked debug build and active window; temporary WKWebView snapshot diagnostics were removed before the final build. Native captures in [Phase 04 screenshots](../screenshots/phase-04/README.md) show the map, clusters, density layer, network search/selection, inspectors and four-panel layout. DOM diagnostics from the real WKWebView reported: 224 entities / 399 links, 2,000 activity locations, 3 compact-width clusters expanding to 4 after a cluster click (Chrome at 1440×900: 4 to 9); search returned Jakarta service hub 1 (`F-1`) with Degree 9, Centrality 0.040, Component 224 entities and all 9 connected asset IDs; neighbor selection switched to Asset A-1 and Record inspector showed asset/facility fields. Window resize from 1024×768 to 1440×900 preserved the map and graph canvases and layout. The graph layout worker was bounded to 60 iterations for the demo graph (24 for the benchmark) by a graph update listener, and stopped/terminated; repeated native runs confirmed the worker message stream stops instead of running continuously. Browser lifecycle instrumentation verified the blob worker terminates when the dataset remounts after import.

Known limitations: native captures cover macOS arm64 only; Windows/Linux and physical Android remain unverified. The local map uses bundled Natural Earth boundaries only; no online tile provider was added, so detailed street tiles remain future optional work and no tile/network failure is possible for the default fallback. The map footer legend keeps markers mode compact; density/regions wrap at narrow widths. Performance numbers/FPS were not measured in this phase (Phase 07 owns measured benchmarks). Native diagnostics were temporary and removed; rerunning native visual capture requires re-adding a snapshot hook or screen-recording permission.
