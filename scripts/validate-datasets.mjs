import assert from 'node:assert/strict';
import { createHash } from 'node:crypto';
import { readFileSync } from 'node:fs';
import { createRequire } from 'node:module';

const shared = new URL('../shared/', import.meta.url);
export const read = (path) => JSON.parse(readFileSync(new URL(path, shared), 'utf8'));
const Ajv2020 = createRequire(new URL('../desktop/package.json', import.meta.url))('ajv/dist/2020').default;
const ajv = new Ajv2020({ allErrors: true, strict: true, allowUnionTypes: true });
const schema = read('schemas/geoops-v1.schema.json');
ajv.addSchema(schema);

const country = read('map-styles/indonesia-country.geojson');
const provinces = read('map-styles/indonesia-provinces.geojson');
const provinceCodes = new Set(provinces.features.map((feature) => feature.properties.code));

export function assertContract(definition, input) {
  const validate = ajv.getSchema(`${schema.$id}#/$defs/${definition}`);
  assert.ok(validate, `Unknown contract ${definition}`);
  assert.ok(validate(input), `${definition}: ${ajv.errorsText(validate.errors)}`);
}

function indexById(entities, label) {
  const byId = new Map(entities.map((entity) => [entity.id, entity]));
  assert.equal(byId.size, entities.length, `Duplicate ${label} IDs`);
  return byId;
}

export function validateDataset(dataset) {
  assertContract('dataset', dataset);
  const facilities = indexById(dataset.facilities, 'facility');
  const assets = indexById(dataset.assets, 'asset');
  const activities = indexById(dataset.activities, 'activity');
  const relationships = indexById(dataset.relationships, 'relationship');
  for (const entries of [facilities, assets, activities]) {
    for (const item of entries.values()) {
      assert.ok(provinceCodes.has(item.regionCode), `Unknown region ${item.regionCode} in ${item.id}`);
    }
  }
  for (const asset of assets.values()) {
    assert.ok(facilities.has(asset.facilityId), `Unknown facility ${asset.facilityId} in ${asset.id}`);
  }
  for (const activity of activities.values()) {
    const { id, assetId, timestamp } = activity;
    assert.ok(assets.has(assetId), `Unknown asset ${assetId} in ${id}`);
    const canonical = timestamp.includes('.') ? timestamp : `${timestamp.slice(0, -1)}.000Z`;
    const date = new Date(timestamp);
    assert.ok(Number.isFinite(date.getTime()) && date.toISOString() === canonical, `Invalid calendar timestamp in ${id}`);
  }

  const pairs = new Set();
  const entities = { asset: assets, facility: facilities };
  for (const relationship of relationships.values()) {
    const { id, source, target } = relationship;
    for (const endpoint of [source, target]) {
      assert.ok(entities[endpoint.type].has(endpoint.id), `Unknown ${endpoint.type} ${endpoint.id} in ${id}`);
    }
    const endpoints = [source, target].map(({ type, id: entityId }) => `${type}:${entityId}`).sort();
    assert.notEqual(endpoints[0], endpoints[1], `Self relationship ${id}`);
    const key = endpoints.join('|');
    assert.ok(!pairs.has(key), `Duplicate relationship endpoints in ${id}`);
    pairs.add(key);
  }
}

export function validateResources() {
  const resources = read('resources.json');
  for (const component of [resources.font, resources.boundaries]) {
    assert.ok(component.license && component.version && component.name);
    for (const [path, checksum] of Object.entries(component.files)) {
      const bytes = readFileSync(new URL(path, shared));
      assert.equal(createHash('sha256').update(bytes).digest('hex'), checksum, `Resource checksum mismatch: ${path}`);
    }
  }
  const license = readFileSync(new URL('fonts/OFL.txt', shared), 'utf8');
  assert.match(license, /Plus Jakarta Sans Project Authors/);
  assert.match(license, /SIL OPEN FONT LICENSE Version 1\.1/);
  assert.equal(country.features.length, 1);
  assert.equal(provinces.features.length, 33);
  assert.equal(provinceCodes.size, provinces.features.length);
  for (const collection of [country, provinces]) {
    assert.equal(collection.type, 'FeatureCollection');
    for (const feature of collection.features) {
      assert.equal(feature.type, 'Feature');
      assert.equal(feature.id, feature.properties.code);
      assert.ok(feature.properties.name);
      const { type, coordinates } = feature.geometry;
      assert.ok(['Polygon', 'MultiPolygon'].includes(type));
      for (const polygon of type === 'Polygon' ? [coordinates] : coordinates) {
        for (const ring of polygon) {
          assert.ok(ring.length >= 4 && new Set(ring.map(String)).size >= 3);
          assert.deepEqual(ring[0], ring.at(-1));
          assert.ok(ring.every(([lon, lat]) => Number.isFinite(lon) && Number.isFinite(lat) && Math.abs(lon) <= 180 && Math.abs(lat) <= 90));
        }
      }
    }
  }

  const style = read('map-styles/indonesia-v1.style.json');
  const colors = new Set(Object.values(read('design-tokens/geoops.json').palette));
  assert.equal(style.version, 8);
  for (const source of Object.values(style.sources)) {
    assert.equal(source.type, 'geojson');
    assert.match(source.data, /^\.\/indonesia-(country|provinces)\.geojson$/);
    assert.equal(source.attribution, resources.boundaries.attribution);
    assert.equal(read(`map-styles/${source.data}`).type, 'FeatureCollection');
  }
  for (const layer of style.layers) {
    if (layer.source) assert.ok(style.sources[layer.source]);
    for (const [property, value] of Object.entries(layer.paint)) {
      if (property.endsWith('-color')) assert.ok(colors.has(value), `Non-token paint in ${layer.id}`);
    }
  }
}

export function validateGeoJsonSample() {
  const { type, features, ...foreignMembers } = read('datasets/sample-activities.geojson');
  assert.equal(type, 'FeatureCollection');
  const activities = features.map(({ type: featureType, id, properties, geometry }) => {
    assert.equal(featureType, 'Feature');
    assert.equal(geometry.type, 'Point');
    assert.equal(geometry.coordinates.length, 2);
    const [longitude, latitude] = geometry.coordinates;
    return { id, ...properties, coordinates: { longitude, latitude } };
  });
  validateDataset({ ...foreignMembers, activities });
  assert.deepEqual(activities, read('datasets/fixture.json').activities);
}

if (import.meta.main) {
  for (const id of ['fixture', 'demo', 'benchmark']) {
    const dataset = read(`datasets/${id}.json`);
    validateDataset(dataset);
    assert.equal(dataset.metadata.synthetic, true);
    console.log(`${id}: ${dataset.activities.length} activities, ${dataset.assets.length} assets, ${dataset.facilities.length} facilities, ${dataset.relationships.length} links`);
  }
  const packagedMetadata = read('datasets/demo.metadata.json');
  assertContract('metadata', packagedMetadata);
  assert.deepEqual(packagedMetadata, read('datasets/demo.json').metadata);
  validateGeoJsonSample();
  validateResources();
  console.log('Dataset references, GeoJSON sample, bundled metadata, geometry, style and resource checksums passed.');
}
