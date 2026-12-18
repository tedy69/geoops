import { AlertCircle, Network } from 'lucide-react';
import { useRef, useState } from 'react';
import { useStore } from 'zustand';
import type { Endpoint, GraphNode, Workspace } from '@/entities/contracts';
import { ViewportControls } from '@/shared/components/layout/ViewportControls';
import { Widget } from '@/shared/components/layout/Widget';
import { Button } from '@/shared/components/ui/button';
import { Skeleton } from '@/shared/components/ui/skeleton';
import type { createWorkbenchStore } from '@/stores/workbench';
import { NetworkInspector } from './NetworkInspector';
import { NetworkLegend } from './NetworkLegend';
import { NodeSearch } from './NodeSearch';
import { fitNetwork, focusNetworkNode, zoomNetwork } from './networkCamera';
import type { EntitySelection } from './networkSigma';
import { useNetworkRenderer } from './useNetworkRenderer';

type Store = ReturnType<typeof createWorkbenchStore>;
const emptyNodes: GraphNode[] = [];

export function NetworkPanel({ store, snapshot, loading, datasetHasActivities, onClearFilters, fullscreen, onToggleFullscreen }: {
  store: Store;
  snapshot: Workspace | null;
  loading: boolean;
  datasetHasActivities: boolean;
  onClearFilters: () => void;
  fullscreen: boolean;
  onToggleFullscreen: () => void;
}) {
  const selection = useStore(store, (state) => state.selection);
  const workspaceStatus = useStore(store, (state) => state.workspaceStatus);
  const nodeDetail = useStore(store, (state) => state.nodeDetail);
  const nodeDetailStatus = useStore(store, (state) => state.nodeDetailStatus);
  const nodeDetailError = useStore(store, (state) => state.nodeDetailError);
  const [searchOrigin, setSearchOrigin] = useState<string | null>(null);
  const nodeSelection: EntitySelection = selection && selection.type !== 'activity'
    ? { type: selection.type, id: selection.id }
    : null;
  const selectNodeRef = useRef<(nodeId: string, entity: Endpoint, fromSearch?: boolean) => void>(() => {});
  const { containerRef, sigmaRef, graphRef, rendererError, retry } = useNetworkRenderer({
    store,
    snapshot,
    selection: nodeSelection,
    onNodeClick: (nodeId, entity) => selectNodeRef.current(nodeId, entity),
  });

  const selectNode = (nodeId: string, entity: Endpoint, fromSearch = false) => {
    const sigma = sigmaRef.current;
    const graph = graphRef.current;
    const state = store.getState();
    if (!sigma || !graph?.hasNode(nodeId) || state.workspaceStatus !== 'ready') return;
    setSearchOrigin(fromSearch ? nodeId : null);
    if (state.selection?.type !== entity.type || state.selection.id !== entity.id) void state.select(entity);
    focusNetworkNode(sigma, graph, nodeId);
  };
  selectNodeRef.current = selectNode;

  const nodes = snapshot?.graph.nodes ?? emptyNodes;
  const selectedSearch = nodes.find(({ id, entity }) =>
    id === searchOrigin && nodeSelection?.type === entity.type && nodeSelection.id === entity.id,
  ) ?? null;
  const clearSearch = () => {
    setSearchOrigin(null);
    if (selectedSearch) store.getState().closeSelection();
  };
  const empty = !!snapshot && nodes.length === 0;

  return (
    <Widget
      id="network"
      title="Network"
      icon={<Network size={16} className="text-icon-primary" aria-hidden />}
      fullscreen={fullscreen}
      onToggleFullscreen={onToggleFullscreen}
    >
      <div className="graph-stage" data-inspecting={nodeSelection ? '' : undefined}>
        <div
          ref={containerRef}
          className="graph-canvas"
          role="img"
          aria-label="Relationship graph with assets as circles and facilities as squares. Use node search or the Records table for keyboard access."
        />
        {rendererError && (
          <div className="graph-overlay" role="alert">
            <AlertCircle size={20} aria-hidden />
            <p className="text-[13px] text-text-secondary">{rendererError}</p>
            <Button size="sm" onClick={retry}>Retry network</Button>
          </div>
        )}
        {!rendererError && loading && !snapshot && (
          <div className="graph-overlay" role="status">
            <Skeleton className="h-5 w-32" aria-hidden />
            <span className="sr-only">Loading network…</span>
          </div>
        )}
        {!rendererError && empty && (
          <div className="graph-overlay" role="status">
            <AlertCircle size={20} aria-hidden />
            <p className="text-[13px] text-text-secondary">
              {datasetHasActivities ? 'No entities in this scope.' : 'This dataset contains no activities.'}
            </p>
            {datasetHasActivities && <Button size="sm" onClick={onClearFilters}>Clear filters</Button>}
          </div>
        )}
        {!rendererError && snapshot && snapshot.graph.nodes.length > 0 && snapshot.graph.edges.length === 0 && (
          <p className="graph-note" role="status">No explicit links in this scope.</p>
        )}
        <NodeSearch
          nodes={nodes}
          selected={selectedSearch}
          disabled={!snapshot || !!rendererError || workspaceStatus === 'error'}
          updating={loading}
          onSelect={(node) => selectNode(node.id, node.entity, true)}
          onClear={clearSearch}
        />
        <ViewportControls
          label="Network controls"
          zoomInLabel="Zoom network in"
          zoomOutLabel="Zoom network out"
          fitLabel="Fit network to view"
          disabled={!nodes.length || !!rendererError}
          onZoom={(direction) => zoomNetwork(sigmaRef.current, direction)}
          onFit={() => fitNetwork(sigmaRef.current, graphRef.current, !!nodeSelection)}
        />
        {nodeSelection && (
          <NetworkInspector
            selectedNode={nodeSelection}
            detail={nodeDetail}
            status={nodeDetailStatus}
            error={nodeDetailError}
            onClose={() => store.getState().closeSelection()}
            onRetry={() => { void store.getState().select(nodeSelection); }}
            onSelectNeighbor={(neighbor) => selectNode(neighbor.id, neighbor.entity)}
          />
        )}
      </div>
      {!empty && snapshot && <NetworkLegend snapshot={snapshot} />}
    </Widget>
  );
}
