# Phase 07 runtime captures

The Phase 07 P0 captures below remain linked to the [P0 audit](../../testing/PHASE_07.md). Phase 07 P1 appearance (light/dark), comparison and timeline captures are indexed separately in [p1/README.md](p1/README.md): 28 final images covering macOS WKWebView/Chrome and Android emulator standard, dark and compact states. The targeted timeline playback refinement has 29 before/after captures in [timeline-refinement/README.md](timeline-refinement/README.md).

Across the P0, P1 and refinement folders, **108 non-TalkBack PNGs** (51 P0 + 28 P1 + 29 refinement before/after) pass an 8-bit RGB `R = G = B` pixel scan. The three TalkBack captures in this folder include Android's green system accessibility focus indicator overlay.

## Desktop

Native GeoOps 0.1.0 on macOS arm64. WKWebView captures use the host's 2× pixel density; the sizes below are CSS viewports. The comparator captures come from Chrome with stand-in IPC.

| Evidence | Capture |
| --- | --- |
| Four-panel native workbench | [1440×900](native-1440x900.png), [1024×768](native-1024x768.png) |
| Native layers and selection | [Density legend](native-map-density.png), [marker and record detail](native-map-marker-detail.png), [selected facility and inspector](native-network-detail.png), [no matching scope](native-empty.png) |
| Native file workflow | [CSV preview](native-import-preview.png), [invalid input with the previous GeoJSON scope retained](native-import-error.png) |
| Native benchmark | [12,000 activities and 1,284 visible nodes](native-benchmark.png) |
| Chrome viewports | [1440×900](1440x900-dashboard.png), [1024×768](1024x768-dashboard.png) |
| Chrome maximized widgets at 1024×768 | [Map](1024x768-activity-map.png), [Network](1024x768-network.png), [Trend](1024x768-activity-trend.png), [Categories](1024x768-activity-by-category.png), [Records](1024x768-records.png) |
| Chrome maximized widgets at 1440×900 | [Map](1440x900-activity-map.png), [Network](1440x900-network.png), [Trend](1440x900-activity-trend.png), [Categories](1440x900-activity-by-category.png), [Records](1440x900-records.png) |

Native computed color samples: black text on white 21:1; secondary `#404040` on white 10.37:1 and on the `#F2F2F2` KPI highlight 9.26:1; black KPI value on that highlight 18.76:1. These samples cover titles, KPIs and Records IDs. Gray.500 (`#737373`) is only approved for normal text on white.

The retained PNG set was decoded to 8-bit RGB and checked for `R = G = B` at each pixel. The rebuilt WKWebView density legend also passes this check.

## Android

Native Android 16, API 36 emulator, default 1080×2400 at 420 dpi. Compact captures use 720×1280 at 320 dpi. The Nearby coordinates are **simulated**.

| Evidence | Capture |
| --- | --- |
| Airplane mode | [Home](android-offline-home.png), [Map](android-offline-map.png), [Network](android-offline-network.png), [Data](android-offline-data.png), [record detail](android-offline-detail.png), [relaunch](android-offline-relaunch.png) |
| Location and linked records | [permission denied](android-nearby-denied.png), [services disabled](android-nearby-services-disabled.png), [unavailable fix](android-nearby-unavailable.png), [no nearby matches](android-nearby-no-matches.png), [simulated precise results](android-nearby-precise.png), [simulated approximate results](android-nearby-approximate.png), [asset detail](android-asset-detail.png), [show asset on map](android-nearby-map-focus.png) |
| Map interaction | [selected-region cluster expansion](android-map-cluster-expanded.png) |
| Settings | [Bundled data provenance, licenses and WIB](android-provenance.png), [final Settings](android-settings-final.png) |
| Final feature audit captures | [Map](android-map-final.png), [Network](android-network-final.png), [Data](android-data-final.png), [Asset/Facility detail](android-facility-final.png), [Nearby idle](android-nearby-idle-final.png) |
| Compact and scaled | [Map 1.3](android-compact-map-1.3.png), [Network 1.3](android-compact-network-1.3.png), [Network 2.0](android-compact-network-2.0.png), [Data 2.0](android-compact-data-2.0.png), [Map in landscape](android-map-landscape.png) |
| Benchmark build | [Home](android-benchmark-home.png), [Map](android-benchmark-map.png), [Network](android-benchmark-network.png) |
| TalkBack system overlay | [Home focus ring](android-talkback-home.png), [Filters focus/activated](android-talkback-filters-focus.png), [focus traversal](android-talkback-focus.png) |

The 51 non-TalkBack P0 screenshots above pass an 8-bit RGB `R = G = B` pixel check; the 28 P1 captures in [p1/README.md](p1/README.md) and the 29 refinement before/after captures in [timeline-refinement/README.md](timeline-refinement/README.md) pass the same check. The three TalkBack captures include Android's green system accessibility focus indicator drawn by the OS overlay; that is not an app color token. Application surfaces beneath it remain monochrome.
