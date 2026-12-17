# ADR-001 · One repository with independent builds

Accepted · 2026-12-17 · P0-01, P0-02, P0-20

The submission requires one repository containing both platforms. Keep `desktop/`, `mobile/` and `shared/` together so a contract or token change can update both consumers in one review. Use each build system's normal entry points and lockfiles. Separate repositories would require contract version coordination. A monorepo orchestrator would add a build dependency for two otherwise independent builds.

Verify clean-checkout builds and shared resource drift checks once the entry points exist.
