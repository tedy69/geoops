# GeoOps progress

## Current checkpoint · Phase 08 local release

Started on clean `main` at `d36c714` (tree `4ad606b2d9253d57df02be261167753592bfa7c9`, 33 commits). The original history and `backup/pre-atomic-history-5eb0689` were preserved. The [release manifest](RELEASE.md) lists artifact checksums, exact commands, test results and remaining acceptance gates; [review and demo notes](REVIEW.md) record the candidate walkthrough, deadline rules and recording plan.

| Requirement | Phase 08 result |
| --- | --- |
| P0-01, P0-06, P0-13, P1-02, P1-04 | Clean-checkout arm64 macOS and API 36 emulator builds launched. **137 tests passed** (5 shared, 29 Vitest, 24 Playwright, 15 Rust, 42 JVM, 22 instrumentation); 1 Rust benchmark ignored by default. The desktop regression failed on the baseline and passed after the fix. Escape from focused playback restored the native demo to 2,000 activities and returned focus to Timeline. |
| P0-19 | Reviewed `docs/EXPLORATION.md` against the brief. Its three personas, eight stories, four flows, wireframes and platform allocation match the deliverable. |
| P0-20 | Root README and platform guides describe both builds, architecture, data, decisions and evidence. Local clean-checkout checks passed. Hosting and reviewer access remain pending authorization. |
| P0-21 | APK, macOS package and the verified 64-second Android chapter are in `release/phase-08/`, with metadata, checksums and native launch evidence. The finished demo still requires native desktop footage; macOS Screen Recording access was unavailable. |
| P0-22 | Candidate review notes and invitation deadline rules are documented. Receipt date and external submission remain pending; no email or upload was sent. |
| P1-05 | GitHub Actions defines shared validation, Android lint/JVM tests/APK, macOS/Rust builds and Windows NSIS packaging. `actionlint` and local equivalents passed on available platforms. A hosted run and its artifacts still need an authorized remote. |

The [visual gate](screenshots/phase-08/README.md) records matched light/dark screenshots, contrast and scoped keyboard results, replacing a duplicated Phase 07 comparison. Applied upstream Anti-Slop 4.1.1 core and relevant supplements in `during` mode, including Pixel screenshot mode, and ECC deployment, technical writing, accessibility, verification and commit review. Ruflo MCP tools were not exposed. Existing limits on platform coverage, assistive technology and measured performance remain in the manifest. Stop at Phase 08.

## Phase 07 P0 and P1 completion

Completed Phase 07 for the available macOS arm64 and Android API 36 emulator environments, including all actionable P1 value-add items: P1-01 light/dark appearance, P1-02 bounded timeline playback, P1-03 period/region comparison, P1-04 tests and P1-06 performance evidence. P1-05 CI remains deferred to Phase 08; no Phase 08 work was started. Audited all 22 P0 requirements against the original technical test. See the [traceability matrix and visual gate](testing/PHASE_07.md), [P0 native and browser captures](screenshots/phase-07/README.md), [P1 captures](screenshots/phase-07/p1/README.md), [timeline refinement before/after captures](screenshots/phase-07/timeline-refinement/README.md), and [performance measurements and limitations](performance/PHASE_07.md). Physical Android, Windows and Linux were not verified.

- **Desktop:** native CSV and GeoJSON selection, previews and application passed. Cancel and an invalid input preserved the active dataset. Native save dialogs produced a 36-row CSV and a nonblank 834×180 chart PNG. Both target desktop viewports rendered the combined workbench; fullscreen restore, toolbar placement and node search were exercised in the native app and Chrome (stand-in IPC). WKWebView WebGL reports Apple GPU; final interaction sample was 58.8 rAF callbacks/s, p95 gap 18 ms, WKWebView content process 18% CPU / 255,904 KiB RSS. Corrected a WKWebView density-legend dither. P1 adds persisted System/Light/Dark appearance with semantic tokens and fixed light map data surfaces; Chart/Sigma re-read semantic colors and native WKWebView rendered persisted dark. Comparison dialog supports independent Periods/Regions selections through read-only `compare_workspaces` with zero-baseline handling, shared-scale chart and explicit empty sides. Timeline strip steps bounded 7-day WIB windows with Play/Pause/Reset/scrub/speed, cancels scheduled work on pause/close/leave, and restores the prior scope.
- **Android:** Room and Rust agree on the Jakarta boundary fixture and the stress scope. Offline first launch, persisted relaunch, all Nearby permission/fix/empty cases, cluster expansion, and detail navigation passed. Nearby now resolves the asset province cross-province; the Map activity sheet resolves the province name. UI Automator audit across 13 screens/states found zero clickable targets below 48dp and effective labels on every actionable node. TalkBack 16.0.0.738667889 was bound with touch exploration; focus ring, traversal, double-tap Filters activation, speech controller audio output and zero app crash/ANR were verified; exact spoken utterances were not transcribed. P1 adds persisted System/Light/Dark appearance in Settings; dynamic semantic `GeoLight`/`GeoOpsTheme` now also provides semantic `LocalContentColor` so default text/KPI/chart/table/network values stay legible in dark mode (regression-guarded by `ThemeContentColorTest`). Comparison sheet supports Periods/Regions with shared-scale monochrome Canvas chart; inline timeline panel steps bounded 7-day windows, pauses on lifecycle/navigation, cancels on external filter/close and restores scope. Compact 1.3 font timeline progress clipping was fixed and recaptured.
- **Performance:** 12,000 activities / 1,200 assets (1,284 displayed nodes / 2,399 edges) remain separate from the demo. Query/search/sort/page times are under 300 ms (Rust, WKWebView IPC, Room). Node detail improved from 209.75 ms to 3.07 ms (68×; follow-up 2.64 ms). Graph pan improved on SwiftShader from 22.7–23.1 to 23.8–24.4 fps by removing pan-time recomposition, caching edge geometry across translation, and using butt edge caps; rejected node/Path and native drawLines variants were slower and reverted. On the same AVD with Apple M4 host-GPU backend (`-gpu host`), final values are Map **59.9–60.0 fps**, Network **57.0 fps** (target ≥30), Records **59.5–60.0 fps**. SwiftShader remains **FAIL** for interaction targets (Map 45.6–46.7, Network 23.8–24.4, Records 42.2–45.3 fps), recorded as a software-rendering backend limitation; physical-device performance is not verified. P1 measured Rust release timeline **0.721–0.870 ms** and comparison pair **0.694–0.722 ms**, native WKWebView IPC timeline **median 3 ms** and comparison **median 1 ms**, Android Room 7-day timeline **18.22–21.48 ms** (median 19.60) and pure comparison **median 0.199 ms**, desktop theme-switch rAF **15 ms** final run (22–24 ms earlier), Android Compose theme click-to-idle **100–103 ms**; full boundaries and limitations are in the [performance evidence](performance/PHASE_07.md).

### Phase 07 final timeline pixel polish (2026-12-19)

**Scope:** P0-06, P0-10, P0-13, P0-17–18 and P1-01–02, P1-04. The same seven-day WIB playback, scope restoration, shared query paths and widget geometry still apply. The synthetic demo is the input for [matched before/after captures and interaction states](screenshots/phase-07/timeline-polish/README.md).

**Changes and visual decisions**

- Android `PlaybackPanel.kt` uses one measured Compose layout so Play/Pause, Reset and Speed fit on one line when their intrinsic widths allow it. On narrow or large-font layouts the primary action expands beside the trailing Reset, and three equally wide speed options fill their own row. `GeoComponents.kt` reserves room for both Play and Pause labels so changing state does not move the controls. The speed selector uses an underlined semantic selection with a separate focus outline. The panel retains 48dp targets; reducing padding and moving the slider ink closer to its endpoints brought the standard panel from **612 to 518 px (233 to 197dp, 15.4% shorter)**. The 200% text capture retains the single-column KPI layout.
- Android `PlaybackDates.kt` uses locale-specific intervals and endpoints over the existing Jakarta calendar dates. `FilterToolbar.kt` keeps the original analysis span in the toolbar rather than repeating the moving playback window, and counts only the analysis filters. The single-window notice does not repeat its dates as slider endpoints.
- Desktop `app.css` aligns actions, the current dates, slider center, progress and speed on the same optical line. The normal panel measures **92 to 90 CSS px**; thin rules replace the filled frame. Styled enabled filter boundaries and quieter, legible disabled surfaces distinguish editable scope from the playback lock, including the native WKWebView date text and full region control. The workspace grid and widget layout rules are unchanged.

**Applied skills and scoped delivery gate.** Verified and loaded upstream Anti-Slop 4.1.1 in `during` mode. Pixel screenshot mode drove a native baseline, direct image inspection, a second pass for Android date consistency and desktop disabled-control contrast, then matched native/emulator captures and 4× control crops. Pixel doctor reported the seven optional-for-screenshot-mode checks unavailable (Pillow, NumPy, SciPy, Python Playwright and its Chromium, ffmpeg and ffprobe); no tools were installed and no automated reference-clone score is claimed. UI/Layoutmobile drove the lighter frame and measured rows; Human checked contrast, focus and touch bounds; Copywriting/Code kept existing short action labels and avoided explanatory UI or redundant comments. ECC Design System and Make Interfaces Feel Better guided token reuse, selected markers and optical alignment; Frontend Engineering and Coding Standards kept presentation separate from playback state and retained native controls; Verification Loop and Conventional Commit Review guided build, runtime and scoped diff checks. Ruflo MCP was unavailable in this session.

**Verification**

| Check | Result |
| --- | --- |
| Android `./gradlew :app:lintDebug :app:testDebugUnitTest :app:assembleDebug :app:connectedDebugAndroidTest` (JDK 17, API 36) | **42 JVM and 22 instrumentation passed**. `PlaybackUiTest.kt` verifies distinct analysis/window ranges, labels, selection and 48dp bounds; the measured-layout case verifies one-row fit, stable Play/Pause, trailing Reset and equal two-row speed widths. Final `:app:lintDebug :app:assembleDebug` passed with 0 lint errors and 29 warnings after removing an unused string. |
| Desktop `pnpm typecheck`, `pnpm lint`, `pnpm test`, `pnpm test:integration` and `pnpm tauri build --bundles app -- --locked` | **29 Vitest and 23 Playwright passed**; macOS release bundle built. On final CSS, an additional **7 timeline/workbench Playwright** checks passed. The 480×420 test scrolls the full panel into view and operates speed. Browser integration uses stand-in IPC. |
| Native controls | API 36 and packaged WKWebView: open, all three speeds, Play/Pause, Reset, seek to the penultimate window, automatic stop at 87 / 87, restart from the first window and close back to 2,000 activities. KPI and trend change with the window; native desktop map, network and records also follow the new result. Android keyboard focus and Compose radio semantics were checked. macOS key events exercised ArrowRight, Tab, Shift+Tab/Reset tooltip and End/Left. Escape restored maximized widgets in Phase 07; timeline Escape dismissal and focus restoration were added in Phase 08. |
| Rust and shared resources | `cargo fmt --check`, `cargo clippy --locked --all-targets -- -D warnings`, `cargo test --locked` (15 pass, one timing test ignored); dataset/token `--check`, dataset validation, 5 contract tests, CSV round-trip and `git diff --check` passed. |
| Visual/accessibility | Light/dark, 1.0/1.3/2.0 Android fonts, narrow Android, macOS 480×420, 1024×768, 1440×900 and fullscreen inspected. Speed text contrast is ≥10.37:1; disabled filters ≥4.95:1; slider remainder ≥4.43:1 against panel (non-text). All checked screenshots were grayscale; the gallery now has 28 captures after removing a duplicate in Phase 08. No clipped timeline controls were observed after scrolling at the native minimum. |

**Performance spot checks.** On the host-GPU API 36 emulator, three four-second 2× demo play/pause runs per version (`adb shell dumpsys gfxinfo com.geoops.app`) produced 75–78 → 72–78 frames, 14.67–15.38% → 13.70–14.10% janky frames, and p95 32–36 → 32–34 ms. On dark macOS WKWebView at 1268×868 CSS viewport, one four-second 2× demo sample per version was **58.5 → 57.5 rAF callbacks/s**, p95 gap **26 → 25 ms**. These short desktop samples did not isolate other host activity; callback cadence does not measure compositor-presented FPS. No meaningful regression was apparent in the sampled runs, and production query and renderer paths are unchanged.

**Remaining limits.** No physical Android device, Windows/Linux target, full TalkBack/VoiceOver speech walkthrough, or compositor frame measurement was available. Phase 08 has not started.

### Phase 07 timeline playback UI/UX refinement (2026-12-19)

Completed the targeted cross-platform timeline refinement within Phase 07 before Phase 08. No functionality, domain rules, data contracts, Room schema, dependencies or desktop Rust commands changed.

**Applied skills and workflow.** Upstream Anti-Slop 4.1.1 `during` mode (session override) with core, UI, Human, Layoutmobile, Copywriting, Code and Pixel visual-audit guidance. Anti-Slop `pixel` helper doctor reported missing optional Python/ffmpeg tooling (Pillow, NumPy, SciPy, Playwright, ffmpeg); nothing was installed without approval, so screenshot-mode visual/pixel inspection used actual captures plus ImageMagick crops and 4× zooms. Installed ECC skills read and applied: `design-system`, `frontend-design-direction`, `make-interfaces-feel-better`, `click-path-audit`, `coding-standards`, `frontend-patterns`, `verification-loop`, `benchmark-methodology`; exact `refactoring-workflow` is not installed, so coding-standards, make-interfaces-feel-better and verification-loop covered that role. `frontend-design-direction` rendered finish evidence was recorded locally and passed `check-evidence.js` against Android 411×914, Android 360×640, desktop 1440×900 and desktop 1024×768 captures. `benchmark-methodology` is competitor scoring rather than renderer benchmarking, so its evidence/no-composite discipline was applied while using the project's existing benchmark harness for performance. Ruflo MCP tools were unavailable.

**Identified baseline visual issues.**
- Android panel consumed five stacked rows with large vertical gaps; Play and Reset used identical outlined weight, speed was three separate outlined chips, progress said `Window 1 of 87`, and the header repeated the date range already shown above and again in progress/state copy.
- Android Material 3 expressive default slider thumb rendered as a narrow vertical handle with a thick track, without a clear circular thumb or clearly separated completed/remaining segments; domain endpoints were absent.
- KPI cards used an unexplained primary subtle surface on Activities while the other three cards used panel surfaces; desktop also added a decorative 48px rule above the primary card.
- Desktop timeline was a single cramped wrapping line mixing heading, duplicate window/date copy, controls, a speed dropdown, slider and verbose `Window x of y · ISO dates`; there was no primary/ghost action hierarchy, no segmented speed control and the thumb was oversized at 20px.
- Desktop header close action was not at the trailing edge; Android Reset was a wide outlined button instead of a quiet secondary action.

