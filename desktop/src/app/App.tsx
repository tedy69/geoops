import { Download, FolderOpen, Info, Maximize2, Minimize2, X } from 'lucide-react';
import { useEffect, useRef, useState, type ReactNode } from 'react';
import { useStore } from 'zustand';
import type { DatasetInfo, DatasetSummary, Workspace } from '../services/desktop';
import { workbenchStore } from '../stores/workbench';
import { formatCount, labelSlug } from '../shared/format';
import { Button, Modal } from '../shared/ui';
import { ChartActions, ChartDataDialog, Charts } from '../features/workbench/Charts';
import { Kpis } from '../features/workbench/Kpis';
import { Records } from '../features/workbench/Records';
import { formFilter, initialFields, ScopeBar, scopeDates } from '../features/workbench/ScopeBar';
import { clearFilter } from '../stores/workbench';

type Panel = 'charts' | 'records';

function PanelFrame({ id, title, action, expanded, toggle, children }: {
  id: Panel; title: string; action?: ReactNode; expanded: Panel | null; toggle: () => void; children: ReactNode;
}) {
  const selected = expanded === id;
  const Icon = selected ? Minimize2 : Maximize2;
  const label = (selected ? 'Restore ' : 'Maximize ') + (id === 'charts' ? 'charts' : 'records');
  return (
    <section className={'panel panel-' + id} aria-labelledby={id + '-title'} hidden={!!expanded && !selected}>
      <header className="panel-header">
        <h2 id={id + '-title'}>{title}</h2>
        <div className="flex items-center gap-1">
          {action}
          <Button variant="ghost" className="icon-control" onClick={toggle} title={label} aria-label={label} aria-pressed={selected}><Icon size={16} aria-hidden /></Button>
        </div>
      </header>
      {children}
    </section>
  );
}

function DeferredPanels({ snapshot, activity, hidden }: { snapshot: Workspace | null; activity?: string; hidden: boolean }) {
  return <div className="overview-panels" hidden={hidden}>
    <section className="panel overview-panel" aria-labelledby="map-title">
      <header className="panel-header"><h2 id="map-title">Map</h2><span>Rendering pending</span></header>
      <div className="overview-body">
        <p>{snapshot ? <><strong>{formatCount(snapshot.markers.length)}</strong> activity locations</> : 'Activity locations will appear when data loads.'}</p>
        {activity && <p className="overview-selection">Selected record {activity}</p>}
      </div>
    </section>
    <section className="panel overview-panel" aria-labelledby="network-title">
      <header className="panel-header"><h2 id="network-title">Network</h2><span>Rendering pending</span></header>
      <div className="overview-body">
        <p>{snapshot ? <><strong>{formatCount(snapshot.graph.nodes.length)}</strong> entities
          <span className="overview-divider" aria-hidden /> <strong>{formatCount(snapshot.graph.edges.length)}</strong> links</>
          : 'Entities and links will appear when data loads.'}</p>
      </div>
    </section>
  </div>;
}

function DatasetCounts({ summary }: { summary: DatasetSummary }) {
  return <dl className="dataset-counts">
    <div><dt>Activities</dt><dd>{formatCount(summary.activityCount)}</dd></div>
    <div><dt>Assets</dt><dd>{formatCount(summary.assetCount)}</dd></div>
    <div><dt>Facilities</dt><dd>{formatCount(summary.facilityCount)}</dd></div>
    <div><dt>Relationships</dt><dd>{formatCount(summary.relationshipCount)}</dd></div>
  </dl>;
}

