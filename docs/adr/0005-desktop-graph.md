# ADR-005 · Sigma and Graphology on desktop

Accepted · 2026-12-17 · P0-05, P0-15, P0-18, P1-06

Use Sigma.js to render, Graphology for the presentation model, and a bounded ForceAtlas2 worker when graph topology changes. Seed coordinates deterministically where practical, retain positions on light filter changes and release the renderer and worker at teardown. Rust Petgraph owns metrics and the authoritative graph. A D3/SVG implementation would require its own rendering and layout performance work, and a second renderer would duplicate state.

Verify WebGL, selected-node emphasis, node and edge geometry, meaningful label density and worker cleanup in a native Tauri build. [Sigma rendering](https://www.sigmajs.org/concepts/rendering/), [Graphology ForceAtlas2](https://graphology.github.io/standard-library/layout-forceatlas2.html).

Refined 2026-12-18: the short dashboard viewport compressed the force layout into a tight band, and the fullscreen demo crossed links between most facility groups. Use a deterministic, viewport-fitted layout around explicit single-facility shared-service links. Keep the bounded worker for link-bearing topologies without those anchors. The renderer, graph contracts and Rust-owned metrics remain the same.
