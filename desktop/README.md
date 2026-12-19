# GeoOps Desktop

React 19 and TypeScript on Vite 7, hosted by Tauri 2.12. Use Node 22.13 or later in the 22.x line, or Node 24, with pnpm 12.3.4. The macOS build uses Rust 1.97.1 and the Xcode command-line toolchain. Other desktop targets have their own system prerequisites. [Tauri prerequisites](https://v2.tauri.app/start/prerequisites/).

Run from `desktop/` in the repository checkout.

```sh
pnpm install --frozen-lockfile
pnpm typecheck
pnpm lint
pnpm test
pnpm test:integration
pnpm build
pnpm tauri dev
```

For a local macOS debug bundle with the built frontend and shared data resources:

```sh
pnpm tauri build --debug --bundles app -- --locked
open src-tauri/target/debug/bundle/macos/GeoOps.app
```

Run Rust checks from `desktop/src-tauri/` after `pnpm build`.

```sh
cargo fmt --check
cargo check --locked
cargo clippy --locked --all-targets -- -D warnings
cargo test --locked
```

The browser integration suite uses installed Chrome and a test-only IPC stand-in to exercise layouts and request payloads. The production workbench uses native Tauri commands. See [the release manifest](../docs/RELEASE.md) for the clean-checkout native build and launch. On a Windows x64 build host, install the Visual Studio C++ build tools, Windows SDK and Edge WebView2 Runtime, then run `pnpm tauri build --bundles nsis -- --locked`. The GitHub Actions workflow builds and uploads that installer on `windows-2025`; the Windows native runtime has not been exercised.

Timeline opens with focus in the playback panel. Press Escape there or use Close timeline playback to cancel replay, restore the previous scope and return focus to Timeline. If a widget is maximized, closing playback leaves it maximized; press Escape again to restore the workbench.

The Rust backend initializes from the packaged dataset. The desktop workbench uses the bundled Plus Jakarta Sans font and supports global filters, charts, records, import preview, CSV export and chart PNG export. Phase 04 adds MapLibre GL JS map rendering and Sigma.js/Graphology network rendering with bounded ForceAtlas2 layout. The map uses bundled Natural Earth boundaries and demo GeoJSON assets only, with a local style, cluster counts, grayscale density heatmap and regional choropleth; the macOS bundle also places the dataset, geography and resource notices under `Contents/Resources/data/`. The production CSP allows same-origin/blob workers for the local MapLibre worker and layout worker. See [desktop IPC](../docs/DESKTOP_IPC.md) for commands and request revision rules. Phase 07 P1 adds persisted System/Light/Dark appearance (`Appearance` header selector, semantic dark tokens and fixed light map data surfaces), period/region cohort comparison through `compare_workspaces`, and bounded seven-day timeline playback with cancellable stepping and scope restore. Evidence, timings and screenshots are in [the Phase 07 audit](../docs/testing/PHASE_07.md), [performance](../docs/performance/PHASE_07.md) and [P1 captures](../docs/screenshots/phase-07/p1/README.md).

The frontend uses Tailwind CSS v4 with shadcn/ui primitives generated through the CLI and customized to the eight monochrome tokens. Feature code lives under `src/features/` (including `geospatial` and `network-graph`), the workspace composition under `src/pages/workspace/`, validated IPC contracts under `src/entities/`, the Tauri adapter under `src/services/desktop.ts`, Zustand state under `src/stores/`, and shared layout, hooks, formatting and UI primitives under `src/shared/`. A shared `shared/components/layout/Widget` primitive gives all five analytical widgets (Activity map, Network, Activity trend, Activity by category and Records) one header/footer/fullscreen contract with application-level Maximize/Restore and Escape exit. Phase 04 map/network dependencies are pinned in the pnpm lock: `maplibre-gl` 6.22.0, `sigma` 4.1.2, `graphology` 0.26.0, `graphology-layout-forceatlas2` 0.10.1 and `@sigma/node-border` 4.0.1. Map and network visual and interaction evidence is in [the Phase 04 audit](../docs/testing/PHASE_04.md) and [screenshots](../docs/screenshots/phase-04/README.md); the widget/fullscreen and design-system refinement evidence is in [the refinement screenshots](../docs/screenshots/phase-04-refinement/README.md) and [progress](../docs/PROGRESS.md).
