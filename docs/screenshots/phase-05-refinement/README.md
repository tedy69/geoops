# Phase 05 Android UI/UX refinement captures

Captured from the debug APK built after the Phase 05 refinement on the local `Ech0_QR_v2_API36` Android 16 (API 36, arm64-v8a) emulator using the bundled synthetic demo dataset in Room. The before set was captured from the pre-refinement Phase 05 build before any source changes; the after set comes from the rebuilt APK after all shared design-system, screen, test and copy changes.

## Viewport and display configurations

| Configuration | Physical capture | Display density | Logical viewport | Font scale |
| --- | --- | --- | --- | --- |
| Standard phone | 1080×2400 px | 420 dpi (2.625x) | 411×914 dp | 1.0 and 1.3 (130%) and 2.0 (200%) |
| Compact phone | 720×1280 px | 320 dpi (2.0x) | 360×640 dp | 1.0 and 1.3 (130%) |
| Large phone width | 1440×3200 px | 480 dpi (3.0x) | 480×1067 dp | 1.0 |

The compact 720×1280 configuration is an emulator `wm size`/`wm density` override and is recorded separately from the physical device size. `font_scale` is the Android system font scale setting.

## Before captures

Location: [before](before/). 24 captures from the pre-refinement build:

- Standard 1080×2400: `android-1080x2400-home.png`, `data.png`, `detail.png`, `asset-detail.png`, `facility-detail.png`, `filters.png`, `date-picker.png`, `category-selector.png`, `region-selector.png`, `map.png`, `nearby.png`, `network.png`, `settings.png`, `loading.png`, `error.png`, `offline-home.png`, `offline-data.png`, `offline-detail.png`.
- Compact 720×1280: `android-720x1280-compact-home.png`, `android-720x1280-compact-data.png`.
- Font scale 1.3: `android-1080x2400-font-scale-1.3-home.png`, `data.png`, `detail.png`, `filters.png`.

## After captures

Location: [after](after/). 53 captures from the rebuilt APK. All after captures were reviewed against the before set and scanned for chromatic pixels: 0 files contained hue/saturation (maximum HSL saturation 0 across all 53 PNGs).

### Standard phone, 1080×2400 px, 420 dpi (411×914 dp), font scale 1.0

| Area | Before | After |
| --- | --- | --- |
| Home dashboard | [before](before/android-1080x2400-home.png) | [after](after/android-1080x2400-home.png) |
| Data records | [before](before/android-1080x2400-data.png) | [after](after/android-1080x2400-data.png) |
| Activity detail | [before](before/android-1080x2400-detail.png) | [after](after/android-1080x2400-detail-activity.png) |
| Asset detail | [before](before/android-1080x2400-asset-detail.png) | [after](after/android-1080x2400-detail-asset.png) |
| Facility detail | [before](before/android-1080x2400-facility-detail.png) | [after](after/android-1080x2400-detail-facility.png) |
| Filter sheet | [before](before/android-1080x2400-filters.png) | [after](after/android-1080x2400-filter-sheet.png) |
| Date picker | [before](before/android-1080x2400-date-picker.png) | [after](after/android-1080x2400-date-picker.png) |
| Category selector | [before](before/android-1080x2400-category-selector.png) | [after](after/android-1080x2400-category-selector.png) |
| Region selector | [before](before/android-1080x2400-region-selector.png) | [after](after/android-1080x2400-region-selector.png) |
| Settings | [before](before/android-1080x2400-settings.png) | [after](after/android-1080x2400-settings.png) |
| Map shell | [before](before/android-1080x2400-map.png) | [after](after/android-1080x2400-map.png) |
| Nearby sheet | [before](before/android-1080x2400-nearby.png) | [after](after/android-1080x2400-nearby.png) |
| Network shell | [before](before/android-1080x2400-network.png) | [after](after/android-1080x2400-network.png) |
| Loading | [before](before/android-1080x2400-loading.png) | [after](after/android-1080x2400-loading.png) |
| Error | [before](before/android-1080x2400-error.png) | [after](after/android-1080x2400-error.png) |
| Offline Home | [before](before/android-1080x2400-offline-home.png) | [after](after/android-1080x2400-offline-home.png) |
| Offline Data | [before](before/android-1080x2400-offline-data.png) | [after](after/android-1080x2400-offline-data.png) |

Additional after states at standard configuration:

