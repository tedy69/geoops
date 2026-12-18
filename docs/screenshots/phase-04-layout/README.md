# Desktop layout refinement captures

Chrome rendered the bundled synthetic demo with the test IPC stand-in. Both sets contain the dashboard and each of its five fullscreen widgets at all five viewport sizes. The before set was recorded after chart actions were consolidated, while the prior panel sizing, map framing, graph layout and record columns were still in place. The [earlier dashboard](../phase-04-refinement/browser-1440x900-populated.png) also shows the original duplicated chart titles and controls.

| Viewport | Before dashboard | After dashboard | After fullscreen examples |
| --- | --- | --- | --- |
| 1920×1080 | [Before](before/1920x1080-dashboard.png) | [After](after/1920x1080-dashboard.png) | [Trend](after/1920x1080-activity-trend.png), [Categories](after/1920x1080-activity-by-category.png) |
| 1440×900 | [Before](before/1440x900-dashboard.png) | [After](after/1440x900-dashboard.png) | [Map](after/1440x900-activity-map.png), [Network](after/1440x900-network.png), [Records](after/1440x900-records.png) |
| 1280×800 | [Before](before/1280x800-dashboard.png) | [After](after/1280x800-dashboard.png) | [Map](after/1280x800-activity-map.png), [Network](after/1280x800-network.png) |
| 1024×768 | [Before](before/1024x768-dashboard.png) | [After](after/1024x768-dashboard.png) | [Trend](after/1024x768-activity-trend.png), [Records](after/1024x768-records.png) |
| 480×820 | [Before](before/480x820-dashboard.png) | [After](after/480x820-dashboard.png) | [Map](after/480x820-activity-map.png), [Network](after/480x820-network.png), [Records](after/480x820-records.png) |

Fullscreen files use `<viewport>-<widget>.png` in `before/` and `after/`, with `activity-map`, `network`, `activity-trend`, `activity-by-category` and `records` as widget names. The compact dashboard capture shows the top of the scrollable workspace.

Interaction captures: [density](interaction/browser-1440x900-map-density.png), [regions](interaction/browser-1440x900-map-regions.png), [marker details](interaction/browser-1440x900-map-marker-detail.png), [selected network node](interaction/browser-1440x900-network-selected.png), [loading](interaction/browser-loading.png), [empty](interaction/browser-empty.png), [error](interaction/browser-load-error.png) and [benchmark fixture](interaction/browser-1440x900-benchmark-smoke.png).

The [progress record](../../PROGRESS.md) distinguishes the browser screenshots and measurements from the native macOS release checks.
