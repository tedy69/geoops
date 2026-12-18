# Phase 07 performance evidence

## Workload, environments and measurement boundaries

GeoOps 0.1.0. Host: Apple M4, 16 GiB RAM, macOS 27.2.1 (26B131), 10-core GPU, 3024×1964 display.

- **Desktop:** arm64 release binary and WKWebView (system WebKit bundle `22625.2.8.11.9`, user agent `AppleWebKit/605.1.15`). A throwaway `.app` copy replaces bundled `demo.json` with `benchmark.json`; production assets are unchanged.
- **Android software backend:** `Ech0_QR_v2_API36`, Android 16 / API 36, arm64-v8a, `-gpu swiftshader_indirect` (ANGLE over SwiftShader Vulkan 1.3, software CPU rendering), 1080×2400 at 420 dpi (411×914dp), debug build.
- **Android accelerated backend:** same AVD, image, APK, display, build types and gestures with `-gpu host` (OpenGL ES 3.0 via Apple M4 GPU, Metal 4.1 translator). Emulator warned that hardware GLES is deprecated for API 36 on macOS; this is an emulator backend, not a physical device.

Both platforms use `shared/datasets/benchmark.json` (SHA-256 `7fa7d04837e0aa46c79379949350e45bbdbd565ca21fe2da4dd9fbe62299f5ef`), separate from the demo. Counts are activities / visible nodes / visible edges: **12,000 / 1,284 / 2,399** at full scope (1,200 assets, 84 facilities, 2,399 relationships, 33 province features, one country feature), **152 / 87 / 80** for `[2025-07-01, 2025-09-01)` WIB, `inspection`, `ID-JK`. Both snapshots include the first 25-row page. All timings below are milliseconds; ranges are min–max or three samples as stated.

## Query, aggregation and graph computation

Each workspace run had one first full query and 15 alternating full/scoped repetitions. Rust time covers construction; JSON encoding is separate. Native WKWebView IPC includes the round trip, excluding Zod validation and React paint. Room time includes DAO queries, row materialization and Kotlin aggregation, excluding map scenes, graph layout and Compose paint.

| Boundary | First full | Warm full | Warm scoped |
| --- | ---: | ---: | ---: |
| Rust release workspace | 5.19 | 3.78 [3.74–3.90] | 0.38 [0.37–0.40] |
| Rust release JSON encoding | 1.92 | 1.86 [1.46–2.11] | 0.06 [0.06–0.07] |
| Native WKWebView → Tauri → response | 19 | 12 [11–15] | 1 [1–2] |
| Android Room before Phase 07 fix | 188.33 | 114.79 [111.83–136.34] | 13.68 [12.02–16.08] |
| Android Room after Phase 07 fix | 228.34 | 114.06 [108.92–197.40] | 11.87 [11.16–30.28] |
| Android Room final measurement pass | — | 118.86 [113.30–135.81] | 13.56 [11.84–15.94] |

Measured query boundaries beat the 300 ms target. Filter-to-committed-paint latency was not measured. Rust parsed/validated the benchmark in 10.81–20.23 ms across runs; Android in-memory test seeding/decoding took 751.60–1300.57 ms. Neither is app launch time or included in Room query timings.

### Table queries and graph lookups

Fifteen warm repetitions per operation after one warmup. Desktop Rust covers engine time only; Native IPC is real WKWebView → Tauri command round trip, excluding React paint. Android Room excludes Compose layout/paint and Canvas rendering. Search is `"backup unit"` (3,000 matching rows in Rust); all other queries use the 12,000-row scope.

| Operation | Rust release | Native WKWebView IPC | Android Room |
| --- | ---: | ---: | ---: |
| Default page 0 / 25 rows | 0.60 [0.58–0.71] | 2 [1–3] | 5.52 [5.35–6.77] |
| Search `"backup unit"` | 1.74 [1.73–2.05] | 3 [2–5] | 20.15 [19.56–20.86] |
| Sort by asset ascending | 5.87 [5.63–6.39] | 8 [6–15] | 5.59 [5.44–6.16] |
| Page 10 / 25 rows | 0.60 [0.59–0.62] | 1 [1–2] | 6.30 [5.98–7.50] |
| Node detail for `asset:A-1` | 2.17 [2.14–2.63] | 3 [2–6] | 2.64 [2.26–4.55] |

