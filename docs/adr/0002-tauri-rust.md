# ADR-002 · Tauri v2 and Rust on desktop

Accepted · 2026-12-17 · P0-01, P0-13–16

The brief requires Tauri v2, Rust data commands and native file dialogs. Use React and TypeScript in the WebView, with a small typed invoke layer for native file I/O, aggregation and graph metrics in Rust. Frontend-only aggregation or a local HTTP service would duplicate or bypass that command boundary.

Version and bound DTOs, keep parsing off the UI thread and verify a packaged app's WebView, real file dialogs and exported output. The chosen OS WebView must be part of graphics testing.
