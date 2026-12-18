import { AlertCircle } from 'lucide-react';
import { useStore } from 'zustand';
import type { Workspace } from '@/entities/contracts';
import { ViewportControls } from '@/shared/components/layout/ViewportControls';
import { Button } from '@/shared/components/ui/button';
import { Skeleton } from '@/shared/components/ui/skeleton';
import type { createWorkbenchStore } from '@/stores/workbench';
import { MapLegend } from './MapLegend';
import { MapPopup } from './MapPopup';
import { regionBins, type MapLayerMode } from './mapData';
import { useMapView } from './useMapView';

type Store = ReturnType<typeof createWorkbenchStore>;

export const mapLayerModes: { id: MapLayerMode; label: string }[] = [
  { id: 'markers', label: 'Markers' },
  { id: 'density', label: 'Density' },
  { id: 'regions', label: 'Regions' },
];

export function MapPanel({ store, snapshot, loading, datasetHasActivities, onClearFilters, mode }: {
  store: Store;
  snapshot: Workspace | null;
  loading: boolean;
  datasetHasActivities: boolean;
  onClearFilters: () => void;
  mode: MapLayerMode;
}) {
  const selection = useStore(store, (state) => state.selection);
  const detail = useStore(store, (state) => state.detail);
  const detailStatus = useStore(store, (state) => state.detailStatus);
  const detailError = useStore(store, (state) => state.detailError);
  const selectedActivity = selection?.type === 'activity' ? selection.id : undefined;
  const selectedMarker = selectedActivity && snapshot
    ? snapshot.markers.find(({ activityId }) => activityId === selectedActivity)
    : undefined;
  const selectedDetail = detail?.type === 'activity' && detail.activity.id === selectedActivity ? detail : null;
  const { containerRef, mapReady, mapError, popupPosition, colors, retry, zoom, fit } = useMapView({
    store,
    snapshot,
    mode,
    selectedActivity,
    selectedMarker,
  });
  const regionCounts = (snapshot?.regions ?? []).map(({ count }) => count);
  const bins = regionBins(regionCounts, colors);
  const empty = !!snapshot && snapshot.markers.length === 0;

  return (
    <>
      <div className="map-stage">
        <p className="sr-only">Interactive activity map. Keyboard access to individual records is available in the Records table.</p>
        <div ref={containerRef} className="map-canvas" />
        {mapError && (
          <div className="map-overlay" role="alert">
            <AlertCircle size={20} aria-hidden />
            <p className="text-[13px] text-text-secondary">{mapError}</p>
            <Button size="sm" onClick={retry}>Retry map</Button>
          </div>
        )}
        {!mapError && (!mapReady || (loading && !snapshot)) && (
          <div className="map-overlay" role="status">
            <Skeleton className="h-5 w-32" aria-hidden />
            <span className="sr-only">Loading map…</span>
          </div>
        )}
        {!mapError && empty && (
          <div className="map-overlay" role="status">
            <AlertCircle size={20} aria-hidden />
            <p className="text-[13px] text-text-secondary">
              {datasetHasActivities ? 'No activities match these filters.' : 'This dataset contains no activities.'}
            </p>
            {datasetHasActivities && <Button size="sm" onClick={onClearFilters}>Clear filters</Button>}
          </div>
        )}
        {!mapError && selectedActivity && selectedMarker && popupPosition && (
          <MapPopup
            activityId={selectedActivity}
            position={popupPosition}
            detail={selectedDetail}
            detailStatus={detailStatus}
            detailError={detailError}
            onClose={() => store.getState().closeSelection()}
          />
        )}
        <ViewportControls
          label="Map controls"
          fitLabel="Fit activity locations"
          disabled={!mapReady || empty || !!mapError}
          onZoom={zoom}
          onFit={fit}
        />
      </div>
      <MapLegend mode={mode} bins={bins} colors={colors} />
    </>
  );
}
