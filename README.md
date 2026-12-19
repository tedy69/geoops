# GeoOps

GeoOps helps operations managers, geospatial analysts and field officers answer three questions about facility activity in Indonesia: where it happened, how it changed, and which assets are connected. Both apps open with the same labeled synthetic dataset.

[Native macOS workbench](docs/screenshots/phase-07/native-1440x900.png) · [Android Home](docs/screenshots/phase-08/android-home.png) · [Release screenshots](docs/screenshots/phase-08/README.md) · [Personas, flows and wireframes](docs/EXPLORATION.md)

| Task | Desktop | Android |
| --- | --- | --- |
| Filter and investigate | One workbench links charts, map, graph and records | One filter scope follows Home, Map, Network and Data |
| Map and network | Clustered markers, density, regions, node search and detail | Native map and graph with touch controls and detail sheets |
| Compare and replay | Compare periods or regions; play seven-day WIB windows | Same comparison and playback on the shared scope |
| Exchange files | Preview local CSV or GeoJSON; export filtered CSV or chart PNG | Reads the bundled dataset, stored locally in Room |
| Work offline | Bundled demo and local map; imports last for the session | Room persists on relaunch; Nearby uses a foreground location fix |

## Build and run

Keep `desktop/`, `mobile/` and `shared/` in the same checkout. The builds run independently.

### Desktop (macOS arm64 verified)

Install Node 22.13+ in the 22.x line or Node 24, pnpm 12.3.4, Rust 1.97.1 and the Xcode command-line tools. Run from `desktop/`:

```sh
pnpm install --frozen-lockfile
pnpm tauri build --bundles app -- --locked
open src-tauri/target/release/bundle/macos/GeoOps.app
```

`pnpm typecheck`, `pnpm lint` and `pnpm test` check the frontend. `pnpm test:integration` also needs Chrome; it exercises the built UI with stand-in IPC. Run `cargo fmt --check`, `cargo clippy --locked --all-targets -- -D warnings` and `cargo test --locked` from `desktop/src-tauri/` after `pnpm build`. See [desktop setup](desktop/README.md) for development and Windows build prerequisites.

### Android

Install JDK 17 and Android SDK platform 36 with Build Tools 35.0.0 and accepted SDK licenses. Set `JAVA_HOME` and `ANDROID_HOME`; connect an Android device or start an emulator for launch and instrumentation. Run from `mobile/`:

```sh
./gradlew :app:lintDebug :app:testDebugUnitTest :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.geoops.app/.MainActivity
./gradlew :app:connectedDebugAndroidTest
```

See [Android setup](mobile/README.md) for runtime behavior and offline checks.

## Verify shared resources

Use Node 22.13 or later in the 22.x line (or Node 24), pnpm 12.3.4 and Python 3.10 or later. Install desktop development dependencies for the JSON Schema validator, then run these from the repository root.

```sh
pnpm --dir desktop install --frozen-lockfile
node scripts/generate-datasets.mjs --check
node scripts/generate-tokens.mjs --check
node scripts/validate-datasets.mjs
node --test scripts/contracts.test.mjs
python3 scripts/validate-csv-sample.py
```

Run the two generator commands without `--check` to regenerate the committed dataset, token and style outputs after editing their sources. The independent platform builds consume the committed outputs. See [the progress tracker](docs/PROGRESS.md) for the current phase and device evidence.

## Data and implementation

The demo contains 2,000 activities, 200 assets, 24 facilities and 399 explicit links. Activity dates follow Asia/Jakarta; value totals stay separate by unit. Try importing the 36-row [CSV](shared/datasets/sample-activities.csv) or its [GeoJSON equivalent](shared/datasets/sample-activities.geojson). GeoJSON includes 21 explicit relationships; CSV carries activities and their asset and facility definitions. A failed import or cancelled picker leaves the current dataset active. Filtered CSV export includes all matching records, regardless of the table's search or page.

- Desktop: React and Zustand send the applied scope through typed Tauri IPC. Rust validates files and computes aggregates and graph metrics from one dataset revision. MapLibre, Sigma/Graphology and ECharts render the results.
- Android: native Kotlin and Compose share one workspace ViewModel. Room stores the seeded dataset and handles record filtering, sorting and paging; Kotlin computes analytics with the same fixture rules. Local resources keep the core usable without a server, network tiles or account.
- Both: versioned [contracts](shared/README.md), fixtures and generated semantic tokens keep behavior and the monochrome UI aligned. Natural Earth public-domain administrative boundaries provide an offline reference map, without street tiles or routing. Plus Jakarta Sans ships under the [SIL Open Font License](shared/fonts/OFL.txt); see the [resource manifest](shared/resources.json) for attribution.

See [architecture and data flow](docs/ARCHITECTURE.md), [technical decisions](docs/adr/README.md), and [candidate review and demo notes](docs/REVIEW.md).

## Verification

The stress fixture has 12,000 activities and 1,284 visible graph nodes. On an API 36 emulator with the Apple M4 host GPU, Android measured about 60 fps on Map and Records and 57 fps panning Network. SwiftShader fell below the interaction targets; physical-device performance remains unmeasured. The [performance report](docs/performance/PHASE_07.md) separates query timings, native WKWebView callback cadence and emulator frame measurements.

The repository is hosted privately at [github.com/tedy69/geoops](https://github.com/tedy69/geoops). GitHub Actions CI verifies shared resources, builds the macOS and Windows desktop bundles and runs Android lint/JVM tests/APK assembly; hosted run [50452925274](https://github.com/tedy69/geoops/actions/runs/50452925274) passed all four jobs on commit `4173c8b`. The [release manifest](docs/RELEASE.md) indexes the local debug APK, macOS package and 3:49.5 native demo with checksums, plus verification evidence, accessibility limitations and hosted CI status; local release artifacts predate the Android playback refinement and must be rebuilt before submission. See [requirements](docs/REQUIREMENTS.md) for traceability.
