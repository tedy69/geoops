# ADR-008 · Shared semantic design tokens

Accepted · 2026-12-17 · P0-17–18, P1-01

Store the exact eight grayscale values and semantic role mappings in one shared JSON source. Generate CSS and Kotlin constants and derive renderer styling from those roles. Share font files and document their license. Separate handwritten palettes would allow the web, Android, and renderer defaults to drift.

Verify deterministic generation, actual contrast on each surface, outline and shape/pattern encoding, and grayscale results in the apps. Light is the P0 theme and dark is P1. Use the same raw palette in both mappings.
