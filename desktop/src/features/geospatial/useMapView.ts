import { Map as MapLibreMap, Marker, setWorkerUrl, type GeoJSONSource } from 'maplibre-gl';
import maplibreWorkerUrl from 'maplibre-gl/dist/maplibre-gl-worker.mjs?url';
import { useEffect, useRef, useState } from 'react';
import type { Workspace } from '@/entities/contracts';
import { formatCount } from '@/shared/lib/format';
import { prefersReducedMotion } from '@/shared/lib/motion';
import type { createWorkbenchStore } from '@/stores/workbench';
import { loadBoundaries, type Boundaries } from './boundaries';
import {
  applyLayerMode, buildMapStyle, mapColors, provinceBounds, selectedRingFilter,
  type GeographicBounds, type MapColors, type MapLayerMode,
} from './mapData';
import { frameScope, projectPopupPosition, updateMapData, type MapPopupPosition } from './mapScene';

setWorkerUrl(maplibreWorkerUrl);

type Store = ReturnType<typeof createWorkbenchStore>;
type CameraMode = 'scope' | 'locations' | 'manual';

export function useMapView({ store, snapshot, mode, selectedActivity, selectedMarker }: {
  store: Store;
  snapshot: Workspace | null;
  mode: MapLayerMode;
  selectedActivity?: string;
  selectedMarker?: Workspace['markers'][number];
}) {
  const [mapReady, setMapReady] = useState(false);
  const [mapError, setMapError] = useState<string | null>(null);
  const [retryKey, setRetryKey] = useState(0);
  const [popupPosition, setPopupPosition] = useState<MapPopupPosition | null>(null);
  const containerRef = useRef<HTMLDivElement>(null);
  const mapRef = useRef<MapLibreMap | null>(null);
  const mapReadyRef = useRef(false);
  const boundariesRef = useRef<Boundaries | null>(null);
  const colorsRef = useRef<MapColors | null>(null);
  const snapshotRef = useRef(snapshot);
  const modeRef = useRef(mode);
  const cameraMode = useRef<CameraMode>('scope');
  const regionBounds = useRef<ReadonlyMap<string, GeographicBounds> | undefined>(undefined);
  const clusterMarkersRef = useRef(new Map<number, Marker>());
  const clusterSignatureRef = useRef('');
  const scheduleRef = useRef<() => void>(() => {});
  const syncClustersRef = useRef<() => void>(() => {});

  snapshotRef.current = snapshot;
  modeRef.current = mode;

  syncClustersRef.current = () => {
    const map = mapRef.current;
    const markers = clusterMarkersRef.current;
    if (!map || !mapReadyRef.current || !map.getSource('activities')) return;
    if (modeRef.current !== 'markers') {
      if (markers.size) {
        for (const marker of markers.values()) marker.remove();
        markers.clear();
      }
      clusterSignatureRef.current = '';
      return;
    }
    const clusters = new Map<number, { longitude: number; latitude: number; count: number }>();
    for (const feature of map.querySourceFeatures('activities')) {
      const properties = feature.properties;
      if (!properties?.cluster) continue;
      const clusterId = Number(properties.cluster_id);
      const count = Number(properties.point_count);
      if (!Number.isFinite(clusterId) || !Number.isFinite(count)) continue;
      if (feature.geometry.type !== 'Point') continue;
      const [longitude, latitude] = feature.geometry.coordinates;
      if (typeof longitude !== 'number' || typeof latitude !== 'number') continue;
      clusters.set(clusterId, { longitude, latitude, count });
    }
    const signature = [...clusters.entries()]
      .sort(([left], [right]) => left - right)
      .map(([id, cluster]) => `${id}:${cluster.count}:${cluster.longitude.toFixed(5)}:${cluster.latitude.toFixed(5)}`)
      .join('|');
    if (signature === clusterSignatureRef.current) return;
    clusterSignatureRef.current = signature;
    for (const marker of markers.values()) marker.remove();
    markers.clear();
    for (const [id, cluster] of clusters) {
      const button = document.createElement('button');
      button.type = 'button';
      button.className = 'map-cluster';
      if (cluster.count >= 100) button.classList.add('map-cluster-large');
      else if (cluster.count >= 10) button.classList.add('map-cluster-medium');
      button.dataset.clusterId = String(id);
      button.dataset.count = String(cluster.count);
      button.textContent = formatCount(cluster.count);
      button.setAttribute('aria-label', `Expand cluster of ${formatCount(cluster.count)} activities`);
      button.addEventListener('click', (event) => {
        event.stopPropagation();
        const source = map.getSource('activities') as GeoJSONSource;
        const current = snapshotRef.current;
        void source.getClusterExpansionZoom(id).then((zoom) => {
          if (mapRef.current !== map || current !== snapshotRef.current || modeRef.current !== 'markers') return;
          cameraMode.current = 'manual';
          map.easeTo({
            center: [cluster.longitude, cluster.latitude],
            zoom: Math.min(zoom, 16),
            duration: prefersReducedMotion() ? 0 : 280,
          });
        }).catch(() => undefined);
      });
      const marker = new Marker({ element: button, anchor: 'center' })
        .setLngLat([cluster.longitude, cluster.latitude])
        .addTo(map);
      markers.set(id, marker);
    }
  };

  useEffect(() => {
    let cancelled = false;
    let frame: number | null = null;
    let map: MapLibreMap | null = null;
    let observer: ResizeObserver | null = null;
    setMapError(null);
    setMapReady(false);
    mapReadyRef.current = false;
    cameraMode.current = 'scope';
    clusterSignatureRef.current = '';

    const scheduleClusters = () => {
      if (frame !== null) return;
      frame = window.requestAnimationFrame(() => {
        frame = null;
        syncClustersRef.current();
      });
    };
    scheduleRef.current = scheduleClusters;

    const start = async () => {
      try {
        const boundaries = await loadBoundaries();
        if (cancelled || !containerRef.current) return;
        boundariesRef.current = boundaries;
        regionBounds.current = provinceBounds(boundaries.provinces);
        const colors = mapColors();
        colorsRef.current = colors;
        const style = buildMapStyle(boundaries, colors);
        const instance = new MapLibreMap({
          container: containerRef.current,
          style,
          attributionControl: false,
          center: [118.5, -2.2],
          zoom: 4,
          minZoom: 0,
          maxZoom: 17,
          maxPitch: 0,
          dragRotate: false,
          touchPitch: false,
          trackResize: false,
          fadeDuration: prefersReducedMotion() ? 0 : 120,
        });
        map = instance;
        mapRef.current = instance;
        instance.dragRotate.disable();
        instance.touchZoomRotate.disableRotation();
        instance.keyboard.enable();
        instance.on('movestart', (event) => {
          if (event.originalEvent) cameraMode.current = 'manual';
        });

        instance.on('error', () => {
          if (!cancelled && !mapReadyRef.current) {
            setMapError('The map could not start. Activity records remain available.');
          }
        });
        instance.on('click', 'activity-points', (event) => {
          const feature = event.features?.[0];
          const activityId = feature?.properties?.activityId;
          if (typeof activityId === 'string') {
            void store.getState().select({ type: 'activity', id: activityId });
          }
        });
        instance.on('mouseenter', 'activity-points', () => {
          instance.getCanvas().style.cursor = 'pointer';
        });
        instance.on('mouseleave', 'activity-points', () => {
          instance.getCanvas().style.cursor = '';
        });
        instance.on('idle', scheduleClusters);
        instance.on('moveend', scheduleClusters);
        instance.on('sourcedata', (event) => {
          if (event.sourceId === 'activities' && event.isSourceLoaded) scheduleClusters();
        });
        let loaded = false;
        const handleLoad = () => {
          if (cancelled || loaded) return;
          loaded = true;
          try {
            instance.getCanvas().setAttribute('aria-label', 'Activity locations map');
            mapReadyRef.current = true;
            const current = snapshotRef.current;
            updateMapData(instance, current, boundaries, colors);
            applyLayerMode(instance, modeRef.current);
            const currentSelection = store.getState().selection;
            instance.setFilter('selected-ring', selectedRingFilter(
              currentSelection?.type === 'activity' ? currentSelection.id : undefined,
            ));
            setMapReady(true);
            scheduleClusters();
          } catch {
            setMapError('The map could not start. Activity records remain available.');
          }
        };
        instance.once('load', handleLoad);
        if (instance.isStyleLoaded()) handleLoad();
        if (containerRef.current) {
          observer = new ResizeObserver(() => {
            if (!map) return;
            const { clientWidth, clientHeight } = map.getContainer();
            if (!clientWidth || !clientHeight) return;
            map.resize();
            const camera = cameraMode.current;
            if (mapReadyRef.current && camera !== 'manual') {
              frameScope(map, snapshotRef.current, camera === 'scope' ? regionBounds.current : undefined);
            }
            scheduleClusters();
          });
          observer.observe(containerRef.current);
        }
      } catch {
        if (!cancelled) setMapError('The map could not start. Activity records remain available.');
      }
    };
    void start();

    return () => {
      cancelled = true;
      if (frame !== null) window.cancelAnimationFrame(frame);
      observer?.disconnect();
      for (const marker of clusterMarkersRef.current.values()) marker.remove();
      clusterMarkersRef.current.clear();
      clusterSignatureRef.current = '';
      scheduleRef.current = () => {};
      mapReadyRef.current = false;
      map?.remove();
      map = null;
      mapRef.current = null;
    };
  }, [retryKey, store]);

  useEffect(() => {
    const map = mapRef.current;
    if (!map || !mapReady || !boundariesRef.current) return;
    const colors = colorsRef.current ?? mapColors();
    colorsRef.current = colors;
    updateMapData(map, snapshot, boundariesRef.current, colors);
    const camera = cameraMode.current;
    if (camera !== 'manual') frameScope(map, snapshot, camera === 'scope' ? regionBounds.current : undefined);
    scheduleRef.current();
  }, [snapshot, mapReady]);

  useEffect(() => {
    const map = mapRef.current;
    if (!map || !mapReady) return;
    applyLayerMode(map, mode);
    clusterSignatureRef.current = '';
    scheduleRef.current();
  }, [mode, mapReady]);

  useEffect(() => {
    const map = mapRef.current;
    if (!map || !mapReady) return;
    map.setFilter('selected-ring', selectedRingFilter(selectedActivity));
  }, [selectedActivity, mapReady]);

  useEffect(() => {
    const map = mapRef.current;
    if (!map || !mapReady || !selectedMarker) {
      setPopupPosition(null);
      return;
    }
    const update = () => setPopupPosition(projectPopupPosition(map, selectedMarker.coordinates));
    update();
    map.on('move', update);
    map.on('resize', update);
    return () => {
      map.off('move', update);
      map.off('resize', update);
    };
  }, [selectedMarker?.activityId, selectedMarker?.coordinates.latitude, selectedMarker?.coordinates.longitude, mapReady]);

  const zoom = (direction: 'in' | 'out') => {
    const map = mapRef.current;
    if (!map) return;
    cameraMode.current = 'manual';
    const options = { duration: prefersReducedMotion() ? 0 : 180 };
    if (direction === 'in') map.zoomIn(options);
    else map.zoomOut(options);
  };

  const fit = () => {
    const map = mapRef.current;
    if (!map) return;
    cameraMode.current = 'locations';
    frameScope(map, snapshot, undefined, prefersReducedMotion() ? 0 : 260);
  };

  return {
    containerRef,
    mapReady,
    mapError,
    popupPosition,
    colors: colorsRef.current ?? mapColors(),
    retry: () => setRetryKey((value) => value + 1),
    zoom,
    fit,
  };
}
