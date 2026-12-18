# Phase 06 Android emulator captures

Captured from the debug APK built after Phase 06 on the local `Ech0_QR_v2_API36` Android 16 (API 36, arm64-v8a) emulator using the bundled synthetic demo dataset in Room. Location fixes are simulated with the emulator console (`adb emu geo fix <longitude> <latitude>`) and are labeled as simulated in this index; no physical-device GPS was used. All captures were scanned with ImageMagick in HSL space and contain **zero chromatic pixels** (maximum saturation 0 across all 30 PNGs).

## Standard portrait: 1080×2400 px, 420 dpi (411×914 dp), font scale 1.0

| State | Capture |
| --- | --- |
| Map, clustered activity markers and counts | [android-1080x2400-map-markers.png](android-1080x2400-map-markers.png) |
| Map, grayscale density heatmap and Low/High legend | [android-1080x2400-map-density.png](android-1080x2400-map-density.png) |
| Map, regional choropleth and count bins | [android-1080x2400-map-regions.png](android-1080x2400-map-regions.png) |
| Map, region detail sheet | [android-1080x2400-map-region-sheet.png](android-1080x2400-map-region-sheet.png) |
| Map, selected activity marker sheet | [android-1080x2400-map-activity-sheet.png](android-1080x2400-map-activity-sheet.png) |
| Map, Nearby “Show on map” selected-asset ring and banner | [android-1080x2400-map-focused-asset.png](android-1080x2400-map-focused-asset.png) |
| Network graph, 224 nodes and 399 links | [android-1080x2400-network.png](android-1080x2400-network.png) |
| Network, node detail sheet with metrics and neighbors | [android-1080x2400-network-node-sheet.png](android-1080x2400-network-node-sheet.png) |
| Network, selected node + neighbor/edge highlighting after sheet dismiss | [android-1080x2400-network-highlight.png](android-1080x2400-network-highlight.png) |
| Nearby sheet, foreground prompt | [android-1080x2400-nearby-idle.png](android-1080x2400-nearby-idle.png) |
| Nearby, permission denied state | [android-1080x2400-nearby-permission-denied.png](android-1080x2400-nearby-permission-denied.png) |
| Nearby, precise simulated fix with sorted distances | [android-1080x2400-nearby-results.png](android-1080x2400-nearby-results.png) |
| Nearby, approximate (coarse-only) simulated fix | [android-1080x2400-nearby-approximate.png](android-1080x2400-nearby-approximate.png) |

The Nearby captures used a simulated Yogyakarta position (`110.37176, -7.79886` or nearby); the coarse-only fix reports the system's `±2000 m` approximation and the precise fix reports `±5 m`. Distances shown are computed with Haversine from those simulated coordinates.

## Compact portrait: 720×1280 px, 320 dpi (360×640 dp), font scale 1.0

- [Map, clustered markers](android-720x1280-compact-map-markers.png)
- [Map, regions](android-720x1280-compact-map-regions.png)
- [Network graph](android-720x1280-compact-network.png)
- [Nearby results](android-720x1280-compact-nearby.png)

## Standard portrait at increased font scales

Font scale 1.3 (130%):

- [Map, markers](android-1080x2400-font-scale-1.3-map.png)
- [Map, density](android-1080x2400-font-scale-1.3-map-density.png)
- [Network graph](android-1080x2400-font-scale-1.3-network.png)
- [Nearby results](android-1080x2400-font-scale-1.3-nearby.png)

Font scale 2.0 (200%):

- [Map, markers](android-1080x2400-font-scale-2.0-map.png)
- [Network graph](android-1080x2400-font-scale-2.0-network.png)
- [Nearby sheet, idle](android-1080x2400-font-scale-2.0-nearby.png)

At 2.0 font scale, map cluster count glyphs cap their effective scale at 1.3× so the numeric count remains inside the map-rendered cluster circle; the network graph insets grow with font scale so the legend does not cover the fitted graph.

## Offline airplane-mode verification

Airplane mode was enabled (`cmd connectivity airplane-mode enable`, active default network `none`), app data was cleared, and the app was cold-launched from bundled Room seeding. Location was supplied only by the emulator GPS simulation while still offline.

- [Offline cold launch, Home](android-1080x2400-offline-home.png)
- [Offline Data](android-1080x2400-offline-data.png)
- [Offline Activity detail](android-1080x2400-offline-detail.png)
- [Offline Map, markers and local boundaries](android-1080x2400-offline-map.png)
- [Offline Network graph](android-1080x2400-offline-network.png)
- [Offline Nearby results from simulated GPS](android-1080x2400-offline-nearby.png)

After a force-stop and relaunch with airplane mode still enabled, Home, Map and Network loaded from Room/bundled assets and remained interactive. Airplane mode was disabled and display settings were restored afterwards.
