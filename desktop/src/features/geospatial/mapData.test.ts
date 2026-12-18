import { describe, expect, it } from 'vitest';
import type { Workspace } from '@/entities/contracts';
import {
  activityFeatureCollection, buildMapStyle, hexToRgba, provinceBounds, provinceLabels, regionBins, regionFeatureCollection,
  regionFillExpression, selectedRingFilter, type MapColors,
} from './mapData';

const colors: MapColors = {
  canvas: '#FFFFFF', land: '#F2F2F2', boundary: '#404040',
  densityLow: '#D9D9D9', densityMid: '#737373', densityHigh: '#1A1A1A',
  ink: '#000000', support: '#404040', panel: '#FFFFFF', divider: '#B3B3B3',
};

const provinces = {
  type: 'FeatureCollection' as const,
  features: [
    { type: 'Feature' as const, properties: { code: 'ID-JK', name: 'Jakarta Raya' }, geometry: null },
    { type: 'Feature' as const, properties: { code: 'ID-BA', name: 'Bali' }, geometry: null },
  ],
};
const country = { type: 'FeatureCollection' as const, features: [] };

function snapshot(markers: Workspace['markers']): Workspace {
  return {
    datasetRevision: 1, queryId: 'q', filter: { startInclusive: null, endExclusive: null, categories: [], regionCodes: [] },
    summary: { activityCount: markers.length, activeAssetCount: 0, regionCount: 0, relationshipCount: 0, comparison: null },
    categories: [], regions: [], trend: [], markers,
    graph: { nodes: [], edges: [] },
    activityPage: { page: 0, pageSize: 25, totalCount: 0, items: [], assetNames: {} },
  };
}

describe('map data adapters', () => {
  it('maps scoped markers to GeoJSON points in longitude, latitude order', () => {
    const collection = activityFeatureCollection(snapshot([
      { activityId: 'EV-1', coordinates: { longitude: 106.84, latitude: -6.21 } },
      { activityId: 'EV-2', coordinates: { longitude: 115.21, latitude: -8.66 } },
    ]));
    expect(collection.features).toHaveLength(2);
    expect(collection.features[0]).toEqual({
      type: 'Feature', properties: { activityId: 'EV-1' },
      geometry: { type: 'Point', coordinates: [106.84, -6.21] },
    });
    expect(activityFeatureCollection(null).features).toEqual([]);
  });

  it('joins region counts into boundary features without mutating shared geography', () => {
    const regions = regionFeatureCollection(provinces, [{ key: 'ID-JK', count: 170 }]);
    expect(regions.features[0].properties?.activityCount).toBe(170);
    expect(regions.features[1].properties?.activityCount).toBe(0);
    expect(provinces.features[0].properties).not.toHaveProperty('activityCount');
  });

  it('places one label per province on its largest polygon', () => {
    const islands = {
      type: 'FeatureCollection',
      features: [{
        type: 'Feature',
        properties: { code: 'ID-BA', name: 'Bali' },
        geometry: {
          type: 'MultiPolygon',
          coordinates: [
            [[[0, 0], [1, 0], [1, 1], [0, 1], [0, 0]]],
            [[[2, 2], [6, 2], [6, 6], [2, 6], [2, 2]]],
          ],
        },
      }],
    } satisfies Parameters<typeof provinceLabels>[0];
    expect(provinceLabels(islands).features).toEqual([{
      type: 'Feature', properties: { name: 'Bali' }, geometry: { type: 'Point', coordinates: [4, 4] },
    }]);
    expect(provinceBounds(islands).get('ID-BA')).toEqual([0, 0, 6, 6]);
  });

  it('builds grayscale region bins from observed positive counts', () => {
    expect(regionBins([], colors)).toEqual([]);
    expect(regionBins([0, 0], colors)).toEqual([]);
    expect(regionBins([170], colors)).toEqual([
      { start: 170, end: 170, color: colors.densityMid, label: '170' },
    ]);
    const bins = regionBins([160, 170], colors);
    expect(bins.map(({ start, end }) => [start, end])).toEqual([[160, 163], [164, 167], [168, 170]]);
    expect(bins.map(({ color }) => color)).toEqual([colors.densityLow, colors.densityMid, colors.densityHigh]);
    expect(regionBins([3, 4], colors).map(({ start, end }) => [start, end])).toEqual([[3, 3], [4, 4]]);
  });

  it('creates a stepped fill expression and local-only map style', () => {
    const expression = regionFillExpression([160, 170], colors) as unknown[];
    expect(expression.slice(0, 3)).toEqual(['step', ['coalesce', ['get', 'activityCount'], 0], colors.land]);
    expect(expression.slice(3)).toEqual([
      160, colors.densityLow, 164, colors.densityMid, 168, colors.densityHigh,
    ]);
    expect(regionFillExpression([], colors)).toBe(colors.land);

    const style = buildMapStyle({ country, provinces }, colors);
    expect(style.sources.country).toMatchObject({ type: 'geojson', attribution: 'Made with Natural Earth.' });
    expect(style.sources.provinces).toMatchObject({ type: 'geojson', attribution: 'Made with Natural Earth.' });
    expect(style.sources.activities).toMatchObject({ type: 'geojson', cluster: true, clusterRadius: 42 });
    expect(JSON.stringify(style.sources)).not.toMatch(/https?:\/\//);
    const layerIds = style.layers.map(({ id }) => id);
    expect(layerIds).toEqual(expect.arrayContaining(['land', 'province', 'province-labels', 'density', 'activity-points', 'selected-ring', 'region-fill']));
    expect(style.layers.find(({ id }) => id === 'province-labels')).toMatchObject({
      type: 'symbol', source: 'provinceLabels', layout: { 'text-field': ['get', 'name'], 'text-font': ['Plus Jakarta Sans'] },
    });
    expect(style.glyphs).toBeUndefined();
    const density = style.layers.find(({ id }) => id === 'density');
    const regions = style.layers.find(({ id }) => id === 'region-fill');
    expect(density?.layout?.visibility).toBe('none');
    expect(regions?.layout?.visibility).toBe('none');
    expect(hexToRgba('#D9D9D9', 0.5)).toBe('rgba(217, 217, 217, 0.5)');
    expect(hexToRgba('transparent', 0.5)).toBe('transparent');
    expect(selectedRingFilter('EV-9')).toEqual(['==', ['get', 'activityId'], 'EV-9']);
    expect(selectedRingFilter()).toEqual(['==', ['get', 'activityId'], '']);
  });
});
