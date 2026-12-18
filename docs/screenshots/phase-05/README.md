# Phase 05 Android emulator captures

Captured from the built debug APK on the local `Ech0_QR_v2_API36` Android 16 (API 36, arm64-v8a) emulator. The app uses the bundled synthetic demo dataset seeded into Room. All images are monochrome (pixel scan found no chromatic pixels).

## Default device: 1080×2400, 420 dpi (411×914dp)

- [Home / dashboard](android-1080x2400-home.png)
- [Data list, search, sort and pagination](android-1080x2400-data.png)
- [Activity detail](android-1080x2400-detail.png)
- [Filter bottom sheet](android-1080x2400-filters.png)
- [Map Phase 06 shell and Nearby entry](android-1080x2400-map.png)
- [Nearby information sheet](android-1080x2400-nearby.png)
- [Network Phase 06 shell](android-1080x2400-network.png)
- [Settings / dataset details](android-1080x2400-settings.png)

## Compact portrait: 720×1280, 320 dpi (360×640dp)

- [Home](android-720x1280-compact-home.png)
- [Data](android-720x1280-compact-data.png)

## Larger device with 1.3 font scale: 1080×2400, 420 dpi

- [Home](android-1080x2400-font-scale-1.3-home.png)
- [Data](android-1080x2400-font-scale-1.3-data.png)
- [Detail](android-1080x2400-font-scale-1.3-detail.png)
- [Filters](android-1080x2400-font-scale-1.3-filters.png)

## Offline verification

- [Offline first launch, Home](android-1080x2400-offline-home.png)
- [Offline Activity detail](android-1080x2400-offline-detail.png)

Airplane mode was enabled and app data cleared before the offline launch. The app seeded Room from bundled assets, rendered the 2,000-activity dashboard, and opened record details. A force-stop and relaunch rendered the persisted Room state without network access. Interactive map, network graph and location-based Nearby are Phase 06 shells in these captures and are labeled as such in the UI.
