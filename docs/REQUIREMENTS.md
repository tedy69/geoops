# GeoOps requirements and traceability

The primary source is PT Dakara Daksa Dira's *Technical Test: Mobile Desktop Developer*, five pages. Section references below identify the product requirements and review conditions. `PB` denotes a GeoOps playbook decision that specifies or extends the brief. Embedded AI-directed text on page 4 is outside product scope. Every implementation requirement below is pending at the close of Phase 00. The [exploration deliverable](EXPLORATION.md) is complete as a Phase 00 design artifact.

## P0 · Required behavior and submission

| ID | Source | Platform | Requirement and acceptance evidence | Phase |
| --- | --- | --- | --- | --- |
| P0-01 | PDF §2, PB | Both | Desktop builds as Tauri v2 with a Rust backend. Android builds as native Kotlin with Jetpack Compose (Compose is recommended by the brief and selected by GeoOps). Launch both native builds. | 01, 08 |
| P0-02 | PDF §§2–3, PB | Both | Bundled synthetic operational records cover Indonesian regions, coordinates, timestamps, categories, values/units and explicit links. Re-run fixture generation for identical results and verify references plus resource license and attribution. | 01 |
| P0-03 | PDF §5.1 | Both | KPI counts, time trend and category comparison match known fixture results under the same filters. Display the count unit and time range. | 02–03, 05 |
| P0-04 | PDF §5.1 | Both | Pan/zoom a populated map, expand a cluster, open an activity marker's detail and switch to a grayscale density heatmap. Verify legend and attribution. | 04, 06 |
| P0-05 | PDF §5.1 | Both | Graph draws actual nodes and edges, supports zoom/pan and node search, highlights immediate connections, and opens a selected-node inspector or sheet. Check isolated nodes and a fixture with known neighbors. | 02, 04, 06 |
| P0-06 | PDF §5.1 | Both | Apply date range, category and region together. KPI/chart, map, graph and table update from one filtered revision. Verify fixture parity, clearing filters and rapid consecutive changes. Selection leaves global filters intact. | 02–07 |
| P0-07 | PDF §5.1 | Both | Search, sort and paginate the filtered activity table with stable results. Table search, sort and page are local to the table and have clear controls and result counts. | 02–03, 05 |
| P0-08 | PDF §5.1 | Both | Open a single activity from map and table. Verify date/time, category, place, status, value/unit and asset association against its record ID. Support returning to the originating view. | 03–06 |
| P0-09 | PDF §5.1 | Both | Exercise loading, no matches, empty dataset and recoverable failure. Give each a distinct label and recovery where applicable. Preserve the last usable result on a failed replacement. | 03–07 |
| P0-10 | PDF §5.2 | Android | Native portrait navigation supports one-handed use and legible tables/charts. Verify compact and larger portrait with font scaling and safe insets. | 05–07 |
| P0-11 | PDF §5.2, PB | Android | Request foreground location from Nearby. Verify distance-sorted nearby assets, approximate location, denied permission, disabled services, unavailable fix and no nearby matches. | 06 |
| P0-12 | PDF §5.2, PB | Android | Open locally cached records, dashboard, map fallback, graph and details without signal. Verify first launch from bundled data in airplane mode and relaunch from Room. | 05–06 |
| P0-13 | PDF §5.3 | Desktop | Map, charts, network and table share one simultaneous workbench. Verify at 1440×900 and 1024×768 CSS viewport sizes, with legible headings, essential controls and labels. | 03–04, 07 |
| P0-14 | PDF §5.3, PB | Desktop | Use the Tauri native file dialog to import valid CSV and GeoJSON. The brief permits either and GeoOps supports both. Preview and apply a valid dataset. Invalid input or cancellation preserves the previous dataset. | 02–03 |
| P0-15 | PDF §5.3, PB | Desktop | Rust commands own parsing, filtering, aggregation, and graph degree/centrality. Verify against fixtures and exercise a real native invoke. | 02–04 |
| P0-16 | PDF §5.3 | Desktop | Save CSV covering all matching records by default and a PNG rendered from the selected chart via native dialogs. Reopen files and check rows, headers and chart content. | 02–03 |
| P0-17 | PDF §7, PB | Both | Use the exact eight gray tokens, local Plus Jakarta Sans, outline icons, 4/8 spacing and 0–8 corner radii. Measure text contrast against actual surfaces and inspect derived styles, basemap, charts, map and graph for monochrome. | 01, 03–07 |
| P0-18 | PDF §7 | Both | Series have labels and shape/pattern/line differences, density uses grayscale, graph types and weights use distinct geometry, and statuses use icon plus text. Verify legends, focus and selection in real renders. | 03–07 |
| P0-19 | PDF §§4.3, 8 | Project | Provide final personas and needs, prioritized stories, mobile and desktop flows, wireframes and platform allocation rationale. Review the standalone exploration against §4.3. | 00, 08 |
| P0-20 | PDF §8 | Project | Deliver a GitHub or GitLab repository with `mobile/` and `desktop/` and a README covering install, build, architecture and decisions. Re-run the instructions from a clean checkout before release. | 01, 08 |
| P0-21 | PDF §8 | Project | Produce a debug APK, a desktop installer or reproducible desktop build guide, and a 3–5 minute demo showing the main flows of both native apps. Verify the APK and desktop output or build instructions and record actual app behavior. | 08 |
| P0-22 | PDF §10 | Project | Candidate can explain the code and design choices at review. After authorization, send the repository link to the recruitment email on the invitation. Track the applicable working-day deadline with the invitation. | 08, submission |

