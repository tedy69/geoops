# Timeline playback UI/UX refinement captures

Targeted Phase 07 refinement of the Android and desktop playback controller. Baseline captures were taken from the existing running applications before implementation; after captures use the same environments and include actual native WKWebView interaction through macOS accessibility controls.

| Platform | Baseline | Refined |
| --- | --- | --- |
| Android standard light | [timeline panel](before/android-timeline-light.png), [dashboard](before/android-home-light.png) | [timeline panel](after/android-timeline-light.png), [playing](after/android-timeline-playing.png), [scrubbed](after/android-timeline-scrubbed.png), [dashboard](after/android-home-light.png) |
| Android standard dark | [timeline panel](before/android-timeline-dark.png), [dashboard](before/android-home-dark.png) | [timeline panel](after/android-timeline-dark.png), [dashboard](after/android-home-dark.png) |
| Android compact 360×640dp, font 1.3 | [timeline panel](before/android-compact-timeline-1.3.png) | [timeline panel](after/android-compact-timeline-1.3.png), [dashboard](after/android-compact-home-1.3.png) |
| Android standard 411×914dp, font 2.0 | Not separately captured before refinement | [timeline panel](after/android-font2.0-timeline.png) |
| Desktop 1440×900 | [light](before/desktop-timeline-light-1440x900.png), [dark](before/desktop-timeline-dark-1440x900.png) | [light](after/desktop-timeline-light-1440x900.png), [scrubbed 2×](after/desktop-timeline-scrubbed-1440x900.png), [dark](after/desktop-timeline-dark-1440x900.png) |
| Desktop 1024×768 | [light](before/desktop-timeline-light-1024x768.png), [dark](before/desktop-timeline-dark-1024x768.png) | [light](after/desktop-timeline-light-1024x768.png), [dark](after/desktop-timeline-dark-1024x768.png) |
| Native macOS WKWebView 1440×900 | Not separately captured before refinement | [light dashboard](after/native-home-light-1440x900.png), [dark dashboard](after/native-home-dark-1440x900.png), [light timeline](after/native-timeline-light-1440x900.png), [dark timeline](after/native-timeline-dark-1440x900.png), [dark playing 2×](after/native-timeline-dark-playing-1440x900.png), [dark reset](after/native-timeline-dark-reset-1440x900.png) |

All 29 PNGs in this folder are actual application captures (Chrome integration with the Tauri IPC stand-in, native macOS Tauri WKWebView, and Android API 36 emulator). They pass an 8-bit RGB `R = G = B` monochrome scan.

Before captures: Android 1080×2400 at 420 dpi except compact 720×1280 at 320 dpi with font scale 1.3; desktop 1440×900 or 1024×768 CSS viewport. After captures use the same viewports and the final implementation. Native WKWebView captures are 2× Retina snapshots of the 1440×900 content viewport.
