# ADR-004 · MapLibre on both platforms

Accepted · 2026-12-17 · P0-04, P0-12, P0-17–18

Use MapLibre GL JS on desktop and MapLibre Native on Android for local GeoJSON, clusters and a monochrome density overlay. Share the palette, boundaries and style intent while resolving platform-specific resource URLs. Leaflet with an Android WebView adds mobile glue, and a remote-only map leaves default field use dependent on connectivity.

Verify licenses and attribution separately for map data. Exercise local style/source loading, clusters and density rendering in each runtime before adding optional detailed tiles. [MapLibre Native GeoJSON source](https://maplibre.org/maplibre-native/android/examples/geojson-guide/).