**Design decisions and rationale.**
- Header: `Timeline playback` primary heading plus secondary `7-day window (WIB)` metadata; close action at the trailing edge on both platforms. The active playback window date range remains explicit in the timeline section so it stays distinct from the disabled global filter range.
- Temporal information: active window range plus compact `1 / 87` tabular progress; domain endpoints (`1 Jul 2025`, `1 Oct 2025`) sit beneath the slider to show the actual available timeline domain. Desktop uses concise shared date formatting (`1 Jul – 7 Jul 2025` / `1 Jul 2025`).
- Slider: Material3 `Slider` on Android with a custom 4dp track Canvas (48dp layout height for the touch target and semantics bounds), a 14dp visible circular thumb with a 2dp focus ring and distinct completed (`icon.primary`) / remaining (`border.control`) segments. Desktop uses a native range input layered over a 4dp track/fill with a 12px circular thumb and explicit `:focus-visible` outline.
- Actions: filled primary Play/Pause with icon and concise label; ghost icon-only Reset with accessible label and desktop tooltip; compact segmented `0.5×` / `1×` / `2×` speed with `surface.selected` and `border.selected` marker so it never competes with primary Play/Pause. Selected and unchecked states remain native radio/button semantics.
- KPI consistency: all Android and desktop KPI cards now share `surface.panel`, one border, padding, typography and alignment; the decorative primary background/rule was removed. Existing analytics and synchronized filters/map/network/charts/records are untouched.

**Click-path audit (ECC).** Traced every playback touchpoint and timer path: Android `WorkspaceViewModel` open/play/pause/reset/seek/speed/close/apply/lifecycle pause and desktop `TimelineBar` toggle/reset/seek/speed/close effects. No sequential undo or conflicting shared-state reset was found: speed changes reschedule the timer, seek/reset cancel scheduled work, leave/navigation pauses, close restores the captured base filter, and comparison filters stay disabled during playback. Automated tests cover pause call quiescence, seek/reset/close restore, speed change, completion/restart and synchronized filter/KPI updates.

**Changed files.**
- Android: `feature/playback/PlaybackPanel.kt`, `domain/model/TimelineModels.kt` (display labels `0.5×`/`1×`/`2×`), `res/values/strings.xml`, `feature/dashboard/DashboardScreen.kt`, `androidTest/.../PlaybackUiTest.kt`, `test/.../WorkspaceViewModelTest.kt`.
- Desktop: `features/timeline/TimelineBar.tsx`, `timelineModel.ts`, `timelineModel.test.ts`, `features/dashboard/KpiStrip.tsx`, `pages/workspace/WorkspaceBody.tsx`, `styles/app.css`, `tests/timeline.spec.ts`.
- Docs/evidence: `DESIGN.md`, `docs/ARCHITECTURE.md`, `docs/performance/PHASE_07.md`, `docs/testing/PHASE_07.md`, `docs/screenshots/phase-07/README.md`, `p1/README.md`, new `docs/screenshots/phase-07/timeline-refinement/` (29 before/after captures + index), and this tracker.

**Verification and screenshots.**
- Android: `./gradlew :app:lintDebug :app:testDebugUnitTest :app:assembleDebug :app:connectedDebugAndroidTest` passed on JDK 17/API 36 `Ech0_QR_v2_API36`: **42 JVM** and **21 instrumentation** tests passed, lint 0 errors (29 version/tool warnings), final APK 72,033,792 bytes. `PlaybackUiTest` asserts primary/ghost labels, 48dp targets for Play/Pause, Reset, close, slider and each speed segment, selected semantics and domain endpoints; `WorkspaceViewModelTest` covers pause quiescence, speed, seek, completion/restart and close restore. UI Automator timeline audit found all clickable targets ≥48dp, slider 48dp, speed radio checked state and content descriptions; TalkBack semantics retained.
- Desktop: `pnpm typecheck`, `pnpm lint`, `pnpm test` (**29 Vitest**), `pnpm test:integration` (**23 Playwright**) passed; Playwright timeline checks cover play/pause/scrub/reset/speed selection, endpoint labels, completion/restart, close restore, keyboard Tab order and visible focus rings on slider/speed, and responsive no-overflow at 1024×768/480×820.
- Rust: `cargo fmt --check`, `cargo clippy --locked --all-targets -- -D warnings`, `cargo test --locked` passed (15 passed, 1 timing test ignored); Rust source unchanged.
- Shared checks: dataset/token drift, dataset validation, 5 contract tests, CSV round-trip and `git diff --check` passed.
- Actual captures: [timeline-refinement/README.md](screenshots/phase-07/timeline-refinement/README.md) indexes 9 baseline and 20 refined images (Android light/dark/compact/playing/scrubbed/font 2.0, desktop light/dark/1440/1024/scrubbed, native WKWebView light/dark/playing/reset). All 29 pass the `R = G = B` monochrome scan; P1 index captures were refreshed for final UI. Contrast checker: secondary on subtle light 9.26:1, dark 8.30:1; selected speed text 14.88:1 light / 10.37:1 dark; track non-text 4.24:1 light / 3.67:1 dark.
- Actual native WKWebView click-through: light/dark dashboard, Timeline open, 2× speed selection, Play → progress/date/KPI updates and Pause, Reset → return to 1/87; real Rust IPC preserved.

**Performance results.** Android demo (`2,000` activities, API 36 host-GPU emulator `-gpu host`, debug build) `gfxinfo` across 3 samples of four 500ms slider swipes plus 2× playback: 226–229 frames, 3.98–5.70% janky frames, p50 17ms, p90 19–20ms, p95 21–32ms, p99 32–34ms. Desktop Chrome integration (1440×900, Tauri IPC stand-in) 2s rAF sample during 2× playback: 59.0 fps, 120 frames, p95 gap 16.8ms, progress 7/87. Existing benchmark boundaries were rechecked cleanly on the existing harness (no data pipeline or Room/Rust code changed): Rust release 7-day timeline **0.723–0.760 ms** (median 0.738) and comparison pair **0.697–0.709 ms** (median 0.704); Android Room 7-day timeline median **19.67 ms** [18.18–20.90] and pure `ComparisonEngine.compare` median **0.185 ms** [0.183–0.800]. Native WKWebView functional interactions were verified visually but native rAF/compositor frame pacing and physical-device performance were not measured.

**Remaining limitations.** Anti-Slop pixel helper dependencies were unavailable and not installed; visual audit used actual screenshots and pixel crops. Physical Android, Windows/Linux, per-process desktop GPU %, compositor-presented FPS and native timeline frame-cadence numbers remain unverified; Android `gfxinfo` above is emulator demo data, while the existing 12,000-activity benchmark results remain in the performance record. Phase 08 has not started.

### Phase 07 completion gate

| Requirement / area | Status | Evidence or boundary |
| --- | --- | --- |
| P0-01–P0-19 feasible mandatory requirements | **PASS** | Full 22-row matrix; native macOS and API 36 emulator runtime/tests/screenshots; cross-platform fixture and benchmark parity. |
| P0-20–P0-22 project/submission | **DEFERRED** | Assigned to Phase 08/submission by playbook: hosting/clean checkout, demo video/final packaging, review/submission. No external action performed. |
| Performance optimization/targets | **PASS (Apple M4 host-GPU emulator) / FAIL (SwiftShader backend)** | Accelerated API 36 emulator meets all three interaction targets and <300 ms query targets. Software emulator remains below FPS targets (backend-bound); physical device **NOT VERIFIED**. |
| Desktop rendering/GPU | **PASS (renderer + frame pacing/CPU/RSS) / BLOCKED (per-process GPU %)** | WebGL renderer Apple GPU; rAF 58.8–60/s; CPU/RSS spot samples. `powermetrics` needs superuser; ioreg is system-wide. Presented compositor FPS **NOT VERIFIED**. |
| Accessibility and visual audit | **PASS with documented limits** | 48dp/semantics audit, TalkBack service bound and activation smoke, 108 non-TalkBack screenshots (51 P0 + 28 P1 + 29 timeline-refinement before/after) pass R=G=B pixel scan; 3 TalkBack captures contain green OS focus overlay. Dark content color, compact playback layout and refined timeline controls inspected. Exact utterance transcription and VoiceOver walkthrough **NOT VERIFIED**. |
| P1-01 theme switch | **PASS** | Persisted System/Light/Dark on desktop and Android; semantic dark tokens, fixed light map data surfaces, dark charts/Sigma/table/network/sheets and inspected standard/dark/compact captures; `ThemeContentColorTest` guards Android default content color. |
| P1-02 timeline playback | **PASS** | Bounded 7-day WIB windows over active date range; Play/Pause/Reset/seek/speeds; global filter sync, cancellation on pause/close/leave/apply, scope restore. Desktop unit/Playwright/native WKWebView + Android unit/Compose/emulator evidence. |
| P1-03 comparison | **PASS** | Periods/Regions modes with independent cohorts, KPI absolute/percentage changes with zero-baseline handling, explicit empty sides, shared-scale monochrome chart; read-only Rust command + Android repository reuse. Desktop/Android unit, UI/integration, native IPC and screenshots. |
| P1-04 testing / P1-06 performance | **PASS** | Shared, Rust, frontend, Android suites and measured P0/P1 performance evidence including timeline comparison and theme timing. |
| P1-05 CI | **DEFERRED to Phase 08** | Not added in Phase 07 by project ownership. |

### Phase 07 verification

| Directory | Command and result |
| --- | --- |
| Repository root | `node scripts/generate-datasets.mjs --check` (6 data/sample outputs), `node scripts/generate-tokens.mjs --check` (4 outputs), `node scripts/validate-datasets.mjs`, `node --test scripts/contracts.test.mjs` (5 passed), `python3 scripts/validate-csv-sample.py` (all 36 rows), `git diff --check` passed. |
| `desktop/` | `pnpm typecheck`, `pnpm lint`, `pnpm test` (29 Vitest passed), `pnpm test:integration` (23 Playwright passed, including refinement timeline/reflow checks, theme/comparison and hardened node-search), and `pnpm build` passed. Final `pnpm tauri build --bundles app -- --locked` built the macOS app (13.83 MiB reported). Vite emitted existing dependency directive/annotation and chunk-size warnings. |
| `desktop/src-tauri/` | `cargo fmt --check`, `cargo clippy --locked --all-targets -- -D warnings`, `cargo test --locked` (15 passed; one explicit timing test ignored), `cargo test --locked --release benchmark_workspace_and_serialization -- --ignored --nocapture` passed (workspace/scoped, serialization, table search/sort/page, node detail, P1 7-day timeline and comparison pair; refinement recheck `timeline 0.723–0.760 ms`, `comparison 0.697–0.709 ms`). |
| `mobile/` | `./gradlew :app:lintDebug :app:testDebugUnitTest :app:assembleDebug :app:connectedDebugAndroidTest` on JDK 17/API 36 `Ech0_QR_v2_API36`: 42 JVM and 21 instrumentation tests passed; lint passed with version advisories only; final debug APK 72,033,792 bytes (68.70 MiB), demo-only. Clean benchmark recheck: Room timeline median 19.67 ms [18.18–20.90], comparison median 0.185 ms [0.183–0.800]. |

### Phase 07 root causes, changes and evidence

- **Desktop changed files (P0):** `desktop/src-tauri/src/tests.rs` added repeatable stress timings for workspace, serialization, paged/search/sorted tables and node details; `desktop/src/styles/app.css` forced the density legend swatch to grayscale after native WKWebView dither. P1 adds semantic theme source/store/controls (`src/shared/theme/`, `src/stores/theme.ts`, `AppHeader.tsx`, chart/Sigma/map color updates, `tokens.css`/`app.css`), comparison (`src/features/comparison/`, Rust `compare_workspaces`, contract/service/store wiring), timeline (`src/features/timeline/`, `ScopeBar.tsx`, `WorkspaceBody.tsx`), generated token inputs (`scripts/generate-tokens.mjs`, `shared/design-tokens/geoops.json`), and P1 tests/benchmark hooks.
- **Android root causes fixed (P0):** adjacency traversal replaces O(V·E) node detail; `GraphCanvas.kt` derives zoom accessibility state outside composition (`derivedStateOf`), stores radius scratch in `GraphRenderBuffers`, caches edge paths per model/selection/size/zoom and translates cached paths on pan, and uses butt edge caps. Native drawLines and node-batching experiments regressed SwiftShader and were reverted. Cross-province Nearby joined the asset region name; Map activity sheet resolves region name.
- **Android P1 changes and root causes fixed:** added `ThemeMode`/`GeoPaletteState`/`GeoLight` generated dynamic tokens, `SharedPreferencesThemeRepository`/`ThemeViewModel`/Settings radio appearance, `ComparisonModels`/`ComparisonEngine`/`ComparisonViewModel`/`ComparisonSheet`, `TimelineModels`/`PlaybackUiState`/`PlaybackPanel`/`WorkspaceViewModel` playback job and `FilterToolbar`/`GeoOpsApp` wiring. Fixed dark-mode default content color by providing semantic `LocalContentColor` in `GeoOpsTheme` (all uncolored text previously stayed black on black; added `ThemeContentColorTest`). Fixed compact font-scale timeline clipping by moving window progress to its own right-aligned line. `GeoLight` map data tokens remain fixed light while chrome follows theme. `RepositoryRoomTest.kt` adds P1 benchmark samples; `PlaybackUiTest.kt`, `ComparisonUiTest.kt`, `ThemePersistenceTest.kt`, `ThemeUiTest.kt`, `ThemeContentColorTest.kt`, `TimelineEngineTest.kt`, `ComparisonEngineTest.kt`, `ThemeModeTest.kt` are P1 coverage. No Room schema, manifest permissions, Gradle dependencies or single-module architecture changed.
- **Visual/accessibility:** P0 has 51 non-TalkBack final captures and 3 TalkBack captures; P1 adds 28 non-TalkBack captures in `docs/screenshots/phase-07/p1/` (desktop light/dark/comparison/timeline, native WKWebView dark/timeline/comparison, Android light/dark/data/map/network/settings/comparison/timeline/compact), refreshed after the timeline refinement where affected. The refinement adds 29 before/after captures in `docs/screenshots/phase-07/timeline-refinement/`. All 108 non-TalkBack PNGs pass the `R=G=B` pixel scan; TalkBack captures contain Android's green OS focus overlay. No decorative/accent/inert UI added. Playwright node-search capture helper was hardened to hide transitioned popup descendants so reduced-motion 0.01 ms visibility transitions cannot leak popup text into graph pixel assertions.
- **Documentation:** `docs/testing/PHASE_07.md` now includes P1 traceability; `docs/performance/PHASE_07.md` includes P1 measurements and boundaries; `docs/screenshots/phase-07/README.md` and `p1/README.md` index P0/P1 captures; updated `docs/ARCHITECTURE.md`, `docs/DESKTOP_IPC.md`, `README.md`, `desktop/README.md`, `mobile/README.md`, `DESIGN.md`, and this tracker. No Phase 08 packaging, CI, repository hosting, demo video, publication or submission was started. No dependency upgrades.

