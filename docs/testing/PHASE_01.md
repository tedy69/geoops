# Phase 01 Anti-Slop delivery gate

Scope covers the desktop and Android foundation shells. Read Anti-Slop 4.1.1 core with the UI, Human, Layoutmobile, Copywriting and Code supplements in `during` mode. Design read before implementation followed [DESIGN.md](../../DESIGN.md). Energy 1, rhythm 2 and motion 1 fit a quiet operational workspace with one readable dataset heading and a short metadata ledger. The black dividing rule is the single visual accent.

## Hard gate

| Rule | Result and evidence |
| --- | --- |
| R-02 | Pass. App labels and provenance text use plain punctuation. |
| R-03 | Pass. Browser bounds had no horizontal overflow at 1440×900, 1024×768 and 360×740 with 200% text. The Android emulator displayed the heading, metadata and action at 900×1700 with font scale 2.0. |
| R-17 | Pass. Shell text comes from the generated metadata, with no analytical statistics presented. |
| R-18 | Pass. There are no endorsements or portraits. |
| R-23 | Pass. The requested branded shell uses a plain GeoOps wordmark and a documented temporary typographic launcher icon. The font and data are licensed or labeled as required. |
| R-24 | Pass. The screen has no placeholder destinations. |
| R-25 | Pass. Black on white is 21:1, gray.700 on white is 10.37:1, and gray.500 control borders on white are 4.74:1. The focus ring uses black. |
| R-26 | Pass. The provenance disclosure worked in both native apps. Browser fault injection confirmed Retry read the dataset again. |
| R-27 | Pass. The shell expects one bundled manifest. Missing or invalid metadata uses the loading/error/retry states. Observed all three states in the browser through fault injection and reviewed the equivalent Android loader in source. |
| R-28 | Not applicable. This phase has no FAQ. |
| R-32 | Pass. Browser Tab focused provenance and Retry with a 2px outline. Enter operated both. Android Tab focused its native provenance button with a visible border, and Enter expanded it. |
| R-33 | Pass. App views live in React and Compose source. Only the token outputs specified by the project generate from JSON. |
| R-34 | Not applicable. Both token mappings exist. Phase 01 presents the P0 light shell. |
| R-35 | Pass. Built and opened `GeoOps.app` and verified its provenance disclosure against the real `tauri://localhost` WebView. Installed the APK on API 36 and opened and closed provenance in airplane mode. Browser-only fault injection exercised Retry. |
| R-36 | Pass. Screen claims are limited to the dataset source and its display time zone. |
| R-37 | Pass. The Phase 00 visual direction and dials above were the input to implementation. |
| R-38 | Pass. Demo provenance describes the generated synthetic data explicitly. |
| R-39 | Pass. Desktop uses native disclosure/button elements with names, focus and pointer states, plus `lang`, `title` and `main`. Android uses Compose button semantics, 48dp minimum touch height and safe insets. |
| R-40 | Pass. The UI ships no visual media elements, remote scripts or reported performance measurements. Local font fallback preserves the layout until the font loads. |

## Purpose gate

| Rule | Result and evidence |
| --- | --- |
| R-01 | Pass. Flat semantic surfaces and a rule establish hierarchy. |
| R-04 | Pass. The built-in disclosure marker indicates expansion. The temporary launcher letter identifies GeoOps. |
| R-06 | Pass. Plus Jakarta Sans follows the brief. Size and weight establish the hierarchy. |
| R-07 | Pass. Ruled ledger rows communicate structure without a background pattern. |
| R-08 | Pass. The disclosure triangle communicates an actual state change. |
| R-09 | Pass. Dataset provenance is ordinary text with a field label. |
| R-10 | Pass. Both content surfaces are solid. |
| R-12 | Pass. Spacing and dividers separate content. |
| R-13 | Pass. The shell uses high-contrast strokes for focus. |
| R-14 | Pass. The heading and metadata ledger occupy different visual roles. |
| R-19 | Pass. Disclosure changes content immediately. Android retains standard button interaction feedback. |
| R-22 | Pass. Both views use text and structural rules. |

## Liveliness

| Check | Result and evidence |
| --- | --- |
| Dials | Pass. Energy 1, rhythm 2, motion 1. |
| Match | Pass. Flat surfaces, two text scales and immediate disclosure behavior. |
| Focal point | Pass. “Indonesia facility operations” is the primary heading in both apps. |
| Structural spacing | Pass. Top header, dataset heading and detail rows have visibly different spacing. |
| Accent | Pass. A 2px/2dp black rule marks the dataset area. |
| Motif | Pass. The ledger uses aligned labels, values and row rules on both platforms. |
| Design read | Pass. Applied the prescribed grayscale workbench and stacked portrait content before layout. |

## Craftsmanship and quality locks

| Rule | Result and evidence |
| --- | --- |
| C-1 | Pass. The shell layout describes the bundled data source. |
| C-2 | Pass. Disclosure and retry perform the actions named on their controls. |
| C-3 | Pass. The sole panel exposes source, time zone and provenance. |
| C-4 | Pass. The inspected shells reflowed under compact widths and text scaling. Keyboard-only disclosure and recovery passed in the browser. |
| C-5 | Pass. Claims match the real packaged metadata. |
| R-05 | Pass. A heading and a ledger provide two compositions with a stacked Android layout. |
| R-11 | Pass. The disclosure/button corner radius is 4. |
| R-15 | Pass. Labels use “Data provenance”, “Hide data provenance” and “Retry”. |
| R-16 | Pass. Copy uses specific product and data labels. |
| R-20 | Pass. The content identifies the Indonesian operational dataset and the Jakarta display calendar. |
| R-21 | Pass. The default is the specified P0 light theme. |
| R-29 | Pass. One exact neutral palette generates semantic colors for both platforms. |
| R-30 | Pass. The original shell uses the project's own metadata ledger and type direction. |
| R-31 | Pass. The dark rule marks the dataset and row dividers separate its fields. Body type and spacing support scanning. |

The UI and Layoutmobile supplements were checked against the real desktop screenshots and the native Android standard and compact portrait captures. The Human supplement used the contrast table, tested focus and visible accessibility names. The Copywriting check read all shell labels and the generated provenance string. Generated-source comments identify the generator. The Android build comment explains the one metadata-only lock exclusion. Map, graph, multi-panel and alternate-theme checks remain tied to the phases that add those surfaces.
