import { readFileSync, writeFileSync } from 'node:fs';

const target = new URL('../shared/datasets/', import.meta.url);
const regions = [
  ['ID-JK', 'Jakarta', 106.8451, -6.2088], ['ID-JB', 'Bandung', 107.6191, -6.9175],
  ['ID-JI', 'Surabaya', 112.7521, -7.2575], ['ID-YO', 'Yogyakarta', 110.3695, -7.7956],
  ['ID-SU', 'Medan', 98.6722, 3.5952], ['ID-BA', 'Denpasar', 115.2126, -8.6705],
  ['ID-KS', 'Banjarmasin', 114.591, -3.3194], ['ID-SN', 'Makassar', 119.4327, -5.1477],
  ['ID-SS', 'Palembang', 104.7566, -2.9761], ['ID-SA', 'Manado', 124.8421, 1.4748],
  ['ID-NB', 'Mataram', 116.116, -8.5833], ['ID-KI', 'Balikpapan', 116.8529, -1.2379],
];
const activityTypes = [
  ['inspection', 'minutes'], ['preventive-maintenance', 'minutes'],
  ['incident-response', 'minutes'], ['inventory-check', 'items'],
];
const statuses = ['completed', 'completed', 'completed', 'scheduled', 'needs-review'];
const assetTypes = ['Power cabinet', 'Telemetry station', 'Access sensor', 'Backup unit'];

function makeDataset({ id, label, seed, facilityCount, assetCount, activityCount }) {
  let randomState = seed;
  function nextInt(limit) {
    randomState = (Math.imul(randomState, 1664525) + 1013904223) >>> 0;
    return Math.floor((randomState / 2 ** 32) * limit);
  }

  function nearby(coordinates, radius) {
    const shift = (value) => Number((value + (nextInt(2 * radius + 1) - radius) / 100_000).toFixed(5));
    return { longitude: shift(coordinates.longitude), latitude: shift(coordinates.latitude) };
  }

  const facilities = Array.from({ length: facilityCount }, (_, index) => {
    const [regionCode, city, longitude, latitude] = regions[index % regions.length];
    const hub = 1 + Math.floor(index / regions.length);
    return { id: `F-${index + 1}`, name: `${city} service hub ${hub}`, regionCode, coordinates: nearby({ longitude, latitude }, 600) };
  });

  const assets = Array.from({ length: assetCount }, (_, index) => {
    const facility = facilities[index % facilities.length];
    return {
      id: `A-${index + 1}`,
      name: `${assetTypes[index % assetTypes.length]} ${index + 1}`,
      facilityId: facility.id,
      regionCode: facility.regionCode,
      coordinates: nearby(facility.coordinates, 140),
    };
  });

  const activities = Array.from({ length: activityCount }, (_, index) => {
    const asset = assets[index % assets.length];
    const [category, unit] = activityTypes[nextInt(activityTypes.length)];
    const quality = unit === 'minutes' ? 8 + nextInt(105) : 1 + nextInt(20);
    return {
      id: `EV-${index + 1}`,
      assetId: asset.id,
      timestamp: new Date(Date.UTC(2025, 6, 1 + nextInt(93), 2 + nextInt(13), nextInt(60))).toISOString(),
      regionCode: asset.regionCode,
      category,
      status: statuses[nextInt(statuses.length)],
      coordinates: nearby(asset.coordinates, 30),
      value: quality,
      unit,
    };
  });

  const isFixture = id === 'fixture';
  if (isFixture) {
    const boundaryRecords = [
      [0, '2025-05-31T16:59:59Z', 'inspection', 20, 'minutes'],
      [0, '2025-05-31T17:00:00Z', 'inspection', 25, 'minutes'],
      [0, '2025-06-10T09:00:00Z', 'inventory-check', 6, 'items'],
      [1, '2025-06-30T16:59:59Z', 'inspection', 35, 'minutes'],
      [2, '2025-06-30T17:00:00Z', 'inspection', 40, 'minutes'],
    ];
    boundaryRecords.forEach(([assetIndex, timestamp, category, value, unit], index) => {
      const asset = assets[assetIndex];
      Object.assign(activities[index], {
        assetId: asset.id, timestamp, category, value, unit, regionCode: asset.regionCode, coordinates: asset.coordinates,
      });
    });
  }

  const linkedAssets = isFixture ? assets.slice(0, -1) : assets;
  const relationships = linkedAssets.map((asset, index) => ({
    id: `R-S-${index + 1}`,
    source: { type: 'asset', id: asset.id },
    target: { type: 'facility', id: asset.facilityId },
    kind: 'shared-service',
    weight: 1 + nextInt(4),
  }));
  linkedAssets.slice(1).forEach((asset, index) => {
    relationships.push({
      id: `R-C-${index + 1}`,
      source: { type: 'asset', id: linkedAssets[index].id },
      target: { type: 'asset', id: asset.id },
      kind: 'coordination',
      weight: 1 + nextInt(4),
    });
  });

  const metadata = {
    schemaVersion: 1,
    datasetId: id,
    datasetVersion: 1,
    label,
    synthetic: true,
    provenance: 'GeoOps generated these fictional facilities, assets and activities for the demo.',
    timeZone: 'Asia/Jakarta',
  };
  return { metadata, facilities, assets, activities, relationships };
}