**Gate:** Phase 07 P0 and actionable P1 work (P1-01, P1-02, P1-03, P1-04, P1-06) is complete for available environments; P1-05 CI and P0-20–P0-22 remain for Phase 08. Phase 08 remains unauthorized. Remaining external limitations: physical Android device, Windows/Linux, per-process desktop GPU utilization, compositor presented FPS, exact TalkBack utterance transcription, VoiceOver walkthrough, Android CPU percentage, theme-switch frame-present timing, and full filter-to-paint/chart-raster/map-cluster latency.

## Phase 06 Android map, native graph, location and offline verification

Completed on 2026-12-18. This phase adds the interactive Android MapLibre Native map, native Compose Canvas network graph, foreground-only Nearby location workflow, Phase 06 tests and offline emulator verification while preserving the Phase 05 design system, Room schema, analytics parity, shared filters and single app module. No desktop, shared dataset/contract/token generation, backend or sync code changed. Phase 07 was not started. Anti-Slop 4.1.1 core, UI, Human, Copywriting, Layoutmobile and Code were applied in `during` mode. Ruflo MCP tools were unavailable.

### Completed implementation

- **MapLibre Native map.** Pinned `org.maplibre.gl:android-sdk:13.8.0` in `mobile/gradle/libs.versions.toml` and `app/build.gradle.kts`; updated `app/gradle.lockfile` with `./gradlew :app:dependencies --write-locks`. `GeoOpsApplication` initializes MapLibre once. `MapLibreMapHost` owns `MapView` creation and lifecycle forwarding, attaches map/camera listeners and programmatically updates sources/layers without recreating `MapView` on filter/layer changes. `MapViewModel` prepares the local style (`MapStyleBuilder`, monochrome `MapPalette` tokens, inline Natural Earth country/province GeoJSON, no remote URLs) and builds filtered scenes/region bins (`MapSceneBuilder`) on the default dispatcher. A programmatically configured clustered `GeoJsonSource` renders markers; a Compose Canvas overlay draws accurate cluster counts from `queryRenderedFeatures` after camera idle with duplicate-position dedupe and token-cancelled refresh. Markers, grayscale Density heatmap and Regions choropleth switch with legends and attribution; tap selection opens activity (→ detail) or region sheets; zoom/fit/follow-scope preserves user camera unless Fit is requested; loading/empty/error/retry states are handled. The map fits activity bounds with density-aware insets.
- **Network graph.** Pure Kotlin `domain/graph` provides deterministic facility-group `GraphLayout` (shared positions for edgeless graphs), `GraphSearch`, `GraphProjection` (asymmetric insets, zoom-around, focus, pan clamping, hit-testing), `GraphStyleRules`, and `GraphRenderModel`. `NetworkViewModel` computes/caches layout off-main, keeps positions across selection/filters, clears excluded selections and exposes node degree/centrality/component/neighbors. `GraphCanvas` renders monochrome circles (assets)/squares (facilities), degree size, weight/dash-width edges, selection/neighbor emphasis with dimmed context, collision-managed labels that try both sides and reserve control/legend insets, viewport culling and custom pan/pinch/tap gestures. “Find node” searches actual nodes; selecting shows a detail sheet with metrics, neighbors, Open asset/facility; dismissing the sheet keeps the highlight visible; tapping empty canvas or changing scope clears it. Zoom/fit controls, isolated-node layout and empty/error states are included.
- **Nearby location.** `AndroidLocationGateway` uses Android `LocationManager` with a single foreground request, 10-second timeout and API 30+ `getCurrentLocation` / API<30 single-update fallback; no background location. `NearbyViewModel` implements distinct Idle, PermissionDenied (retry vs settings), ServicesDisabled, Locating, Results, NoMatches, Unavailable and Error states with latest-job cancellation and filter re-ranking. `NearbyEngine`/`GeoMath` implement Haversine distance, validation and deterministic distance-then-ID ordering within 200 km. `NearbySheet` shows foreground rationale, permission/disabled/unavailable/no-match states and cancel, results with precision/approximate accuracy labels (`±5 m` vs `±2000 m`), sorted distances, asset detail navigation and Show on map; the map highlights the selected asset location with a ring and banner over local activity markers. Manifest declares coarse/fine location and removes `INTERNET`; MapLibre-merged network/wifi state permissions remain for MapLibre's connectivity receiver.
- **Data/domain supporting work.** Added `ActiveAssetRow`, Room DAO active-asset query, mapper and repository `loadActiveAssets(filter)`; `GeoJsonBounds` recursively traverses GeoJSON for local bounds; `Formatters` gained distance/accuracy/centrality and drops `.0` from whole-kilometre distances (`200 km`); shared `GeoSearchField` and `ViewportControls` serve Data/Network and Map/Network.
- **Fixes found during emulator QA.** Recursive GeoJSON bounds (fixed initial map fit); rendered-feature cluster queries + delayed/token refresh (fixed missing/duplicate cluster counts after zoom); activity/region/network sheet height scrolling; network label side fallback and asymmetric/inset-aware labels (fixed compact clipping and neighbor label collisions); selection-sheet dismissal preserving highlight; map Show-on-map ring/banner and zoom 14; semantics argument order in selected-network description; 2.0 font-scale cluster glyph cap and font-scale-adaptive graph bottom inset; `200.0 km` → `200 km`.

### Phase 06 tests and commands

From `mobile/` with `JAVA_HOME=/Library/Java/JavaVirtualMachines/temurin-17.jdk/Contents/Home` and `ANDROID_HOME=$HOME/Library/Android/sdk`:

- `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` → **BUILD SUCCESSFUL**.
  - Unit tests: **35 passed** — 4 `AnalyticsEngineTest`, 3 `DatasetRulesTest`, 5 `GeoMathTest`, 5 `GraphTest`, 4 `MapSceneBuilderTest`, 2 `MapViewModelTest`, 3 `NearbyViewModelTest`, 2 `NetworkViewModelTest`, 7 `WorkspaceViewModelTest`.
  - `:app:lintDebug`: **0 errors**, **22 warnings**, all version-update advisories (`2 AndroidGradlePluginVersion`, `11 GradleDependency`, `9 NewerVersionAvailable`); no code/resource/plural/copy warnings. Pinned versions remain intentional for API 36/AGP 8.13.2.
  - `:app:assembleDebug`: `mobile/app/build/outputs/apk/debug/app-debug.apk` (69 MiB; MapLibre native libraries included).
- `./gradlew :app:connectedDebugAndroidTest` on `Ech0_QR_v2_API36(AVD) - 16` → **BUILD SUCCESSFUL**, **11 tests passed** — 3 `RepositoryRoomTest` (seeding/idempotency/failure preservation and repository parity including `loadActiveAssets` + scoped filters), 3 `NavigationSmokeTest` (Home/Settings/Map layers Density+Regions/Nearby sheet/Network search+selection+semantics+Open asset/Data search/detail linked rows; filter apply+reset; Data sorting/pagination), and 5 `NearbySheetTest` (idle prompt/action, permission denied recovery actions, approximate results + open asset/show on map, locating cancel, no-matches radius). Instrumented tests run with AndroidX Compose test and Activity host; Map/Network runtime interactions beyond the smoke assertions were verified manually on the emulator.
- Merged manifest check at `app/build/intermediates/merged_manifest/debug/processDebugMainManifest/AndroidManifest.xml`: `ACCESS_COARSE_LOCATION`, `ACCESS_FINE_LOCATION`, `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE`; **no `INTERNET`**.
- Shared checks from repository root: `node scripts/generate-datasets.mjs --check` (6 files match), `node scripts/generate-tokens.mjs --check` (4 outputs match), `node scripts/validate-datasets.mjs` (fixture/demo/benchmark counts and checksums passed), `node --test scripts/contracts.test.mjs` (**5/5 passed**), `python3 scripts/validate-csv-sample.py` (36 rows round-trip), `git diff --check` (clean).

### Emulator runtime verification

Environment: `Ech0_QR_v2_API36` Android 16 (API 36, arm64-v8a) software-graphics emulator; physical devices, iOS/Windows/Linux hosts and performance profiling were not available or in scope. Coordinates were simulated with `adb emu geo fix` and are labeled as simulated, not real GPS.

- **Map:** local country/province boundaries render; Markers shows 7 clusters summing to 2,000 filtered activities (170/160/330/510/500/170/160); tapping a cluster animates expansion and refreshes accurate counts; Density shows grayscale heatmap blobs with Low/High legend; Regions shows grayscale choropleth with count bins and region sheet `Yogyakarta` / `ID-YO` / `170`; tapping a marker at high zoom opens `EV-546` activity sheet and Open record navigates to Details and back; fit restores full extents after user zoom/pan; Show on map from Nearby focuses `Backup unit 40` at zoom 14 with ring/banner and selected semantics.
- **Network:** renders 224 nodes and 399 links with grouped layout; search `Backup unit 40` returns `Asset · A-40`; selecting opens the node sheet with Degree 3, centrality 1.3%, component 224, neighbors `Access sensor 39`, `Power cabinet 41`, `Yogyakarta service hub 2` and Open asset; closing the sheet keeps the selected ring and neighbor/edge highlighting with dimmed context; tapping a neighbor updates the sheet; canvas tap selects `Jakarta service hub 1` (F-1, degree 9, 4.0%, Open facility); pan, zoom-in and fit work; semantics description includes selected node and 3 connections.
- **Nearby:** foreground permission prompt and denial produce the denied state with Try again; precise simulated location `110.37176, -7.79886` reports `Current location · ±5 m`, `17 of 200 active assets within 200 km`, sorted distances (`0 m`, `149 m`, `162 m`, …); coarse-only permission reports `Approximate location · ±2000 m` and sorted approximate distances; coarse results change deterministically with location; row opens asset detail (`Backup unit 184`); Show on map closes the sheet and focuses the map; location timeout/unavailable and cancel states verified.
- **Offline airplane mode:** `cmd connectivity airplane-mode enable` reported active default network `none`; app data cleared and cold launch seeded Room from bundled assets; Home (`2,000` activities), Data (`EV-240` search/list), Activity detail, Map (2,000 clusters/boundaries), Network (224 nodes · 399 links), and Nearby with simulated GPS results all rendered offline. Force-stop and relaunch with airplane mode still on rendered persisted Home/Map/Network from Room/bundled assets; airplane mode then disabled. `INTERNET` is absent from the merged manifest, so MapLibre cannot fetch remote tiles even when online.
- **Layout/lifecycle:** standard 1080×2400/420 dpi (411×914dp), compact 720×1280/320 dpi (360×640dp), font scale 1.0/1.3/2.0 captured and reviewed; map/network overlays and sheets inspected for clipping; 2.0 fixes applied (cluster glyph cap, adaptive graph bottom inset, collision labels). Background Home then resume and emulator rotation to landscape/portrait kept Map rendering with no fatal errors; display restored to standard portrait/font 1.0 after checks.

### Screenshots and artifacts

- Final Phase 06 index: [docs/screenshots/phase-06/README.md](screenshots/phase-06/README.md). **30 PNGs**: 13 standard feature/state captures, 4 compact portrait captures, 4 font scale 1.3 captures, 3 font scale 2.0 captures, 6 offline captures. All are from the final debug build line and passed ImageMagick HSL scan with **0 chromatic files** (max saturation 0).
- Draft captures were removed after final recapture; total Phase 06 screenshot folder ~6.8 MiB.
- Requirements impacted and evidenced: P0-04, P0-05, P0-06, P0-08, P0-09, P0-10, P0-11, P0-12, P0-17, P0-18, P1-04. Regression checks re-confirmed Phase 05 dashboard, Data/detail, filters and Room behavior.

### Known limitations and handoff

- The Android map is an offline grayscale administrative-boundary fallback with local Natural Earth country/province outlines; it does not include online street/detail tiles or province-name glyph labels (no glyph atlas is bundled), and regions are identified via tap/legend/sheet. The regional choropleth uses local province boundaries and filtered activity counts; density is a grayscale heatmap.
- Map cluster count labels are a Compose Canvas overlay capped at 1.3× effective glyph scale for 2.0 font scale so counts stay within map-rendered circles; full count semantics remain available in the map description and selection sheets.
- Nearby was verified with emulator simulated GPS fixes (`adb emu geo fix`), not a physical GPS receiver or real-world movement; coarse-only fixes report the emulator/network provider's large accuracy (`±2000 m`). Permission-denied and settings-intent recovery paths were exercised; actual system settings screens were not edited by automated tests.
- No performance benchmark, frame-time profiling or >10k-point/1k-node stress test was performed; that remains Phase 07. Dark mode, timeline playback, comparison and Android import/export remain later scopes.
- **Phase 06 is complete. Stop after Phase 06; Phase 07 requires explicit authorization.**

## Prior checkpoint · Phase 05 UI/UX refinement and design quality gate

Completed on 2026-12-18. This is the mandatory pre-Phase 06 visual refinement of the existing Phase 05 Android application. It preserves Kotlin/Compose, Material 3, MVVM/UDF, Hilt, Room schema/version, domain analytics, repository queries, shared filters, offline behavior and the single app module. No desktop, shared contract, generated dataset or Room migration code changed. Phase 06 was not started. Anti-Slop 4.1.1 core, UI, Human, Copywriting, Layoutmobile and Code were applied in `during` mode. Design read: editorial enterprise analytics for operations and field managers, dial ENERGY 1 / RHYTHM 2 / MOTION 1. Ruflo MCP tools were unavailable.

### Baseline problems identified

The 24 before captures in [docs/screenshots/phase-05-refinement/before](screenshots/phase-05-refinement/before/) showed systemic issues rather than isolated styling defects:

- The Home app bar carried a wrapping dataset description; the standalone `Applied scope` block repeated `All categories` and `All regions` on every screen and consumed substantial height.
- Almost every content group was a 1dp outlined card; KPI cards were oversized, the primary Activity card had an arbitrary floating rule, and analytical sections looked like nested wireframe boxes.
- The trend chart had a thick line, a marker on every one of 93 daily points, dashed gridlines and rounded tick labels (`0/10/21/31`) that did not align to mathematically even intervals; it repeated the date range already shown above and used a flat peak line.
- Category bars had a 12dp background track and less compact spacing. Values by unit sat in another outlined panel.
- Data allocated too much height to the old applied-scope block, a 56dp search field and a full-width outlined sort button; only two full records were visible at 360×640dp.
- Activity detail used oversized stacked cards and two full-width outlined form buttons (`Open asset`, `Open facility`) for navigation; asset/facility headers lacked a consistent section structure.
- Filter sheet had an instructional paragraph, tall stacked date fields, a scrolling action area and heavier page-level spacing. Settings resembled a flat database debug page with oversized metadata fields and an internal `Phase 05 native foundation` label.
- Map, Network and Nearby exposed internal Phase 06, Room and Compose Canvas implementation terms rather than concise user-facing unavailable states.
- At 2.0 font scale and compact widths, large type exposed truncation risks in navigation and multi-control rows; those edge configurations were explicitly tested during refinement.