Android pure-Kotlin lookups on the 1,284-node/2,399-link snapshot: `GraphSearch.matchNodes("backup unit")` median **2.55 ms** [1.93–7.75]; `GraphProjection.hitTest` at canvas center (1080×2400) median **2.57 ms** [0.67–3.93]. These exclude gesture delivery and redraw.

### Fixed compute hotspot: Android node detail

The original breadth-first traversal rescanned all 2,399 edges for every visited node. `AnalyticsEngine.nodeDetail` now builds undirected adjacency once and walks only incident edges, preserving neighbor order, isolated nodes and component size. Median selection computation dropped from **209.75 ms** [203.75–236.84] to **3.07 ms** [2.17–4.61], and a second pass measured **2.64 ms** [2.26–4.55] over 15 calls, about 68–80× faster. This is computation, not sheet presentation time. Graph layout took 113.94/78.80/71.95 ms before and 106.30/71.19/66.19 ms after; no layout speedup is attributed to the adjacency change.

## Android interaction frame measurements

For each surface, ran three samples of four alternating 500 ms `adb shell input swipe` gestures at 1080×2400. Map swipes `(230,1040)` ↔ `(850,1200)` at default zoom. Network is zoomed in twice (1.96×) so panning moves the graph, then swipes `(230,1020)` ↔ `(850,1250)`. Data scrolls the 25 loaded records `(530,1720)` ↔ `(530,890)`. The same benchmark APK and gesture commands were used on both backends. Map cadence uses unique `SurfaceFlinger --latency` present timestamps (`--list` BLAST SurfaceView); Network/Data use valid unique `IntendedVsync` rows in `dumpsys gfxinfo framestats`, including gesture boundaries. They are app-window/surface frame timing, not physical GPU metrics.

| Surface / backend | Baseline samples | Final samples | p95 frame time (final samples) | Janky frames (final samples) | Target |
| --- | --- | --- | --- | --- | --- |
| Graph pan, SwiftShader | 22.7 / 22.7 / 23.1 fps | **23.8 / 24.4 / 24.1 fps** | 133 / 125 / 129 ms | 100% (52 / 55 / 54 of 52 / 55 / 54) | ≥30 fps: FAIL on SwiftShader |
| Graph pan, Apple M4 host GPU | not captured before opt | **57.0 / 57.0 / 57.0 fps** | 32 / 32 / 32 ms | 6–7% (7 / 7 / 6 of 115 / 117 / 116) | ≥30 fps: PASS on accelerated emulator |
| Map pan, SwiftShader | 48.1 / 41.1 / 34.0 fps | **45.6 / 45.9 / 46.7 fps** | 33.0 / 32.8 / 32.6 ms | Surface present gaps; no gfxinfo row | near 60: FAIL on SwiftShader |
| Map pan, host GPU | not separately required | **59.9 / 60.0 / 60.0 fps** | 18.6 / 18.9 / 18.8 ms | Surface present gaps | near 60: PASS on accelerated emulator |
| Records scroll, SwiftShader | 45.6 / 47.2 / 45.0 fps | **45.3 / 43.5 / 42.2 fps** | 57 / 61 / 69 ms | 32.3% / 39.6% / 43.8% (32 / 40 / 42) | near 60: FAIL on SwiftShader |
| Records scroll, host GPU | not separately required | **60.0 / 59.5 / 59.5 fps** | 21 / 21 / 18 ms | 0.8% / 0.8% / 0.8% (1 of 124 / 126 / 125) | near 60: PASS on accelerated emulator |

The software SwiftShader baseline for graph pan was 22.7–23.1 fps (p95 133–150 ms, 100% janky); the additional Phase 07 gesture-path optimization brought it to 23.8–24.4 fps. On the same workload and AVD, the Apple M4 host GPU backend reaches 57 fps graph and ~60 fps map/Records. Map and Records code did not change between backends; this isolates the remaining SwiftShader gap to CPU rasterization on the emulated renderer rather than a Compose main-thread or Room query bottleneck. The host backend was measured after app-side optimization; no host-before number is claimed. Physical-device performance remains unverified.

### Graph gesture optimization decisions

