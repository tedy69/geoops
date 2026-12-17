# GeoOps Desktop

React 19 and TypeScript on Vite 7, hosted by Tauri 2.12. The macOS foundation was developed with Node 22, pnpm 12.3.4, Rust 1.97.1 and the Xcode command-line toolchain. Other desktop targets have their own system prerequisites. [Tauri prerequisites](https://v2.tauri.app/start/prerequisites/).

Run from `desktop/` in the repository checkout.

```sh
pnpm install --frozen-lockfile
pnpm typecheck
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

The shell reads generated demo metadata from the built frontend's assets and renders the bundled Plus Jakarta Sans font. The macOS bundle adds the demo dataset, Natural Earth boundaries/style and resource notices under `Contents/Resources/data/`. The PNG icon is a temporary typographic mark for the native bundle and browser tab.

The Rust backend initializes from the packaged dataset. See [desktop IPC](../docs/DESKTOP_IPC.md) for native commands, CSV/GeoJSON import, filtered export, and request revision rules.