### Design decisions and rationale

- **Compact app shell.** `GeoTopBar` is 52dp minimum with a 20sp title, 48dp icon actions and no bottom divider. Home keeps only the short provenance label `Synthetic dataset` under `GeoOps`; detailed provenance remains in Settings. Bottom navigation is 56dp minimum with 22dp outline icons, a 2dp top selection marker instead of a filled rectangular tile, and no oversized selection background.
- **Reusable filter toolbar.** `FilterToolbar` replaces `AppliedScopeRow` across Home, Data, Map and Network. It shows a compact date range (`1 Jul – 1 Oct 2025`), adds category/region summaries only when active, and provides a 48dp Filters action with a numeric active-filter badge and accessibility state description. All filter semantics remain in the existing shared `Filter` state.
- **Editorial Home dashboard.** KPI cards share one border, 12dp padding, equal heights and 28/34 tabular numerals; only the primary Activities card uses `SurfaceSubtle`. Trend, category and value sections use section headers, whitespace and a hairline instead of outer cards. The trend chart uses a 1.5dp line, no persistent markers on dense daily series, one peak marker with a canvas-colored halo, solid subtle gridlines and integer-friendly ticks (for example `0/10/20/30/40`). Axis labels are measured and drawn with Compose `TextMeasurer`, aligned to gridlines; peak summary is one concise secondary line and the redundant date range was removed because the toolbar shows it. Category bars are 8dp with no background track, aligned counts and preserved engine order.
- **Record-first Data screen.** A custom 48dp search field (`BasicTextField`) keeps the existing search coverage, 230ms debounce and clear action while using a compact border/focus treatment. Sort column and Ascending/Descending controls share one inline toolbar with explicit arrow icon, visible label and semantic direction; the sort dropdown uses the existing seven columns. Record rows use a compact hierarchy: record ID + date, asset + icon/label status, category/region + tabular value/unit. Pagination is a 48dp footer with range, compact page count, full page semantics and clearly disabled arrows.
- **Structured detail screens.** The record eyebrow, 22sp title, status and sections replace stacked form panels. `GeoMetaRow` renders compact inline label-value rows when width is at least 310dp and font scale is at most 1.2; otherwise it stacks label above value. Linked asset/facility rows are native navigable rows with outline icon, entity label, name and trailing chevron, preserving navigation and back-stack behavior without form-submission buttons.
- **Native filter sheet.** The sheet uses a drag handle and compact header, removes the instructional paragraph, groups date range into a cohesive section, shows date fields side by side only when width is at least 360dp and font scale is at most 1.15 (stacked on compact/1.3), keeps Material 3 date picker and exposed selectors, and pins secondary Reset and primary Apply filters in a fixed footer above navigation insets. Draft state, validation, atomic apply and immediate Reset behavior are preserved.
- **Grouped Settings.** Flat sections group Data and offline, Dataset details, Regional and time zone, Attribution and Application. Rows use the same adaptive label-value treatment; provenance and font license are secondary metadata, and the internal phase label was removed.
- **Honest unavailable states.** Map, Network and Nearby use concise user-facing copy (`Map view unavailable`, `Network view unavailable`, `Distance sorting ... is not available yet`) with real scope counts, attribution and existing Nearby/Open Data entry points. No fake map/graph, no location permission request and no Phase 06 functionality were introduced.
- **Large-text adaptation.** At font scale 1.6+, KPI cards become a single column, section headers stack supporting text, category bars place label/count above the bar, and the Data sort field/direction stack. Bottom navigation caps its label's effective scale at 1.5x (still 18sp at 200% font scale) so four equal destinations remain complete and unclipped. All critical controls keep 48dp touch targets.

### Shared component and file changes

- **Created:** `mobile/app/src/main/java/com/geoops/app/core/designsystem/theme/GeoDimens.kt` (spacing, icon, control and chart dimension tokens); `feature/filters/FilterToolbar.kt`; `feature/common/StatusBadge.kt`; `docs/screenshots/phase-05-refinement/before/` (24 baseline captures); `docs/screenshots/phase-05-refinement/after/` (53 final captures); `docs/screenshots/phase-05-refinement/README.md`.
- **Modified:** `core/designsystem/theme/GeoTheme.kt`; `core/designsystem/component/GeoComponents.kt`; `core/designsystem/component/GeoStateViews.kt`; `core/common/Formatters.kt`; `feature/dashboard/DashboardScreen.kt`; `feature/data/DataScreen.kt`; `feature/detail/DetailScreen.kt`; `feature/filters/FilterSheet.kt`; `feature/map/MapScreen.kt`; `feature/network/NetworkScreen.kt`; `feature/settings/SettingsScreen.kt`; `feature/navigation/GeoOpsApp.kt`; `res/values/strings.xml`; `androidTest/.../ui/NavigationSmokeTest.kt`; `DESIGN.md`; `mobile/README.md`; `docs/ARCHITECTURE.md`; this progress file.
- **Removed:** `feature/filters/AppliedScopeRow.kt` (replaced by the reusable `FilterToolbar`).
- **Unchanged:** domain models/analytics, Room entities/DAOs/database/schema, seeding and repository SQL behavior, desktop source, shared datasets/tokens/resources, Gradle dependency versions and Android manifest permissions.

### Visual verification and screenshots

- Before/after index: [docs/screenshots/phase-05-refinement/README.md](screenshots/phase-05-refinement/README.md). It records exact physical pixel sizes, densities, logical viewport dimensions and font scales for every capture.
- Final after set: **53 PNGs**. Viewports covered: standard 1080×2400 px at 420 dpi (411×914dp) at font scales 1.0, 1.3 and 2.0; compact 720×1280 px at 320 dpi (360×640dp) at font scales 1.0 and 1.3; large phone 1440×3200 px at 480 dpi (480×1067dp) at font scale 1.0. Logical viewport dimensions are recorded separately from screenshot pixel dimensions.
- Captured after screens: Home, Data, Activity/Asset/Facility detail, Filter sheet, selected filter draft, Date picker, Category selector, Region selector, active-filter Home, empty search, empty filter dashboard, loading skeleton, workspace error, Settings, Map, Nearby, Network, offline Home and offline Data. Compact, font scale 1.3 and 2.0, and large-width repeats are included for the relevant screens.
- **Monochrome scan:** ImageMagick HSL saturation scan of all 53 after PNGs found **0 chromatic files** (maximum saturation 0). The eight source tokens and generated `GeoLight` roles remain the only color source.
- **Accessibility/responsive findings resolved during iteration:** first 2.0 captures exposed clipped bottom-navigation labels (`Networ`) and an ellipsized sort field (`Date (WI...`) as well as a mid-word KPI label break. Fixes: capped nav label effective scale + reduced nav padding, stacked sort toolbar at >1.45 font scale, single-column KPI grid at >=1.6, stacked section headers/category labels, and adaptive metadata rows. Re-captured final 2.0 screens show complete labels and controls.
- **Interaction evidence:** manual emulator click-through plus instrumentation covered filter draft selection, Apply, Reset, date picker, selectors, active filter badge/summary, search clear, empty states, record → asset → facility detail and back stack, Settings, Map/Nearby, Network → Open Data, sorting dropdown/direction, pagination, loading/error states and offline first launch/relaunch. Offline verification used `cmd connectivity airplane-mode enable`, `pm clear`, fresh bundled seeding, Data access, force-stop and relaunch with airplane mode still on; airplane mode was then disabled. Emulator size, density and font scale were restored to defaults after capture.

### Commands and actual results

- From `mobile/` with `JAVA_HOME=/Library/Java/JavaVirtualMachines/temurin-17.jdk/Contents/Home` and `ANDROID_HOME=$HOME/Library/Android/sdk`:
  - `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:connectedDebugAndroidTest` → **BUILD SUCCESSFUL**.
  - Unit tests: **14 passed** (4 `AnalyticsEngineTest`, 3 `DatasetRulesTest`, 7 `WorkspaceViewModelTest`); analytics results unchanged.
  - Instrumented tests on `Ech0_QR_v2_API36` (Android 16/API 36, arm64-v8a): **6 passed** — 3 `RepositoryRoomTest` plus 3 `NavigationSmokeTest` (navigation/settings/Map/Nearby/Network/Data search/detail linked rows/back stack; filter category apply and Reset; sorting dropdown + Ascending direction + pagination).
  - `:app:lintDebug`: **0 errors**, **22 warnings**, all version-update advisories (`2 AndroidGradlePluginVersion`, `11 GradleDependency`, `9 NewerVersionAvailable`); no code, resource, plural or copy warnings. Pinned dependency versions remain intentional for API 36/AGP 8.13.2 compatibility.
  - `:app:assembleDebug`: `mobile/app/build/outputs/apk/debug/app-debug.apk` (20 MiB).
- Shared checks rerun after changes: `node scripts/generate-datasets.mjs --check` (6 data/sample files match), `node scripts/generate-tokens.mjs --check` (4 token/style outputs match), `node scripts/validate-datasets.mjs` (fixture/demo/benchmark counts and all asset/style/geometry/resource checksums passed), `node --test scripts/contracts.test.mjs` (5/5 passed), `python3 scripts/validate-csv-sample.py` (36-row CSV round-trip passed), `git diff --check` passed.
- Requirements impacted and re-evidenced: P0-03, P0-06–P0-10, P0-12, P0-17–P0-18, P1-04. P0-04, P0-05 and P0-11 remain Phase 06 scope because map, graph and location behavior are intentionally not implemented.

### Remaining issues and blockers

- No blocking issues for Phase 05. Map, Network and Nearby remain honest unavailable states until Phase 06; no GPS/location permission or interactive graph/map is claimed.
- Runtime proof remains on the local API 36 arm64 emulator with software graphics; physical Android devices and Windows/Linux hosts are still unverified.
- Navigation labels cap effective glyph scaling at 1.5x at extreme accessibility font scales; other UI text follows system scaling, and labels remain 18sp at 200% with complete words and 48dp touch targets.
- Dark mode (P1), Android import/export, advanced comparison/playback and benchmark timing remain later scopes. Phase 07 owns performance measurement.
- **Phase 06 is ready to start only after explicit authorization. Stop after Phase 05.**

## Prior checkpoint · Phase 05 Android native foundation, Room and analytics UI

Completed on 2026-12-18. This phase replaces the Android metadata shell with a native Kotlin application using Compose, Material 3 and the shared monochrome GeoOps design system. It adds Room persistence, offline bundled seeding, shared-filter analytics, dashboard, data browsing, detail screens, filter sheet, settings, bottom navigation, and honest Phase 06 shells for Map and Network. Validation used the actual Android emulator available in this environment. Anti-Slop 4.1.1 core, UI, Human, Copywriting, Layoutmobile and Code were applied in `during` mode. Android skills for Kotlin, Clean Architecture, Coroutines/Flows, Compose design, accessibility and testing informed the implementation and review. Ruflo MCP tools were unavailable.

### Completed implementation

- **Single-module native foundation.** One `app` Gradle module uses Kotlin 2.2.21, Compose BOM 2025.10.01, Material 3, Navigation Compose 2.9.8, Hilt 2.57.2, Room 2.8.5, Kotlinx Serialization 1.9.0 and Coroutines 1.10.2 with KSP. Dependencies are centralized in `mobile/gradle/libs.versions.toml` and locked in `mobile/app/gradle.lockfile`. Hilt 1.3.0 and lifecycle 2.9.4 are intentionally used because newer releases require AGP 9.1/API 37 while the project remains on the Phase 01 toolchain (AGP 8.13.2, compileSdk/targetSdk 36, minSdk 26, JDK 17).
- **Clean layer separation.** `domain` contains plain Kotlin models, repository contracts, dataset/filter validation and `AnalyticsEngine`. `data` contains Room entities, DAOs, bundled JSON/GeoJSON parsing, mappers, transactional seeder and repository implementation. `feature` contains dashboard, filters, data, detail, map, network, settings, workspace and navigation UI. `core` contains database, formatting, design-system components and Compose theme. `di` owns Hilt modules and the injected IO dispatcher. No use-case wrappers were added where they would only forward repository calls; `AnalyticsEngine` is the reusable, independently tested business layer.
- **Room and offline seeding.** `GeoOpsDatabase` version 1 has metadata, regions, facilities, assets, activities and relationships tables with foreign keys and indexes for date, category, region, asset and graph endpoints. The bundled demo JSON and Natural Earth province names are parsed with Kotlinx Serialization and validated by `DatasetRules`. `DatabaseSeeder` seeds inside one Room transaction, tracks the dataset version, verifies existing counts for idempotent startup, and preserves the previous valid dataset if a replacement transaction fails. The exported schema is `mobile/app/schemas/com.geoops.app.core.database.GeoOpsDatabase/1.json`.
- **Desktop parity.** `AnalyticsEngine` reproduces the Rust rules for Jakarta calendar days, conjunctive date/category/region filters, dense trend bounds (3,660-day cap), previous equal-period comparison, distinct asset/region counts, mixed-unit totals, deterministic graph nodes/edges/degree/centrality, node detail neighbors/component size, search and stable sort order. The Room repository uses SQL filtering, search, sorting and `LIMIT/OFFSET` pagination for the Data screen rather than loading unfiltered activity rows.
- **UI implementation.** Compose Material 3 uses generated monochrome `GeoLight`/`GeoDark` roles, local Plus Jakarta Sans weights, 4/8/32 spacing and 0/4/8 radii; all Material container roles are mapped to monochrome so sheets, pickers, menus and fields introduce no dynamic colors. Home shows equal-height KPI cards, comparison text when available, a Compose Canvas trend chart with axes/labels/accessibility description, category bars with counts, and value totals by unit. Data provides applied-scope header, local debounced search, all seven sort columns with direction control, 25-row pagination, loading/empty/error states and internal list rendering. Activity, asset and facility detail screens use Room details and preserve back-stack navigation. The filter sheet edits dates via Material 3 date pickers and category/region via exposed dropdowns, applies all edits together and clears filters. Settings shows dataset provenance, versions, counts, coverage, offline note, attribution and font license. Bottom navigation provides Home, Map, Network and Data; Settings is reachable from Home. Nearby is reachable from Map. Map and Network are honest Phase 06 placeholders showing real scope counts and no invented graphics.
- **Design and accessibility.** All user-facing static labels are string resources; interactive controls use 48dp targets and native/Compose semantics, headings, live regions for loading/errors, state descriptions for sort direction and content descriptions for Canvas charts and icon actions. Text scales and rows use minimum heights rather than fixed heights. Emulator screenshots were reviewed at compact 360×640dp, default 411×914dp and 1.3 font scale, and all captured pixels are monochrome (zero chromatic pixels).
- **Dependency/token change.** The generated Kotlin token file moved from `com.geoops.app` to `com.geoops.app.core.designsystem.theme` so the root package holds only application entry points. `scripts/generate-tokens.mjs --check` passes.