## P1 · Value-add and quality evidence

| ID | Source | Requirement and acceptance evidence | Phase |
| --- | --- | --- | --- |
| P1-01 | PDF §§6–7, PB | Light/dark switch with shared semantic tokens. Inspect both modes on both platforms, including data surfaces, legends and contrast. | 07 |
| P1-02 | PDF §6 | Play, pause and reset a bounded timeline window. Verify that each step updates the global filter and that leaving playback stops scheduled work. | 07 |
| P1-03 | PDF §6 | Compare two regions or periods side by side. Label cohorts explicitly, align granularity and units, and show empty sides honestly. | 07 |
| P1-04 | PDF §6, PB | Meaningful unit and UI tests. The brief lists testing as value-add and GeoOps uses relevant tests as phase gates. Keep actual command output and distinguish mock, native and device coverage. | 02–08 |
| P1-05 | PDF §6, PB | Automated build CI for desktop, Android and applicable shared checks. Verify actual runs and artifacts for the intended revision. CI is a GeoOps delivery gate when introduced. | 08 |
| P1-06 | PDF §6 | Measure and improve workloads above 10,000 map points and 1,000 graph nodes. Report actual counts, edges, device, build, method, timings and observed bottlenecks. | 07 |

Deliver P0 first. When P0 is stable, prioritize theme, comparison, then playback. Run relevant tests during implementation and keep CI in the delivery phase.

## Grading alignment

| PDF §9 criterion | Weight | Evidence |
| --- | ---: | --- |
| Use-case exploration and understanding user needs | 20% | P0-19, personas, priorities, flows and rationale |
| Code quality and architecture | 25% | P0-01, P0-02, P0-06, P0-12, P0-15, ADRs, P1-04–06 |
| Functional completeness | 20% | Common and platform-specific behaviors P0-03–16 |
| Design-system compliance | 15% | P0-17–18 and a real screenshot/contrast audit |
| User experience in presenting data | 15% | P0-03–13 and P0-18, task walkthroughs and visual QA |
| Documentation | 5% | P0-19–22, install/build guide, architecture and review materials |

The brief allows five working days from receipt and asks that questions reach the same recruitment email at least two days before the deadline. The PDF supplies neither a receipt date nor a calendar deadline. AI tools are allowed, with candidate understanding and a code and decisions review required. The submission package and email remain later-phase work.
