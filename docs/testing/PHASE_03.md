# Phase 03 Anti-Slop delivery gate

The workbench serves operations analysts using the quiet visual language in [DESIGN.md](../../DESIGN.md). Energy 1, rhythm 2 and motion 1 informed the design before implementation. The monochrome workbench leads with activities and uses ruled sections for scope, totals, charts and records. Anti-Slop 4.1.1 core, UI, Human, Layoutmobile, Copywriting and Code were used in `during` mode.

## Hard gate

| Rule | Result and evidence |
| --- | --- |
| R-02 | Pass. Interface copy uses short labels and plain punctuation. |
| R-03 | Pass. Chrome verified 1440×900 and 1024×768, then reflowed to 480 pixels without document overflow. The native compact window showed both charts, the records footer and both renderer slots. |
| R-17 | Pass. The active Rust revision provides the native KPI, marker and link counts. The bundled dataset is identified as synthetic. |
| R-18 | Pass. Workbench content consists of operational records and controls. |
| R-23 | Pass. The phase reuses the foundation wordmark, bundled font and the prescribed outline control icons. The live chart is drawn from activity data. |
| R-24 | Pass. The toolbar actions open file or dataset workflows in place. |
| R-25 | Pass. Primary black on white is 21:1. Secondary gray.700 on gray.100 is 9.26:1. The gray.500 control border on white is 4.74:1. Focus uses black. |
| R-26 | Pass. Filters, table controls, inspector, panel maximize, chart values, import, discard, restore, and export were exercised in the test suite and native workbench. |
| R-27 | Pass. The browser integration suite exercised loading, recoverable startup error, zero filter matches, and an empty record search. Native invalid import left the applied workspace available. |
| R-28 | Not applicable. There is no FAQ in the workbench. |
| R-32 | Pass. Browser keyboard checks opened an activity, returned focus to its row, and dismissed import with Escape. Native keyboard changed the start day, chose a region, and restored the import opener after discard. |
| R-33 | Pass. React, semantic CSS and the renderer options are maintained in source. |
| R-34 | Not applicable. The workbench uses its prescribed light theme in this phase. |
| R-35 | Pass. The locked macOS bundle was launched in WKWebView. The native and browser click-through results are below. |
| R-36 | Pass. Measured evidence is recorded as an explicit build, test or file check. |
| R-37 | Pass. The visual direction and dials follow the existing design specification. |
| R-38 | Pass. Native panels show API-derived data. Map and network honestly show renderer status and scope counts. |
| R-39 | Pass. Native date/select inputs, buttons, the table, and modal dialogs have labels and focus states. Charts have accessible names and a keyboard-accessible values view. |
| R-40 | Pass. Canvas regions have explicit panel dimensions and render with no third-party network request. Charts use synchronous state changes without plot animation. |

## Purpose gate

| Rule | Result and evidence |
| --- | --- |
| R-01 | Pass. The accent is the dark rule over the totals. |
| R-04 | Pass. Icons identify file actions, sorting, status, resizing and disclosure controls. |
| R-06 | Pass. Plus Jakarta Sans comes from the brief. Figures use weight and tabular numerals to anchor the scan. |
| R-07 | Pass. Gridlines appear within charts to support reading values against axes. |
| R-08 | Pass. Arrows encode sorting or pagination. |
| R-09 | Pass. The dataset source is plain context text in the toolbar. |
| R-10 | Pass. Panels and dialog surfaces use opaque monochrome fills. |
| R-12 | Pass. Borders and whitespace establish separation. |
| R-13 | Pass. Focus uses a solid outline. |
| R-14 | Pass. The primary activity count has a shaded background. The charts and record table have different compositions. |
| R-19 | Pass. Chart and navigation changes are immediate. |
| R-22 | Pass. The meaningful visuals are the line and bar charts. |

## Liveliness

| Check | Result and evidence |
| --- | --- |
| Dials | Pass. Energy 1, rhythm 2, motion 1. |
| Match | Pass. Compact labels, distinct panel heights and immediate transitions match the intended pace. |
| Focal point | Pass. The activity count leads into the primary analytical row. |
| Structural spacing | Pass. Scope controls, the KPI band and the two panel rows establish repeatable zones. |
| Accent | Pass. The dark KPI rule marks the change from inputs to results. |
| Motif | Pass. The workbench uses a ruled ledger motif with aligned numerical values. |
| Design read | Pass. The original operations workbench direction was applied before layout. |

## Craftsmanship and quality locks

| Rule | Result and evidence |
| --- | --- |
| C-1 | Pass. Each control performs scope, data, inspection or file actions. |
| C-2 | Pass. Real table and file commands reach the Rust backend in the native app. |
| C-3 | Pass. Chart data and records trace totals to specific values and activities. |
| C-4 | Pass. Compact desktop fits the analytics and pagination. Responsive and keyboard checks passed in Chrome. |
| C-5 | Pass. Data displays derive from the revisioned scope and carry dataset provenance. |
| R-05 | Pass. A filter strip, asymmetric counts, and a data and record work area define the layout. |
| R-11 | Pass. Control and dialog radii use the shared 4 and 8 tokens. |
| R-15 | Pass. Actions are specific, including Apply filters, Import data and Export CSV. |
| R-16 | Pass. The interface uses operational terminology. |
| R-20 | Pass. WIB dates, explicit dataset source, covered regions and relationships identify the GeoOps workflow. |
| R-21 | Pass. Light uses the defined Phase 03 semantic palette. |
| R-29 | Pass. UI and renderer colors come from the existing neutral tokens. |
| R-30 | Pass. The layout follows the GeoOps design and exploration wireframes. |
| R-31 | Pass. Lines establish structure, glyphs convey function and weight creates hierarchy. |

