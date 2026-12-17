import { readFileSync } from 'node:fs';
import type { Page } from '@playwright/test';
import type { Activity, DatasetInfo, Filter, Scope, Selection, TableOptions, Workspace } from '../src/services/desktop';

type Metadata = DatasetInfo['summary']['metadata'];
type Entity = { id: string; name: string; regionCode: string; coordinates: Activity['coordinates'] };
type Asset = Entity & { facilityId: string };
type Endpoint = Workspace['graph']['nodes'][number]['entity'];
type Link = Omit<Workspace['graph']['edges'][number], 'source' | 'target'> & { source: Endpoint; target: Endpoint };
type Document = { metadata: Metadata; facilities: Entity[]; assets: Asset[]; activities: Activity[]; relationships: Link[] };
type Call = { command: string; args: Record<string, unknown> };
type BridgeState = { calls: Call[]; importMode: 'valid' | 'cancel' | 'invalid' };
export type MockWindow = Window & { geoopsTest: BridgeState };

const demo = JSON.parse(readFileSync(new URL('../../shared/datasets/demo.json', import.meta.url), 'utf8')) as Document;
const fixture = JSON.parse(readFileSync(new URL('../../shared/datasets/fixture.json', import.meta.url), 'utf8')) as Document;
const boundaries = JSON.parse(readFileSync(new URL('../../shared/map-styles/indonesia-provinces.geojson', import.meta.url), 'utf8')) as {
  features: { properties: { code: string; name: string } }[];
};
const names = Object.fromEntries(boundaries.features.map(({ properties }) => [properties.code, properties.name]));

