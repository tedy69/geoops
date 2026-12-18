# Phase 07 final timeline polish

These captures use the bundled synthetic demo in the running Android app and packaged Tauri macOS app. Android dimensions are in dp. Mac dimensions are native window sizes in logical pixels; the snapshots contain the WKWebView, and its CSS viewport can be smaller than the window.

## Before and after

| Scenario | Before | After |
| --- | --- | --- |
| Android 411×914, font 1.0 | [Initial](before/android-standard.png) | [Initial](after/android-standard.png) |
| Android 360×640, font 1.3 | [Wrapped controls](before/android-compact.png) | [Action and speed rows](after/android-compact.png) |
| Android 411×914, font 2.0 | [Wrapped controls](before/android-font2.png) | [Action and speed rows, single-column KPIs](after/android-font2.png) |
| macOS 1268×900, light | [Initial](before/native-normal-light.png) | [Initial](after/native-normal-light.png) |
| macOS 1268×900, enabled filters | [Timeline closed](before/native-light-filters.png) | [Timeline closed](after/native-light-filters.png) |
| macOS 1024×768, dark | [Initial](before/native-1024.png) | [Initial](after/native-1024.png) |
| macOS 480×420 configured minimum, dark | [Scrolled to timeline](before/native-minimum-scrolled.png) | [Scrolled to timeline](after/native-minimum-scrolled.png) |
| macOS 1512×949 native fullscreen, dark | [Workbench](before/native-maximized.png) | [Workbench](after/native-maximized.png), [maximized map widget](after/native-maximized-map.png) |

## Interaction states

| State | Android API 36 emulator | Native macOS |
| --- | --- | --- |
| Initial, alternate theme or window size | [Dark](after/android-dark.png) | [1440×900, dark](after/native-1440.png) |
| Playing and paused at 0.5× | [Playing](after/android-playing-half.png), [paused](after/android-paused-half.png) | [Playing](after/native-playing-half.png), [paused](after/native-paused-half.png) |
| Automatic stop at 2× | [87 / 87, Play available](after/android-completed.png) | [87 / 87, Play available](after/native-completed.png) |
| Keyboard focus | [Play focus, dark](after/android-keyboard.png) | [Slider after ArrowRight](after/native-keyboard-slider.png), [speed after Tab](after/native-keyboard-speed.png), [Reset tooltip after Shift+Tab](after/native-reset-tooltip.png) |

At 480×420, workspace scrolling brings the whole timeline into view. At 1024×768 the unchanged chart widgets have less vertical room; the 1440×900 and native fullscreen captures show the full workbench. The initial Android panel measures 612 → 518 device pixels, about 233 → 197dp, using its top and bottom dividers on the same emulator. See [progress](../../../PROGRESS.md#phase-07-final-timeline-pixel-polish-2026-12-19) for verification and limitations.
