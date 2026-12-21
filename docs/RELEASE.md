# GeoOps 0.1.0 release manifest

Phase 08 verification on 2026-12-19. Release build source: `a838d94` (includes desktop timeline fix `92a13eb`), built from a detached clean checkout. Android and shared sources are unchanged from the verified starting baseline `d36c714`. Build dependencies were resolved against the checked-in lockfiles using the local package caches. The archived outputs under `release/phase-08/` predate the [Android timeline playback refinement](performance/PHASE_07.md#android-timeline-playback-refinement-reopened-phase-07-2026-12-19). For the updated video and APK provenance, see the [December 21 demo refresh](#demo-refresh-2026-12-21).

| Artifact | Bytes | SHA-256 |
| --- | ---: | --- |
| `GeoOps-0.1.0-debug.apk` | 71,639,626 | `8ed15503c415b2e8e094f2552ed143ee07c99df0e3ce2c5ce692f4aa54c5a7a9` |
| `GeoOps-0.1.0-macos-arm64.zip` | 5,163,804 | `c60c790a83b58a031f0dd8495ab7b8c519cd02a2af663d06caabddb986b60cd6` |
| `GeoOps-0.1.0-native-demo.mp4` | 41,923,463 | `fd35a01960b49fea8f3dfefda3a210b315e028ae07f0d7a218149d178079a3d7` |
| `GeoOps-Android-demo.mp4` (Android chapter source) | 8,587,157 | `3c109a748f9b32acedae47dfd11db0b645459abb033547fe5e493986b220638b` |

The debug APK identifies `com.geoops.app`, version code `1`, version `0.1.0`, minSdk 26 and targetSdk 36. Build Tools `aapt dump badging` and `apksigner verify --verbose` confirmed metadata and a valid v2 debug signature. `adb install -r` succeeded and `adb shell am start -W -n com.geoops.app/.MainActivity` reported a cold launch on `Ech0_QR_v2_API36`. The app showed the 2,000-activity dataset.

The ZIP contains the arm64 `GeoOps.app` and its bundled data. `ditto -x -k` extracted it, `cmp` verified the executable, and the extracted bundle launched into WKWebView and loaded its bundled dataset via Rust IPC. The local binary has a linker ad hoc signature. It has no Developer ID signing or notarization. The [desktop build guide](../desktop/README.md) is the reproducible macOS delivery path.

`GeoOps-0.1.0-native-demo.mp4` is a **3:49.5** (229.5-second) 1280×720 H.264/AAC MP4 with synthesized English narration. The [review notes](REVIEW.md#four-minute-recording-outline) give the chapter timestamps. It uses real native-app footage: the packaged macOS app recorded with `screencapture -v -C -k -R36,34,1440,902` in a clean temporary session folder (real native open/save panels), and the installed debug APK recorded with `adb shell screenrecord`. Title, chapter headers and the Android-side legend were composited in the script in the temporary workspace; no app screen or dialog was simulated. The desktop recording visibly exercises Category filtering, map layers, cluster expansion, network search/inspectors, Timeline Escape/focus restore, Comparison, Appearance, CSV preview/import/restore and native CSV/PNG exports. AVFoundation reopened the final MP4 and decoded frames across all six segments; the extracted audio had speech-level signal in every narration span and the file re-decoded at 229.5 seconds with both video and audio tracks.

The silent Android chapter is 64 seconds at 720×1600. It records the installed APK with `adb shell screenrecord`: Home, Timeline with 2× playback, pause/reset/close, map density, Nearby with a simulated fix, a node with three links, and offline force-stop/relaunch into `EV-240` with no active default network. AVFoundation reopened the trimmed output and decoded frames from the chapter for review.

## Verification

**137 tests passed** across the release checks: 5 shared, 29 Vitest, 24 Playwright, 15 Rust, 42 Android JVM and 22 Android instrumentation. One opt-in Rust timing test was ignored by the default command. The environment was a macOS 27.2.1 arm64 host, Xcode 27.0, Node 22.23.4, pnpm 12.3.4, Python 3.14, Rust 1.97.1, Chrome 159, Temurin JDK 17.0.15, Gradle 8.13 and an arm64 Android API 36 emulator.

| Directory | Commands | Observed result |
| --- | --- | --- |
| Root | `node scripts/generate-datasets.mjs --check`; `node scripts/generate-tokens.mjs --check`; `node scripts/validate-datasets.mjs`; `node --test scripts/contracts.test.mjs`; `python3 scripts/validate-csv-sample.py` | 6 data/sample and 4 token/style outputs matched. Schema, resource checksums, 5 tests and 36-row CSV parity passed. |
| `desktop/` | `pnpm install --frozen-lockfile`; `pnpm typecheck`; `pnpm lint`; `pnpm test`; `pnpm test:integration`; `pnpm build`; `pnpm tauri build --bundles app -- --locked` | Lockfile install, typecheck, lint, 29 unit tests, 24 Chrome tests with stand-in IPC, frontend build and native bundle passed. Vite emitted existing dependency directive/annotation and chunk-size warnings. |
| `desktop/src-tauri/` | `cargo fmt --check`; `cargo clippy --locked --all-targets -- -D warnings`; `cargo test --locked` | Format, Clippy and 15 tests passed. |
| `mobile/` | `./gradlew :app:lintDebug :app:testDebugUnitTest :app:assembleDebug :app:connectedDebugAndroidTest` | 42 JVM and 22 instrumented tests passed. Lint reported 0 errors and 29 advisories. |
| Native macOS | Launch the extracted app; activate Timeline; send Escape via System Events and read the AX tree | Baseline left playback open. The release app changed from 147 back to 2,000 activities, hid the panel and returned focus to Timeline. |
| Workflow | `actionlint` 1.7.12 on `.github/workflows/ci.yml` | Static validation passed. Hosted GitHub Actions run [50452925274](https://github.com/tedy69/geoops/actions/runs/50452925274) on commit `4173c8b` passed all four jobs (`shared`, `Desktop (macos-15)`, `Desktop (windows-2025)`, `android`) and uploaded `geoops-macos-arm64`, `geoops-windows-x64` and `geoops-android-debug`. Two CI repairs preceded it: `dcd0e3d` locates Android `sdkmanager` on hosted runners, and `4173c8b` normalizes CSV line endings in a Windows Rust test. Android instrumentation remains a local emulator check; Windows native runtime was not exercised. |

The [visual gate and matched captures](screenshots/phase-08/README.md) document playback after Escape in both themes and emulator Home. The [Phase 07 audit](testing/PHASE_07.md) and [performance report](performance/PHASE_07.md) remain the evidence for prior feature, accessibility and stress checks. Windows/Linux native runtime and physical Android were not verified. Emulator GPS was simulated. TalkBack activation was exercised earlier; exact utterances, a full VoiceOver walkthrough, per-process desktop GPU and compositor-presented FPS remain unverified. The Apple M4 host-GPU emulator met the Phase 07 workload's interaction targets, while SwiftShader missed them. Phase 08 did not rerun renderer benchmarks.

## Hosted repository and CI (2026-12-19)

The repository is hosted privately at [github.com/tedy69/geoops](https://github.com/tedy69/geoops) with `mobile/` and `desktop/` and `main` tracking `origin/main`; history was pushed without rewriting any commit. Hosted CI run [50452925274](https://github.com/tedy69/geoops/actions/runs/50452925274) for commit `4173c8b` passed `shared`, `Desktop (macos-15)`, `Desktop (windows-2025)` and `android`, and uploaded the macOS app archive, Windows NSIS installer archive and Android debug APK as workflow artifacts. The hosted workflow was repaired by `dcd0e3d` (Android `sdkmanager` path discovery and license/stub setup) and `4173c8b` (CRLF-normalized CSV fixture in the Rust rejection test); locally, `cargo fmt --check`, `cargo clippy --locked --all-targets -- -D warnings` and `cargo test --locked` passed with 15 tests and 1 ignored. Hosted Android instrumentation is not run in the workflow; the local API 36 emulator run remains the instrumentation evidence.

## Demo refresh (2026-12-21)

The [GeoOps v0.1.0 release](https://github.com/tedy69/geoops/releases/tag/v0.1.0) provides `GeoOps-0.1.0-native-demo-en.mp4` and the matching `GeoOps-0.1.0-debug.apk`. The video, **From Map to Field**, follows `EV-240` from desktop investigation to an offline Android relaunch. It has synthesized English narration, on-screen English captions and six chapters. See the [chapter times](REVIEW.md#four-minute-recording-outline).

The English MP4 is **4:00.02**, 1920×1080 at 30 fps, H.264/AAC, 9,038,496 bytes, SHA-256 `63c6bf4cc465478b65d1a7c3e95b595e98ffeb633b612b69354430e427a72085`. FFmpeg decoded all 7,200 video frames and the audio. All 33 captions were checked on rendered frames, the six chapter starts matched the chapter index, and AVFoundation reopened the exported file.

The first cut, with Indonesian narration, is archived locally as `release/demo-refresh/GeoOps-0.1.0-native-demo.mp4` (9,196,003 bytes; SHA-256 `cf9dcc98c14f0d68caa5adc40a24925e0c7430f75d748343411b04c6e14f5987`).

The macOS chapter re-edits the `a838d94` native footage; only desktop documentation and a Rust test differ between that commit and `4788c21`. The actual exported chart is shown and the companion CSV was read back with 2,000 data rows. The Android chapter was recaptured from `4788c21` using the `:app:assembleDebug` output at `mobile/app/build/outputs/apk/debug/app-debug.apk` (72,152,881 bytes; SHA-256 `949045d63330b5133aaf337fd23f2f23e476847c74731d724a4e35fff886de38`). `aapt dump badging` confirmed `com.geoops.app` 0.1.0, minSdk 26 and targetSdk 36; `apksigner verify --verbose` confirmed v2 debug signing. `adb -s emulator-5554 install -r` and `adb -s emulator-5554 shell am start -W -n com.geoops.app/.MainActivity` passed on the API 36 emulator. Nearby used simulated location. In airplane mode with Wi-Fi off, `dumpsys connectivity` showed no active default network before the force-stop/relaunch and after opening `EV-240`.

## Phase 08 acceptance

| ID | Local evidence | Remaining |
| --- | --- | --- |
| P0-01, P0-06, P0-13, P1-02, P1-04 | Both native apps built and launched; keyboard dismissal, cancellation, scope and focus regression tested. | Platform and assistive-technology limits above. |
| P0-19 | Reviewed the standalone exploration against the brief: personas and needs, priorities, flows, wireframes and platform rationale are present. | None for the document. |
| P0-20 | Both source trees, README, build guides, architecture and decisions are present. Verified build instructions from a clean checkout. Follow-up 2026-12-19: private GitHub repository hosted at `tedy69/geoops` with `main` pushed. | Grant reviewer access and submit the link externally. |
| P0-21 | Debug APK and macOS package produced and launch-checked. The [demo refresh](#demo-refresh-2026-12-21) combines the original native macOS recording with a fresh recording of the current Android build. Hosted CI produced macOS, Windows and Android workflow artifacts for `4173c8b`. | Reviewer access and submission remain external. |
| P0-22 | [Review prep and deadline rules](REVIEW.md#submission-handoff) are recorded. | Candidate review, receipt/deadline confirmation, granting reviewer access and submission email remain external. |
| P1-05 | [Workflow](../.github/workflows/ci.yml) validates shared inputs, builds macOS/Windows desktop and Android, and uploads platform artifacts on success. Hosted run `50452925274` on `4173c8b` passed all four jobs and produced all three artifacts. | Hosted Android instrumentation is not run (local emulator evidence above); Windows installer is built by CI but the Windows native runtime was not exercised. |
