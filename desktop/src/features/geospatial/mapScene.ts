import type { AllPaintProperties, GeoJSONSource, Map as MapLibreMap } from 'maplibre-gl';
import type { Workspace } from '@/entities/contracts';
import type { Boundaries } from './boundaries';
import {
  activityFeatureCollection, regionFeatureCollection, regionFillExpression,
  type GeographicBounds, type MapColors,
} from './mapData';

export type MapPopupPosition = {
  left: number;
  top: number;
  placement: 'above' | 'below';
};

export function updateMapData(map: MapLibreMap, snapshot: Workspace | null, boundaries: Boundaries, colors: MapColors) {
  const points = activityFeatureCollection(snapshot);
  const cluster = map.getSource('activities') as GeoJSONSource | undefined;
  const plain = map.getSource('activityPoints') as GeoJSONSource | undefined;
  const regions = map.getSource('regions') as GeoJSONSource | undefined;
  const typed = points as unknown as Parameters<GeoJSONSource['setData']>[0];
  void cluster?.setData(typed);
  void plain?.setData(typed);
  const regionCounts = (snapshot?.regions ?? []).map(({ count }) => count);
  const regionData = regionFeatureCollection(boundaries.provinces, snapshot?.regions ?? []);
  void regions?.setData(regionData as unknown as Parameters<GeoJSONSource['setData']>[0]);
  if (map.getLayer('region-fill')) {
    map.setPaintProperty(
      'region-fill',
      'fill-color',
      regionFillExpression(regionCounts, colors) as AllPaintProperties['fill-color'],
    );
  }
}

export function frameScope(
  map: MapLibreMap,
  snapshot: Workspace | null,
  regions?: ReadonlyMap<string, GeographicBounds>,
  duration = 0,
) {
  const { clientWidth: width, clientHeight: height } = map.getContainer();
  if (!width || !height || !snapshot?.markers.length) return;
  let west = 180;
  let east = -180;
  let south = 90;
  let north = -90;
  for (const { coordinates } of snapshot.markers) {
    west = Math.min(west, coordinates.longitude);
    east = Math.max(east, coordinates.longitude);
    south = Math.min(south, coordinates.latitude);
    north = Math.max(north, coordinates.latitude);
  }
  if (west === east && south === north) {
    map.easeTo({ center: [west, south], zoom: 11, duration });
    return;
  }
  const inset = Math.min(28, Math.floor(Math.min(width, height) / 4));
  const padding = { top: inset, bottom: inset, left: inset, right: Math.min(width / 3, inset + 32) };
  for (const { key } of snapshot.regions) {
    const bounds = regions?.get(key);
    if (!bounds) continue;
    west = Math.min(west, bounds[0]);
    south = Math.min(south, bounds[1]);
    east = Math.max(east, bounds[2]);
    north = Math.max(north, bounds[3]);
  }
  map.fitBounds([[west, south], [east, north]], {
    padding,
    linear: true,
    maxZoom: 11,
    duration,
  });
}

export function projectPopupPosition(
  map: MapLibreMap,
  coordinates: { longitude: number; latitude: number },
): MapPopupPosition {
  const point = map.project([coordinates.longitude, coordinates.latitude]);
  const width = map.getContainer().clientWidth;
  const height = map.getContainer().clientHeight;
  const half = Math.min(132, Math.max(60, width / 2 - 8));
  const left = Math.min(Math.max(point.x, half), Math.max(half, width - half));
  const popupHeight = Math.min(150, Math.max(80, height - 16));
  const above = point.y - 12 >= popupHeight + 8;
  let placement: 'above' | 'below' = above ? 'above' : 'below';
  let top = above ? point.y - 12 : point.y + 14;
  if (placement === 'above') {
    top = Math.min(height - 8, Math.max(popupHeight + 8, top));
  } else if (height - point.y - 14 < popupHeight + 8) {
    placement = 'above';
    top = Math.min(height - 8, Math.max(popupHeight + 8, point.y - 12));
    if (top - popupHeight < 4) {
      placement = 'below';
      top = 8;
    }
  }
  return { left, top, placement };
}
