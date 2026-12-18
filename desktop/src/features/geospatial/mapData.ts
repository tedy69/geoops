import type { Map as MapLibreMap, StyleSpecification } from 'maplibre-gl';
import type { Workspace } from '@/entities/contracts';

export type MapLayerMode = 'markers' | 'density' | 'regions';

export type MapColors = {
  canvas: string;
  land: string;
  boundary: string;
  densityLow: string;
  densityMid: string;
  densityHigh: string;
  ink: string;
  support: string;
  panel: string;
  divider: string;
};

type Coordinate = [longitude: number, latitude: number];
type Polygon = Coordinate[][];
export type GeographicBounds = [west: number, south: number, east: number, north: number];

export type BoundaryFeature = {
  type: 'Feature';
  id?: string | number;
  properties: { code?: string; name?: string; [key: string]: unknown } | null;
  geometry: { type: 'Polygon'; coordinates: Polygon } | { type: 'MultiPolygon'; coordinates: Polygon[] } | null;
};

export type BoundaryCollection = {
  type: 'FeatureCollection';
  features: BoundaryFeature[];
};

export type MapFeature = {
  type: 'Feature';
  properties: Record<string, string>;
  geometry: { type: 'Point'; coordinates: [number, number] };
};

export type MapFeatureCollection = { type: 'FeatureCollection'; features: MapFeature[] };

export type RegionBin = { start: number; end: number; color: string; label: string };

export function mapColors(): MapColors {
  const styles = getComputedStyle(document.documentElement);
  const token = (name: string) => styles.getPropertyValue(name).trim();
  return {
    canvas: token('--map-canvas'),
    land: token('--map-land'),
    boundary: token('--map-boundary'),
    densityLow: token('--map-density-low'),
    densityMid: token('--map-density-mid'),
    densityHigh: token('--map-density-high'),
    ink: token('--map-ink'),
    support: token('--map-support'),
    panel: token('--surface-panel'),
    divider: token('--divider'),
  };
}

export function hexToRgba(hex: string, alpha: number): string {
  const value = hex.replace('#', '');
  if (!/^[0-9a-f]{6}$/i.test(value)) return hex;
  const red = Number.parseInt(value.slice(0, 2), 16);
  const green = Number.parseInt(value.slice(2, 4), 16);
  const blue = Number.parseInt(value.slice(4, 6), 16);
  return `rgba(${red}, ${green}, ${blue}, ${alpha})`;
}

export function emptyFeatureCollection(): MapFeatureCollection {
  return { type: 'FeatureCollection', features: [] };
}

export function activityFeatureCollection(snapshot: Workspace | null): MapFeatureCollection {
  if (!snapshot) return emptyFeatureCollection();
  return {
    type: 'FeatureCollection',
    features: snapshot.markers.map(({ activityId, coordinates }) => ({
      type: 'Feature',
      properties: { activityId },
      geometry: { type: 'Point', coordinates: [coordinates.longitude, coordinates.latitude] },
    })),
  };
}

function polygonArea([outline]: Polygon) {
  if (!outline) return 0;
  return Math.abs(outline.reduce((area, [x, y], index) => {
    const [nextX, nextY] = outline[(index + 1) % outline.length];
    return area + x * nextY - y * nextX;
  }, 0));
}

function provinceLabelLocation(polygon: Polygon): Coordinate | null {
  const latitudes = polygon[0]?.map(([, y]) => y);
  if (!latitudes?.length) return null;
  const south = Math.min(...latitudes);
  const north = Math.max(...latitudes);
  let widest = 0;
  let location: Coordinate | null = null;
  // Pick an interior point on the widest sampled cross-section, accounting for holes.
  for (const fraction of [0.5, 0.3, 0.7]) {
    const latitude = south + (north - south) * fraction;
    const crossings: number[] = [];
    for (const ring of polygon) {
      ring.forEach(([x, y], index) => {
        const [nextX, nextY] = ring[(index + 1) % ring.length];
        if ((y > latitude) === (nextY > latitude)) return;
        crossings.push(x + (nextX - x) * (latitude - y) / (nextY - y));
      });
    }
    crossings.sort((left, right) => left - right);
    for (let index = 0; index + 1 < crossings.length; index += 2) {
      const span = crossings[index + 1] - crossings[index];
      if (span <= widest) continue;
      widest = span;
      location = [crossings[index] + span / 2, latitude];
    }
  }
  return location;
}

