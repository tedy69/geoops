# GeoOps

GeoOps is a desktop and Android workspace for reviewing synthetic facility activity across Indonesia. The desktop workbench supports the map, network graph, charts, global filters, records and local file workflows; Android provides a native Compose application with Room persistence, analytics, MapLibre Native map, Compose Canvas network graph and foreground Nearby assets. Both platforms also provide Phase 07 P1 persisted light/dark appearance, period and region cohort comparison, and bounded seven-day timeline playback. Both projects share deterministic datasets, contracts, design tokens and licensed resources.

- [Desktop setup and build](desktop/README.md)
- [Android setup and build](mobile/README.md)
- [Data contracts, samples and resource licenses](shared/README.md)
- [Requirements](docs/REQUIREMENTS.md), [architecture](docs/ARCHITECTURE.md), [design](DESIGN.md), and [verification status](docs/PROGRESS.md)

## Verify shared resources

Use Node 22.13 or later in the 22.x line (or Node 24), pnpm 12.3.4 and Python 3.10 or later. Install desktop development dependencies for the JSON Schema validator, then run these from the repository root.

```sh
pnpm --dir desktop install --frozen-lockfile
node scripts/generate-datasets.mjs --check
node scripts/generate-tokens.mjs --check
node scripts/validate-datasets.mjs
node --test scripts/contracts.test.mjs
python3 scripts/validate-csv-sample.py
```

Run the two generator commands without `--check` to regenerate the committed dataset, token and style outputs after editing their sources. The independent platform builds consume the committed outputs. See [the progress tracker](docs/PROGRESS.md) for the current phase and device evidence.
