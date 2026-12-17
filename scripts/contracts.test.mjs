import assert from 'node:assert/strict';
import { test } from 'node:test';
import { assertContract, read, validateDataset } from './validate-datasets.mjs';

test('fixture spans both Jakarta date boundaries and preserves separate units', () => {
  const { activities } = read('datasets/fixture.json');
  const filter = { startInclusive: '2025-06-01', endExclusive: '2025-07-01', categories: [], regionCodes: [] };
  assertContract('filter', filter);
  const start = Date.parse(`${filter.startInclusive}T00:00:00+07:00`);
  const end = Date.parse(`${filter.endExclusive}T00:00:00+07:00`);
  const inJune = activities.filter(({ timestamp }) => Date.parse(timestamp) >= start && Date.parse(timestamp) < end);
  assert.deepEqual(inJune.map(({ id }) => id), ['EV-2', 'EV-3', 'EV-4']);
  assert.deepEqual([...new Set(inJune.map(({ assetId }) => assetId))], ['A-1', 'A-2']);
  assert.equal(inJune.filter(({ unit }) => unit === 'minutes').reduce((sum, { value }) => sum + value, 0), 60);
  assert.equal(inJune.find(({ unit }) => unit === 'items').value, 6);
});

test('rejects wrong coordinates, rollover dates, unknown referents and missing required fields', () => {
  const mutations = [
    [(data) => { data.activities[0].coordinates.latitude = 106.8; }, /latitude/],
    [(data) => { data.activities[0].timestamp = '2025-02-30T01:00:00Z'; }, /Invalid calendar timestamp/],
    [(data) => { data.activities[0].assetId = 'does-not-exist'; }, /Unknown asset/],
    [(data) => { delete data.activities[0].unit; }, /must have required property 'unit'/],
    [(data) => { data.activities[0].regionCode = 'ID-ZZ'; }, /Unknown region/],
  ];
  for (const [mutate, expected] of mutations) {
    const fixture = read('datasets/fixture.json');
    mutate(fixture);
    assert.throws(() => validateDataset(fixture), expected);
  }
});

test('undirected edges reject reversed duplicates and self links and allow isolated nodes', () => {
  const fixture = read('datasets/fixture.json');
  const original = fixture.relationships[0];
  assert.ok(fixture.activities.some(({ assetId }) => assetId === 'A-12'));
  assert.ok(!fixture.relationships.some(({ source, target }) => source.id === 'A-12' || target.id === 'A-12'));
  fixture.relationships.push({ ...original, id: 'reversed', source: original.target, target: original.source });
  assert.throws(() => validateDataset(fixture), /Duplicate relationship endpoints/);
  fixture.relationships.pop();
  fixture.relationships.push({ ...original, id: 'self', target: original.source });
  assert.throws(() => validateDataset(fixture), /Self relationship/);
  fixture.relationships = [];
  assert.doesNotThrow(() => validateDataset(fixture));
});

test('snapshot schema supports an empty result under a single revision and bounds table page size', () => {
  const emptySnapshot = {
    datasetRevision: 1,
    queryId: 'request-2',
    filter: { startInclusive: null, endExclusive: null, categories: ['inspection'], regionCodes: ['ID-JK'] },
    summary: { activityCount: 0, activeAssetCount: 0, regionCount: 0, relationshipCount: 0, comparison: null },
    trend: [], categories: [], regions: [], markers: [], graph: { nodes: [], edges: [] },
    activityPage: { page: 0, pageSize: 25, totalCount: 0, items: [] },
  };
  assertContract('workspaceSnapshot', emptySnapshot);
  emptySnapshot.activityPage.pageSize = 101;
  assert.throws(() => assertContract('workspaceSnapshot', emptySnapshot), /must be <= 100/);
});

test('benchmark covers the required workload and every benchmark asset appears in activities', () => {
  const { assets, activities, relationships } = read('datasets/benchmark.json');
  assert.ok(activities.length > 10_000);
  assert.ok(assets.length > 1_000);
  assert.ok(relationships.length > assets.length);
  assert.equal(new Set(activities.map(({ assetId }) => assetId)).size, assets.length);
});
