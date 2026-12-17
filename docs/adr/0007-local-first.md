# ADR-007 · Local-first data

Accepted · 2026-12-17 · P0-02, P0-06, P0-11–12, P0-14

Bundle deterministic demo data. Keep a validated immutable active dataset in Rust and seed a versioned Room cache transactionally on Android. Use a local administrative basemap fallback. An API service and synchronization would add setup and conflict handling without a required workflow. Desktop file imports are session-scoped and users can export matching rows. Optional online map tiles provide additional detail only when licensed and available.

Verify invalid imports preserve the active revision, an interrupted seed preserves usable data, and Android opens offline from both a clean install and persisted storage.
