# GeoOps use-case exploration

GeoOps models how an operations team in Indonesia investigates activity across its facilities and assets. A map answers where work is happening, charts show when and what, a relationship graph shows explicitly connected entities, and activity records provide the details to act on. Use deterministic synthetic operational data and separately attributed geographic boundaries. These are design personas derived from the technical-test scenario and candidate analysis.

## Personas

| Persona | Context | Need and success measure |
| --- | --- | --- |
| Operations manager | Brief daily review on mobile, deeper review with an analyst on desktop | Identify changes in workload and coverage. Explain a change using the same date, category and region in the trend, map and underlying records. |
| Geospatial analyst | Desktop, multiple geographic and operational dimensions | Inspect clusters and connections together, check a selected asset's records, and exchange filtered results or a chart through local files. |
| Field officer | Android portrait, often moving with one hand or intermittent signal | Identify relevant nearby assets, open activity details and continue reviewing data if the connection drops or location permission is unavailable. |

## Prioritized stories

| Story | Priority | Goal | Trace |
| --- | --- | --- | --- |
| E1 | P0 | As an operations manager, I want counts, a trend and categories for a selected scope so I can decide which change deserves investigation. | P0-03, P0-06 |
| E2 | P0 | As an analyst, I want one set of filters to update map, charts, network and rows so I can compare like-for-like evidence. | P0-06, P0-13 |
| E3 | P0 | As an analyst, I want to open a clustered location, follow an asset's explicit relationships, then check an activity's fields so I can explain the pattern. | P0-04, P0-05, P0-07, P0-08 |
| E4 | P0 | As an analyst, I want to preview a local dataset before applying it and save matching rows or a chart so I can prepare a report. | P0-14–16 |
| E5 | P0 | As a field officer, I want nearby assets and their records within thumb reach so I can pick the next site to inspect. | P0-08, P0-10, P0-11 |
| E6 | P0 | As a field officer, I want last available records and local map context when offline so I can confirm the right facility and record. | P0-09, P0-12 |
| E7 | P1 | As a user, I want a dark workspace when ambient light is low so I can keep using the same controls and legends. | P1-01 |
| E8 | P1 | As an analyst, I want side-by-side regions or periods and controllable time playback so I can compare shifts in activity. | P1-02, P1-03 |

## Task flows

1. **Desktop analysis.** Open the bundled demo → set date, category and region → inspect KPI and trend changes → expand a cluster and select a marker → check the activity inspector and linked asset → search the asset in Network and inspect its actual neighbors → verify related records. A selection preserves the current global scope. Clear filters from an empty result.
2. **Desktop file workflow.** Import → choose CSV or GeoJSON in the system dialog → read validation results and dataset counts → apply the replacement → review filters and results → export matching CSV or a specific chart PNG. Canceling or correcting invalid input keeps the active dataset available.
3. **Android in the field.** Home → review trend or set filters → Map → Nearby → grant foreground location as desired → open the nearest relevant asset → open an activity detail. If permission is denied or no fix is available, use Map and Data and return to Nearby when ready. In airplane mode, verify the same offline records, local map and details remain accessible.
4. **Android network and records.** Network → search/select a node → review its neighbors and open an asset sheet → Data → search, sort or page active records → open a record → back returns to the tab and filter context.

## Low-fidelity desktop wireframe

```text
┌─────────────────────────────────────────────────────────────────────────┐
│ GeoOps   Synthetic dataset                     [Import] [Export CSV]    │
│ Date range [    ]   Category [    ]   Region [    ]   [Clear filters]    │
│ Activities and change      Active assets      Regions      Relationships│
├─────────────────────────────────────────┬───────────────────────────────┤
│ Activity map        [Markers | Density]  │ Network     [Find node] [Fit] │
│ Province outlines, clusters, marker     │ Nodes, connections, legend    │
│ popup                        [Zoom/Fit] │                               │
│ Density legend and attribution          │                               │
├─────────────────────────────────────────┼───────────────────────────────┤
│ Activity trend              [Save PNG] │ Records          [Search]      │
│ Time axes and values                    │ Date  Asset  Category  Status  │
│ Activity by category        [Save PNG] │ Rows and counts      [‹] [›]   │
└─────────────────────────────────────────┴───────────────────────────────┘
Selection opens a right-hand inspector with record or node fields.
Import opens native file picker → validation preview → Apply or Cancel.
```

## Low-fidelity Android wireframes

```text
┌──────────────────────┐   ┌──────────────────────┐   ┌──────────────────────┐
│ GeoOps     Settings  │   │ Map          Layers  │   │ Network   Find node  │
│ Synthetic dataset    │   │ Activity markers     │   │ Nodes and edges      │
│ [Filters] Scope      │   │ and density layer    │   │ Highlight neighbors  │
│ Key activity counts  │   │ Attribution / legend │   │ Selected asset sheet │
│ Activity trend       │   │ [Zoom]        [Fit]  │   │ Connected facilities │
│ Activity by category │   │ [Filters]  [Nearby]  │   │ [View asset]         │
│ Home Map Network Data│   │ Home Map Network Data│   │ Home Map Network Data│
└──────────────────────┘   └──────────────────────┘   └──────────────────────┘

┌──────────────────────┐   ┌──────────────────────┐   ┌──────────────────────┐
│ Filters              │   │ Nearby assets       │   │ Data    Search / Sort│
│ Date range           │   │ Closest assets       │   │ Date  Asset  Category│
│ Category             │   │ with distance        │   │ Activity rows        │
│ Region               │   │ [Open asset]         │   │ [‹]  Page 1  [›]      │
│ [Clear]      [Apply] │   │ or location recovery │   │ Tap row → detail     │
└──────────────────────┘   └──────────────────────┘   └──────────────────────┘
Activity detail shows the record title, timestamp, region, category, status,
value and unit, and associated asset. Back returns to the originating view.
```

## Platform allocation

| Capability | Desktop | Android | Rationale |
| --- | --- | --- | --- |
| Shared analysis | Simultaneous panels and a persistent inspector | Four focused portrait destinations and sheets | Desktop supports cross-checking several views at once. Mobile provides the same scope over smaller, one-handed surfaces. |
| Import, exports and metrics | Native file exchange, Rust data processing and graph metrics | Bundled synthetic data, local Room queries and Kotlin graph semantics | The analyst assembles reports on desktop. The field officer needs predictable access to data already on the device. |
| Nearby and offline | Local default dataset and available local basemap | Foreground Nearby and versioned local cache with local basemap | Field location and weak signal shape Android's primary workflow. Core desktop analysis also runs locally. |
| Map and network details | Popups and keyboard-accessible inspector | Popups or sheets with readable, reachable actions | Both provide exact records and neighbors behind the aggregate views. |

Validate in implementation by running these flows on both apps with the same fixture, checking filter consistency and recovery, and observing whether a user can explain a chart change, locate a relevant asset and identify a relationship from its details.