## Click-through and artifacts

- **Native macOS arm64 WebView.** Started with 2,000 activities. Applied Inspection and saw 496 activities. Verified page two and activity/asset detail. Changed the start date with the keyboard, chose Bali, applied, and saw 168 matching activities on 2 July to 1 October 2025. Clear filters restored 2,000.
- **Native files.** Confirmed invalid CSV and cancelled picking preserved the active scope. Applied GeoJSON with 36 activities and 21 relationships. Discarded a CSV preview using Escape, then reapplied CSV with 36 activities and zero edges. Restored the bundled demo from Dataset details. The native CSV export reopened with 19 columns and 496 unique Inspection records while the table was on page two. Both chart PNGs decoded as nonblank images. A repeat trend export from the final bundle showed the title, units, axes, legend and scope range at 1036×262 pixels.
- **Browser integration with IPC stand-in.** Three tests covered the 1440×900 and 1024×768 views, compact reflow, both panel resize controls, filters and dates, each record sort, pagination, search and clear, record/asset navigation, focus restore, loading and recovery, preview/apply/discard, CSV scope, and PNG signatures from both rendered charts. See the [captured states](../screenshots/phase-03/README.md).

The UI, Human and Layoutmobile supplements were applied to the actual renders and keyboard flows. The Copywriting and Code checks covered visible copy and the focused implementation comments. Native window chrome and file picker controls follow macOS. Map and network rendering, with their interaction and visual QA, are scheduled for Phase 04.

## Phase 03 refinement verification

The Phase 03 refinement on 2026-12-17 kept the Rust commands and behavior while replacing the presentation layer with shadcn/ui primitives added through the CLI (`button`, `input`, `select`, `combobox`, `calendar`, `popover`, `dialog`, `sheet`, `table`, `tooltip`, `skeleton`, `separator`, `empty`, `sonner`) and a feature-based React structure. Tabs, Dropdown Menu and Resizable are not installed because both chart data tables stay visible, actions are direct and the adaptive layout uses CSS Grid and Flexbox.

| Check | Result and evidence |
| --- | --- |
| Visual layout | Inspected Chrome captures at 1024×768, 1440×900, 1920×1080 and 480×820, plus actual Tauri WKWebView captures at 1024×768, 1440×900 and native full screen. Current evidence is in [the refinement screenshots](../screenshots/phase-03-refinement/README.md). |
| Monochrome tokens | All eight source tokens are unchanged. A pixel scan of the browser and native captures found zero pixels with channel spread greater than 6 (maximum difference 0). Charts, map/network slots, icons, focus and statuses remain neutral. |
| Toolbar and KPI strip | Calendar popover, Select menu, searchable Region Combobox, date validation, Apply and Clear were exercised. Controls are 32px tall and the committed caption stays separate from drafts. The 48px dark rule anchors the 28/36 Activity numeral; no fabricated comparison appears when prior coverage is absent. |
| Chart responsiveness | The two charts share the existing ECharts canvas across filter, maximize and resize changes. ResizeObserver updates the instance; category height is clamped to 176–200px. PNG export still produces valid PNG bytes. |
| Table behavior | Sticky header measured at the internal scroller top after scrolling; 32px rows, fixed ID/date/status widths, elastic Asset/Category columns, title text plus full inspector fields, page count and fixed footer verified. At 480px the internal table scrolls horizontally with no document overflow. |
| Maximize and restore | Maximize Charts and Records hide the other panels with `hidden`, keep the chart canvas and table mounted, preserve table scroll position and restore with Restore or Escape. Captures: [maximized charts](../screenshots/phase-03-refinement/browser-1024x768-maximized-charts.png) and [maximized records](../screenshots/phase-03-refinement/browser-1024x768-maximized-records.png). |
| Native full screen | The black strip above the window is the macOS notch/menu-bar safe area: the Tauri window measured 1512×949 logical pixels on a 1512×982 display in native full screen, matching the 33px system area. Native decorations and Tauri window settings remain unchanged. The shell uses `100dvh`, fills the WKWebView frame and has no document overflow. |
| Accessibility | Keyboard Tab order reached dataset details, import/export, date fields and calendar buttons, category, region, filters, chart controls, search, table headers, rows and pagination. Icon-only controls use Tooltip or title plus aria-label; focus outlines are visible; dialogs and Sheets focus their headings, close on Escape and return focus to their opener. Reduced motion is respected. |
| Clean-code check | No `any`, console logs or unused imports remain. Business logic stays in features/stores/entities, IPC stays in `services/desktop.ts`, presentation state stays local, and chart lifecycle is isolated in `useEChart`. |

Final checks for this refinement were `pnpm install --frozen-lockfile`, `pnpm typecheck`, `pnpm lint`, `pnpm test` (6 tests), `GEOOPS_CAPTURE=... pnpm test:integration` (4 Playwright tests), `pnpm build`, `cargo fmt --check`, `cargo check --locked`, `cargo clippy --locked --all-targets -- -D warnings`, `cargo test --locked` (15 tests), the locked debug Tauri app build, shared dataset/token/contract checks and the Python CSV check. Vite still reports the existing minified chunk-size advisory and upstream dependency `"use client"` annotation warnings. Map and network interior rendering remains Phase 04 work.
