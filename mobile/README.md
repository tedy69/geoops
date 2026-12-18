# GeoOps Android

Native Kotlin/Compose application in one Gradle app module. The toolchain uses JDK 17, Gradle 8.13, AGP 8.13.2, Kotlin 2.2.21 and Android SDK 36, with minSdk 26. It uses Compose Material 3 customized with the shared GeoOps monochrome tokens, Navigation Compose, Hilt, Room, Kotlinx Serialization, Coroutines/Flow and StateFlow/UDF, MapLibre Native Android `13.8.0` for the local map, Android `LocationManager` for foreground Nearby locations and Compose Canvas for the network graph.

## Build and test

Set `JAVA_HOME` to JDK 17 and `ANDROID_HOME` to a local Android SDK with platform 36 and accepted licenses. From this directory:

```sh
./gradlew :app:assembleDebug :app:lintDebug
./gradlew :app:testDebugUnitTest
./gradlew :app:connectedDebugAndroidTest
```

With an emulator or device connected:

```sh
./gradlew :app:installDebug
adb shell am start -n com.geoops.app/.MainActivity
```

The debug APK is `app/build/outputs/apk/debug/app-debug.apk`.

## Behavior

- On first launch, bundled `shared/datasets/demo.json` and province names are validated and seeded transactionally into Room (`geoops.db`). Repeat launches verify counts and dataset version; a failed replacement keeps the last valid dataset. See `app/schemas/` for the exported Room schema.
- Room is the local source of truth. `AnalyticsEngine` in `domain` reproduces the Rust desktop rules for Jakarta calendar filtering, KPI comparison, dense trends, category/region/unit totals, graph nodes/edges/degree/centrality, node detail, search and stable sort order. SQL handles filtered activity selection, Data search/sorting, active-asset filtering for Nearby and pagination.
- The App shell uses a compact top bar, a reusable filter toolbar (concise date range, active summaries only, active-filter count), and a restrained 56dp bottom navigation with Home, Map, Network and Data. Home presents a two-column KPI grid (single-column at large accessibility font scales), a peak-marked 1.5dp trend line with integer-friendly grid ticks, compact category bars and values by unit. Data provides a 48dp search field, compact sort and direction controls, dense record rows, and compact 25-row pagination. Detail screens use adaptive label-value rows and navigable linked-record rows. Filter sheet uses side-by-side dates when width and font scale permit, native Material 3 date pickers and selectors, and a fixed Reset/Apply footer. Settings groups offline, dataset, regional, attribution and application information into flat sections.
- **Map (Phase 06).** MapLibre Native renders a local style with bundled Natural Earth country/province boundaries and filtered, natively clustered activity markers. Monochrome layers cover Markers, grayscale Density heatmap with Low/High legend, and Regions choropleth with count bins. Cluster counts sum to the filtered activity total and refresh after camera changes. Zoom, fit, layer selection, tap selection sheets (activity → detail, region details), attribution and Nearby entry are available; user camera movement disables auto-fit while scope changes update data. Selecting “Show on map” from Nearby focuses the asset location (zoom 14) with a ring and banner over the local activity markers. Loading, empty, base-style, scene and renderer error states are handled.
- **Network (Phase 06).** Compose Canvas draws assets as circles, facilities as squares, solid shared-service/dashed coordination edges, degree-sized nodes and weight/depth-width edges using deterministic facility-group layout shared with the desktop concept. Find Node searches actual nodes; selections focus, highlight immediate neighbors/edges and dim context; tapping empty canvas clears selection; the detail sheet shows degree, centrality, component size and neighbors with navigation to the asset/facility detail. Pan/pinch/zoom/fit, viewport culling, collision-managed labels, isolated-node layout and empty states are supported. Dismissing the detail sheet keeps the highlight observable; changing scope clears invalid selection.
- **Nearby (Phase 06).** Foreground location is requested only when the user taps Use my location. The app supports precise and approximate (coarse-only) fixes, denied permission with retry/settings states, disabled location services, unavailable timeout, no active assets/no matches, cancel while locating and load errors. Haversine distance sorts active assets deterministically within 200 km; results show accuracy and approximate status, open asset detail or focus the map. No background location, tracking or fabricated fixes are used.
- **Offline and permissions.** All datasets, map geometry, styles, tokens, icons, fonts and strings are local. The app is verified offline in airplane mode after Room seeding and on relaunch. The manifest removes `android.permission.INTERNET`; MapLibre-merged `ACCESS_NETWORK_STATE` and `ACCESS_WIFI_STATE` are retained because MapLibre's connectivity receiver requires them. Location permissions are `ACCESS_COARSE_LOCATION` and `ACCESS_FINE_LOCATION`, foreground-only.
- **Appearance (Phase 07 P1).** Settings offers System, Light and Dark appearance; the selection persists in SharedPreferences (`geoops_settings` / `appearance_mode`). Generated semantic tokens feed a dynamic `GeoLight` facade, `GeoOpsTheme` color schemes and `LocalContentColor`, so text, KPI cards, charts, tables, network graph, sheets, dialogs and map chrome follow the theme. Map cartographic data uses fixed `map.*` tokens so clusters, markers, density and regions stay readable and monochrome in both modes.
- **Comparison (Phase 07 P1).** Compare cohorts supports Periods and Regions with independent Cohort A/B selections, reusing the existing repository workspace load and a pure `ComparisonEngine`. Results show explicit cohort labels, KPI absolute and percentage changes with zero-baseline handling, honest empty sides, shared count axis, monochrome line/shape differentiation and category/value totals.
- **Timeline playback (Phase 07 P1).** The filter toolbar opens an inline seven-day WIB playback panel over the active date range with Play/Pause, Reset, 0.5x/1x/2x speed, accessible seek slider and `Window x of y` progress. Steps update the shared workspace/table state; pause, manual seek, close, external filter apply, navigation away and lifecycle pause/stop cancel scheduled work, and closing restores the prior scope.

## Verification status

Unit tests (42) cover analytics parity, dataset/filter rules, Haversine/distance/bounds/Nearby ranking, graph layout/search/projection/styles, map style/scene/region bins, theme resolution, timeline windows/cancellation, comparison deltas/zero baselines, and Map/Network/Nearby/Workspace ViewModels. Instrumented tests (20) cover Room seeding/integrity/active-assets repository parity and benchmark hooks, Compose navigation through Map/Network/Nearby/Data, filters, sorting/pagination, Nearby sheet states, appearance persistence and content color, comparison periods/regions/dark, and timeline playback. See `../docs/PROGRESS.md`, `../docs/testing/PHASE_07.md` and `../docs/performance/PHASE_07.md` for exact commands, results, timings, limitations and screenshot links. Runtime checks used the local API 36 emulator (accelerated and SwiftShader backends where measured); simulated GPS fixes are labeled as simulated, and physical-device and cross-platform desktop verification remain external limitations.
