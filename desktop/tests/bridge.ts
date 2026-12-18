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
type BridgeState = { calls: Call[]; importMode: 'valid' | 'cancel' | 'invalid' | 'isolated' | 'coordination' };
export type MockWindow = Window & { geoopsTest: BridgeState };

const demo = JSON.parse(readFileSync(new URL('../../shared/datasets/demo.json', import.meta.url), 'utf8')) as Document;
const benchmark = JSON.parse(readFileSync(new URL('../../shared/datasets/benchmark.json', import.meta.url), 'utf8')) as Document;
const fixture = JSON.parse(readFileSync(new URL('../../shared/datasets/fixture.json', import.meta.url), 'utf8')) as Document;
const boundaries = JSON.parse(readFileSync(new URL('../../shared/map-styles/indonesia-provinces.geojson', import.meta.url), 'utf8')) as {
  features: { properties: { code: string; name: string } }[];
};
const names = Object.fromEntries(boundaries.features.map(({ properties }) => [properties.code, properties.name]));

export async function mockDesktop(page: Page, failBoot = false, dataset: 'demo' | 'benchmark' = 'demo') {
  await page.addInitScript(({ demo, fixture, names, failBoot }) => {
    const browser = window as MockWindow & { __TAURI_INTERNALS__: { invoke(command: string, args?: Record<string, unknown>): Promise<unknown> } };
    browser.geoopsTest = { calls: [], importMode: 'valid' };
    let data = demo;
    let revision = 1;
    let fail = failBoot;
    const importDocument = () => {
      const mode = browser.geoopsTest.importMode;
      if (mode === 'isolated') return { ...fixture, relationships: [] };
      if (mode === 'coordination') {
        return { ...fixture, relationships: fixture.relationships.filter(({ kind }) => kind === 'coordination') };
      }
      return fixture;
    };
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
    const graphFor = (rows: Activity[]) => {
      const activeAssets = new Set(rows.map(({ assetId }) => assetId));
      const assets = data.assets.filter(({ id }) => activeAssets.has(id));
      const activeFacilities = new Set(assets.map(({ facilityId }) => facilityId));
      const baseNodes = [
        ...assets.map(({ id, name }) => ({ entity: { type: 'asset' as const, id }, label: name })),
        ...data.facilities.filter(({ id }) => activeFacilities.has(id)).map(({ id, name }) => ({ entity: { type: 'facility' as const, id }, label: name })),
      ];
      const ids = new Set(baseNodes.map(({ entity }) => nodeId(entity)));
      const edges = data.relationships.map((edge) => ({ ...edge, source: nodeId(edge.source), target: nodeId(edge.target) }))
        .filter((edge) => ids.has(edge.source) && ids.has(edge.target));
      const degree = new Map<string, number>();
      for (const edge of edges) {
        degree.set(edge.source, (degree.get(edge.source) ?? 0) + 1);
        degree.set(edge.target, (degree.get(edge.target) ?? 0) + 1);
      }
      const total = data.assets.length + data.facilities.length;
      const nodes = baseNodes.map((node, index) => {
        const angle = (index / total) * Math.PI * 2;
        const value = degree.get(nodeId(node.entity)) ?? 0;
        return {
          ...node, id: nodeId(node.entity), degree: value,
          degreeCentrality: baseNodes.length > 1 ? value / (baseNodes.length - 1) : 0,
          position: { x: Math.cos(angle), y: Math.sin(angle) },
        };
      });
      return { nodes, edges };
    };
    const nodeDetail = (rows: Activity[], endpoint: Endpoint) => {
      const graph = graphFor(rows);
      const wanted = nodeId(endpoint);
      const node = graph.nodes.find(({ id }) => id === wanted);
      if (!node) return null;
      const neighbors = graph.nodes.filter((candidate) => graph.edges.some((edge) =>
        (edge.source === wanted && edge.target === candidate.id) || (edge.target === wanted && edge.source === candidate.id)));
      const adjacent = new Map<string, string[]>();
      for (const edge of graph.edges) {
        adjacent.set(edge.source, [...(adjacent.get(edge.source) ?? []), edge.target]);
        adjacent.set(edge.target, [...(adjacent.get(edge.target) ?? []), edge.source]);
      }
      const seen = new Set([wanted]);
      const queue = [wanted];
      while (queue.length) {
        for (const next of adjacent.get(queue.shift()!) ?? []) {
          if (!seen.has(next)) { seen.add(next); queue.push(next); }
        }
      }
      return { node, neighbors, componentSize: seen.size };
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
          category: row.category, region: names[row.regionCode] ?? row.regionCode, status: row.status, value: '',
        };
        return values[options.sort.column];
      };
      filtered.sort((a, b) => {
        const order = options.sort.column === 'value'
          ? a.unit.localeCompare(b.unit) || a.value - b.value
          : value(a).localeCompare(value(b));
        return (options.sort.direction === 'asc' ? order : -order) || a.id.localeCompare(b.id);
      });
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
        const comparisonSide = (filter: Filter) => {
          const rows = matching(filter);
          const activeAssets = new Set(rows.map(({ assetId }) => assetId));
          const assets = data.assets.filter(({ id }) => activeAssets.has(id));
          const graph = graphFor(rows);
          const regions = group(rows.map(({ regionCode }) => regionCode));
          const unitTotals = new Map<string, number>();
          for (const row of rows) unitTotals.set(row.unit, (unitTotals.get(row.unit) ?? 0) + row.value);
          return {
            summary: {
              activityCount: rows.length, activeAssetCount: assets.length, regionCount: regions.length,
              relationshipCount: graph.edges.length, comparison: null,
            },
            trend: group(rows.map(({ timestamp }) => localDay(timestamp))).map(({ key, count }) => ({ date: key, count })),
            categories: group(rows.map(({ category }) => category)),
            regions,
            valueTotals: [...unitTotals].sort(([left], [right]) => left.localeCompare(right)).map(([unit, total]) => ({ unit, total })),
          };
        };
        const scope = args.scope as Scope | undefined;
        if (command === 'compare_workspaces') {
          if (args.datasetRevision !== revision) throw { code: 'stale_revision', message: 'The active dataset changed. Retry the comparison.' };
          return {
            datasetRevision: args.datasetRevision,
            requestId: args.requestId,
            primary: comparisonSide(args.primary as Filter),
            secondary: comparisonSide(args.secondary as Filter),
          };
        }
        if (command === 'query_workspace' && scope) {
          const rows = matching(scope.filter);
          const activeAssets = new Set(rows.map(({ assetId }) => assetId));
          const assets = data.assets.filter(({ id }) => activeAssets.has(id));
          const graph = graphFor(rows);
          const regions = group(rows.map(({ regionCode }) => regionCode));
          return {
            ...scope, summary: { activityCount: rows.length, activeAssetCount: assets.length, regionCount: regions.length,
              relationshipCount: graph.edges.length, comparison: null },
            trend: group(rows.map(({ timestamp }) => localDay(timestamp))).map(({ key, count }) => ({ date: key, count })),
            categories: group(rows.map(({ category }) => category)), regions,
            markers: rows.map(({ id, coordinates }) => ({ activityId: id, coordinates })),
            graph, activityPage: records(rows, firstPage),
          };
        }
        if (command === 'query_activity_page' && scope) return { scope, result: records(matching(scope.filter), args.options as TableOptions) };
        if (command === 'get_record_detail' && scope) {
          const selection = args.selection as Selection;
          if (selection.type === 'activity') {
            const activity = data.activities.find(({ id }) => id === selection.id);
            const asset = data.assets.find(({ id }) => id === activity?.assetId);
            const facility = data.facilities.find(({ id }) => id === asset?.facilityId);
            return { scope, result: { type: 'activity', activity, asset, facility } };
          }
          if (selection.type === 'asset') {
            const asset = data.assets.find(({ id }) => id === selection.id);
            const facility = data.facilities.find(({ id }) => id === asset?.facilityId);
            return { scope, result: { type: 'asset', asset, facility } };
          }
          const facility = data.facilities.find(({ id }) => id === selection.id);
          return { scope, result: { type: 'facility', facility } };
        }
        if (command === 'get_node_detail' && scope) {
          const result = nodeDetail(matching(scope.filter), args.node as Endpoint);
          if (!result) throw { code: 'not_found', message: 'That network entity is not in the current scope.' };
          return { scope, result };
        }
        if (command === 'preview_import') {
          if (browser.geoopsTest.importMode === 'invalid') throw { code: 'invalid_input', message: 'Use all 19 CSV columns from the GeoOps sample.' };
          if (browser.geoopsTest.importMode === 'cancel') return { status: 'cancelled' };
          return { status: 'ready', previewId: 7, baseRevision: revision, summary: summarize(importDocument()) };
        }
        if (command === 'discard_import') return info();
        if (command === 'commit_import') {
          data = importDocument();
          ++revision;
          return info();
        }
        if (command === 'load_default_dataset') { data = demo; ++revision; return info(); }
        if (command === 'export_csv' && scope) return { status: 'saved', rowCount: matching(scope.filter).length, scope };
        if (command === 'save_chart_png') return { status: 'saved' };
        throw { code: 'unknown_command', message: 'Unexpected test call.' };
      },
    };
  }, { demo: dataset === 'benchmark' ? benchmark : demo, fixture, names, failBoot });
}
