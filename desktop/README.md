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

The browser integration suite uses installed Chrome and a test-only IPC stand-in to exercise layouts and request payloads. The production workbench uses native Tauri commands. See [the Phase 03 audit](../docs/testing/PHASE_03.md) for native verification.

The Rust backend initializes from the packaged dataset. The desktop workbench uses the bundled Plus Jakarta Sans font and supports global filters, charts, records, import preview, CSV export and chart PNG export. The macOS bundle places the dataset, Natural Earth geography and resource notices under `Contents/Resources/data/`. Map and network rendering are Phase 04 work. See [desktop IPC](../docs/DESKTOP_IPC.md) for commands and request revision rules.
