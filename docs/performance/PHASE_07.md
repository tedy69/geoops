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

## Phase 07 P1 appearance, comparison and timeline measurements

Same benchmark dataset, macOS arm64 host and API 36 emulator as above. These samples were added with the P1 work; values below are from the final passing runs and are milliseconds unless noted. They cover computation/IPC boundaries and UI settle timing, not compositor-presented frames.

| Boundary | Operation | Samples | Result | Boundary coverage |
| --- | --- | ---: | ---: | --- |
| Rust release | Seven-day timeline workspace | 16 | 0.721–0.870 ms (median 0.740) | Query construction, filtering and aggregation for a 7-day window (construction only) |
| Rust release | Comparison pair | 16 | 0.694–0.722 ms (median 0.704) | Two scoped `application::workspace` constructions (upper bound; the command returns summary/trend/group/value sides only) |
| Native WKWebView → Tauri IPC | Seven-day `query_workspace` | 15 warm | median 3 ms [2–5] | Real IPC round trip, excluding Zod validation and React paint |
| Native WKWebView → Tauri IPC | `compare_workspaces` | 15 warm | median 1 ms [0–2] | Real IPC round trip for two cohort filters, excluding validation/paint; active workspace is untouched |
| Android Room final pass | Seven-day timeline `loadWorkspace` | 15 | median 19.60 ms [18.22–21.48] | Room DAO queries, row materialization and Kotlin aggregation; excludes Compose layout/paint |
| Android final pass | `ComparisonEngine.compare` | 15 | median 0.199 ms [0.191–1.003] | Pure Kotlin comparison derivation on the 12,000-activity full snapshot versus the 152-activity scoped snapshot; excludes Room loads and paint |

**Theme switching.** The desktop Playwright run (`tests/theme.spec.ts`) clicked Dark and waited one animation frame after the semantic `data-theme` change: **15 ms** in the final suite run (`[GEOOPS_PERF] desktopThemeSwitchMs=15`; earlier samples were 24 ms and 22 ms across reruns). This is Chrome integration with the IPC stand-in, not native WKWebView or compositor frame-present timing. Native WKWebView separately confirmed the persisted dark theme after reload with a black canvas, white text and the real Rust backend. The final Android instrumentation pass (`ThemeUiTest`) clicked Dark, Light, Dark and waited for Compose idle: **101.52 / 102.90 / 100.12 ms**. That includes Compose test synchronization and recomposition/idle, not frame presentation or system-bar animation.

**Memory/boundaries.** The final Android instrumentation pass reported `pssKiB=211608` (includes the test runner, spot sample). P1 adds no Room schema/version change, no persistent data copies, no background service and no image asset switching: comparison results and timeline window state are in-memory view state. No new retained cache or geometry growth was introduced; the P0 memory observations and external blockers remain applicable.

## Phase 07 timeline playback refinement measurements (2026-12-19)

The refinement changed timeline panel layout/controls/slider styling and KPI surfaces only; Rust workspace/comparison computation, Room queries, filters and graph/map renderers were not modified. Existing benchmark methodology was re-run after final suites completed and without concurrent heavy jobs.

| Boundary | Measurement | Samples | Result | Coverage / caveat |
| --- | --- | ---: | --- | --- |
| Android API 36 emulator, `-gpu host` | Timeline `gfxinfo` during 4 alternating 500ms slider swipes and ~2s 2× playback | 3 | 226–229 frames, **3.98–5.70% janky**, p50 **17 ms**, p90 **19–20 ms**, p95 **21–32 ms**, p99 **32–34 ms** | Demo app (2,000 activities), debug build, 1080×2400 at 420dpi; gesture/playback render cost, not physical device or heavy benchmark dataset |
| Desktop Chrome integration (Tauri IPC stand-in) | `requestAnimationFrame` callbacks over 2s during 2× playback at 1440×900 | 1 | **59.0 fps**, 120 frames, p95 gap **16.8 ms**, progress 7/87 | Main-thread callback cadence, not compositor-presented FPS or native WKWebView; reduced motion emulated |
| Rust release recheck | 7-day timeline workspace / comparison pair | 16 | timeline **0.723–0.760 ms** (median 0.738); comparison **0.697–0.709 ms** (median 0.704) | Same benchmark dataset/construction boundaries as P1 table above |
| Android Room recheck | 7-day `loadWorkspace` / `ComparisonEngine.compare` | 15 | timeline median **19.67 ms** [18.18–20.90]; comparison median **0.185 ms** [0.183–0.800] | Same benchmark dataset/boundaries as P1 table above; excludes Compose paint |