function WorkspaceBody({ dataset }: { dataset: DatasetInfo }) {
  const snapshot = useStore(workbenchStore, (state) => state.snapshot);
  const requested = useStore(workbenchStore, (state) => state.requestedFilter);
  const status = useStore(workbenchStore, (state) => state.workspaceStatus);
  const error = useStore(workbenchStore, (state) => state.workspaceError);
  const fileAction = useStore(workbenchStore, (state) => state.fileAction);
  const selection = useStore(workbenchStore, (state) => state.selection);
  const [fields, setFields] = useState(() => initialFields(dataset));
  const [formError, setFormError] = useState<string | null>(null);
  const [expanded, setExpanded] = useState<Panel | null>(null);
  const [chartDataOpen, setChartDataOpen] = useState(false);
  const applied = snapshot?.filter ?? requested;
  const range = scopeDates(applied, dataset);
  const chartScope = [range, ...applied.categories.map(labelSlug), ...applied.regionCodes.map((code) => dataset.regionNames[code] ?? code)].join(' · ');
  const busy = status === 'loading';
  const actions = workbenchStore.getState();
  const clear = () => {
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
      setFormError(null);
      void actions.applyFilter(filter);
    } catch {
      setFormError('Enter dates in the supported calendar range.');
    }
  };
  const toggle = (id: Panel) => setExpanded((current) => current === id ? null : id);

  return <>
    <ScopeBar dataset={dataset} fields={fields} setFields={(next) => { setFields(next); setFormError(null); }}
      apply={apply} clear={clear} disabled={fileAction !== null} error={formError} />
    <div className="scope-caption" aria-label="Applied scope">
      <span>{range} <span className="caption-timezone">WIB</span></span>
      {applied.categories.map((key) => <span key={key}>{labelSlug(key)}</span>)}
      {applied.regionCodes.map((key) => <span key={key}>{dataset.regionNames[key] ?? key}</span>)}
      {busy && <span role="status">{snapshot ? 'Updating. Showing the previous results.' : 'Loading workspace…'}</span>}
      {error && snapshot && <span>Showing the previous results.</span>}
    </div>
    {error && <div className="workspace-message" role="alert"><span>{error}</span>
      <Button onClick={() => { void actions.retryWorkspace(); }}>Retry workspace</Button>
    </div>}
    {status === 'ready' && snapshot?.summary.activityCount === 0 && <div className="workspace-message" role="status">
      {dataset.summary.activityCount ? <><span>No activities match these filters.</span><Button onClick={clear}>Clear filters</Button></>
        : <span>This dataset contains no activities. Import a dataset with activity records to continue.</span>}
    </div>}
    <Kpis snapshot={snapshot} />
    <div className="workbench-panels" data-expanded={expanded ?? undefined} onKeyDown={(event) => {
      if (event.key === 'Escape' && expanded) setExpanded(null);
    }}>
      <DeferredPanels snapshot={snapshot} activity={selection?.type === 'activity' ? selection.id : undefined} hidden={!!expanded} />
      <div className="analysis-panels">
        <PanelFrame id="charts" title="Charts" expanded={expanded} toggle={() => toggle('charts')}
          action={<ChartActions snapshot={snapshot} onData={() => setChartDataOpen(true)} />}>
          <Charts snapshot={snapshot} range={chartScope} busy={status !== 'ready' || fileAction !== null}
            save={(kind, bytes) => { void actions.exportPng(kind, bytes); }} onError={actions.showFileError} />
        </PanelFrame>
        <PanelFrame id="records" title="Records" expanded={expanded} toggle={() => toggle('records')}>
          <Records store={workbenchStore} />
        </PanelFrame>
      </div>
    </div>
    {chartDataOpen && snapshot && <ChartDataDialog snapshot={snapshot} close={() => setChartDataOpen(false)} />}
  </>;
}

