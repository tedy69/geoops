import { AlertCircle, BarChart3, LineChart, Map as MapIcon } from 'lucide-react';
import { useEffect, useLayoutEffect, useRef, useState } from 'react';
import { useStore } from 'zustand';
import type { ChartKind, DatasetInfo, Filter } from '@/entities/contracts';
import { clearFilter, workbenchStore } from '@/stores/workbench';
import { Button } from '@/shared/components/ui/button';
import { Widget, type WidgetId } from '@/shared/components/layout/Widget';
import { KpiStrip } from '@/features/dashboard/KpiStrip';
import { ScopeBar } from '@/features/filters/ScopeBar';
import { formFilter, hasUnappliedChanges, initialFields, scopeDates, type ScopeFields } from '@/features/filters/scope';
import { TimelineBar } from '@/features/timeline/TimelineBar';
import { ChartDataDialog } from '@/features/analytics/ChartDataDialog';
import { ChartWidget } from '@/features/analytics/ChartWidget';
import { ComparisonDialog } from '@/features/comparison/ComparisonDialog';
import { chartDescriptions, chartTitles } from '@/features/analytics/chartOption';
import { RecordsPanel } from '@/features/data-table/RecordsPanel';
import { MapPanel, mapLayerModes } from '@/features/geospatial/MapPanel';
import type { MapLayerMode } from '@/features/geospatial/mapData';
import { NetworkPanel } from '@/features/network-graph/NetworkPanel';
import { formatCount, labelSlug } from '@/shared/lib/format';

