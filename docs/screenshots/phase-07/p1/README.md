# Phase 07 P1 capture index

All 28 images are from the final Phase 07 P1 run on macOS arm64 (WKWebView or Chrome stand-in IPC) and Android 16/API 36 emulator, 1080×2400 at 420 dpi unless marked compact. Dashboard, timeline and native benchmark captures were refreshed after the timeline playback refinement pass; see [../timeline-refinement/README.md](../timeline-refinement/README.md) for before/after evidence and design notes. No Phase 08 work is included. Every image in this folder passes an 8-bit `R = G = B` pixel scan; no chromatic app pixels are present.

| Area | Evidence |
| --- | --- |
| Desktop theme (light / dark / dark 1024) | [light 1440×900](desktop-light-1440x900.png), [dark 1440×900](desktop-dark-1440x900.png), [dark reloaded](desktop-dark-reloaded-1440x900.png), [dark 1024×768](desktop-dark-1024x768.png) |
| Desktop comparison | [periods](desktop-comparison-periods.png), [regions](desktop-comparison-regions.png), [regions dark](desktop-comparison-regions-dark.png) |
| Desktop timeline | [initial window](desktop-timeline-light.png), [scrubbed/playing](desktop-timeline-scrubbed.png) |
| Native desktop P1 integration | [dark benchmark](native-dark-1440x900.png), [timeline](native-timeline-1440x900.png), [comparison](native-comparison-1440x900.png) |
| Android theme | [home light](android-home-light.png), [home dark](android-home-dark.png), [settings dark](android-settings-dark.png), [data dark](android-data-dark.png), [map dark](android-map-dark.png), [network dark](android-network-dark.png), [relaunch dark](android-home-dark-relaunch.png) |
| Android comparison | [periods light](android-comparison-periods.png), [chart and categories](android-comparison-chart.png), [regions light](android-comparison-regions.png), [dark results](android-comparison-dark.png) |
| Android timeline | [light panel](android-timeline-light.png), [playing](android-timeline-playing.png), [dark panel](android-timeline-dark.png) |
| Android compact 360×640dp, font 1.3 | [timeline](android-compact-timeline-1.3.png), [comparison](android-compact-comparison-1.3.png) |
