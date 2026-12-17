# ADR-006 · Compose Canvas for the Android graph

Accepted · 2026-12-17 · P0-05, P0-10, P0-18, P1-06

Use native Compose Canvas with deterministic starting coordinates, Kotlin adjacency and the shared graph rules. Implement zoom, pan, hit testing and search in the native screen. Provide readable node and neighbor lists with details to complement the canvas. A Sigma WebView would add a second runtime and complicate access, gestures and lifecycle on Android.

Verify hit testing at transformed coordinates, gesture conflicts, TalkBack alternatives and benchmark behavior. Start with stable positions and visible-label culling before introducing layout complexity.