export function provinceLabels(provinces: BoundaryCollection): MapFeatureCollection {
  const collection = emptyFeatureCollection();
  for (const { properties, geometry } of provinces.features) {
    if (!properties?.name || !geometry) continue;
    const polygons = geometry.type === 'Polygon' ? [geometry.coordinates] : geometry.coordinates;
    let largest: Polygon | null = null;
    let largestArea = 0;
    for (const polygon of polygons) {
      const area = polygonArea(polygon);
      if (area <= largestArea) continue;
      largestArea = area;
      largest = polygon;
    }
    const coordinates = largest && provinceLabelLocation(largest);
    if (coordinates) collection.features.push({
      type: 'Feature', properties: { name: properties.name }, geometry: { type: 'Point', coordinates },
    });
  }
  return collection;
}

export function provinceBounds(provinces: BoundaryCollection) {
  const boundsByCode = new Map<string, GeographicBounds>();
  for (const { properties, geometry } of provinces.features) {
    if (!properties?.code || !geometry) continue;
    const polygons = geometry.type === 'Polygon' ? [geometry.coordinates] : geometry.coordinates;
    const bounds: GeographicBounds = [180, 90, -180, -90];
    for (const [outline] of polygons) {
      for (const [longitude, latitude] of outline ?? []) {
        bounds[0] = Math.min(bounds[0], longitude);
        bounds[1] = Math.min(bounds[1], latitude);
        bounds[2] = Math.max(bounds[2], longitude);
        bounds[3] = Math.max(bounds[3], latitude);
      }
    }
    if (bounds[0] <= bounds[2]) boundsByCode.set(properties.code, bounds);
  }
  return boundsByCode;
}

export function regionBins(counts: number[], colors: Pick<MapColors, 'densityLow' | 'densityMid' | 'densityHigh'>): RegionBin[] {
  const positive = counts.filter((count) => count > 0);
  if (!positive.length) return [];
  const minimum = Math.min(...positive);
  const maximum = Math.max(...positive);
  if (minimum === maximum) {
    return [{ start: minimum, end: maximum, color: colors.densityMid, label: String(minimum) }];
  }
  const count = maximum - minimum >= 2 ? 3 : 2;
  const palette = count === 3 ? [colors.densityLow, colors.densityMid, colors.densityHigh]
    : [colors.densityLow, colors.densityHigh];
  const span = maximum - minimum + 1;
  const bins: RegionBin[] = [];
  let start = minimum;
  for (let index = 0; index < count; index += 1) {
    const end = index === count - 1 ? maximum : minimum + Math.ceil((span * (index + 1)) / count) - 1;
    bins.push({
      start, end, color: palette[index],
      label: start === end ? String(start) : `${start} to ${end}`,
    });
    start = end + 1;
  }
  return bins;
}

export function regionFeatureCollection(
  provinces: BoundaryCollection,
  regions: { key: string; count: number }[],
): BoundaryCollection {
  const counts = new Map(regions.map(({ key, count }) => [key, count]));
  return {
    type: 'FeatureCollection',
    features: provinces.features.map((feature) => ({
      ...feature,
      properties: {
        ...(feature.properties ?? {}),
        activityCount: feature.properties?.code ? counts.get(feature.properties.code) ?? 0 : 0,
      },
    })),
  };
}

export function regionFillExpression(
  counts: number[],
  colors: Pick<MapColors, 'land' | 'densityLow' | 'densityMid' | 'densityHigh'>,
): unknown {
  const bins = regionBins(counts, colors);
  if (!bins.length) return colors.land;
  const expression: unknown[] = ['step', ['coalesce', ['get', 'activityCount'], 0], colors.land];
  for (const bin of bins) {
    if (bin.start > 0) expression.push(bin.start, bin.color);
  }
  return expression;
}