Native macOS WKWebView was exercised for light/dark dashboard and timeline, Play/Pause, 2× speed, Reset and synchronized KPI/date updates; native WKWebView rAF, compositor-present FPS and physical-device timing were not measured in this pass. Monochrome scan now covers **108 non-TalkBack PNGs** (51 P0 + 28 P1 + 29 refinement before/after), with zero chromatic pixels; TalkBack captures remain excluded because of the OS focus overlay. Pixel crop/4× control icon inspection and UI Automator timeline audit confirmed 48dp targets, slider height 48dp, circular thumb/4dp track proportion, aligned primary/ghost/segmented action hierarchy and endpoint/date/progress legibility in light, dark and compact states.

## Accessibility and visual audit evidence

- **Anti-Slop:** upstream 4.1.1 core, UI, Human, Layoutmobile, Copywriting and Code applied in `during` mode. Direction remains editorial enterprise analytics, ENERGY 1 / RHYTHM 2 / MOTION 1. No decorative illustrations, new gradients, accent colors, extra shadows or inert controls were introduced.
- **Android semantics/touch audit:** `uiautomator` dumps at 1080×2400/420 dpi (411×914dp), font scale 1.0, across Home, Data, Activity detail, Asset detail, Facility detail, Filter sheet, Date picker, Category selector, Region selector, Settings, Map, Nearby and Network. **Zero clickable nodes below 48dp** (minimum observed 48.0dp). All clickable container nodes had effective labels through their own or descendant text/content-desc; icon-only actions expose explicit labels such as `Open settings`, `Filters`, `Close sheet`, `Back to previous screen`, `Zoom in`, `Fit activity locations`, `Fit network graph`, `Find node`, `Open Data`, and `Use my location`. Page-level content descriptions expose graph/metrics summaries.
- **TalkBack:** installed TalkBack `16.0.0.738667889` (`com.google.android.marvin.talkback/.TalkBackService`) was enabled and bound (`dumpsys accessibility`: `FEEDBACK_SPOKEN`, touch exploration true). Verified touch-exploration focus ring on Settings and Filters, swipe traversal, single-tap focus then double-tap activation of Filters opening the filter sheet, and speech-controller audio focus/codec output (`SpeechControllerImpl` + Ogg/Vorbis codec active in logcat). No `FATAL EXCEPTION`/`ANR` for GeoOps during the run. Exact spoken utterances were not transcribed/auditioned; this is the remaining TalkBack limitation. Captures `android-talkback-home.png`, `android-talkback-filters-focus.png`, `android-talkback-focus.png` show the system green TalkBack focus ring (OS overlay, not app styling).
- **Desktop keyboard/focus:** prior and retained Playwright/integration checks cover fullscreen restore and focus return, Escape close, node search via keyboard, and dialog focus; native AX tree exposes headings, buttons, form combos, map cluster buttons, legend and graph description. Full screen-reader walkthrough on macOS VoiceOver was not performed.
- **Monochrome:** all normal app screenshots (before and after) were decoded to 8-bit RGB and checked `R = G = B`. The P0 set has 51 non-TalkBack PNGs (plus three TalkBack captures with Android's green system focus overlay); the P1 set adds 28 captures; the timeline refinement adds 29 before/after captures (9 baseline + 20 refined). All 108 non-TalkBack PNGs pass with zero chromatic pixels. TalkBack captures are excluded from app-surface monochrome counting; app pixels beneath the overlay are monochrome.
- **Visual findings:** prior Phase 07 captures plus final updated captures inspected, including 28 P1 captures and the 28 refinement captures. Phase 07 P1 visual QA caught and fixed Android dark default content colors (`LocalContentColor`, guarded by `ThemeContentColorTest`) and compact playback clipping. The refinement replaced Android's stacked chip/select layout with the three-section hierarchy, circular 14dp thumb on a 4dp/48dp slider, primary Play/Pause, ghost icon Reset, monochrome segmented speed, domain endpoints and unified KPI panel surfaces; desktop replaced the cramped single-row dropdown strip with a two-row header/playback controller, trailing close, 12px circular thumb, domain endpoints, primary/ghost action hierarchy and neutral segmented selected state. Re-captures show light/dark/compact states without clipping or overflow; no P0 visual regressions were found.

## Verification limitations and external blockers

- **PASS:** Android query/search/sort/pagination/node-detail computations (<300 ms); P1 seven-day timeline and comparison computations (Android Room 7-day timeline 18.22–21.48 ms, comparison engine median 0.199 ms; Rust release timeline 0.721–0.870 ms and comparison pair 0.694–0.722 ms; native WKWebView IPC timeline median 3 ms, comparison median 1 ms); Android interaction targets on Apple M4 host-accelerated API 36 emulator (Map ~60 fps, Network ≥57 fps ≥30 target, Records ~60 fps); desktop WebGL Apple GPU and ~59–60 Hz rAF pacing; persisted light/dark appearance and inspected screenshots on both platforms; timeline playback controls/cancellation and comparison periods/regions/zero-baseline behavior; UI Automator touch-target/semantic audit and TalkBack activation smoke.
- **FAIL (backend-bound):** Android interaction FPS on SwiftShader software-rendering emulator (Map 44–47, Network 23–24, Records 42–45). Not a physical-device result; no dataset/feature reduction was used to hide it.
- **NOT VERIFIED / BLOCKED externally:** physical Android devices, Windows/Linux native builds/runtime, candidate review/submission; per-process desktop GPU utilization percentage (`powermetrics` requires superuser; host ioreg counters are system-wide); exact TalkBack spoken phrase transcription; macOS VoiceOver full traversal; desktop compositor-presented FPS (rAF only); native WKWebView timeline rAF frame pacing; theme-switch frame-present timing beyond rAF/Compose idle; full filter-to-committed-paint timing, chart raster latency, map cluster/density-switch latency, Android CPU percentage.

## Reproduce

- `desktop/src-tauri/`: `cargo test --locked --release benchmark_workspace_and_serialization -- --ignored --nocapture` (now also prints `timeline=` and `comparison=` samples). Run resulting binary under `/usr/bin/time -l` for test-process RSS.
- `desktop/`: `pnpm exec playwright test tests/theme.spec.ts` logs `[GEOOPS_PERF] desktopThemeSwitchMs=...`; the P1 comparison/timeline integration checks are `tests/comparison.spec.ts` and `tests/timeline.spec.ts`.
- `mobile/`: with JDK 17 and `ANDROID_HOME` configured, run `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.geoops.app.data.RepositoryRoomTest` for benchmark timings and `...ThemeUiTest` for theme-switch samples; raw samples: `adb logcat -d -s GeoOpsPerf:I` (`p1 timelineMs=... comparisonComputeMs=...`, `themeSwitchMs=...`). Fixture/benchmark assets are included only in instrumentation test assets.
- Native WKWebView P1 IPC samples used a temporary host-side observer invoking real `compare_workspaces` and 7-day `query_workspace` on a disposable benchmark `.app` copy (no committed harness); the same observer captured native dark, timeline and comparison states. The temporary harness is outside the repository.
- Android UI benchmark: use a debug-only `.benchmark` application ID suffix and scratch build dir (external init script in the Phase 07 session, not committed), replace generated `assets/geoops/datasets/demo.json` with `shared/datasets/benchmark.json`, verify SHA-256, install and launch `com.geoops.app.benchmark/com.geoops.app.MainActivity`. Run the AVD twice for software vs accelerated: `emulator -avd Ech0_QR_v2_API36 -no-snapshot-save -no-audio -gpu swiftshader_indirect` or `-gpu host`. For each surface: `adb shell dumpsys gfxinfo com.geoops.app.benchmark reset`, run four alternating `input swipe` 500 ms gestures, capture `dumpsys gfxinfo com.geoops.app.benchmark framestats`; for Map also `dumpsys SurfaceFlinger --latency-clear`/`--latency` on the `(BLAST)` SurfaceView layer from `dumpsys SurfaceFlinger --list`. Screenshot and `dumpsys meminfo` are also captured by the harness. No production assets were modified.

## Android timeline playback refinement (reopened Phase 07, 2026-12-19)

**Scope and baseline.** Reopened Phase 07 to fix Android timeline playback after the existing commits were preserved on `main`. Android sources were identical to baseline `d36c714` before the change. Device: `Ech0_QR_v2_API36` arm64 API 36 emulator with `-gpu host` on a macOS 27.2.1 arm64 host (Apple M4), 1080x2400 at 420 dpi, 60 Hz display, debug build. Datasets: bundled demo (2,000 activities) and `shared/datasets/benchmark.json` (12,000 activities, 1,200 assets, 1,284 nodes, 2,399 edges, SHA-256 `7fa7d04837e0aa46c79379949350e45bbdbd565ca21fe2da4dd9fbe62299f5ef`) installed as a disposable `.benchmark` package. For each timing sample the timeline was reset, the speed selected, `adb shell dumpsys gfxinfo <package> reset` called, Play tapped, playback observed for 10 s, Pause tapped, and `framestats` captured. Demo samples: 2 at 0.5x, 2 at 1x, 3 at 2x. Stress samples: 1 at 0.5x, 1 at 1x, 3 at 2x. Recordings used `adb shell screenrecord --time-limit 12 --size 540x1200 --bit-rate 2500000`; files are in [playback-refinement](playback-refinement/README.md).

### Root cause and evidence

Temporary debug copies (outside the repository, removed from production) added Compose scope counters and query timing/counters, logged once per second, and `dumpsys gfxinfo` supplied real frame timing. No production code contained these counters.

- **State fan-out caused multiple full dashboard compositions per window step.** Baseline `WorkspaceUiState` held playback position, controls, active filter, loading flags, analytics and table results together. Each 2x step (350 ms) emitted position, filter, loading, workspace, table-loading and table updates through one `StateFlow`; `GeoOpsApp` collected it at the root and passed it to every screen. Baseline per-second counters over a 10 s, 2x demo (28 window steps) were: `GeoOpsApp`, `DashboardScreen` and `DashboardContent` 1-9/s (75 total, mean 6.2/s), `PlaybackPanel` 1-6/s (59 total), `FilterToolbar` 1-3/s (31 total), and each chart/composition scope (`KpiGrid`, `TrendSection`, `TrendChart`, `CategorySection`, `CategoryBars`, `ValueTotalsSection`) 0-3/s (28 each). Stress baseline was worse: root and dashboard 1-9/s (mean 7.1/s, 85 total) and PlaybackPanel 1-6/s (59 total).
- **Loading transitions and layout churn amplified each step.** `refreshWorkspace` and `refreshTable` set `workspaceLoading` and `tableLoading` true for every playback window, inserting and removing the `Updating. Showing the previous results.` row above the KPI grid. The panel separately mirrored `positionIndex` into local slider state with `LaunchedEffect`, adding another frame of lag and composition. Baseline 2x demo `gfxinfo` recorded 21.02-29.55% janky frames (33-45 of 132-194 rendered), p90 32-42 ms, p95 32-48 ms, p99 34-48 ms, and 26-41 slow UI frames. At 0.5x it was still 9.48-10.99% janky and at 1x 16.28-16.98%; the defect scaled with window frequency.
- **The slider had no display-cadence visual progress.** It moved only when a committed `positionIndex` arrived every 350-1,400 ms, so the indicator visibly stepped and jumped rather than tracking playback smoothly. Mean `screenrecord` active frame rate was 12-19 fps for baseline recordings versus about 57-58 fps after adding draw-phase progress.
- **Work outside the main state path was secondary, not the visible bottleneck.** Room queries run on `Dispatchers.IO`; baseline issued one `loadWorkspace` and one `loadActivityPage` per committed window (28 each in the 10 s 2x demo; no queries while paused). Baseline timing around the repository calls averaged 40.3 ms workspace / 22.9 ms table (max 52 / 37 ms) on demo and 56.4 / 26.2 ms (max 77 / 42 ms) on stress. The combined playback query now runs both concurrently and averaged 17.4 / 6.7 ms (max 23 / 16 ms) on demo and 36.6 / 6.7 ms (max 42 / 14 ms) on stress. Query frequency remains exactly one pair per committed window, not per animation frame. Map scenes are built on `Dispatchers.Default`, network layout uses cached positions (new regression test confirms cache reuse without layout), and analytics/filtering remain pure Kotlin on the existing repository dispatcher.
- **Map and network stability fixes.** `MapLibreMapHost` previously refit bounds on every new scene while `followScope` was true, resetting camera position during playback; it now skips automatic scene refits while the playback panel is open while explicit Fit still increments `fitRequest`. `NetworkViewModel.updateGraph` now emits one state update for cached windows and reuses cached node positions without starting layout; its new unit test covers a window graph subset.
- **Cold-start versus warm-up note.** Each baseline log included one warm-up zero line; tables below use the per-second ranges and total window steps, not an extrapolated steady-state claim.

### State boundaries and changed files

- `feature/workspace/WorkspaceUiState.kt`: added `DatasetUiState`, `AnalyticsUiState`, `WorkspaceContentState` (dataset/init/filter/analytics projection), and `TableContentState`; retained `WorkspaceUiState` as a compatibility snapshot for existing callers.
- `feature/workspace/WorkspaceViewModel.kt`: split observation flows (`datasetState`, `filterState`, `analyticsState`, `tableState`, `playbackState`, `workspaceState`). Playback windows run workspace and page loads concurrently in a cancellation-aware coroutine, increment request IDs, and commit filter, analytics, table page/options and projection in one state transition only after both succeed. Latest-result-wins guards reject stale commits. Playback commits no longer set loading flags or emit intermediate loading rows; interactive filter/table loading semantics stay unchanged. `state` remains a computed compatibility view.
- `feature/playback/PlaybackModels.kt` and `feature/filters/FilterToolbar.kt`: replaced the value-only playback composition local with a stable `PlaybackBinding` carrying the playback `StateFlow` and remembered actions. The toolbar header observes only `PlaybackHeaderState` (open and analysis range) with `distinctUntilChanged`; a narrow `PlaybackPanelHost` collects the full playback state.
- `feature/playback/PlaybackPanel.kt`: separated frame-cadence visual progress into `PlaybackProgressState`, updated by a finite `withFrameNanos` loop only while playing and stopped at the next window boundary. The Material3 Slider remains the semantic/touch control, while the track, completed segment, circular thumb and focus ring are drawn in a Canvas draw-phase lambda reading progress only while drawing. Per-frame progress writes do not recompose the panel; the discrete position is used for semantics, labels and commit boundaries. Dragging uses local drag state and pauses/seeks through `onSeek`.
- `feature/navigation/GeoOpsApp.kt`: removed root collection of workspace state and the whole-screen playback wrapper. Each destination collects only its flow slice; `FilterSheetHost` and `ComparisonSheetHost` collect only while open; Settings observes only dataset state.
- `feature/dashboard/DashboardScreen.kt`, `feature/map/MapRoute.kt`/`MapScreen.kt`/`MapLibreMapHost.kt`/`MapViewModel.kt`, `feature/network/NetworkRoute.kt`/`NetworkScreen.kt`/`NetworkViewModel.kt`, `feature/data/DataScreen.kt`: consume granular state; Map preserves camera during playback and avoids loading-state toggles after first scene; Network collapses cached updates; Data observes dataset/filter/table only and no longer recomposes on workspace analytics updates.
- Tests: `WorkspaceViewModelTest.kt` adds atomic playback commit/no-loading-flicker, one-emission-per-window/control-separation and rapid-speed-rescheduling tests; `NetworkViewModelTest.kt` adds cached-position/no-layout test. No dependencies, Room schema, manifest permissions, shared contracts, desktop source or data fixtures changed.

### Frame timing results (10 s continuous playback, `dumpsys gfxinfo`)

Percentiles are the emulator's reported frame durations; frame counts include continuously animated frames. Baseline had fewer rendered frames because it only invalidated on stepped state changes.

| Dataset / speed | Version | Samples | Frames | Janky frames (%) | p50 / p90 / p95 / p99 ms | Slow UI / draw | Missed deadline |
| --- | --- | ---: | ---: | ---: | --- | ---: | ---: |
| Demo 0.5x | before | 2 | 91-116 | 10-11 (9.48-10.99%) | 17 / 32 / 34 / 48 | 9-10 / 4-6 | 10-11 |
| Demo 0.5x | after | 2 | 625-648 | 1-2 (0.16-0.31%) | 19-20 / 22-23 / 23-24 / 28-31 | 0-1 / 1 | 1-2 |
| Demo 1x | before | 2 | 106-129 | 18-21 (16.28-16.98%) | 17 / 32 / 32-34 / 34-36 | 16-17 / 10-13 | 18-21 |
| Demo 1x | after | 2 | 624-648 | 2 (0.31-0.32%) | 17-19 / 20-23 / 21-25 / 28-32 | 0-1 / 1-2 | 2 |
| Demo 2x | before | 3 | 132-194 | 33-45 (21.02-29.55%) | 17 / 32-42 / 32-48 / 34-48 | 26-41 / 18-25 | 33-45 |
| Demo 2x | after | 3 | 621-647 | 2-4 (0.31-0.64%) | 17-18 / 20-22 / 21-25 / 26-32 | 1 / 2-4 | 2-4 |
| Stress 0.5x | before | 1 | 113 | 12 (10.62%) | 17 / 38 / 46 / 48 | 9 / 7 | 12 |
| Stress 0.5x | after | 1 | 630 | 2 (0.32%) | 20 / 22 / 25 / 30 | 1 / 1 | 2 |
| Stress 1x | before | 1 | 138 | 19 (13.77%) | 17 / 32 / 34 / 42 | 17 / 7 | 19 |
| Stress 1x | after | 1 | 631 | 2 (0.32%) | 19 / 23 / 25 / 30 | 0 / 2 | 2 |
| Stress 2x | before | 3 | 186-202 | 45-47 (22.77-25.00%) | 17-21 / 32 / 32-34 / 34-44 | 41-45 / 19-22 | 45-47 |
| Stress 2x | after | 3 | 625-648 | 4-5 (0.62-0.80%) | 17 / 19 / 20-21 / 24-25 | 0-1 / 2-3 | 4-5 |

### Recomposition and query evidence (2x, 10 s)

| Counter | Baseline demo | Refined demo | Baseline stress | Refined stress |
| --- | --- | --- | --- | --- |
| `GeoOpsApp` / `DashboardScreen` / `DashboardContent` per second | 1-9 (mean 6.2/s; 75 total) | 0 (root); dashboard 0-3 (mean 2.5/s; 28 total, one per window) | 1-9 (mean 7.1/s; 85 total) | 0 (root); dashboard 0-3 (mean 2.5/s; 28 total) |
| `FilterToolbar` per second | 1-3 (mean 2.6/s; 31 total) | 0-3 (mean 2.5/s; 28 total) | 1-3 (mean 2.6/s; 31 total) | 0-3 (mean 2.5/s; 28 total) |
| `PlaybackPanel` / new `PlaybackSlider` per second | 1-6 (mean 4.9/s; 59 total) | 1-3 (mean 2.7/s; 30 total) | 1-6 (mean 4.9/s; 59 total) | 1-3 (mean 2.7/s; 30 total) |
| Chart/KPI scopes per second | 0-3 (28 total, one per window) | 0-3 (28 total, one per window) | 0-3 (29 total) | 0-3 (28 total) |
| `applyPlaybackWindow` calls | 28 | 28 | 29 | 28 |
| `loadWorkspace` calls / average latency (max) | 28 / 40.3 ms (52 ms) | 28 / 17.4 ms (23 ms) | 29 / 56.4 ms (77 ms) | 28 / 36.6 ms (42 ms) |
| `loadActivityPage` calls / average latency (max) | 28 / 22.9 ms (37 ms) | 28 / 6.7 ms (16 ms) | 29 / 26.2 ms (42 ms) | 28 / 6.7 ms (14 ms) |

Play/Pause/Speed/Reset/Close remain outside the analytics and table flows: the new control-separation unit test confirms they emit no analytics/table state and issue no queries; the persisted query frequency is exactly one workspace/table pair per committed temporal window. No frame-level query or analytics work was introduced. Animation progress is draw-phase only: the refined recordings show the thumb moving between commits (for example 0.2 s crop changes of 144-164 pixels at 1.4 s and 1.8 s where the baseline crop was unchanged).

**Memory and growth.** Stress `dumpsys meminfo` TOTAL PSS ranged 146,243-151,144 KiB before and 146,998-153,412 KiB after (similar band, no monotonic growth across three samples). On the final demo build, PSS was 167,517 KiB after fresh launch and 143,080 KiB after five repeated open/play/pause/close sessions, with no `FATAL EXCEPTION` or ANR; no retained per-session scheduler/coroutine growth was observed. Allocator-level allocation traces were not collected; PSS is process-level only.

**Regression and interaction checks.** `./gradlew :app:lintDebug :app:testDebugUnitTest :app:assembleDebug :app:connectedDebugAndroidTest` passed with 46 JVM tests and 22 instrumented tests, 0 lint errors and 29 version advisories. Manual checks on the final debug APK: all three speeds played continuously; Play/Pause/Reset/Close worked; slider drag from 300 to 900 px sought to 76/87 and paused; seeking to 87/87 showed Play and restarting returned to 1/87; rapid 2x to 0.5x to 1x speed changes followed by Pause left no stale timer; playback continued on the Map top-level destination and paused on backgrounding, resuming at the same progress; five repeated playback sessions completed without crashes; light, dark and font-scale 2.0 captures were inspected. Existing instrumentation suites, shared checks and desktop tests remained green (`node` dataset/token checks, 5 contract tests, 36-row CSV round-trip, desktop typecheck and 29 Vitest tests). No shared contract or desktop source changed.

**Visual gate and recordings.** Anti-Slop 4.1.1 `during` mode and `antislop-pixel` screenshot mode were loaded and applied. Pixel doctor reported the seven optional helper tools missing (Pillow, NumPy, SciPy, Python Playwright/Chromium, ffmpeg, ffprobe); nothing was installed and no clone score is claimed. Actual emulator screenshots and 4x ImageMagick crops confirmed the 14 dp thumb, 4 dp track, 48 dp touch area, light/dark contrast (secondary text 10.37:1 light, 10.02:1 dark), monochrome grayscale frames and the stacked 2.0 font layout. Before/after recordings are indexed in [playback-refinement/README.md](playback-refinement/README.md).

**Limitations.** All frame and recomposition data are from the host-GPU API 36 emulator (60 Hz) with a debug build; physical Android devices, SwiftShader software rendering in this pass, Windows/Linux native hosts, per-process CPU/GPU and allocator-level traces were not measured here. The earlier Phase 07 SwiftShader failures remain as recorded above and are not claimed fixed. Temporary instrumentation copies and the `.benchmark` package build were outside the repository; the production APK has no debug counters. The Phase 08 release artifacts already present in `release/phase-08/` were produced before this refinement and were not rebuilt here; Phase 08 work stops at the boundary of this refinement.