const fixture = makeDataset({ id: 'fixture', label: 'GeoOps test fixture', seed: 27, facilityCount: 6, assetCount: 12, activityCount: 36 });
const demo = makeDataset({ id: 'demo', label: 'Indonesia facility operations', seed: 317, facilityCount: 24, assetCount: 200, activityCount: 2_000 });
const benchmark = makeDataset({ id: 'benchmark', label: 'GeoOps benchmark dataset', seed: 817, facilityCount: 84, assetCount: 1_200, activityCount: 12_000 });

const csvColumns = [
  'activityId', 'assetId', 'assetName', 'assetRegionCode', 'assetLongitude', 'assetLatitude',
  'facilityId', 'facilityName', 'facilityRegionCode', 'facilityLongitude', 'facilityLatitude',
  'timestamp', 'regionCode', 'category', 'status', 'longitude', 'latitude', 'value', 'unit',
];
const csvCell = (value) => /[",\r\n]/.test(String(value)) ? `"${String(value).replaceAll('"', '""')}"` : String(value);
const rows = fixture.activities.map((activity) => {
  const asset = fixture.assets.find(({ id }) => id === activity.assetId);
  const facility = fixture.facilities.find(({ id }) => id === asset.facilityId);
  return [
    activity.id, asset.id, asset.name, asset.regionCode, asset.coordinates.longitude, asset.coordinates.latitude,
    facility.id, facility.name, facility.regionCode, facility.coordinates.longitude, facility.coordinates.latitude,
    activity.timestamp, activity.regionCode, activity.category, activity.status,
    activity.coordinates.longitude, activity.coordinates.latitude, activity.value, activity.unit,
  ];
});

const sampleMetadata = { ...fixture.metadata, datasetId: 'geojson-sample', label: 'GeoOps GeoJSON import sample' };
const sampleGeojson = {
  type: 'FeatureCollection',
  metadata: sampleMetadata,
  facilities: fixture.facilities,
  assets: fixture.assets,
  relationships: fixture.relationships,
  features: fixture.activities.map(({ id, coordinates, ...properties }) => ({
    type: 'Feature',
    id,
    geometry: { type: 'Point', coordinates: [coordinates.longitude, coordinates.latitude] },
    properties,
  })),
};

const toJson = (value) => `${JSON.stringify(value)}\n`;
const files = new Map([
  ['fixture.json', toJson(fixture)],
  ['demo.json', toJson(demo)],
  ['demo.metadata.json', `${JSON.stringify(demo.metadata, null, 2)}\n`],
  ['benchmark.json', toJson(benchmark)],
  ['sample-activities.csv', `${[csvColumns, ...rows].map((row) => row.map(csvCell).join(',')).join('\n')}\n`],
  ['sample-activities.geojson', toJson(sampleGeojson)],
]);

for (const [name, contents] of files) {
  const path = new URL(name, target);
  if (process.argv.includes('--check')) {
    if (readFileSync(path, 'utf8') !== contents) throw new Error(`Generated dataset drift: ${name}`);
  } else {
    writeFileSync(path, contents);
  }
}

console.log(`${files.size} data and sample files ${process.argv.includes('--check') ? 'match' : 'generated'}.`);
