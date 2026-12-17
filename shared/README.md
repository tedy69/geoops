# Shared data and resources

## Dataset protocol v1

[The JSON Schema](schemas/geoops-v1.schema.json) defines the versioned dataset, metadata, facilities, assets, activities and typed undirected relationships. `$defs` also defines filters, selection, graph nodes/edges and revisioned workspace snapshots. The Node validator adds checks for stable unique IDs, referential integrity, known region codes, real calendar timestamps and duplicate unordered relationships. Activity region describes the occurrence. Asset and facility coordinates describe those entities. See [architecture](../docs/ARCHITECTURE.md) for query rules.

| Dataset | Activities | Assets | Facilities | Explicit edges |
| --- | ---: | ---: | ---: | ---: |
| `fixture.json` | 36 | 12 | 6 | 21 |
| `demo.json` | 2,000 | 200 | 24 | 399 |
| `benchmark.json` | 12,000 | 1,200 | 84 | 2,399 |

`demo.metadata.json` is generated from the same demo object and lets both shells read the attribution and time zone without parsing all records on launch. All activity/entity names, coordinates within each region and relationships are synthetic. The generator rounds coordinates to five decimals and uses fixed regional anchors and seeds. Geography comes from Natural Earth independently of the operational data.

### Fixture expectations

- In `Asia/Jakarta`, June 2025 includes `EV-2`, `EV-3` and `EV-4`. The inclusive lower boundary is `2025-05-31T17:00:00Z` and the exclusive upper boundary is `2025-06-30T17:00:00Z`.
- The June subset contains two distinct assets and two regions. Its values are 60 minutes and 6 items, reported separately. Its active asset/facility subgraph has four nodes and three links. `A-12` is isolated when it appears in a broader fixture query.
- Filters carry `startInclusive` and `endExclusive` as Jakarta calendar dates. Use `null` for an unbounded side and empty lists for all categories/regions. Initial bounded dates span the dataset. A bounded end must follow a bounded start. Snapshots carry a revision and query ID. Table pages are zero-based and contain at most 100 rows.
- Comparison uses the immediately preceding equal-length calendar range if the data covers it. For zero prior count, keep the signed count change and use `null` for percent. Without a comparable window, use `null` for comparison. Compute percentages as `100 × (current − previous) / previous` when the prior count is positive.

## Import samples

Both editable sample files use the synthetic fixture and are exercised by the Rust importer tests. The [desktop IPC contract](../docs/DESKTOP_IPC.md) covers preview, activation and export.

- [CSV sample](datasets/sample-activities.csv) uses one activity row per line with a header, UTF-8, comma delimiters and standard double-quoted cell escaping. The first six columns are `activityId`, `assetId`, `assetName`, `assetRegionCode`, `assetLongitude`, `assetLatitude`. The facility columns follow with `facilityId`, `facilityName`, `facilityRegionCode`, `facilityLongitude`, `facilityLatitude`. The last eight are `timestamp`, `regionCode`, `category`, `status`, `longitude`, `latitude`, `value`, `unit`. Repeated asset and facility definitions must agree. CSV provides no explicit relationships, so entities may appear as isolated nodes.
- [GeoJSON sample](datasets/sample-activities.geojson) uses a WGS 84 `FeatureCollection` of `Point` features with string `id` and `[longitude, latitude]`. Properties contain the activity fields except `id` and `coordinates`. Collection-level `facilities` and `assets` provide the referenced entity definitions. `metadata` carries optional provenance on import. The optional `relationships` collection contains the source's explicit undirected links.
- Treat missing or empty required fields, unknown columns/record properties, unsupported coordinates and timestamps, inconsistent repeated rows, dangling references and duplicate relationships as validation errors. Preview must preserve the current dataset until validation succeeds. If optional metadata is absent, derive explicit local-file provenance. Preserve an empty relationship collection when none comes from the source.

## Offline geography, fonts and notice

[Resource manifest](resources.json) pins source revisions and digests for the included data and unmodified font. Natural Earth v5.1.2 Admin 0 and Admin 1 at 1:10m is public domain. GeoOps filters it to Indonesia, retains only codes and names, and rounds coordinates. The source snapshot has 33 province features and predates newer divisions. It is a general reference layer. Use the source attribution “Made with Natural Earth.” wherever the map is displayed. The style uses the named local GeoJSON sources below and supports no street tiles or routing. [Natural Earth terms](https://www.naturalearthdata.com/about/terms-of-use/).

`map-styles/indonesia-v1.style.json` uses `indonesia-country.geojson` and `indonesia-provinces.geojson` next to the style. Tauri packages them under `data/map-styles/`, and Android packages them under `assets/geoops/map-styles/`. For MapLibre integration, resolve the files from that platform's own resource directory and set each source's `data` to the parsed local FeatureCollection. This gives both renderers a self-contained style with no remote tile, sprite or glyph dependency. [MapLibre GeoJSON source](https://maplibre.org/maplibre-style-spec/sources/#geojson).

Plus Jakarta Sans is redistributed unmodified under the SIL Open Font License 1.1. The original [license notice](fonts/OFL.txt) ships with both bundles. Both shells use the same local font, shared token palette and generated semantic roles. The shared typographic icon supports native launchers and the desktop tab during the foundation phase. [Upstream font repository](https://github.com/googlefonts/PlusJakartaSans).
