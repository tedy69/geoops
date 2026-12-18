# Phase 04 refinement screenshots

Browser captures from the refinement of the desktop workbench: a shared widget architecture with application-level fullscreen for every analytical widget, KPI metric cards, and a design-system audit. These render the production frontend in Chrome at device scale 1 through the test-only Tauri IPC stand-in, on the deterministic synthetic fixtures.

| View | Evidence |
| --- | --- |
| Populated workbench 1920×1080 | [Browser](browser-1920x1080-populated.png) |
| Populated workbench 1440×900 | [Browser](browser-1440x900-populated.png) |
| Populated workbench 1280×800 | [Browser](browser-1280x800-populated.png) |
| Populated workbench 1024×768 | [Browser](browser-1024x768-populated.png), [map and network detail](browser-1024x768-map-network.png) |
| Compact reflow 480×820 | [Browser](browser-480x820-populated.png) |
| Fullscreen Activity map 1280×800 | [Browser](browser-1280x800-fullscreen-map.png) |
| Fullscreen Network 1280×800 | [Browser](browser-1280x800-fullscreen-network.png) |
| Fullscreen Activity by category 1280×800 | [Browser](browser-1280x800-fullscreen-categories.png) |
| Fullscreen trend at 1024×768 | [Browser](browser-1024x768-maximized-charts.png) |
| Fullscreen Records at 1024×768 | [Browser](browser-1024x768-maximized-records.png) |
| Map markers, clusters, density and regions | [cluster expanded](browser-1440x900-map-cluster-expanded.png), [density](browser-1440x900-map-density.png), [regions](browser-1440x900-map-regions.png), [selected detail](browser-1440x900-map-detail.png), [marker detail](browser-1440x900-map-marker-detail.png) |
| Network search, selection and isolated links | [search](browser-1440x900-network-search.png), [selected](browser-1440x900-network-selected.png), [isolated](browser-1440x900-network-isolated.png) |
| Benchmark dataset smoke (12,000 activities) | [Browser](browser-1440x900-benchmark-smoke.png) |
| Filtered, inspector, dataset and empty states | [filtered](browser-1440x900-filtered.png), [inspector](browser-1440x900-inspector.png), [dataset Sheet](browser-1440x900-dataset.png), [map/network empty](browser-1440x900-map-network-empty.png), [empty](browser-empty.png) |
| Loading and error states | [loading](browser-loading.png), [load error](browser-load-error.png) |

The fullscreen captures show each widget expanded to the full application viewport with its header, controls, legends and (for charts) PNG export intact. Because fullscreen is application-level, the other widgets stay mounted and hidden, so filters, selection, cameras and scroll positions are preserved on return. Screenshots are paired with the automated assertions in `desktop/tests/phase04.spec.ts` and `desktop/tests/workbench.spec.ts`, which verify no document overflow at each viewport, that the fullscreen widget's canvas grows, and that Escape restores the layout.