export async function mockDesktop(page: Page, failBoot = false) {
  await page.addInitScript(({ demo, fixture, names, failBoot }) => {
    const browser = window as MockWindow & { __TAURI_INTERNALS__: { invoke(command: string, args?: Record<string, unknown>): Promise<unknown> } };
    browser.geoopsTest = { calls: [], importMode: 'valid' };
    let data = demo;
    let revision = 1;
    let fail = failBoot;
    const localDay = (time: string) => new Date(Date.parse(time) + 7 * 3600 * 1000).toISOString().slice(0, 10);
    const nodeId = ({ id, type }: Endpoint) => type + ':' + id;
    const summarize = (source: Document) => {
      const dates = source.activities.map(({ timestamp }) => localDay(timestamp)).sort();
      return {
        metadata: source.metadata, activityCount: source.activities.length, assetCount: source.assets.length,
        facilityCount: source.facilities.length, relationshipCount: source.relationships.length,
        firstDate: dates[0] ?? null, lastDate: dates.at(-1) ?? null,
      };
    };
    const info = () => {
      const codes = new Set(data.activities.map(({ regionCode }) => regionCode));
      return { datasetRevision: revision, summary: summarize(data),
        categories: [...new Set(data.activities.map(({ category }) => category))].sort(),
        regionNames: Object.fromEntries([...codes].map((code) => [code, names[code] ?? code])),
      };
    };
    const matching = (filter: Filter) => data.activities.filter((row) => {
      const date = localDay(row.timestamp);
      return (!filter.startInclusive || date >= filter.startInclusive) && (!filter.endExclusive || date < filter.endExclusive)
        && (!filter.categories.length || filter.categories.includes(row.category)) && (!filter.regionCodes.length || filter.regionCodes.includes(row.regionCode));
    });
    const group = (keys: string[]) => {
      const counts = new Map<string, number>();
      for (const key of keys) counts.set(key, (counts.get(key) ?? 0) + 1);
      return [...counts].sort(([a], [b]) => a.localeCompare(b)).map(([key, count]) => ({ key, count }));
    };
    const firstPage: TableOptions = { search: '', page: 0, pageSize: 25, sort: { column: 'timestamp', direction: 'desc' } };
    const records = (rows: Activity[], options: TableOptions) => {
      const text = options.search.trim().toLowerCase();
      const byAsset = new Map(data.assets.map((asset) => [asset.id, asset]));
      const filtered = rows.filter((row) => [row.id, row.category, row.regionCode, names[row.regionCode], byAsset.get(row.assetId)?.name]
        .some((value) => value?.toLowerCase().includes(text)));
      const value = (row: Activity) => {
        const values = {
          activityId: row.id, timestamp: row.timestamp, asset: byAsset.get(row.assetId)?.name ?? row.assetId,
          category: row.category, region: row.regionCode, status: row.status, value: String(row.value),
        };
        return values[options.sort.column];
      };
      filtered.sort((a, b) => (options.sort.direction === 'asc' ? 1 : -1) * value(a).localeCompare(value(b)) || a.id.localeCompare(b.id));
      const offset = options.page * options.pageSize;
      const items = filtered.slice(offset, offset + options.pageSize);
      return {
        page: options.page, pageSize: options.pageSize, totalCount: filtered.length, items,
        assetNames: Object.fromEntries(items.map((row) => [row.assetId, byAsset.get(row.assetId)?.name ?? row.assetId])),
      };
    };
    browser.__TAURI_INTERNALS__ = {
      async invoke(command, args = {}) {
        browser.geoopsTest.calls.push({ command, args });
        if (command === 'dataset_info') {
          if (fail) {
            fail = false;
            await new Promise((resolve) => setTimeout(resolve, 500));
            throw { code: 'bundled_data', message: 'GeoOps could not load the bundled dataset.' };
          }
          return info();
        }
        const scope = args.scope as Scope | undefined;
        if (command === 'query_workspace' && scope) {
          const rows = matching(scope.filter);
          const activeAssets = new Set(rows.map(({ assetId }) => assetId));
          const assets = data.assets.filter(({ id }) => activeAssets.has(id));
          const activeFacilities = new Set(assets.map(({ facilityId }) => facilityId));
          const nodes = [
            ...assets.map(({ id, name }) => ({ entity: { type: 'asset' as const, id }, label: name })),
            ...data.facilities.filter(({ id }) => activeFacilities.has(id)).map(({ id, name }) => ({ entity: { type: 'facility' as const, id }, label: name })),
          ];
          const ids = new Set(nodes.map(({ entity }) => nodeId(entity)));
          const edges = data.relationships.map((edge) => ({ ...edge, source: nodeId(edge.source), target: nodeId(edge.target) }))
            .filter((edge) => ids.has(edge.source) && ids.has(edge.target));
          const regions = group(rows.map(({ regionCode }) => regionCode));
          return {
            ...scope, summary: { activityCount: rows.length, activeAssetCount: assets.length, regionCount: regions.length,
              relationshipCount: edges.length, comparison: null },
            trend: group(rows.map(({ timestamp }) => localDay(timestamp))).map(({ key, count }) => ({ date: key, count })),
            categories: group(rows.map(({ category }) => category)), regions,
            markers: rows.map(({ id, coordinates }) => ({ activityId: id, coordinates })),
            graph: { nodes: nodes.map((node) => ({ ...node, id: nodeId(node.entity), degree: 0, degreeCentrality: 0, position: { x: 0, y: 0 } })), edges },
            activityPage: records(rows, firstPage),
          };
        }
        if (command === 'query_activity_page' && scope) return { scope, result: records(matching(scope.filter), args.options as TableOptions) };
        if (command === 'get_record_detail' && scope) {
          const selection = args.selection as Selection;
          const activity = data.activities.find(({ id }) => id === selection.id);
          const asset = data.assets.find(({ id }) => id === (selection.type === 'asset' ? selection.id : activity?.assetId));
          const facility = data.facilities.find(({ id }) => id === asset?.facilityId);
          return { scope, result: { type: selection.type, activity, asset, facility } };
        }
        if (command === 'preview_import') {
          if (browser.geoopsTest.importMode === 'invalid') throw { code: 'invalid_input', message: 'Use all 19 CSV columns from the GeoOps sample.' };
          if (browser.geoopsTest.importMode === 'cancel') return { status: 'cancelled' };
          return { status: 'ready', previewId: 7, baseRevision: revision, summary: summarize(fixture) };
        }
        if (command === 'discard_import') return info();
        if (command === 'commit_import') { data = fixture; ++revision; return info(); }
        if (command === 'load_default_dataset') { data = demo; ++revision; return info(); }
        if (command === 'export_csv' && scope) return { status: 'saved', rowCount: matching(scope.filter).length, scope };
        if (command === 'save_chart_png') return { status: 'saved' };
        throw { code: 'unknown_command', message: 'Unexpected test call.' };
      },
    };
  }, { demo, fixture, names, failBoot });
}