### Verification run on 2026-12-18

- In `mobile/`, `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug :app:connectedDebugAndroidTest` passed.
  - Unit tests: **14 passed** (4 `AnalyticsEngineTest`, 3 `DatasetRulesTest`, 7 `WorkspaceViewModelTest`). Fixture parity assertions match the existing Rust fixture test: June window summary `(3, 2, 2, 3)`, 30 trend buckets, category/region counts, mixed-unit totals, markers, page order, 4 graph nodes/3 edges and node detail degree/centrality/component/neighbors; comparison zero-baseline, overlap and uncovered cases; validation/error cases; sorting/search/pagination; ViewModel filter, debounce, latest-result cancellation, failure preservation and retry; DetailViewModel loading/error.
  - Instrumented tests on `Ech0_QR_v2_API36` (Android 16/API 36, arm64-v8a, local emulator): **5 passed** — 3 `RepositoryRoomTest` (transactional/idempotent seeding, version tracking, indexes, repository analytics/queries/detail, failed replacement rollback) and 2 `NavigationSmokeTest` (Settings, Map/Nearby, Network, Data search, record → asset → facility detail and back stack; filter sheet category apply/reset).
  - `:app:lintDebug`: **0 errors**, 22 version-update advisories only (AGP/Gradle/dependency newer-version notices intentionally left unsuppressed because they conflict with the pinned API 36/AGP 8.13.2 compatibility line).
  - `:app:assembleDebug` produced `mobile/app/build/outputs/apk/debug/app-debug.apk` (20 MiB).
- Shared repository checks passed: dataset generation drift, token/style generation drift, dataset/resource validation, 5 Node contract tests and Python 36-row CSV round-trip.
- Runtime emulator verification: first launch seeded 2,000 activity rows and rendered Home/Data/Detail; cleared app data with airplane mode enabled and app launched offline, then force-stopped and relaunched with persisted Room data. Compact override (720×1280 at 320dpi) and 1.3 font scale rendered without clipped controls or horizontal overflow. Screenshots are indexed in [docs/screenshots/phase-05/README.md](screenshots/phase-05/README.md).

### Changed files

- `mobile/app/build.gradle.kts`, `mobile/app/gradle.lockfile`, `mobile/gradle/libs.versions.toml`, `mobile/settings-gradle.lockfile` (lock state generated by Gradle) and `mobile/app/src/main/AndroidManifest.xml`.
- Added `mobile/app/src/main/java/com/geoops/app/GeoOpsApplication.kt`, `MainActivity.kt`, `core/`, `data/`, `domain/`, `di/`, `feature/`; moved generated token/theme into `core/designsystem/theme/`. Removed the old root `GeoTheme.kt` and `GeoTokens.kt`.
- Added `mobile/app/src/test/` (`TestDatasets.kt`, `AnalyticsEngineTest.kt`, `DatasetRulesTest.kt`, `WorkspaceViewModelTest.kt`) and `mobile/app/src/androidTest/` (`RepositoryRoomTest.kt`, `NavigationSmokeTest.kt`); added `mobile/app/schemas/`.
- Updated `scripts/generate-tokens.mjs` for the token package/path, `mobile/README.md`, `docs/ARCHITECTURE.md`, `docs/PROGRESS.md`, `DESIGN.md`; added `docs/screenshots/phase-05/`.
- No desktop source, Rust backend, IPC contract, shared dataset or Android SDK compatibility boundary changed.

### Known issues and next phase

- Map, Network and Nearby are deliberately honest Phase 06 shells; no map tiles, graph drawing, location permission request or GPS behavior is claimed in Phase 05.
- Charts use Compose Canvas and native Compose bars; Vico was not added because the existing stack met the visual/accessibility requirements without another dependency.
- Workspace snapshots load the filtered activity rows plus the small dimension/reference tables into memory for aggregation; the Data page uses SQL search/sort/limit/offset. Benchmark-scale timing on Android was not measured; Phase 07 owns performance measurement.
- Emulator verification used the local API 36 arm64 image with software graphics; physical Android devices and Windows/Linux hosts remain unverified.
- Dark mode (P1), Android import/export and advanced comparisons/playback remain later scopes; only light mode is shipped in Phase 05.
- **Phase 06 is next, pending explicit authorization. Stop after Phase 05.**

## Prior checkpoint · Desktop renderer modularization

2026-12-18. Behavior-preserving maintainability pass on the two largest desktop panels. `MapPanel.tsx` and `NetworkPanel.tsx` were each about 518 lines and mixed imperative renderer lifecycle, camera state, layout worker setup, popup/inspector markup and widget composition.

### Changes

- **Map feature:** extracted `mapScene.ts` for source updates, scope framing and popup placement; `useMapView.ts` for MapLibre creation, cluster markers, resize handling, camera mode and popup coordination; and `MapPopup.tsx` / `MapLegend.tsx` for the overlay and footer. `MapPanel.tsx` now composes the stage and state in 97 lines.
- **Network feature:** extracted `networkSigma.ts` for Sigma configuration and highlight states; `forceLayout.ts` for the bounded ForceAtlas2 worker; `networkCamera.ts` for focus, zoom and fit geometry; `useNetworkRenderer.ts` for lifecycle, graph updates, position cache and resize; and `NetworkInspector.tsx` / `NetworkLegend.tsx` for presentational UI. `NetworkPanel.tsx` now composes the widget and selection flow in 139 lines.
- **Shared utility:** both renderers use `shared/lib/motion.ts` for the reduced-motion check. No UI copy, screenshot styling, data contracts, Rust commands, dependencies or store boundaries changed. `system-architect` boundaries were kept local because this is a component-level refactor; `agent-architecture-audit` did not apply because GeoOps is not an LLM or agent system.

### Verification

- `pnpm typecheck`, `pnpm lint` and `pnpm test` passed: 4 files, 21 tests.
- `pnpm test:integration` passed all **19 Playwright tests** against the rebuilt production bundle, including the map/network/search/fullscreen/compact and benchmark flows.
- `CARGO_INCREMENTAL=0 pnpm tauri build --bundles app -- --locked` produced the 15.22 MiB macOS arm64 release. Native accessibility automation on that build passed the search, selection, resize, fit and Records Columns workflow, and maximized/exercised/restored all five widgets at 1024×768 and 1440×900.

### Changed files

- Added `desktop/src/shared/lib/motion.ts`; `desktop/src/features/geospatial/{mapScene.ts,useMapView.ts,MapPopup.tsx,MapLegend.tsx}`; `desktop/src/features/network-graph/{networkSigma.ts,forceLayout.ts,networkCamera.ts,useNetworkRenderer.ts,NetworkInspector.tsx,NetworkLegend.tsx}`.
- Rewrote `desktop/src/features/geospatial/MapPanel.tsx` and `desktop/src/features/network-graph/NetworkPanel.tsx`; updated `docs/ARCHITECTURE.md` and this tracker.

## Prior checkpoint · Network search and widget controls

2026-12-18. Scoped follow-up to P0-04–07, P0-13 and P0-17–18.

- **Root cause:** The old search used an input and a list of buttons with no active option. Arrow keys did not navigate, and Enter always selected the first match. Reproduced at 1024×768: two Arrow Down presses followed by Enter opened Jakarta service hub 1 (`F-1`) instead of Jakarta service hub 2 (`F-13`). The search also discarded its text on selection, exposing no clear action for that highlight. Its inline results were constrained by widget overflow.
- **Search:** `desktop/src/features/network-graph/NodeSearch.tsx` uses the existing shadcn Combobox with a portaled listbox, a selected label, clear action and an explicit no-match message. `graphModel.ts` searches the committed snapshot's label, graph ID, entity ID and type case-insensitively. Exact matches come first. `NetworkPanel.tsx` reuses the shared selection and detail request, focuses the node in the space beside the inspector, and clears search-owned selection without moving the camera. Typing does not refetch the workspace or restart layout.
- **Controls:** `desktop/src/shared/components/layout/ViewportControls.tsx` supplies matching outline zoom and fit buttons to `MapPanel.tsx` and `NetworkPanel.tsx`. Find node floats in the upper left of the graph, with no toolbar row. `RecordsPanel.tsx` puts Columns immediately before the shared fullscreen toggle; record search remains below the header. `WorkspaceBody.tsx`, `app.css` and `DESIGN.md` reflect the toolbar placement.

### Verification

- `pnpm typecheck`, `pnpm lint` and `pnpm test` (4 files, 21 tests) passed. `matchNodes` unit coverage now includes case-insensitive multi-term, ID and empty-match queries.
- `pnpm test:integration` passed all **19 Playwright tests** against the rebuilt production bundle, using Chrome and the mock IPC bridge. The three new tests in `desktop/tests/node-search.spec.ts` cover exact, partial, ID, entity type and mixed-case queries; no results; arrow navigation, Enter and Escape; mouse selection; graph-pixel checks for focus, neighbor emphasis, dimming, unchanged viewport during typing and normal state after clear; camera fit; detail calls without search-time refetching; global filtering while search text remains; fullscreen enter, resize and restore with selection; toolbar geometry parity with the map; portal overflow past the network widget; and the Columns header action.
- `CARGO_INCREMENTAL=0 pnpm tauri build --bundles app -- --locked` passed and produced the 15.22 MiB macOS arm64 release. Native accessibility automation on that release focused the real Find node input, typed a partial name, navigated to the second match with the arrow key and Enter, verified Jakarta service hub 2 (`F-13`) connection details, resized to 1440×900 in Network fullscreen, cleared search, fit the graph and opened Records Columns.
- Captures are in [the node search screenshot set](screenshots/phase-04-node-search/README.md): search matches, selected-node highlighting and the shared toolbar placement. All three have zero chromatic pixels. The design tokens, Plus Jakarta Sans, Lucide outline icons and existing components are unchanged. **Scoped Anti-Slop checks:** R-02/R-15–16 passed with direct action wording; R-25–27/R-32/R-35 verified accessible names, focus, keyboard navigation and loading/empty/error states; R-39 verified labels and pointer affordances on the new controls. Real mouse, keyboard and screen-reader access were exercised in Chrome and native accessibility; no new dependencies were added.

### Changed files and limits

- Added `desktop/src/features/network-graph/NodeSearch.tsx`, `desktop/src/shared/components/layout/ViewportControls.tsx` and `desktop/tests/node-search.spec.ts`; added `docs/screenshots/phase-04-node-search/`.
- Updated `desktop/src/features/network-graph/NetworkPanel.tsx` and `graphModel.ts` / `graphModel.test.ts`, `desktop/src/features/geospatial/MapPanel.tsx`, `desktop/src/features/data-table/RecordsPanel.tsx`, `desktop/src/pages/workspace/WorkspaceBody.tsx`, `desktop/src/styles/app.css`, `desktop/tests/phase04.spec.ts`, `DESIGN.md`, `docs/ARCHITECTURE.md` and this tracker.
- The accessible list shows at most 40 matches and reports the total when more match; the full set remains reachable by narrowing the query. Filtering interactions are covered in Chrome; native verification covered release startup, search, selection, resize and toolbar actions. Windows, Linux and physical-device checks and performance measurements were outside this scoped pass.

## Prior checkpoint · Targeted desktop layout and visualization refinement

2026-12-18. The desktop workbench keeps its five analytical widgets and one committed filter. This pass corrects panel sizing, renderer framing and action placement within the existing design. The release still uses Tauri v2 and Rust, and Android remains at its existing phase.

| Root cause | Correction and requirement |
| --- | --- |
| The first KPI track was wider. The overview used a viewport-height cap while the chart column used a fixed category height and capped canvases. | Equal KPI tracks and fluid 44/56 overview/analysis rows. The existing workbench stacks in compact windows. One fullscreen grid track fills the area below filters; the mounted widgets and their state survive restore. ECharts resizes to actual host dimensions, uses a shared data/PNG/maximize toolbar and adds the title only to the exported image. P0-03, P0-13, P0-16. |
| Map fitting ran only on the first populated result, using padding unrelated to stage size. | MapLibre resizes with its host and initially frames activities and their covered provinces. The explicit Fit activity locations action is independent of fullscreen. Pan, zoom and cluster expansion retain the user camera across transitions. Province labels use one interior point per named Natural Earth province and the bundled font. P0-04, P0-08, P0-17–18. |
| Force layout plus fixed Sigma padding compressed nodes in the short overview. Spreading x left many inter-facility edges crossing. | The graph groups only assets with a single explicit shared-service facility link and orders the groups by existing connections. Sigma fits stable positions into the measured area and adjusts node size for density. Rings, edge emphasis and labels guide selection. The bounded ForceAtlas2 fallback remains for linked graphs without facility anchors. Search, zoom and reset share the widget header; no extra search-only row. P0-05, P0-13, P0-15, P0-18. |
| Fixed table tracks put most extra width between Asset and Category and omitted two useful fields. | Content-sized columns keep comparable fields close together. Fullscreen defaults to Region and Value; Columns controls both. Value retains its unit, numeric alignment and the Rust unit-then-value sort. The sticky headers and paging footer stay visible while rows scroll. P0-06–08, P0-13. |

### Measured layout

The [before/after captures](screenshots/phase-04-layout/README.md) show all five widgets in normal and fullscreen modes. Dimensions below are rendered CSS pixels, measured in Chrome against the synthetic demo. The canvas backing sizes were also checked against the measured hosts.

| Viewport | Map, dashboard → fullscreen | Network, dashboard → fullscreen | Each chart, dashboard → fullscreen | Records scroller, dashboard → fullscreen |
| --- | --- | --- | --- | --- |
| 1920×1080 | 1031×300 → 1870×876 | 825×304 → 1870×868 | 927×172 → 1846×877 | 905×341 → 1870×816 |
| 1440×900 | 765×221 → 1390×696 | 611×205 → 1390×688 | 681×122 → 1366×697 | 671×240 → 1390×624 |
| 1280×800 | 676×177 → 1230×596 | 540×161 → 1230×588 | 599×94 → 1206×597 | 593×184 → 1230×524 |
| 1024×768 | 534×163 → 974×564 | 426×147 → 974×556 | 417×85 → 950×577 | 519×166 → 974×492 |
| 480×820 | 454×181 → 454×452 | 454×184 → 454×455 | 430×136 → 430×485 | 454×269 → 454×412 |

