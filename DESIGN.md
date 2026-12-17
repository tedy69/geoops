# GeoOps design system

Make the map and network useful at a glance, with charts and records close enough to confirm what the user sees. Build the hierarchy from type, spacing and line weight. Use concise English labels such as “Activity trend”, “Nearby assets” and “Records”. Retain Indonesian place names and show `WIB` where interpretation depends on Jakarta time. Label bundled demo data “Synthetic dataset”.

Reference QGIS for a prominent map canvas and compact, docked analytical tools. GeoOps organizes this around one filter strip, a KPI band and four linked panels. On Android, take the compact navigation bar and expandable sheet patterns from Android's first-party Compose guidance. Keep the visual pace quiet with a few clear alignment lines and motion reserved for changes in navigation, focus or context. [QGIS interface](https://docs.qgis.org/3.44/en/docs/user_manual/introduction/qgis_gui.html), [Compose navigation bar](https://developer.android.com/develop/ui/compose/components/navigation-bar), [Compose bottom sheets](https://developer.android.com/develop/ui/compose/components/bottom-sheets).

## Tokens, typography and spacing

Components and renderer adapters consume semantic roles. Define the raw palette centrally in shared JSON during Phase 01 and generate CSS variables and Compose constants from it. Chart, map and graph configuration draws from the same roles. Override chromatic defaults from platform themes, input selection, tooltip, status, rendering and controls. Use the same palette in light mode and the P1 dark mode.

| Raw token | Hex |
| --- | --- |
| `color.black` | `#000000` |
| `color.gray.900` | `#1A1A1A` |
| `color.gray.700` | `#404040` |
| `color.gray.500` | `#737373` |
| `color.gray.300` | `#B3B3B3` |
| `color.gray.200` | `#D9D9D9` |
| `color.gray.100` | `#F2F2F2` |
| `color.white` | `#FFFFFF` |

| Semantic role | Light | Dark |
| --- | --- | --- |
| `surface.canvas`, `surface.panel` | white | black |
| `surface.subtle`, `surface.hover` | gray.100 | gray.900 |
| `surface.selected`, `surface.disabled` | gray.200 | gray.700 |
| `text.primary`, `icon.primary` | black | white |
| `text.secondary`, `text.placeholder`, `text.disabled` | gray.700 | gray.300 |
| `divider`, `viz.grid` (decorative, on panel) | gray.300 | gray.700 |
| `border.control` on normal surfaces | gray.500 | gray.500 |
| `border.selected`, `focus.ring` | black | white |
| `action.primary`, `action.onPrimary` | black, white | white, black |
| `action.primaryHover`, `action.onPrimaryHover` | gray.900, white | gray.100, black |
| `viz.ink`, `viz.support` | black, gray.700 | white, gray.300 |
| `map.canvas`, `map.land`, `map.boundary` | white, gray.100, gray.700 | white, gray.100, gray.700 |
| `map.density.low` → `map.density.high` | gray.200 → gray.500 → gray.900 | gray.200 → gray.500 → gray.900 |

The cartographic surface and density scale stay fixed for legibility and cross-mode comparison. Dark mode applies to map controls, popup and legend chrome. Treat the ramp as data fill. Add a contrasting outline and explicitly label values/legend steps.

