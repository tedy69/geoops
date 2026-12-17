# ADR-003 · Native Kotlin and Compose on Android

Accepted · 2026-12-17 · P0-01, P0-10–12

The brief requires native Kotlin and recommends Compose. Choose one app module with Compose/Material 3, Navigation Compose, ViewModels with StateFlow, Hilt and Room. Integrate native maps and location with lifecycle and permission handling. XML views could meet the native requirement but would add a second UI approach for the design. A cross-platform shell would violate the chosen native architecture.

Validate SDK, JDK and Gradle compatibility, offline startup, font scaling, native gestures and foreground location on an Android target.