For comparison, at 1440×900 the prior trend canvas stopped at 480px in fullscreen, and the network overview stage was 103px high. The refined 1024×768 network occupied 93% of the stage width and 80% of its height by the bounding box of plotted dark pixels. In a separate fixture calculation on the 224 nodes and 399 links, the 60-iteration ForceAtlas2 seed with the previous horizontal spread had 6,356 proper straight-segment crossings; the facility layout had 508. Using node radii at 610×190, circular overlap pairs fell from 235 to zero. The calculation excludes shared endpoints and collinear segments; it is a layout comparison, not a runtime performance measurement.

### Verification and Anti-Slop delivery

- `pnpm install --frozen-lockfile`, `pnpm typecheck`, `pnpm lint`, `pnpm test` (21 tests), `pnpm build` via the Playwright and Tauri build hooks, and `pnpm test:integration` (16 tests) passed. The browser suite checks equal KPI dimensions, the five fullscreen canvas/scroller sizes, map cluster bounds, graph plot coverage, sticky headers and last-row access, the same canvas after restore, and desktop/compact reflow, including paging access at 480×420. The Chrome tests use a mock IPC bridge.
- The interaction checks exercised filter drafts and synchronized results; map pan, zoom, fit, layers, clusters and marker details; graph search, zoom, reset, neighbor selection and worker teardown; record search, sort, columns, paging and inspector focus return; both chart dialogs and PNG exports. The exported PNG signatures and image dimensions matched the live chart canvases plus their headings. The benchmark fixture rendered 12,000 activities, 1,284 nodes and 2,399 links.
- `cargo fmt --check`, `CARGO_PROFILE_DEV_DEBUG=0 CARGO_INCREMENTAL=0 cargo clippy --locked --all-targets -- -D warnings` and `CARGO_PROFILE_DEV_DEBUG=0 CARGO_INCREMENTAL=0 cargo test --locked` passed (15 Rust tests). Dataset generation and token drift checks, resource and dataset validation, five Node contract tests and the Python CSV round-trip passed.
- `CARGO_INCREMENTAL=0 pnpm tauri build --bundles app -- --locked` produced the 15.22 MiB macOS arm64 release at `desktop/src-tauri/target/release/bundle/macos/GeoOps.app`. Native accessibility automation resized the release window to 1024×768 and 1440×900, maximized and restored all five widgets, and exercised map layers/fit, graph zoom/reset, both chart data dialogs and Records sorting/paging. Native window frames and Chrome content viewports are separate measurements.
- **Scoped Anti-Slop gate:** Used the installed 4.1.1 core, UI, Human, Layoutmobile, Copywriting and Code skills in `during` mode. Reviewed real captures for control alignment, label readability, compact stacking, clipping and analytical focus. The eight palette tokens and Plus Jakarta Sans are preserved; a pixel scan found no chromatic pixels across the 30 after captures. Checked gray.700 against white (10.37:1) and gray.100 (9.26:1), including the map label halo. Verified accessible names, keyboard restore and dialog focus, real control actions, and loading, empty and error states. Ruflo tools were unavailable.

### Changed files and limits

- `desktop/src/styles/app.css`, `pages/workspace/WorkspaceBody.tsx` and `shared/components/layout/Widget.tsx` hold the shared layout and controls. Renderer and table changes are in `features/analytics/`, `features/data-export/exportChartPng.ts`, `features/geospatial/`, `features/network-graph/` and `features/data-table/RecordsPanel.tsx` under `desktop/src/`.
- `desktop/tests/layout.spec.ts`, `phase04.spec.ts`, `workbench.spec.ts`, `bridge.ts` and the map/graph unit tests verify geometry and interactions. `DESIGN.md`, `docs/ARCHITECTURE.md` and `docs/adr/0005-desktop-graph.md` record the visual and implementation decisions.
- Screen recording permission was unavailable, so the new screenshots are Chrome-only. Native checks used the actual macOS release and accessibility tree. Windows, Linux and physical-device touch behavior were outside this pass. The compact records table scrolls horizontally to reveal extra fields. Dense graphs still have crossing edges; selection and zoom remain the inspection tools. Vite retains its upstream directive and chunk-size advisories. FPS and field performance were not measured.

## Prior checkpoint · UI/UX, widget architecture and design-system refinement

Completed on 2026-12-17. This refinement consolidates the Phase 04 workbench into a shared widget architecture with application-level fullscreen for every analytical widget, converts the KPI summary into metric cards, and runs a design-system compliance audit. It changes structure and styling only; it does not alter dataset semantics, IPC contracts, Rust command boundaries, graph metrics or the Android shell. Anti-Slop 4.1.1 core, UI, Human, Copywriting and Code were loaded and applied in `during` mode. Ruflo MCP tools were unavailable in this session.

### Completed improvements

- **Shared widget system.** Added `shared/components/layout/Widget.tsx`, one primitive owning container, header (title, metadata, actions), content, optional footer and the Maximize2/Minimize2 fullscreen control. Activity map, Network, Activity trend, Activity by category and Records all render through it, so every analytical widget shares one visual and interaction contract. Removed the now-dead `Panel.tsx` and the `ChartsPanel` wrapper (replaced by `ChartActions.tsx`).
- **Application-level fullscreen.** Every analytical widget expands to the full application viewport via CSS (`absolute inset 0` over the work area) rather than the browser Fullscreen API. The other widgets stay mounted and hidden with `display none`, so filters, selection, pagination, table scroll, chart canvases, map camera and graph camera/layout are preserved on return. Escape or the Restore control exits; only one widget is fullscreen at a time. Map, network and charts each resize through their existing ResizeObserver during transitions.
- **KPI metric cards.** Converted the KPI band into four consistent metric cards with a shared border and the retained 48px dark rule over the primary Activities card. KPI numerals stay 28/36 tabular.
- **Charts as independent widgets.** Trend and category plots are now separate widgets with individual fullscreen controls. Migrated the loading skeleton and empty state into `ChartFigure` as overlays over a persistent ECharts canvas, preserving the ResizeObserver and the “no instance recreation” guarantee.
- **Design-system compliance.** Audited components and renderer adapters for hardcoded colors. Fixed the one violation found: the Sigma node-label background was a literal white `rgba`, now derived from the `--surface-panel` token with an alpha helper so it remaps correctly in dark mode. Confirmed all other color values come from `tokens.css` semantic roles or the chart/map/network token readers; the only literal colors left are transparent fills and the shadow overlay alpha, plus test fixtures.
- **Responsive coverage.** Added automated verification at 1920×1080 and 1280×800 in addition to the existing 1440×900, 1024×768 and 480×820 checks; each asserts no document-level horizontal overflow and that fullscreen grows the widget and its WebGL canvas.
- **Filter toolbar follow-up.** Removed the redundant applied-scope caption row (`ScopeCaption.tsx`) that repeated the applied date range, category and region beneath the filter toolbar. Draft and applied state remain separate: `hasUnappliedChanges` in `features/filters/scope.ts` drives a contextual “Unapplied changes” indicator inside the filter form only while the draft differs from the applied request, and transient updating/stale notes stay there when relevant. Date-range metadata remains in chart options and exported PNGs. The toolbar uses a compact 12px bottom margin, reclaiming the row's vertical space in normal and fullscreen layouts. Removed the obsolete component and added unit and integration coverage.

### Verification run on 2026-12-17

- `pnpm typecheck` and `pnpm lint` passed.
- `pnpm test` passed: 3 files, 16 tests.
- `GEOOPS_CAPTURE=…/phase-04-refinement pnpm test:integration` passed: **10 Playwright tests** — 6 Phase 04 (map layers/cluster/marker/filter sync/empty, network search/selection/neighbors/isolated, benchmark smoke, fullscreen + 1280×800, 1920×1080 no-overflow, compact 1024×768 + 480×820) and 4 preserved workbench tests. The fullscreen test asserts the map WebGL canvas width grows over 1.5× on expand and that Escape restores the layout.
- Filter toolbar follow-up re-verified: `pnpm test` passed 4 files / 20 tests (added `scope.test.ts`); `pnpm test:integration` passed 11 Playwright tests (added the contextual unapplied-changes test).
- `pnpm build` passed with map/network/charts/app chunks split; Vite still reports upstream `"use client"` annotation warnings and the minified chunk-size advisory.
- In `desktop/src-tauri/`: `cargo fmt --check`, `cargo check --locked`, `cargo clippy --locked --all-targets -- -D warnings` and `cargo test --locked` passed (15 Rust tests).
- `CARGO_PROFILE_DEV_DEBUG=0 CARGO_INCREMENTAL=0 pnpm tauri build --debug --bundles app -- --locked` produced `GeoOps.app (32.44 MiB)`.
- Shared checks passed: dataset generation drift, token/style generation drift, dataset/resource validation, 5 Node contract tests and Python 36-row CSV round-trip.
- Android shell verified with `./gradlew :app:assembleDebug :app:lintDebug` — BUILD SUCCESSFUL, no lint errors (JDK 17, Android SDK 36).

### Changed files

- Added `desktop/src/shared/components/layout/Widget.tsx` and `desktop/src/features/analytics/ChartActions.tsx`.
- Removed `desktop/src/shared/components/layout/Panel.tsx`, `desktop/src/features/analytics/ChartsPanel.tsx` and `desktop/src/features/filters/ScopeCaption.tsx` (dead or redundant code).
- Updated `desktop/src/pages/workspace/WorkspaceBody.tsx` (widget/fullscreen composition and filter status wiring), `desktop/src/features/filters/ScopeBar.tsx` and `scope.ts` (draft/applied comparison and contextual status), `desktop/src/features/analytics/ChartFigure.tsx` (loading/empty overlays), `desktop/src/features/geospatial/MapPanel.tsx` and `desktop/src/features/network-graph/NetworkPanel.tsx` (header/toolbar moved out of the panel body), `desktop/src/features/network-graph/graphModel.ts` and `graphModel.test.ts` (token-derived label background), and `desktop/src/styles/app.css` (widget/fullscreen/chart-state/KPI-card rules).
- Added `desktop/src/features/filters/scope.test.ts`; updated `desktop/tests/phase04.spec.ts` and `desktop/tests/workbench.spec.ts` for widget IDs, fullscreen button labels, exact-region lookups and contextual unapplied-change coverage.
- Updated `DESIGN.md`, `README.md`, `desktop/README.md`, `docs/ARCHITECTURE.md`, `docs/DESKTOP_IPC.md`, `docs/PROGRESS.md`; added `docs/screenshots/phase-04-refinement/README.md` and the browser captures under `docs/screenshots/phase-04-refinement/`.

### Known issues and limits

- Screenshot review was limited to the automated assertions and accessibility snapshots because this model session could not decode the rendered PNGs; the assertions verify no overflow, panel/canvas sizing, visibility and fullscreen transitions, and the captures are retained for human review. This does not weaken the functional test results.
- Native Tauri visual capture for this refinement was not re-run with a fresh snapshot hook; the Phase 04 native WKWebView verification (map, network, resize, workers) remains valid and unchanged in behavior. Widget fullscreen is verified in Chrome only.
- Performance/FPS remain unmeasured (Phase 07 owns benchmarks).
- The Android shell is verified to build and lint but is not yet a functional dashboard; Android UI, Room and analytics remain Phase 05.

## Phase 04 desktop map and network integration

Completed on 2026-12-17. This phase replaced the Phase 03 map and network rendering-pending slots with interactive MapLibre GL JS and Sigma.js/Graphology renderers in the existing workbench. Phase 03 workspace structure, charts, filters, records, inspectors and file workflows were preserved. Anti-Slop 4.1.1 core, UI, Human, Copywriting and Code were loaded and applied in `during` mode. Ruflo MCP tools were unavailable in this session.

### Completed tasks

- Added local-only MapLibre GL JS 6.22 rendering from bundled Natural Earth country and province GeoJSON assets, using generated semantic map tokens for land, boundaries, density and choropleth colors. A local worker URL is set explicitly; no online tiles, glyphs, sprites or provider logos are loaded. Attribution “Boundaries: Made with Natural Earth.” stays visible in the map footer. Updated the Tauri CSP to allow same-origin/blob workers and data/blob images for local rendering.
- Map filters update the clustered activity source, point source and enriched province source in place with `setData`, and update the stepped region fill expression; the map instance and canvas persist across layer switches and filter changes. Markers mode shows count-labeled DOM cluster buttons and single activity points; clicking a cluster expands it, clicking a single point selects the activity and opens the accessible detail popup and shared inspector. Density mode shows a grayscale heatmap with “Relative activity density” Low/High legend; Regions mode shows a stepped regional choropleth with count-range legend; zoom in/out and Fit activity locations use accessible controls. Zero matches show the explicit empty state with Clear filters; zero-activity datasets show their message; startup/renderer failures show a labelled Retry state.
- Added Sigma.js 4.1 GPU rendering over a Graphology presentation graph: assets are circles, facilities are squares, node size is bounded and encodes degree, shared-service edges are solid, coordination edges are dashed, edge width encodes weight, and selected/neighbor/emphasis states add rings, labels and emphasized incident edges while de-emphasizing others. Node search jumps to and selects a node; reset/zoom controls are present; isolated nodes and zero-link datasets render without invented links.
- Kept retained node positions in a node-ID cache seeded from the Rust deterministic positions. Topology changes rebuild the graph in place via `setGraph` and run a bounded ForceAtlas2 worker (60 iterations, or 24 above 600 nodes) using `linLogMode` and Barnes-Hut above 100 nodes; layout stops from a graph update counter with a timer fallback, spreads horizontally for the wide panel, and caches settled positions. Unmount stops/kills the worker and Sigma canvas. Selection never starts layout and never refetches the workspace.
- Wired the existing Rust `get_node_detail` command through Zod contracts and the Tauri service. The store now tracks record and node detail requests separately and rejects superseded node detail responses. The network inspector shows degree, centrality, component size and connected entity IDs; neighbor buttons and map/table/graph selection reuse the same typed IDs and inspector.
- Kept all four panels legible at 1440×900 and 1024×768 with a compact chart option path for short heights, raised the map/network row within the existing adaptive grid, moved map/network legends and map attribution into panel footers, and preserved the 480×820 stacked reflow with no document overflow. Added unit and integration coverage, including a benchmark smoke run and worker termination on dataset remount.

### Requirements and acceptance evidence

| Item | Evidence |
| --- | --- |
| P0-04 map | Native WKWebView and Chrome rendered real filtered markers/clusters, expanded clusters, marker popup/selection, grayscale density heatmap and regional choropleth with legends and Natural Earth attribution. Map instance/canvas stayed the same across mode and filter changes. |
| P0-05 network | Real nodes/edges rendered by Sigma/Graphology; node search selected Jakarta service hub 1 (F-1) and showed Degree 9, Centrality 0.040, Component 224 entities, 9 connected asset IDs; neighbor selection moved to Asset A-1; isolated fixture with zero links showed nodes and “No explicit links in this scope.” |
| P0-06 shared scope | Filtering to Bali + Inspection updated KPIs, map, network and records; selected Jakarta asset was cleared with both inspectors hidden; canvas identities persisted. |
| P0-13 workbench | Captures and tests at 1440×900, 1024×768, 1920×1080 and 480×820 show four panels, controls and labels; maximize/restore preserves mounted map/graph. |
| P0-15 backend | `get_node_detail` regression test plus existing 15 Rust tests passed; Rust remains authoritative for graph metrics and edges. |
| P0-17/18 design | Only monochrome semantic tokens; shape, size, dash, solid/thickness, ring and count encodings; text/icon statuses; legends visible. |
| P1-04 tests | 16 unit tests and 8 browser integration tests passed, including benchmark smoke (12,000 activities, 1,284 entities, 2,399 links) and worker cleanup. |

