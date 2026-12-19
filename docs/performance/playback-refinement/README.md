# Android timeline playback recordings

These are silent, real emulator screen recordings captured from the debug APK on `Ech0_QR_v2_API36` (API 36, arm64, `-gpu host`, 1080x2400 at 420 dpi, 60 Hz display). Each clip was recorded with `adb shell screenrecord --time-limit 12 --size 540x1200 --bit-rate 2500000` while the timeline played continuously at the named speed for 10 seconds after Reset. The demo is the bundled 2,000-activity synthetic dataset; stress is the disposable `.benchmark` package containing `shared/datasets/benchmark.json` (12,000 activities, 1,200 assets, 1,284 nodes, 2,399 edges).

| Clip | Dataset / speed | Duration | Average active frame rate | Size |
| --- | --- | ---: | ---: | ---: |
| [Before demo 0.5x](before-demo-0.5x.mp4) | demo / 0.5x | 11.73 s | 12.45 fps | 407 KiB |
| [After demo 0.5x](after-demo-0.5x.mp4) | demo / 0.5x | 11.70 s | 57.60 fps | 496 KiB |
| [Before demo 1x](before-demo-1x.mp4) | demo / 1x | 11.73 s | 13.55 fps | 529 KiB |
| [After demo 1x](after-demo-1x.mp4) | demo / 1x | 11.73 s | 57.64 fps | 592 KiB |
| [Before demo 2x](before-demo-2x.mp4) | demo / 2x | 11.59 s | 16.22 fps | 785 KiB |
| [After demo 2x](after-demo-2x.mp4) | demo / 2x | 11.69 s | 57.73 fps | 789 KiB |
| [Before stress 2x](before-stress-2x.mp4) | stress / 2x | 11.63 s | 19.26 fps | 1.3 MiB |
| [After stress 2x](after-stress-2x.mp4) | stress / 2x | 11.67 s | 57.25 fps | 765 KiB |

Durations and frame rates were read back with AVFoundation after recording. The average active frame rate is higher after the change because the timeline thumb and completed track now redraw at display cadence instead of only on discrete window commits. Matching frame extractions at 1.0, 1.2, 1.4, 1.6, 1.8, 2.0 and 2.2 seconds from the demo 2x clips show baseline slider crops unchanged at 1.6 and 2.0 seconds (0 changed pixels over threshold in the 460x110 crop) while refined crops change between step commits (144-164 pixels at 1.4 and 1.8 seconds) and the label/window updates stay aligned. The performance evidence measured with `dumpsys gfxinfo` is in [the Phase 07 performance report](../PHASE_07.md#android-timeline-playback-refinement-reopened-phase-07-2026-12-19).

No audio, personal data, browser stand-in or synthetic demo graphics are present. The clips show the native Android app, including system status/navigation bars.
