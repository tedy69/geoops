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