- Text must achieve at least 4.5:1 on its actual surface. Reserve gray.500 text for verified white backgrounds (4.74:1). It yields 4.24:1 on gray.100 and 4.43:1 on black. Secondary text on disabled surfaces yields 7.35:1 in light mode and 4.95:1 in dark mode. Essential controls, focus and graphical marks require at least 3:1 against adjacent colors. Use a high-contrast outline where a mid-gray boundary fails. Use a gap or inverse halo if a focus ring would blend into its control. [WCAG 2.2 contrast criteria](https://www.w3.org/TR/WCAG22/#contrast-minimum), [WCAG 2.2 non-text contrast](https://www.w3.org/TR/WCAG22/#non-text-contrast).
- Bundle Plus Jakarta Sans with verified redistribution license. Set screen headings at 20/28 CSS px desktop and 24/32sp Android, panel titles at 14/20 and 16/24, body at 14/20 and 16/24, supporting labels at 12/16 and 14/20, and KPI numerals at 28/36 and 28/36. Use 400/500/600/700 for body, labels and hierarchy. Align comparable numeric columns and use consistent precision. Keep scaling and text reflow available.
- Use spacing steps of 4, 8, 12, 16, 24 and 32 CSS px or dp. Use 0 for structural edges, 4 for compact controls, and up to 8 for sheets, popups and panels. Use outline icons with explicit labels for unfamiliar actions and accessible names for icon controls. Override default pill and oversized sheet radii. Data circles and squares convey data semantics.

## Workspace and interaction

**Desktop.** At 1440×900 keep a compact title/action row, a single global filter row and one KPI band. Use a map-led top row with Network alongside it. Put two charts in the bottom-left panel and Records on the right. Start with a roughly 60/40 column split and allocate the larger share of height to the map and graph. Use 16px gutters, tabular numerals, and 32px compact table rows. At 1024×768 tighten spacing, preserve all four panels and allow scrolling inside the table or a specific chart area. Offer panel maximize and return. Opening an inspector should preserve workspace orientation and restore focus to its invoker on close. Global filters remain visible. Use a native file dialog for import and save, with import validation preview before applying a dataset change.

**Android.** Use Home, Map, Network and Data as persistent bottom destinations with labels. Put a reachable filter entry and Nearby on Map, and Settings in the Home actions. Keep critical actions such as Apply, Retry and Open record within the sheet or bottom reach. Give touch controls at least 48dp hit areas and honor system bars, keyboard insets and font scale. At compact sizes, prioritize date/asset/category in the Data table with sort and paging controls and open a record detail screen for full fields. On map and network, use expandable sheets for selection detail and a textual route to records/connections from visual controls.

**Shared.** Show applied date, category and region clearly. Apply a group of edits together, reset explicitly and retain filters across destinations. Use search and pagination within Records independently. Selection highlights matching IDs and opens details. Clear a selected record if a new filter excludes it. Keep persistent map/graph panels and their current camera during routine updates. Restore focus when a dialog or sheet closes. Provide keyboard and screen reader access through labeled zoom/reset/search controls, summaries, list/table equivalents and inspector fields. Preserve reading order, respect reduced-motion preferences and keep animations short and purposeful.

| State | Behavior |
| --- | --- |
| Initial loading | Reserve panel dimensions, show “Loading data” and defer actions that require a dataset. Announce the state to assistive technology. |
| Refreshing | Keep the last coherent snapshot visible with “Updating results” and identify it as previous until the new snapshot commits. Disable actions that would mix revisions. |
| Empty | Show “No matching records” with Clear filters for filter emptiness. For a valid empty dataset, state that it contains no activities and show the available recovery. Render an isolated graph node without a fictitious link. |
| Error | Show a monochrome icon, what failed and an available Retry or choose-file action. Keep the last valid result where possible. File cancellation returns to the previous view. |
| Offline | Show “Offline” and identify local data or a fallback map where it affects the task. Leave cached browsing, analysis and detail actions usable. |
| Permission denied / service unavailable | Keep Map usable. Explain that Nearby needs a location and offer Request again, Settings or Retry as applicable. Mark approximate fixes and explain when no match is near the device. |
| Hover / focus | Use subtle fill for pointer hover and a distinct visible 2px-equivalent focus outline. Make hover-only detail available from focus and tap. |
| Disabled / selected | Use native disabled semantics and legible text. Indicate selection with border/marker geometry and checked/current text or accessibility semantics, with a persistent selected state through hover. |
| Success / warning | Give concrete results such as “Dataset imported” or “Location is approximate”, with different outline icons and text. |

## Data visualization

- **Charts.** Use a labeled solid time-series line with point markers, restrained gridlines and an explicit activity-count axis. Category bars use labels and counts. Additional series use dash, marker shape or hatch differences alongside readable legends. Provide a textual summary, keyboard/touch access to values and ordered, aligned units. Export PNG from the actual chart with title, axes, range and legend visible.
- **Map.** Use monochrome land and outlines. Show clusters with count labels, single features with distinct markers, and a selected feature with an additional ring. Include zoom, fit, layer control and visible attribution. The density overlay runs from light to dark and uses a legend labeled “Relative activity density” with low/high anchors. Color steps alone do not imply record counts. Keep map details accessible through popups/Android sheets and Records.
- **Network.** Use labeled circles for assets and squares for facilities, with bounded node size encoding degree. Use edge width for weight and solid or dashed lines for relationship kinds. Give the encodings a textual legend. Selection adds a ring, highlights immediate neighbors and emphasizes their edges. Preserve topology, keep de-emphasized entities discoverable and provide a searchable node list and inspector with connected IDs. Cull overlapping labels at lower zoom levels while keeping selected labels readable.

## Visual acceptance

Use [the exploration wireframes](docs/EXPLORATION.md) to review layout intent. The following screenshots and interactions are evidence to capture from working applications in the respective UI phases.

- [ ] Capture native desktop at 1440×900 and 1024×768, with four legible panels and active filters, map popup/density and legend, network search and neighbor highlight, record detail and import validation.
- [ ] Capture Android compact and larger portrait, including increased font scale, bottom navigation, filters, map/nearby, graph, table and detail sheets. Exercise back, edge insets and one-handed access.
- [ ] Capture loading, empty, error, offline and permission outcomes where applicable. Capture both themes if implemented. Verify every shown control and pair screenshots with actual interaction evidence.
- [ ] Check the eight source tokens, text and control contrast, meaningful non-color encoding, attribution, readable units/labels, keyboard focus, screen reader alternatives, reduced motion and usable scroll behavior.
- [ ] Run upstream Anti-Slop `during` Delivery Gate and applicable skill checklists. Record actual native build and click-through evidence in progress.