export function buildMapStyle(boundaries: {
  country: BoundaryCollection;
  provinces: BoundaryCollection;
}, colors: MapColors): StyleSpecification {
  const style = {
    version: 8,
    name: 'GeoOps local Indonesia',
    sources: {
      country: {
        type: 'geojson', data: boundaries.country, attribution: 'Made with Natural Earth.',
      },
      provinces: {
        type: 'geojson', data: boundaries.provinces, attribution: 'Made with Natural Earth.',
      },
      provinceLabels: { type: 'geojson', data: provinceLabels(boundaries.provinces) },
      activities: {
        type: 'geojson', data: emptyFeatureCollection(),
        cluster: true, clusterRadius: 42, clusterMaxZoom: 13,
      },
      activityPoints: { type: 'geojson', data: emptyFeatureCollection() },
      regions: { type: 'geojson', data: regionFeatureCollection(boundaries.provinces, []) },
    },
    layers: [
      { id: 'water', type: 'background', paint: { 'background-color': colors.canvas } },
      {
        id: 'land', type: 'fill', source: 'country',
        paint: { 'fill-color': colors.land },
      },
      {
        id: 'coast', type: 'line', source: 'country',
        paint: { 'line-color': colors.boundary, 'line-width': 1 },
      },
      {
        id: 'region-fill', type: 'fill', source: 'regions', layout: { visibility: 'none' },
        paint: { 'fill-color': colors.land },
      },
      {
        id: 'density', type: 'heatmap', source: 'activityPoints', layout: { visibility: 'none' },
        paint: {
          'heatmap-weight': 1,
          'heatmap-intensity': ['interpolate', ['linear'], ['zoom'], 3, 0.8, 10, 1.4],
          'heatmap-radius': ['interpolate', ['linear'], ['zoom'], 3, 12, 8, 24, 12, 34],
          'heatmap-opacity': 0.9,
          'heatmap-color': [
            'interpolate', ['linear'], ['heatmap-density'],
            0, hexToRgba(colors.densityLow, 0),
            0.12, hexToRgba(colors.densityLow, 0.45),
            0.45, hexToRgba(colors.densityMid, 0.72),
            0.8, hexToRgba(colors.densityHigh, 0.88),
            1, hexToRgba(colors.densityHigh, 0.96),
          ],
        },
      },
      {
        id: 'province', type: 'line', source: 'provinces',
        paint: { 'line-color': colors.boundary, 'line-width': 0.75 },
      },
      {
        id: 'province-labels', type: 'symbol', source: 'provinceLabels', minzoom: 3.5,
        layout: {
          'text-field': ['get', 'name'],
          'text-font': ['Plus Jakarta Sans'],
          'text-size': 12,
          'text-padding': 8,
        },
        paint: { 'text-color': colors.boundary, 'text-halo-color': colors.canvas, 'text-halo-width': 2 },
      },
      {
        id: 'activity-points', type: 'circle', source: 'activities',
        filter: ['!', ['has', 'point_count']],
        paint: {
          'circle-radius': ['interpolate', ['linear'], ['zoom'], 3, 2.5, 10, 4.5],
          'circle-color': colors.boundary,
          'circle-stroke-color': colors.canvas,
          'circle-stroke-width': 1,
        },
      },
      {
        id: 'selected-ring', type: 'circle', source: 'activityPoints',
        filter: ['==', ['get', 'activityId'], ''],
        paint: {
          'circle-radius': 9,
          'circle-color': 'rgba(0,0,0,0)',
          'circle-stroke-color': colors.ink,
          'circle-stroke-width': 2,
        },
      },
    ],
  };
  return style as unknown as StyleSpecification;
}

export function applyLayerMode(map: MapLibreMap, mode: MapLayerMode) {
  const visibility = (id: string, visible: boolean) => {
    if (map.getLayer(id)) map.setLayoutProperty(id, 'visibility', visible ? 'visible' : 'none');
  };
  visibility('activity-points', mode === 'markers');
  visibility('density', mode === 'density');
  visibility('region-fill', mode === 'regions');
}

export function selectedRingFilter(activityId?: string) {
  return ['==', ['get', 'activityId'], activityId ?? ''] as unknown as Parameters<MapLibreMap['setFilter']>[1];
}