1. **Stop pan-time recomposition:** `GraphCanvas` previously read the whole viewport state in composition for `stateDescription` and reallocated radius/label arrays inside every draw. Zoom percentage is now a `derivedStateOf` value, so pan events update only draw state; radius scratch storage lives in `GraphRenderBuffers`; edge geometry is cached per model/selection/size/zoom/insets in `EdgeGeometryCache`. Pans translate the cached Compose path rather than rebuilding 2,399-edge paths each frame.
2. **Reduce edge tessellation cost:** edge stroke caps use butt instead of round; endpoints remain hidden beneath node glyphs. The visible graph, node/edge counts, shape/line semantics, labels, selection and hit-test behavior are preserved.
3. **Rejected alternatives (measured):** batching all node glyphs into three `Path`s reduced SwiftShader pan cadence to 19.1–19.7 fps; native `Canvas.drawLines` for edge batches reduced SwiftShader pan cadence to 18.3–19.1 fps despite passing on host GPU (~57 fps). Both were reverted. This avoids keeping additions that only look faster on accelerated hardware.
4. **Map and Records:** Host-GPU results show both already hit ~60 fps; SwiftShader lacks raster headroom for 1080×2400. No lowering of row, point, cluster, label or edge counts was done.

### Memory and CPU

- Desktop Rust timing test binary peak RSS: 25,051,136 bytes (`/usr/bin/time -l` on test executable, not compilation). Native benchmark app process RSS was 102–120 MB across samples; its WKWebView content process was 255,904 KiB during the 3 s network interaction sample (earlier idle/separate content process samples were 49 MB and were not isolated as the same PID). These exclude other shared WebKit services and are spot samples, not peak total app memory.
- Android in-memory instrumentation PSS after query/layout pass: 203–217 MB (includes test runner). Benchmark app process PSS after interaction runs: 177 MB (host GPU final), 167 MB (SwiftShader final), 173–176 MB baseline samples; RSS 279–283 MB; spot samples only. No retained data or geometry cache grows across scope changes: cache arrays are keyed by current model/selection/size/zoom.
- Android CPU percentages were not sampled in isolation (test/benchmark processes exit after runs; `dumpsys cpuinfo` showed 0% after exit). This is recorded as not measured.

### Desktop rendering and GPU

A disposable benchmark `.app` at 1440×900 CSS viewport in real WKWebView measured `requestAnimationFrame` callback cadence while sending synthetic wheel zoom on maximized Map/Network and scrolling Records. Final Network interaction sample: **177 frames over 3.01 s = 58.8 callbacks/s, p95 frame gap 18 ms**. Earlier three-sample runs on the same release build line measured 60.5/60.3/60.0 Map, 59.2/60.0/60.0 Network and 60.2/60.0/60.0 Records callbacks/s, all p95 gap 18 ms. These are main-thread rAF callback rates, **not compositor presented-frame counts**.

`WEBGL_debug_renderer_info` in native WKWebView reports renderer **Apple GPU**, vendor **Apple Inc.**, max texture 16384; WebGL2 is active (MapLibre uses WebGL). During the Network sample, `ps` reported the WKWebView content process at **18.0% CPU / 255,904 KiB RSS** and the native GeoOps process at **1.8% CPU / 102,752 KiB RSS** (instantaneous sample, not sustained average). `ioreg -r -d 1 -c IOAccelerator` exposes `PerformanceStatistics.Device Utilization %`; observed system-wide values were 50–70% during inactive and active samples because other host processes/emulator also use the shared GPU, so per-process GPU utilization cannot be isolated. `powermetrics` requires superuser (`sudo` password unavailable). Thus desktop GPU renderer and frame pacing are verified; per-process GPU utilization percentage is **BLOCKED by host privileges/shared counters**.

## Accessibility and visual audit evidence