### Changed files

- Added `desktop/src/features/geospatial/{MapPanel.tsx,boundaries.ts,mapData.ts,mapData.test.ts}` and `desktop/src/features/network-graph/{NetworkPanel.tsx,graphModel.ts,graphModel.test.ts}`; removed the Phase 03 placeholder `MapSlot.tsx` and `NetworkSlot.tsx`.
- Updated `desktop/src/entities/contracts.ts`, `src/services/desktop.ts`, `src/stores/workbench.ts`, `src/stores/workbench.test.ts`, `src/pages/workspace/WorkspaceBody.tsx`, `src/features/filters/ScopeCaption.tsx`, `src/features/analytics/chartOption.ts` and `src/styles/app.css`.
- Updated `desktop/package.json`, `pnpm-lock.yaml`, `pnpm-workspace.yaml`, `vite.config.js` (map/network chunk splitting), `src-tauri/tauri.conf.json` (CSP workers/images), `desktop/tests/bridge.ts`, `desktop/tests/workbench.spec.ts` and added `desktop/tests/phase04.spec.ts`.
- Updated `README.md`, `desktop/README.md`, `docs/ARCHITECTURE.md`, `docs/DESKTOP_IPC.md`, `docs/PROGRESS.md`; added `docs/testing/PHASE_04.md` and `docs/screenshots/phase-04/` including browser and native captures.
- Added pinned frontend dependencies: `maplibre-gl` 6.22.0, `sigma` 4.1.2, `graphology` 0.26.0, `graphology-layout-forceatlas2` 0.10.1, `@sigma/node-border` 4.0.1.

### Verification run on 2026-12-17

- `pnpm install --frozen-lockfile` passed.
- `pnpm typecheck` and `pnpm lint` passed.
- `pnpm test` passed: 3 files, 16 tests (workbench 7, map adapters 4, graph model 5).
- `GEOOPS_CAPTURE=$PWD/../docs/screenshots/phase-04 pnpm test:integration` passed: 8 Playwright tests. Phase 04 tests covered map layers/cluster expansion/marker click/popup/filter sync/empty states, network search/selection/neighbor navigation/filter exclusion/isolated import, benchmark smoke, compact 1024×768 and 480×820, and blob-worker termination on dataset remount, alongside the 4 preserved Phase 03 tests.
- `pnpm build` passed with map, network, charts and app chunks split; Vite still reports upstream `"use client"` annotation warnings and the minified chunk-size advisory.
- In `desktop/src-tauri/`: `cargo fmt --check`, `cargo check --locked`, `cargo clippy --locked --all-targets -- -D warnings` and `cargo test --locked` passed (15 Rust tests).
- Shared checks passed: dataset generation drift, token/style generation drift, dataset/resource validation, 5 Node contract tests and Python 36-row CSV round-trip.
- `CARGO_PROFILE_DEV_DEBUG=0 CARGO_INCREMENTAL=0 pnpm tauri build --debug --bundles app -- --locked` produced `GeoOps.app (32.44 MiB)`; the final app launched and created its native window. Temporary WKWebView snapshot diagnostics used for native captures were removed before this final locked build.
- Native WKWebView checks: real WebGL map and Sigma render at 1024×768 and after resize to 1440×900; native DOM diagnostics found 2,000 activity locations, 224 entities/399 links, 3 compact-width clusters expanding to 4 (Chrome 4 → 9), network search returning F-1 and all connected IDs, selection switching to A-1, density/regions toggles, and no page errors. The FA2 worker stopped after its bounded iterations.

### Known issues and limits

- Native verification covers macOS arm64 only; Windows/Linux and physical Android remain unverified.
- The map uses bundled Natural Earth boundaries only; no optional online detailed tile provider was added. Local fallback therefore has no network tile failure path; renderer failure states are covered.
- Performance/FPS were not measured in this phase; benchmark smoke run verified rendering/interaction for 12,000 activities, 1,284 graph entities and 2,399 links. Phase 07 owns measured benchmarks.
- Native visual capture requires a snapshot hook or screen-recording permission; the temporary diagnostic is removed from source. WKWebView throttles MapLibre's initial render frames if the app window is not active; activating the app restores rendering.
- Vite reports upstream `"use client"` annotation warnings and the existing minified chunk-size advisory; host-level performance measurement remains later-phase work.
- **Phase 05 is next, pending explicit authorization. Stop after Phase 04.**

## Phase 03 · UI/UX and layout refinement

Completed on 2026-12-17. This pass refined the desktop workbench without changing Rust commands, data contracts or Phase 03 behavior. Anti-Slop 4.1.1 core, UI, Human, Copywriting and Code were loaded and applied in `during` mode. Ruflo MCP tools were unavailable in this session.

### Changes implemented

- Rebuilt the presentation layer on shadcn/ui primitives installed through the CLI and customized to the eight monochrome tokens: Button, Input, Select, Combobox, Calendar, Popover, Dialog, Sheet, Table, Tooltip, Skeleton, Separator, Empty and Sonner. Tabs, Dropdown Menu and Resizable were left out because both chart data tables stay visible, actions are direct and the adaptive workspace uses CSS Grid and Flexbox.
- Reorganized the frontend into `pages/workspace`, feature folders (`dashboard`, `filters`, `analytics`, `data-table`, `geospatial`, `network-graph`, `dataset-import`, `data-export`), `entities`, `stores`, `services` and `shared` layout, UI, hooks and lib modules. Tauri IPC remains in `services/desktop.ts`; Zod schemas and domain types moved to `entities/contracts.ts`; Zustand remains the global state owner.
- Refined the application header, 32px filter toolbar (styled date fields with Calendar popovers, Select for category, searchable Combobox for region, Apply and Clear), committed-scope caption and compact KPI band with a 48px dark rule over Activities.
- Redesigned the adaptive workspace: compact overview row, near-even lower row favoring records around 1024px and charts at wider sizes, stacked Charts and Records at 920px and below, two-column fields and KPIs at 576px, internal panel scrolling and no document-level overflow.
- Refined ECharts sizing: ResizeObserver updates the existing canvas without recreation, category height is clamped to 176–200px, trend canvas caps at 480px, labels and tooltips use the shared font and monochrome roles, and PNG export still reads the live chart.
- Refined TanStack Table: 32px rows, fixed ID/date/status columns, elastic Asset/Category columns, sticky header at the internal scroller top, search field, sortable headers, page count, fixed footer, internal horizontal scrolling at narrow widths, empty/loading/error states using Empty and Skeleton, and full text in the inspector with title fallback.
- Separated panel maximization from native full screen. Maximize hides other panels with `hidden`, keeps charts, table scroll and filters mounted, and restores through the Restore control or Escape. Native dialogs and Sheets focus their headings, close on Escape and return focus to their opener.
- Investigated native macOS full screen. Window bounds measured 1512×949 logical pixels on a 1512×982 display, matching the 33px notch/menu-bar safe area reserved by macOS. This is expected operating-system behavior, not an application layout defect, so native decorations and Tauri window settings were left unchanged. The shell fills the WebView viewport with `100dvh` and no blank gaps or document overflow.

### Files modified

- `desktop/src/entities/contracts.ts`, `src/services/desktop.ts`, `src/stores/workbench.ts`, `src/stores/workbench.test.ts` and `src/app/App.tsx`.
- `desktop/src/pages/workspace/WorkspacePage.tsx` and `WorkspaceBody.tsx`.
- `desktop/src/features/{dashboard,filters,analytics,data-table,geospatial,network-graph,dataset-import,data-export}/` replacing `src/features/workbench/`.
- `desktop/src/shared/components/ui/*` (shadcn primitives), `src/shared/components/layout/*`, `src/shared/hooks/*` and `src/shared/lib/format.ts`; removed `src/shared/ui.tsx` and `src/shared/format.ts`.
- `desktop/src/styles/app.css`, `desktop/package.json`, `desktop/pnpm-lock.yaml`, `desktop/components.json`, `desktop/tsconfig.json`, `desktop/vite.config.js` and `desktop/tests/workbench.spec.ts`.
- Updated `desktop/README.md`, `DESIGN.md`, `docs/ARCHITECTURE.md`, `docs/testing/PHASE_03.md`, this tracker, `docs/screenshots/phase-03-refinement/` and the Phase 03 screenshot note. Rust source and commands are unchanged.

### Phase 03 refinement checks

- In `desktop/`: `pnpm install --frozen-lockfile`, `pnpm typecheck`, `pnpm lint`, `pnpm test` (6 Vitest tests), `GEOOPS_CAPTURE=$PWD/../docs/screenshots/phase-03-refinement pnpm test:integration` (4 Playwright tests) and `pnpm build` passed.
- In `desktop/src-tauri/`: `cargo fmt --check`, `cargo check --locked`, `cargo clippy --locked --all-targets -- -D warnings` and `cargo test --locked` passed (15 tests).
- `CARGO_PROFILE_DEV_DEBUG=0 CARGO_INCREMENTAL=0 pnpm tauri build --debug --bundles app -- --locked` produced the final macOS arm64 debug app.
- Shared checks passed: dataset generation drift, token/style generation drift, dataset validation, five Node contract tests and the Python CSV round-trip.
- Visual QA inspected Chrome at 1024×768, 1440×900, 1920×1080 and 480×820 plus actual Tauri WKWebView captures at 1024×768, 1440×900 and native full screen. Current captures are indexed in [the refinement screenshots](screenshots/phase-03-refinement/README.md). A pixel scan found zero chromatic pixels across all browser and native captures.

### Screenshot evidence

- Browser captures: `browser-1024x768-populated.png`, `browser-1440x900-populated.png`, `browser-1920x1080-populated.png`, `browser-1440x900-filtered.png`, `browser-1440x900-inspector.png`, `browser-1440x900-dataset.png`, `browser-1024x768-maximized-charts.png`, `browser-1024x768-maximized-records.png`, `browser-empty.png`, `browser-loading.png`, `browser-load-error.png`.
- Native Tauri WKWebView captures: `native-1024x768.png`, `native-1440x900.png`, `native-fullscreen.png`. Native captures were taken through a temporary WKWebView snapshot diagnostic in the debug build and the diagnostic was removed before the final locked build.

### Known limitations and remaining issues

- The native full-screen black strip above the window on notched Macs is OS-reserved safe area and remains visible by design; replacing native full screen with a borderless window was intentionally rejected.
- Map and network panels remain labeled rendering-pending slots with real scoped counts. Phase 04 owns MapLibre and Sigma.js rendering and interaction.
- Vite reports upstream `"use client"` annotation warnings from shadcn dependencies and the existing minified chunk-size advisory. Performance measurement and code splitting remain later-phase work.
- Native file import/export behavior was verified in the earlier Phase 03 checkpoint and binary contract unchanged; this refinement's native capture verified startup and layout with the real Rust backend. Browser tests cover the refined controls through the IPC stand-in.
- **Phase 04 is next, pending explicit authorization.**

## Phase 03 initial desktop workbench

Completed on 2026-12-17. The Tauri app now opens to the desktop workbench and uses the Phase 02 Rust engine. Anti-Slop 4.1.1 core, UI, Human, Layoutmobile, Copywriting and Code were applied in `during` mode. The [delivery audit](testing/PHASE_03.md) records the visual and interaction checks. Ruflo MCP tools were unavailable in this session.

| Phase 03 acceptance item | Evidence and requirement trace |
| --- | --- |
| Dashboard and analytical layout | A KPI strip shows activity count and prior-period comparison when available, distinct assets, covered regions and relationships. Live ECharts trend and category charts use grayscale, labeled axes, legends and a keyboard-accessible values view. At 1440×900 and 1024×768, the two charts and the map and network slots appear with the workbench controls. The smaller layout keeps record pagination in view and lets users maximize the charts or table. Covers P0-03 and the composition portion of P0-13. |
| Global scope, table and inspector | The committed Jakarta date, category and region scope drives KPIs, charts, slot counts and records. Search, sort and pagination run in Rust with table-local state. Selecting a record or its linked asset opens the inspector without changing the scope. Request identity checks reject superseded results. Covers P0-06–08 and the desktop IPC portion of P0-15. |
| Native import and export | The macOS app imported the previewed GeoJSON (36 activities, 21 links) and CSV (36 activities, zero links). Discard, dialog cancellation and invalid CSV preserved the active data. The native save dialog exported all 496 Inspection matches while the table was on page two. The reopened CSV had 19 columns and 496 unique records. Both chart PNGs decoded and contained the rendered charts. Covers P0-14 and P0-16. |
| Interaction states and evidence | Verified loading, startup error and retry, zero scope matches, empty search, keyboard focus return, accessible chart values and compact reflow. [Screenshots](screenshots/phase-03/README.md) use a browser-only IPC stand-in. Dialogs, filtering, inspection and file contents were checked separately in the packaged macOS WKWebView. Covers the Phase 03 portions of P0-09 and P0-13. |

### Phase 03 checks

