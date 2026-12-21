# GeoOps review and demo

The [exploration](EXPLORATION.md) is the standalone design deliverable: three personas, eight prioritized stories, four task flows, desktop and Android wireframes, and the reasons for splitting work between platforms. The [requirements](REQUIREMENTS.md), [Phase 07 implementation audit](testing/PHASE_07.md) and [release manifest](RELEASE.md) connect those choices to test and runtime evidence.

## Code walkthrough

| Review question | Start here | What to show |
| --- | --- | --- |
| How does one filter update the desktop workbench? | `desktop/src/stores/workbench.ts`, `desktop/src/services/desktop.ts`, `desktop/src-tauri/src/commands.rs` | Follow Apply filters from the draft fields through typed IPC to a Rust snapshot. Explain the dataset revision and query ID checks and why stale results cannot replace a newer scope. |
| What does Rust own in the graph? | `desktop/src-tauri/src/application/graph.rs`, `desktop/src/features/network-graph/` | Rust derives visible edges and computes degree, centrality and connected components. Graphology and Sigma handle layout, camera and visual emphasis. A facility association alone does not manufacture an edge. |
| What happens if a replacement file fails? | `desktop/src-tauri/src/infrastructure.rs`, `desktop/src-tauri/src/state.rs`, [IPC contract](DESKTOP_IPC.md) | Native dialogs open files and reports. Rust validates and stages the dataset, then checks the preview token and base revision before replacing the active dataset. Invalid files and cancelled dialogs keep the old data. |
| What stays available without a network? | `mobile/app/src/main/java/com/geoops/app/data/local/seed/`, `mobile/app/src/main/java/com/geoops/app/data/repository/` | Identify the bundled dataset, transactionally seeded SQLite/Room cache and local map geometry. The app has no `INTERNET` permission. Nearby needs a foreground fix; it can rank local assets without a remote map. |
| Why two native builds and shared contracts? | [ADRs](adr/README.md), [shared resources](../shared/README.md) | Tauri keeps Rust file I/O and uses the OS WebView; native Compose supports Android lifecycle, gestures, permission prompts and offline data. One repo keeps fixtures, semantics and design tokens in step without a server or a build orchestrator. |
| What would you measure next? | [Performance report](performance/PHASE_07.md), [release limits](RELEASE.md) | Explain the 12,000-activity stress fixture, the Android graph path caching and the SwiftShader shortfall. Describe physical-device, desktop compositor and full screen-reader checks as open validation, with no broader claim from emulator or browser tests. |

## Four-minute recording outline

The current video is [**From Map to Field**](RELEASE.md#demo-refresh-2026-12-21), with English narration and on-screen English captions. Each chapter shows one decision or result, with cropped views for the map, graph and comparison.

| Time | What the refreshed video shows |
| --- | --- |
| 0:00 | The investigation question and the synthetic dataset. |
| 0:13 | Desktop: filter to 496 inspections, read the map, inspect asset A-40 and record `EV-240`, then compare two cohorts. |
| 1:31 | Desktop: preview a 36-row CSV, save a CSV and chart PNG, then show the actual exported chart. |
| 2:13 | Android: run the updated timeline, find Nearby assets with simulated location and inspect A-40 in Network. |
| 3:22 | Android: force-stop and relaunch in airplane mode with no active default network and open the same `EV-240` record. |
| 3:45 | Summary of the desktop and Android workflows. |

The desktop chapters use the refreshed native build with the shortened GeoOps header, Appearance icon menu, dataset control and direct file actions.

### Original Phase 08 recording

Use the packaged macOS app, the installed debug APK and bundled data. Keep the system picker confined to a folder with the repo's synthetic CSV/GeoJSON example and scratch exports. Label the Android GPS fix as simulated.

The archived edit is `release/phase-08/GeoOps-0.1.0-native-demo.mp4` (**3:49.5**, 1280×720 H.264/AAC, synthesized narration): 0:00 title; 0:11 desktop linked workbench; 1:05 timeline, comparison and appearance; 1:51 native file workflow; 2:33 Android chapter; 3:37 architecture/testing summary. The Android source chapter remains at `release/phase-08/GeoOps-Android-demo.mp4` (64 seconds): Home and playback at 0:00–0:20, Map and Nearby at 0:20–0:42, Network at 0:42–0:52, and offline relaunch and record detail at 0:52–1:04.

Use the table below if recording a replacement take. Keep the native app recordings; do not substitute browser stand-in IPC or a screenshot montage for the native desktop and file-dialog footage.

| Time | Show on screen | Explain |
| --- | --- | --- |
| 0:00–0:25 | Desktop opens to the bundled workbench | An operations manager compares workload, an analyst follows relationships, and a field officer needs records while offline. |
| 0:25–1:30 | Apply Inspection plus a date and region; switch map layer; find a graph node; open a record and verify it against the chart. Step Timeline and press Escape to restore the scope. | All four analysis areas read the same scope. Node selection and record search do not change the global filters. |
| 1:30–2:10 | Import `sample-activities.csv` and show the preview; import and apply `sample-activities.geojson`. Save matching CSV and chart PNG and reopen them. | Both inputs have 36 activities. The GeoJSON example also has 21 explicit links. Exports use the applied scope. |
| 2:10–3:20 | Android Home, playback, Map layers, Nearby with a simulated foreground fix, then Network search and node details. | One workspace filter follows the tabs. Nearby sorts active assets by distance; link types and weights use shape, line style and thickness. |
| 3:20–3:50 | Enable airplane mode on the emulator, force-stop and relaunch, then open `EV-240` from Data. | Room and bundled geography support local browsing. The Map is an administrative reference layer with no street tiles. |
| 3:50–4:10 | Hold on the app or show the architecture diagram and verification summary. | Point out the Rust command boundary, Room queries, shared fixture, and which tests use actual native targets. |

To record a replacement desktop chapter, use macOS Screen Recording or `screencapture -v -R x,y,w,h` with the packaged app frontmost and the temporary workspace folder selected in native file dialogs (do not show personal folders). Record the emulator with `adb shell screenrecord --time-limit 120 /sdcard/geoops-demo.mp4` and pull the file. The final artifact was composed with AVFoundation and contains no private desktop content; verify screen text at normal playback size and reopen the file before handing it over.

## Submission handoff

The invitation defines the actual deadline. The brief says five working days from receipt, with questions due to the invitation contact at least two days before submission. The receipt date and applicable working-day calendar are not recorded here. The candidate should confirm those privately and rehearse the walkthrough. The repository is hosted privately at `tedy69/geoops`; granting reviewer access and emailing the link require explicit authorization. Keep the source brief, private notes and credentials out of the repository and attachments.
