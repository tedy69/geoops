# Phase 03 refinement screenshots

The browser captures render the production frontend in Chrome using the test-only Tauri IPC stand-in. The stand-in reads the repository's deterministic synthetic datasets; charts, controls and layout run in the real frontend. The native captures are rendered by the actual Tauri macOS WKWebView with the real Rust backend and bundled dataset.

| View | Evidence |
| --- | --- |
| Populated workbench at 1024×768 | [Browser capture](browser-1024x768-populated.png), [native macOS capture](native-1024x768.png) |
| Populated workbench at 1440×900 | [Browser capture](browser-1440x900-populated.png), [native macOS capture](native-1440x900.png) |
| Populated workbench at 1920×1080 | [Browser capture](browser-1920x1080-populated.png) |
| Filtered workbench with Inspector | [Browser capture](browser-1440x900-filtered.png), [Inspector](browser-1440x900-inspector.png) |
| Dataset details Sheet | [Browser capture](browser-1440x900-dataset.png) |
| Maximized Charts and Records at 1024×768 | [Charts](browser-1024x768-maximized-charts.png), [Records](browser-1024x768-maximized-records.png) |
| Empty scope | [Browser capture](browser-empty.png) |
| Initial loading | [Browser capture](browser-loading.png) |
| Recoverable load error | [Browser capture](browser-load-error.png) |
| Native macOS full screen | [Native capture](native-fullscreen.png) |

The native captures above were taken through a temporary WKWebView snapshot diagnostic in the debug build, which was removed before the final locked build. The full-screen WebView content frame measured 1512×949 logical pixels on a 1512×982 display, matching the 33px notch safe area reserved by macOS; native window decorations were preserved. The pre-refinement captures remain as [baseline native 1024×768](baseline-native-1024x768.jpg) and [baseline native full screen](baseline-native-fullscreen.jpg).

Regenerate browser captures from `desktop/` with `GEOOPS_CAPTURE=$PWD/../docs/screenshots/phase-03-refinement pnpm test:integration`.