- **Anti-Slop:** upstream 4.1.1 core, UI, Human, Layoutmobile, Copywriting and Code applied in `during` mode. Direction remains editorial enterprise analytics, ENERGY 1 / RHYTHM 2 / MOTION 1. No decorative illustrations, new gradients, accent colors, extra shadows or inert controls were introduced.
- **Android semantics/touch audit:** `uiautomator` dumps at 1080×2400/420 dpi (411×914dp), font scale 1.0, across Home, Data, Activity detail, Asset detail, Facility detail, Filter sheet, Date picker, Category selector, Region selector, Settings, Map, Nearby and Network. **Zero clickable nodes below 48dp** (minimum observed 48.0dp). All clickable container nodes had effective labels through their own or descendant text/content-desc; icon-only actions expose explicit labels such as `Open settings`, `Filters`, `Close sheet`, `Back to previous screen`, `Zoom in`, `Fit activity locations`, `Fit network graph`, `Find node`, `Open Data`, and `Use my location`. Page-level content descriptions expose graph/metrics summaries.
- **TalkBack:** installed TalkBack `16.0.0.738667889` (`com.google.android.marvin.talkback/.TalkBackService`) was enabled and bound (`dumpsys accessibility`: `FEEDBACK_SPOKEN`, touch exploration true). Verified touch-exploration focus ring on Settings and Filters, swipe traversal, single-tap focus then double-tap activation of Filters opening the filter sheet, and speech-controller audio focus/codec output (`SpeechControllerImpl` + Ogg/Vorbis codec active in logcat). No `FATAL EXCEPTION`/`ANR` for GeoOps during the run. Exact spoken utterances were not transcribed/auditioned; this is the remaining TalkBack limitation. Captures `android-talkback-home.png`, `android-talkback-filters-focus.png`, `android-talkback-focus.png` show the system green TalkBack focus ring (OS overlay, not app styling).
- **Desktop keyboard/focus:** prior and retained Playwright/integration checks cover fullscreen restore and focus return, Escape close, node search via keyboard, and dialog focus; native AX tree exposes headings, buttons, form combos, map cluster buttons, legend and graph description. Full screen-reader walkthrough on macOS VoiceOver was not performed.
- **Monochrome:** all normal app screenshots (before and after) were decoded to 8-bit RGB and checked `R = G = B`; the six new final captures (`android-{map,network,data,settings,facility}-final.png`, `android-nearby-idle-final.png`) contain zero chromatic pixels. TalkBack captures contain the system green focus indicator and are excluded from app-surface monochrome counting; app pixels beneath it are monochrome.
- **Visual findings:** 42 prior Phase 07 captures plus final updated captures inspected. No new visual regressions from caching/derived-state; Network graph density, labels, legend and dashed/solid line semantics match prior layout. The only runtime visual difference is cached edge cap geometry hidden under node glyphs.

## Verification limitations and external blockers

- **PASS:** Android query/search/sort/pagination/node-detail computations (<300 ms); Android interaction targets on Apple M4 host-accelerated API 36 emulator (Map ~60 fps, Network ≥57 fps ≥30 target, Records ~60 fps); desktop WebGL Apple GPU and ~59–60 Hz rAF pacing; UI Automator touch-target/semantic audit and TalkBack activation smoke.
- **FAIL (backend-bound):** Android interaction FPS on SwiftShader software-rendering emulator (Map 44–47, Network 23–24, Records 42–45). Not a physical-device result; no dataset/feature reduction was used to hide it.
- **NOT VERIFIED / BLOCKED externally:** physical Android devices, Windows/Linux native builds/runtime, candidate review/submission; per-process desktop GPU utilization percentage (`powermetrics` requires superuser; host ioreg counters are system-wide); exact TalkBack spoken phrase transcription; macOS VoiceOver full traversal; desktop compositor-presented FPS (rAF only); full filter-to-committed-paint timing, chart raster latency, map cluster/density-switch latency, Android CPU percentage.

## Reproduce

- `desktop/src-tauri/`: `cargo test --locked --release benchmark_workspace_and_serialization -- --ignored --nocapture`. Run resulting binary under `/usr/bin/time -l` for test-process RSS.
- `mobile/`: with JDK 17 and `ANDROID_HOME` configured, run `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.geoops.app.data.RepositoryRoomTest`. Raw samples: `adb logcat -d -s GeoOpsPerf:I`. Fixture/benchmark assets are included only in instrumentation test assets.
- Android UI benchmark: use a debug-only `.benchmark` application ID suffix and scratch build dir (external init script in the Phase 07 session, not committed), replace generated `assets/geoops/datasets/demo.json` with `shared/datasets/benchmark.json`, verify SHA-256, install and launch `com.geoops.app.benchmark/com.geoops.app.MainActivity`. Run the AVD twice for software vs accelerated: `emulator -avd Ech0_QR_v2_API36 -no-snapshot-save -no-audio -gpu swiftshader_indirect` or `-gpu host`. For each surface: `adb shell dumpsys gfxinfo com.geoops.app.benchmark reset`, run four alternating `input swipe` 500 ms gestures, capture `dumpsys gfxinfo com.geoops.app.benchmark framestats`; for Map also `dumpsys SurfaceFlinger --latency-clear`/`--latency` on the `(BLAST)` SurfaceView layer from `dumpsys SurfaceFlinger --list`. Screenshot and `dumpsys meminfo` are also captured by the harness. No production assets were modified.