export function App() {
  const dataset = useStore(workbenchStore, (state) => state.dataset);
  const snapshot = useStore(workbenchStore, (state) => state.snapshot);
  const status = useStore(workbenchStore, (state) => state.workspaceStatus);
  const error = useStore(workbenchStore, (state) => state.workspaceError);
  const fileAction = useStore(workbenchStore, (state) => state.fileAction);
  const preview = useStore(workbenchStore, (state) => state.preview);
  const notice = useStore(workbenchStore, (state) => state.notice);
  const [infoOpen, setInfoOpen] = useState(false);
  const importButton = useRef<HTMLButtonElement>(null);
  const actions = workbenchStore.getState();
  useEffect(() => { void workbenchStore.getState().initialize(); }, []);

  return (
    <>
      <header className="app-header">
        <div className="identity"><strong>GeoOps</strong><h1>Operations workspace</h1></div>
        <div className="header-actions">
          {dataset && <Button className="dataset-button" variant="ghost" onClick={() => setInfoOpen(true)}
            aria-label="Dataset details">
            <Info size={16} aria-hidden />
            <span className="dataset-button-label"><strong>{dataset.summary.metadata.label}</strong>
              <small>{dataset.summary.metadata.synthetic ? 'Synthetic dataset' : 'Local dataset'}</small></span>
          </Button>}
          <Button ref={importButton} onClick={() => { void actions.previewImport(); }} disabled={!dataset || fileAction !== null || status === 'loading'}>
            <FolderOpen size={16} aria-hidden /> Import data
          </Button>
          <Button onClick={() => { void actions.exportCsv(); }} disabled={!snapshot || status !== 'ready' || fileAction !== null}>
            <Download size={16} aria-hidden /> Export CSV
          </Button>
        </div>
      </header>
      <main className="workspace" aria-label="GeoOps workbench">
        {notice && !preview && <div className="file-notice" role={notice.kind === 'error' ? 'alert' : 'status'}>
          <span>{notice.message}</span><Button variant="ghost" className="icon-control" aria-label="Dismiss message" onClick={actions.dismissNotice}><X size={16} aria-hidden /></Button>
        </div>}
        {!notice && fileAction && !preview && <p className="file-progress" role="status">Waiting for the file dialog…</p>}
        {dataset ? <WorkspaceBody key={dataset.datasetRevision} dataset={dataset} /> : <div className="initial-workspace">
          {error ? <div role="alert" className="workspace-message"><span>{error}</span><Button onClick={() => { void actions.initialize(); }}>Retry workspace</Button></div>
            : <p role="status">Loading workspace…</p>}
          <Kpis snapshot={null} />
        </div>}
      </main>
      {infoOpen && dataset && <Modal title="Dataset details" onClose={() => setInfoOpen(false)} busy={fileAction === 'restore'}>
        <div className="modal-body">
          <h3 className="dataset-name">{dataset.summary.metadata.label}</h3>
          <p>{dataset.summary.metadata.synthetic ? 'Synthetic dataset' : 'Local dataset'} · Asia/Jakarta (WIB)</p>
          <p>{dataset.summary.metadata.provenance}</p>
          <DatasetCounts summary={dataset.summary} />
        </div>
        {dataset.datasetRevision > 1 && dataset.summary.metadata.datasetId !== 'demo' && <div className="modal-actions">
          <Button onClick={() => { setInfoOpen(false); void actions.restoreDemo(); }} disabled={fileAction !== null}>Restore bundled demo</Button>
        </div>}
      </Modal>}
      {preview && <Modal title="Import preview" returnFocus={importButton} onClose={() => { void actions.discardImport(); }} busy={fileAction !== null}>
        <div className="modal-body">
          <h3 className="dataset-name">{preview.summary.metadata.label}</h3>
          <p>{preview.summary.metadata.synthetic ? 'Synthetic dataset' : 'Local dataset'} · Asia/Jakarta (WIB)</p>
          <DatasetCounts summary={preview.summary} />
          <p>Apply to replace the active dataset for this session.</p>
          {notice?.kind === 'error' && <p role="alert">{notice.message}</p>}
        </div>
        <div className="modal-actions">
          <Button onClick={() => { void actions.discardImport(); }} disabled={fileAction !== null}>Discard</Button>
          <Button variant="primary" onClick={() => { void actions.applyImport(); }} disabled={fileAction !== null}>Apply import</Button>
        </div>
      </Modal>}
    </>
  );
}
