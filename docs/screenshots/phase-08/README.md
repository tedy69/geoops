# Phase 08 visual evidence

## Desktop timeline after pressing Escape

Each pair starts with the bundled demo, opens Timeline by keyboard, seeks to window 86/87 (`24–30 Sep 2025`), waits for the 166-activity snapshot, then presses Escape with the slider focused. The baseline stays at 166 activities with filters locked. Phase 08 closes the panel, restores 2,000 activities across the workbench, enables the filters and makes the Timeline button's focus ring visible.

| Appearance | Before (`d36c714`) | After (`92a13eb`) |
| --- | --- | --- |
| Light | [Escape leaves playback open](before-desktop-light.png) | [Original scope and focus restored](after-desktop-light.png) |
| Dark | [Escape leaves playback open](before-desktop-dark.png) | [Original scope and focus restored](after-desktop-dark.png) |

Both pairs use Chrome, a 1440×900 CSS viewport at 1× device scale and the Playwright stand-in IPC. Both renders settled before capture. ImageMagick counted 311,114 changed pixels in light and 405,176 in dark, reflecting the closed panel and restored data. These are state comparisons, so a pixel-match threshold would be inappropriate. The real packaged macOS app was also exercised using its accessibility tree and native Escape key; see the [release manifest](../../RELEASE.md).

## Android

[Home](android-home.png) shows the bundled synthetic dataset, chart labels and bottom navigation. [Network](android-network.png) shows three explicit links for Backup unit 40. [Record detail after relaunch in airplane mode](android-offline-record.png) shows `EV-240` and its linked asset and facility. The Android API 36 emulator used 1080×2400 device pixels (411×914dp), at font scale 1.0. The [native Phase 07 gallery](../phase-07/README.md) contains the compact and larger-text evidence.

## Scoped Anti-Slop gate

| Check | Evidence |
| --- | --- |
| Direction and contrast | `DESIGN.md` supplies a quiet monochrome analyst workbench and compact field interface (Energy 1 / Rhythm 2 / Motion 1). Pixel screenshot mode used matched viewports, direct review and 4× crops of the slider and launcher focus. Each Phase 08 PNG is strictly grayscale. Focus black/white is 21:1; locked filter text is 7.35:1 in light and 4.95:1 in dark. |
| Controls and recovery | Desktop Timeline opens with focus, the slider responds to arrows/End, the speed and Play/Pause/Reset controls change playback, and Escape and Close restore the scope and opener focus. The maximized-widget test verifies one dismissal per keypress. The narrow 480×420 automated case scrolls playback into view and changes speed. These checked browser interactions reported no page or console errors in the two matched capture runs. |
| Native and scope boundaries | The Android instrumentation checks cover 48dp control bounds and adaptive playback rows. The release emulator click-through opened and closed playback, selected 2×, played, paused and reset, switched Map to Density, used a simulated fix for Nearby, opened a network node and relaunched offline into a record. Phase 07 provides the large-text captures. No new palette, UI copy, or layout was introduced. Pixel doctor found Pillow, NumPy, SciPy, Python Playwright/Chromium, ffmpeg and ffprobe unavailable. The human-first screenshot workflow used actual renders plus ImageMagick; no automated clone score or zoom certification is claimed. |