- [Active filter applied (Home with Inspection and badge count)](after/android-1080x2400-filters-applied.png)
- [Filter sheet with selected category](after/android-1080x2400-filter-selected.png)
- [Empty Data search](after/android-1080x2400-empty-search.png)
- [Empty dashboard filter range](after/android-1080x2400-empty-filter.png)
- [Offline relaunch Data](after/android-1080x2400-offline-data.png)

### Compact phone, 720×1280 px, 320 dpi (360×640 dp)

Font scale 1.0:

- [Home](after/android-720x1280-compact-home.png) ([before](before/android-720x1280-compact-home.png))
- [Data](after/android-720x1280-compact-data.png) ([before](before/android-720x1280-compact-data.png))
- [Activity detail](after/android-720x1280-compact-detail.png)
- [Filter sheet](after/android-720x1280-compact-filter-sheet.png)
- [Settings](after/android-720x1280-compact-settings.png)
- [Map](after/android-720x1280-compact-map.png)
- [Nearby sheet](after/android-720x1280-compact-nearby.png)
- [Network](after/android-720x1280-compact-network.png)

Font scale 1.3 (130%):

- [Home](after/android-720x1280-compact-font-scale-1.3-home.png)
- [Data](after/android-720x1280-compact-font-scale-1.3-data.png)
- [Activity detail](after/android-720x1280-compact-font-scale-1.3-detail.png)
- [Filter sheet](after/android-720x1280-compact-font-scale-1.3-filter-sheet.png)

### Standard phone at font scale 1.3 (130%)

- [Home](after/android-1080x2400-font-scale-1.3-home.png) ([before](before/android-1080x2400-font-scale-1.3-home.png))
- [Data](after/android-1080x2400-font-scale-1.3-data.png) ([before](before/android-1080x2400-font-scale-1.3-data.png))
- [Activity detail](after/android-1080x2400-font-scale-1.3-detail.png) ([before](before/android-1080x2400-font-scale-1.3-detail.png))
- [Filter sheet](after/android-1080x2400-font-scale-1.3-filter-sheet.png) ([before](before/android-1080x2400-font-scale-1.3-filters.png))
- [Date picker](after/android-1080x2400-font-scale-1.3-date-picker.png)
- [Settings](after/android-1080x2400-font-scale-1.3-settings.png)
- [Map](after/android-1080x2400-font-scale-1.3-map.png)
- [Network](after/android-1080x2400-font-scale-1.3-network.png)

### Standard phone at font scale 2.0 (200% accessibility configuration)

- [Home](after/android-1080x2400-font-scale-2.0-home.png)
- [Data](after/android-1080x2400-font-scale-2.0-data.png)
- [Activity detail](after/android-1080x2400-font-scale-2.0-detail.png)
- [Filter sheet](after/android-1080x2400-font-scale-2.0-filter-sheet.png)
- [Settings](after/android-1080x2400-font-scale-2.0-settings.png)
- [Map](after/android-1080x2400-font-scale-2.0-map.png)
- [Network](after/android-1080x2400-font-scale-2.0-network.png)

### Large phone width, 1440×3200 px, 480 dpi (480×1067 dp), font scale 1.0

- [Home](after/android-1440x3200-large-home.png)
- [Data](after/android-1440x3200-large-data.png)
- [Activity detail](after/android-1440x3200-large-detail.png)
- [Filter sheet](after/android-1440x3200-large-filter-sheet.png)
- [Settings](after/android-1440x3200-large-settings.png)

## Review notes

- The before baseline showed oversized app bars and applied-scope rows, dense border-heavy cards, a 160dp trend chart with markers on all 93 points and uneven 0/10/21/31 tick labels, two form-style buttons in detail, card-wrapped flat Settings fields, and phase/internal terminology on Map, Network and Nearby.
- The after captures show a compact 52dp top bar, one-line filter toolbar with active-filter count, 48dp bottom destinations with a restrained top marker, 8dp category bars, a 1.5dp trend line with peak-only marker and 0/10/20/30/40 ticks, 48dp search/sort controls, denser record rows, adaptive detail label-value rows and linked-record navigation rows, fixed footer filter actions, grouped Settings sections, and concise user-facing unavailable states.
- At 360×640dp the Data list increased from two full record rows before to three full rows plus a fourth partially visible row after while keeping 48dp controls and touch targets. At 2.0 font scale the KPI grid collapses to one column, section headers and category bars stack, the sort toolbar stacks, and bottom navigation labels remain complete without clipping.
- Loading, error, empty-search, empty-filter, active-filter, date-picker, dropdown, Nearby and offline states were captured and inspected. Monochrome compliance is measured by an ImageMagick HSL saturation scan with zero chromatic pixels in every after PNG.