- `pnpm install --frozen-lockfile`, `pnpm typecheck`, `pnpm lint`, `pnpm test` (6 tests) and `GEOOPS_CAPTURE=1 pnpm test:integration` (3 Playwright tests) passed in `desktop/`.
- `cargo fmt --check`, `cargo check --locked`, `cargo clippy --locked --all-targets -- -D warnings` and `cargo test --locked` passed in `desktop/src-tauri/`. All 15 Rust tests passed, including the registered IPC and PNG validation checks.
- `CARGO_PROFILE_DEV_DEBUG=0 CARGO_INCREMENTAL=0 pnpm tauri build --debug --bundles app -- --locked` produced and launched the macOS arm64 debug app. The [verification record](testing/PHASE_03.md#click-through-and-artifacts) includes the native file and filter results.
- Shared dataset and token drift checks, dataset/resource validation, five Node contract tests and the Python CSV round-trip passed.

### Phase 03 changed files

- `desktop/src/app/App.tsx`, `src/features/workbench/`, `src/services/`, `src/shared/`, `src/stores/`, and `src/styles/app.css` hold the workspace, typed IPC, state and UI styling.
- `desktop/src-tauri/` adds dataset filter choices, page asset labels and native chart PNG saving to the existing commands. The shared v1 schema documents the optional page labels.
- `desktop/package.json`, `pnpm-lock.yaml`, `vite.config.js`, `eslint.config.js`, `playwright.config.ts`, and `tests/` configure the prescribed frontend stack and automated checks. `.gitignore` excludes generated Playwright results.
- Updated the root and desktop READMEs, [architecture](ARCHITECTURE.md), [desktop IPC](DESKTOP_IPC.md), and this tracker. Added the [audit](testing/PHASE_03.md) and [screenshots](screenshots/phase-03/README.md).

### Phase 03 limits and next phase

- The map and network panels are labeled rendering-pending slots with real scoped counts. Phase 04 owns interactive MapLibre and Sigma/Graphology rendering and verification.
- Native verification covers macOS arm64. Imports are session-scoped. Vite reports upstream Zod annotation warnings and a size advisory for the minified chart bundle. Performance measurement is scheduled for Phase 07.
- **Phase 04 is next, pending explicit authorization.**

## Phase 02 desktop Rust backend

Completed on 2026-12-17. Phase 02 adds the desktop analytics and file services behind the existing shell. The desktop Rust process loads the bundled synthetic dataset, validates incoming records against the shared v1 contract, and keeps one immutable active dataset revision. Anti-Slop 4.1.1 core, Copywriting and Code were applied to display messages and implementation comments. Ruflo MCP tools were unavailable in this session.

| Phase 02 acceptance item | Evidence and requirement trace |
| --- | --- |
| Deterministic workspace results | Rust fixture tests passed for Jakarta day boundaries, equal-period comparison, zero baseline, stable category and region counts, per-unit values, and shared marker, graph and table membership. The 12,000-activity fixture produced 1,284 visible nodes and 2,399 explicit links with identical serialized snapshots on repeat. Covers backend portions of P0-03–07 and P0-15. |
| Records, graphs, and request identity | Tests covered record/asset/facility references, table-only search and sorting, isolated nodes, degree/centrality, neighbors and components. A threaded test rejected late work, and the native harness rejected a stale page after activating an import. Covers backend portions of P0-05–09 and P0-15. |
| Native file workflow | In a temporary macOS Tauri WebView harness, the native picker previewed the 36-record GeoJSON with 21 explicit links, then committed it. A CSV preview showed zero inferred links. Discard and cancellation preserved the active revision. Saving the June scope through the native dialog produced 19 CSV columns and exactly `EV-4`, `EV-3` and `EV-2`, with 60 minutes and 6 items on reopening. Rust tests separately verified malformed files, file sizing, formula protection, and atomic export rollback. Covers P0-14 and the CSV part of P0-16. |
| Registered IPC and contract | [Desktop IPC](DESKTOP_IPC.md) documents the ten registered commands, native dialog outcomes, error codes and the Phase 03 request identity rules. A Tauri IPC routing test exercised real registered handlers with the framework's test runtime. Both the temporary macOS WebView and packaged temporary Tauri harness called the Rust engine through real IPC. |

### Phase 02 checks and changed files

- In `desktop/src-tauri/`, `cargo fmt --check`, `cargo check --locked`, `cargo clippy --locked --all-targets -- -D warnings` and `cargo test --locked` passed. Rust ran 14 tests. Build and test verification used `CARGO_PROFILE_DEV_DEBUG=0 CARGO_INCREMENTAL=0`.
- In `desktop/`, `pnpm tauri build --debug --bundles app -- --locked` passed, including its frontend type check and Vite build. The native QA window used a temporary local test page and the same Rust handlers. The project still builds the original Vite frontend.
- Shared dataset and token drift checks, dataset/resource validation, five Node contract tests and the Python CSV round-trip check passed.
- Updated `desktop/src-tauri/Cargo.toml`, `Cargo.lock` and `src/main.rs`. Added commands, domain, DTOs, error handling, file infrastructure, state, workspace/graph code under `src/application/`, and Rust fixture tests. Updated the desktop and shared READMEs, `docs/ARCHITECTURE.md`, and the v1 schema for optional per-unit totals. Added [desktop IPC](DESKTOP_IPC.md).

### Phase 02 limits and next phase

- Native verification covers macOS arm64. Windows and Linux dialog behavior remain unverified. The province catalog is the bundled Phase 01 snapshot and imported region codes must match it. Imports are session-scoped. The benchmark run verifies correctness and deterministic output shape, with performance measurement scheduled for Phase 07.
- Phase 03 continued with the desktop dashboard, global filters, activity table, inspector and file controls, including chart PNG export.

## Phase 01 repository foundations

Completed on 2026-12-17. Phase 01 delivers independent desktop and Android projects, local fixtures and resources, and the first real builds. The workspace started with Phase 00 documentation and existing ignored `.claude-flow/` metadata. Initialized local Git on `main` and kept the attachments outside the repository. Ruflo MCP tools were unavailable in this session.

| Phase 01 acceptance item | Evidence |
| --- | --- |
| Independent projects and build commands | [Root README](../README.md), [desktop](../desktop/README.md) and [Android](../mobile/README.md) describe the setup. Desktop uses a pnpm lock and Cargo lock. Android uses a checksum-pinned Gradle 8.13 wrapper, AGP 8.13.2, Kotlin 2.2.21, JDK 17 and SDK 36, with a resolved dependency lock. |
| Desktop frontend and Rust scaffold | `pnpm install --frozen-lockfile`, `pnpm typecheck` and `pnpm build` passed. `cargo fmt --check`, `cargo check --locked` and `cargo clippy --locked --all-targets -- -D warnings` passed. `pnpm tauri build --debug --bundles app -- --locked` produced the macOS arm64 debug app. The native `tauri://localhost` WebView showed the bundled metadata and the provenance disclosure opened and closed. |
| Android scaffold | `./gradlew :app:assembleDebug :app:lintDebug` produced a signed debug APK and the locked build repeated with `--offline`. ADB installed it on an API 36 emulator. With airplane mode enabled, the shell cold-started, showed the bundled source and WIB time zone, opened provenance via keyboard, and closed it via tap. Reviewed normal portrait and compact portrait at 200% font scale. `:app:testDebugUnitTest` reported `NO-SOURCE`. Android behavior evidence is the emulator smoke check. |
| Deterministic data and schema | `node scripts/generate-datasets.mjs --check`, `node scripts/validate-datasets.mjs`, `node --test scripts/contracts.test.mjs`, and `python3 scripts/validate-csv-sample.py` passed. Five Node tests cover date boundaries, clean and malformed contracts, graph invariants and benchmark fixture size. CSV round-tripped all 36 fixture rows. The generated sets contain 36, 2,000 and 12,000 activities and 21, 399 and 2,399 explicit edges, respectively. |
| Bundled resources and design system | Verified font/OFL and Natural Earth checksums, license records, shape files, local style and packaged resources. `node scripts/generate-tokens.mjs --check` passed for CSS, Compose, Android launch XML and style JSON. The [Anti-Slop delivery gate](testing/PHASE_01.md) records native evidence, desktop reflow, keyboard focus, browser retry and the grayscale palette. |

### Phase 01 changes

- `desktop/` now contains the React/Vite shell, TypeScript and pnpm configuration, local typography and tokens, the Tauri v2 Rust entry point, resource mapping and Cargo lockfile.
- `mobile/` now contains one Android app module with Compose/Material 3, the native dataset shell, Gradle wrapper/lockfile, SDK configuration and shared packaging tasks.
- `shared/` contains the v1 JSON Schema, data and samples, one semantic token source, a local administrative style with country/province files, bundled Plus Jakarta Sans and resource/license manifest. `scripts/` contains deterministic generation and validation plus source fixture tests.
- Added root and platform READMEs and the [Phase 01 audit](testing/PHASE_01.md). Updated [project instructions](../AGENTS.md) and [architecture](ARCHITECTURE.md) to identify actual foundation entry points.

### Known limits and next phase

- The desktop and mobile outputs are debug shells. Verification covers macOS arm64 and an API 36 emulator. Physical Android, other desktop targets and an Android release build remain unverified.
- Vite emits non-blocking upstream Zod annotation warnings. Android lint may report upgrade advisories for the intentionally pinned, verified toolchain. No network or street tiles are required by the default resources. Natural Earth's v5.1.2 map contains 33 historical province features, so the fallback predates newer administrative splits.
- The benchmark dataset covers 12,000 map records and 1,200 assets. Rendering performance and feature QA await the map and graph implementations. The shell's offline test covers packaged metadata. Room, location and offline map rendering are future phase gates.

## Phase 00 · Project context, scope and visual direction

Complete on 2026-12-17. Scope is documentation and low-fidelity wireframes. Application source, repository initialization, dependency installation and build verification begin with an authorized implementation phase.

| Acceptance item | Result and evidence |
| --- | --- |
| Inspect workspace and toolchain | Inspected a folder with pre-existing `.claude-flow/` metadata and no Git checkout. Recorded observed versions and Android host readiness below. |
| Read both sources | Read `GeoOps-Codex-Playbook.md` and extracted all five pages of `Test - Mobile Desktop Developer.pdf` with macOS PDFKit. Reconciled brief requirements, playbook choices, exact weights and submission terms in [REQUIREMENTS.md](REQUIREMENTS.md). Excluded the PDF's embedded AI-directed instruction. The attachments remain in their supplied private Downloads location. |
| Confirm upstream Anti-Slop availability | The enabled `antislop@anti-slop` plugin is version `4.1.1`. Its cached checkout origin matches `miqdadbadjuber/anti-slop`, and `git rev-parse HEAD` matches the install metadata at `823aa67efe896817bc6699769dd778f0dea04059`. The active skill catalog lists and the filesystem contains readable `antislop`, `antislop-ui`, `antislop-human`, `antislop-layoutmobile`, `antislop-copywriting` and `antislop-code` files. No installation was needed. UI delivery checks are for the implementation phases. |
| Establish project context and design | Added [AGENTS.md](../AGENTS.md), [DESIGN.md](../DESIGN.md), and standalone [exploration](EXPLORATION.md) with personas, stories, flows, wireframes and platform rationale. |
| Establish architecture and traceability | Added [architecture](ARCHITECTURE.md), [requirements](REQUIREMENTS.md) and eight [ADRs](adr/README.md). Selected an activity-density heatmap, undirected explicit links, Jakarta calendar boundaries, native Compose Canvas for the graph and a local administrative map fallback. |
| Record what was verified and stop | The matrix contains 22 P0 requirements and six P1 items. At the Phase 00 gate the implementation phases were pending. |

### Phase 00 host readiness and actual checks

| Check | Observation |
| --- | --- |
| `git status --short --branch`, workspace file inventory | Git 2.54.0 is available. The folder is outside a Git repository. Pre-existing `.claude-flow/` metadata is outside the Phase 00 deliverables. Ruflo MCP discovery exposed no matching tools in this session. |
| `sw_vers`, `uname -m`, `xcode-select -p`, `xcodebuild -version`, `xcrun --sdk macosx --show-sdk-version` | macOS 27.2.1, arm64, Xcode 27.0 and macOS SDK 27.0. Active developer directory is the Xcode installation. |
| `node --version`, `pnpm --version` | Node 22.23.4 and pnpm 12.3.4. Node meets the documented Vite minimum for the 22.x line. [Vite prerequisites](https://vite.dev/guide/). |
| `rustc --version`, `cargo --version`, `rustup target list --installed`, `rustup component list --installed` | rustc and Cargo 1.97.1. `aarch64-apple-darwin`, rustfmt and Clippy are present. Installed targets alone do not establish working cross-platform toolchains. [Tauri prerequisites](https://v2.tauri.app/start/prerequisites/). |
| `java -version`, `/usr/libexec/java_home -V`, `command -v gradle` | Shell uses Temurin JDK 17.0.15, and JDK 24.0.1 is also installed. `JAVA_HOME` is unset. No system Gradle or project wrapper is available. A documented candidate for Phase 01 is AGP 8.13 with Gradle 8.13 and JDK 17 for API 36, subject to the selected Kotlin/Compose versions and a real wrapper build. [AGP compatibility](https://developer.android.com/build/releases/agp-8-13-0-release-notes). |
| `sdkmanager --version`, SDK directory listing | Android Studio and the SDK are installed. The SDK is under `~/Library/Android/sdk` and `ANDROID_HOME` and `ANDROID_SDK_ROOT` are unset. SDK manager 19.0, SDK platform 36 and build-tools 35.0.0, 36.0.0, 36.1.0 and 37.0.0 are available. Phase 01 can point the project at this SDK locally. |
| `adb version`, `adb devices -l`, `emulator -version`, `emulator -list-avds` | ADB 37.0.3 and emulator 37.3.10.0 are available. AVDs and API 35/36/37 system images are installed. ADB listed no connected target. Emulator boot, installation and native rendering remain unverified. |
| `df -h .` | The APFS data volume reported about 9.5 GiB available. Gradle/Cargo dependencies and emulator artifacts may need additional capacity. |
| Document verification | A local Python check passed for all 15 Markdown files, 27 local links, eight indexed ADRs, 22 P0 and six P1 IDs, six grading weights totaling 100%, the exact palette and documented text and state contrast pairings. Application builds, UI audits, screenshots, package outputs and benchmarks await implementation. |

### Phase 00 files added

- `AGENTS.md` and `DESIGN.md`.
- `docs/REQUIREMENTS.md`, `docs/ARCHITECTURE.md`, `docs/EXPLORATION.md`, and `docs/PROGRESS.md`.
- `docs/adr/README.md` and eight numbered ADRs, indexed [here](adr/README.md).

## Phase sequence

- The exact submission date depends on when the brief was received and the invitation's working-day calendar. Application deliverables, repository hosting, video and submission have their own completion evidence.

| Phase | State and completion target |
| --- | --- |
| 00 | Complete. Phase context, source-linked requirements, design, exploration and architecture decisions. |
| 01 | Complete. Independent builds, contract definitions, fixtures, import samples, licensed resources, generated tokens and native shell checks. |
| 02 | Complete. Rust analytics, native commands and file processing verified with fixtures and a macOS WebView. |
| 03 | Complete. Desktop dashboard, shared filter workspace, activity inspector, native file workflow and automated and visual verification. |
| 04 | Complete. Desktop MapLibre and Sigma/Graphology rendering, layout/search/selection, CSP workers, tests and native/browser verification. |
| 05 | Complete. Native Kotlin/Compose Android foundation, Room seeding, shared-filter analytics, dashboard, Data, detail, filter sheet, Settings, navigation, offline verification, emulator tests, and UI/UX refinement quality gate with before/after review. |
| 06 | Complete. Android MapLibre map, native Compose Canvas graph, foreground Nearby, offline airplane-mode verification, unit/Room/Compose tests, accessibility/font-scale fixes and screenshot evidence. |
| 07 | Complete. P0 audit, P1 light/dark appearance, timeline playback, comparison, P1 tests and measured performance recorded above; P1-05 CI deferred to Phase 08 and external verification limitations remain. |
| 08 | Pending. CI, builds, README, submission artifacts and demo evidence. |
