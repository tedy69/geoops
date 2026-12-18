# Phase 04 screenshots

Browser captures render the production frontend in Chrome at device scale 1 using the test-only Tauri IPC stand-in. The native captures render the actual Tauri macOS WKWebView with the real Rust backend, bundled resources and production CSP at device scale 2. All datasets are the deterministic synthetic fixtures. No remote tiles, fonts or scripts are requested.

| View | Evidence |
| --- | --- |
| Populated workbench 1440×900 | [Browser](browser-1440x900-populated.png) |
| Populated workbench 1024×768 | [Browser](browser-1024x768-populated.png), [map and network detail](browser-1024x768-map-network.png) |
| Populated workbench 1920×1080 | [Browser](browser-1920x1080-populated.png) |
| Compact reflow 480×820 | [Browser](browser-480x820-populated.png) |
| Map markers and clusters | [Expanded cluster](browser-1440x900-map-cluster-expanded.png), [selected record popup](browser-1440x900-map-detail.png), [marker click detail](browser-1440x900-map-marker-detail.png) |
| Map density layer | [Browser](browser-1440x900-map-density.png), [native](native-map-density.png) |
| Map regional choropleth | [Browser](browser-1440x900-map-regions.png) |
| Map and network empty scope | [Browser](browser-1440x900-map-network-empty.png) |
| Network node search | [Browser](browser-1440x900-network-search.png) |
| Network selection, neighbors and inspectors | [Browser](browser-1440x900-network-selected.png), [native](native-network-selected.png) |
| Isolated dataset with zero links | [Browser](browser-1440x900-network-isolated.png) |
| Benchmark dataset smoke run (12,000 activities, 1,284 entities, 2,399 links) | [Browser](browser-1440x900-benchmark-smoke.png) |
| Native macOS WKWebView 1024×768 | [Native](native-1024x768.png) |
| Native macOS WKWebView 1440×900 | [Native](native-1440x900.png) |
| Retained workbench states from Phase 03 (filtered, inspector, dataset Sheet, maximized panels) | [Browser](browser-1440x900-filtered.png), [inspector](browser-1440x900-inspector.png), [dataset](browser-1440x900-dataset.png), [maximized charts](browser-1024x768-maximized-charts.png), [maximized records](browser-1024x768-maximized-records.png) |

The native captures above were taken through a temporary WKWebView snapshot diagnostic in the debug build. The diagnostic and its temporary dependencies were removed before the final locked build. The workspace was activated before capture because WebKit throttles MapLibre's initial render frames in an unfocused or occluded window.