export function WorkspaceBody({ dataset }: { dataset: DatasetInfo }) {
  const snapshot = useStore(workbenchStore, (state) => state.snapshot);
  const requested = useStore(workbenchStore, (state) => state.requestedFilter);
  const status = useStore(workbenchStore, (state) => state.workspaceStatus);
  const error = useStore(workbenchStore, (state) => state.workspaceError);
  const fileAction = useStore(workbenchStore, (state) => state.fileAction);
  const [fields, setFields] = useState<ScopeFields>(() => initialFields(dataset));
  const [formError, setFormError] = useState<string | null>(null);
  const [mapMode, setMapMode] = useState<MapLayerMode>('markers');
  const [fullscreen, setFullscreen] = useState<WidgetId | null>(null);
  const [chartDataOrigin, setChartDataOrigin] = useState<ChartKind | null>(null);
  const [comparisonOpen, setComparisonOpen] = useState(false);
  const [timelineBase, setTimelineBase] = useState<Filter | null>(null);
  const comparison = useStore(workbenchStore, (state) => state.comparison);
  const comparisonStatus = useStore(workbenchStore, (state) => state.comparisonStatus);
  const comparisonError = useStore(workbenchStore, (state) => state.comparisonError);
  const trendDataButton = useRef<HTMLButtonElement>(null);
  const categoriesDataButton = useRef<HTMLButtonElement>(null);
  const comparisonButton = useRef<HTMLButtonElement>(null);
  const timelineButton = useRef<HTMLButtonElement>(null);
  const restoreTimelineFocus = useRef(false);
  const panels = useRef<HTMLDivElement>(null);
  const restoreView = useRef<{ scroll: number; widget: WidgetId } | null>(null);
  const applied = snapshot?.filter ?? requested;
  const range = scopeDates(applied, dataset);
  const chartScope = [
    range,
    ...applied.categories.map(labelSlug),
    ...applied.regionCodes.map((code) => dataset.regionNames[code] ?? code),
  ].join(' · ');
  const busy = status === 'loading';
  const actions = workbenchStore.getState();
  const pending = hasUnappliedChanges(fields, requested, dataset) && timelineBase === null;
  const statusNote = busy
    ? (snapshot ? 'Updating. Showing the previous results.' : 'Loading workspace…')
    : error && snapshot ? 'Showing the previous results.' : null;

  useEffect(() => {
    if (!fullscreen) return;
    const handleKey = (event: KeyboardEvent) => {
      if (event.key === 'Escape' && !event.repeat && !event.defaultPrevented && !chartDataOrigin) setFullscreen(null);
    };
    window.addEventListener('keydown', handleKey);
    return () => window.removeEventListener('keydown', handleKey);
  }, [fullscreen, chartDataOrigin]);

  useLayoutEffect(() => {
    const workspace = panels.current?.closest('main');
    if (fullscreen) {
      if (workspace) workspace.scrollTop = 0;
      return;
    }
    if (!restoreView.current) return;
    const { scroll, widget } = restoreView.current;
    if (workspace) workspace.scrollTop = scroll;
    panels.current?.querySelector<HTMLButtonElement>(`#${widget}-widget [data-fullscreen-toggle]`)?.focus({ preventScroll: true });
    restoreView.current = null;
  }, [fullscreen]);

  useLayoutEffect(() => {
    if (timelineBase || !restoreTimelineFocus.current) return;
    restoreTimelineFocus.current = false;
    timelineButton.current?.focus();
  }, [timelineBase]);

  const toggleFullscreen = (id: WidgetId) => {
    if (!fullscreen) restoreView.current = { scroll: panels.current?.closest('main')?.scrollTop ?? 0, widget: id };
    setFullscreen(fullscreen === id ? null : id);
  };

  const clear = () => {
    setTimelineBase(null);
    setFields(initialFields(dataset));
    setFormError(null);
    void actions.applyFilter(clearFilter);
  };
  const apply = () => {
    if (fields.from && fields.through && fields.from > fields.through) {
      setFormError('The through date must be on or after the from date.');
      return;
    }
    try {
      const filter = formFilter(fields);
      setTimelineBase(null);
      setFormError(null);
      void actions.applyFilter(filter);
    } catch {
      setFormError('Enter dates in the supported calendar range.');
    }
  };
  const closeTimeline = () => {
    if (!timelineBase) return;
    restoreTimelineFocus.current = true;
    setTimelineBase(null);
    void actions.applyFilter(timelineBase);
  };

  const chartWidget = (id: ChartKind) => (
    <ChartWidget
      kind={id}
      title={chartTitles[id]}
      description={chartDescriptions[id]}
      icon={id === 'trend' ? <LineChart size={16} className="text-icon-primary" aria-hidden /> : <BarChart3 size={16} className="text-icon-primary" aria-hidden />}
      snapshot={snapshot}
      range={chartScope}
      loading={busy}
      disabled={status !== 'ready' || fileAction !== null}
      fullscreen={fullscreen === id}
      onToggleFullscreen={() => toggleFullscreen(id)}
      onOpenData={() => setChartDataOrigin(id)}
      dataButtonRef={id === 'trend' ? trendDataButton : categoriesDataButton}
      save={(kind, bytes) => { void actions.exportPng(kind, bytes); }}
      onError={actions.showFileError}
    />
  );

  const mapMeta = busy && !snapshot
    ? undefined
    : snapshot ? (<><span className="font-semibold tabular-nums text-text-primary">{formatCount(snapshot.markers.length)}</span> activity locations</>) : 'Activity locations';

  return (
    <>
      <ScopeBar
        dataset={dataset}
        fields={fields}
        setFields={(next) => { setFields(next); setFormError(null); }}
        apply={apply}
        clear={clear}
        disabled={fileAction !== null || timelineBase !== null}
        error={formError}
        pending={pending}
        status={statusNote}
        onOpenComparison={() => setComparisonOpen(true)}
        timelineOpen={timelineBase !== null}
        onToggleTimeline={() => setTimelineBase(applied)}
        timelineButtonRef={timelineButton}
        compareButtonRef={comparisonButton}
      />
      {timelineBase && (
        <TimelineBar
          baseFilter={timelineBase}
          dataset={dataset}
          onApplyFilter={(filter) => { void workbenchStore.getState().applyFilter(filter); }}
          onClose={closeTimeline}
        />
      )}
      {!fullscreen && error && (
        <div role="alert" className="mb-3 flex flex-wrap items-center justify-between gap-2 border-l-2 border-border-selected bg-surface-subtle px-3 py-2 text-[13px]">
          <span className="flex items-center gap-2"><AlertCircle size={16} aria-hidden />{error}</span>
          <Button size="sm" onClick={() => { void actions.retryWorkspace(); }}>Retry workspace</Button>
        </div>
      )}
      {!fullscreen && status === 'ready' && snapshot?.summary.activityCount === 0 && (
        <div role="status" className="mb-3 flex flex-wrap items-center justify-between gap-2 border-l-2 border-border-selected bg-surface-subtle px-3 py-2 text-[13px]">
          {dataset.summary.activityCount ? (
            <><span className="flex items-center gap-2"><AlertCircle size={16} aria-hidden />No activities match these filters.</span>
              <Button size="sm" onClick={clear}>Clear filters</Button></>
          ) : (
            <span className="flex items-center gap-2"><AlertCircle size={16} aria-hidden />This dataset contains no activities. Import a dataset with activity records to continue.</span>
          )}
        </div>
      )}
      {!fullscreen && <KpiStrip snapshot={snapshot} loading={busy} />}
      <div ref={panels} className={'workbench-panels ' + (fullscreen ? 'mt-0' : 'mt-3')} data-fullscreen={fullscreen ?? undefined}>
        <div className="overview-row">
          <Widget
            id="map"
            title="Activity map"
            icon={<MapIcon size={16} className="text-icon-primary" aria-hidden />}
            meta={mapMeta}
            actions={(
              <div role="group" aria-label="Map layer" className="flex items-center gap-1">
                {mapLayerModes.map(({ id, label }) => (
                  <Button
                    key={id}
                    size="sm"
                    variant="ghost"
                    aria-pressed={mapMode === id}
                     className={'h-8 px-2 text-xs ' + (mapMode === id ? 'border-border-selected bg-surface-selected' : 'border-transparent')}
                    onClick={() => setMapMode(id)}
                  >
                    {label}
                  </Button>
                ))}
              </div>
            )}
            fullscreen={fullscreen === 'map'}
            onToggleFullscreen={() => toggleFullscreen('map')}
          >
            <MapPanel
              store={workbenchStore}
              snapshot={snapshot}
              loading={busy}
              datasetHasActivities={dataset.summary.activityCount > 0}
              onClearFilters={clear}
              mode={mapMode}
            />
          </Widget>
          <NetworkPanel
            store={workbenchStore}
            snapshot={snapshot}
            loading={busy}
            datasetHasActivities={dataset.summary.activityCount > 0}
            onClearFilters={clear}
            fullscreen={fullscreen === 'network'}
            onToggleFullscreen={() => toggleFullscreen('network')}
          />
        </div>
        <div className="analysis-row">
          <div className="charts-stack">
            {chartWidget('trend')}
            {chartWidget('categories')}
          </div>
          <RecordsPanel
            store={workbenchStore}
            fullscreen={fullscreen === 'records'}
            onToggleFullscreen={() => toggleFullscreen('records')}
          />
        </div>
      </div>
      {chartDataOrigin && snapshot && (
        <ChartDataDialog
          snapshot={snapshot}
          returnFocus={chartDataOrigin === 'trend' ? trendDataButton : categoriesDataButton}
          close={() => setChartDataOrigin(null)}
        />
      )}
      {comparisonOpen && (
        <ComparisonDialog
          key={dataset.datasetRevision}
          dataset={dataset}
          appliedFilter={applied}
          comparison={comparison}
          status={comparisonStatus}
          error={comparisonError}
          returnFocus={comparisonButton}
          onClose={() => { setComparisonOpen(false); actions.clearComparison(); }}
          onCompare={(primary, secondary) => workbenchStore.getState().compare(primary, secondary)}
        />
      )}
    </>
  );
}
