import type Graph from 'graphology';
import { useEffect, useRef, useState } from 'react';
import { useStore } from 'zustand';
import type { Endpoint, Workspace } from '@/entities/contracts';
import { useThemeStore } from '@/stores/theme';
import type { createWorkbenchStore } from '@/stores/workbench';
import { startForceLayout } from './forceLayout';
import { applyNetworkViewport, facilityLayout, normalizePositions, resizeCamera, type Viewport } from './graphLayout';
import {
  buildNetworkGraph, cachePositions, graphSignature, networkColors,
  type NetworkColors, type NodePosition,
} from './graphModel';
import {
  applyHighlight, createNetworkSigma, type EntitySelection, type NetworkSigma,
} from './networkSigma';

type Store = ReturnType<typeof createWorkbenchStore>;

export function useNetworkRenderer({ store, snapshot, selection, onNodeClick }: {
  store: Store;
  snapshot: Workspace | null;
  selection: EntitySelection;
  onNodeClick: (nodeId: string, entity: Endpoint) => void;
}) {
  const [rendererError, setRendererError] = useState<string | null>(null);
  const [retryKey, setRetryKey] = useState(0);
  const containerRef = useRef<HTMLDivElement>(null);
  const sigmaRef = useRef<NetworkSigma | null>(null);
  const graphRef = useRef<Graph | null>(null);
  const positionsRef = useRef<Map<string, NodePosition>>(new Map());
  const viewportRef = useRef<Viewport | null>(null);
  const resolvedTheme = useStore(useThemeStore, (state) => state.resolved);
  const colorsRef = useRef<NetworkColors | null>(null);
  colorsRef.current = networkColors();
  const cameraRef = useRef<{ x: number; y: number; angle: number; ratio: number } | null>(null);
  const snapshotRef = useRef(snapshot);
  const selectionRef = useRef<EntitySelection>(null);
  const signatureRef = useRef('');
  const cancelLayout = useRef<(() => void) | null>(null);
  const onNodeClickRef = useRef(onNodeClick);

  snapshotRef.current = snapshot;
  selectionRef.current = selection;
  onNodeClickRef.current = onNodeClick;

  const runLayout = (displayGraph: Graph) => {
    cancelLayout.current?.();
    let cancel: () => void = () => {};
    cancel = startForceLayout(displayGraph, (layoutGraph) => {
      if (graphRef.current !== displayGraph) return;
      if (cancelLayout.current === cancel) cancelLayout.current = null;
      const positions = new Map<string, NodePosition>();
      cachePositions(layoutGraph, positions);
      positionsRef.current = normalizePositions(positions);
      const viewport = viewportRef.current;
      if (viewport) applyNetworkViewport(displayGraph, positionsRef.current, viewport);
      sigmaRef.current?.refresh();
    });
    cancelLayout.current = cancel;
  };

  const prepareGraph = (current: Workspace | null, container: HTMLElement) => {
    const graph = buildNetworkGraph(current, new Map(), colorsRef.current!);
    const viewport = viewportRef.current ?? {
      width: container.clientWidth || 480,
      height: container.clientHeight || 200,
    };
    let forceLayout = false;
    if (current && !current.graph.nodes.every(({ id }) => positionsRef.current.has(id))) {
      const layout = facilityLayout(current.graph, viewport);
      positionsRef.current = layout.positions;
      forceLayout = !layout.hasServiceGroups && graph.size > 0;
    }
    return { graph, viewport, forceLayout };
  };

  useEffect(() => {
    let cancelled = false;
    let sigma: NetworkSigma | null = null;
    let observer: ResizeObserver | null = null;
    setRendererError(null);
    signatureRef.current = '';
    const colors = colorsRef.current!;
    try {
      const container = containerRef.current!;
      const { graph: initial, viewport, forceLayout } = prepareGraph(snapshotRef.current, container);
      viewportRef.current = viewport;
      graphRef.current = initial;
      if (forceLayout) runLayout(initial);
      applyNetworkViewport(initial, positionsRef.current, viewport);
      const instance = createNetworkSigma(container, initial, colors);
      if (cameraRef.current) instance.getCamera().setState(cameraRef.current);
      sigma = instance;
      sigmaRef.current = instance;
      signatureRef.current = graphSignature(snapshotRef.current);
      applyHighlight(instance, initial, selectionRef.current);
      instance.on('clickNode', ({ node }) => {
        const graph = graphRef.current;
        if (!graph?.hasNode(node)) return;
        const attributes = graph.getNodeAttributes(node) as { kind?: unknown; entityId?: unknown };
        if ((attributes.kind === 'asset' || attributes.kind === 'facility') && typeof attributes.entityId === 'string') {
          onNodeClickRef.current(node, { type: attributes.kind, id: attributes.entityId });
        }
      });
      instance.on('webglContextLost', () => {
        if (!cancelled) setRendererError('The network renderer lost its graphics context. Retry the network view.');
      });
      observer = new ResizeObserver(() => {
        const width = container.clientWidth;
        const height = container.clientHeight;
        const before = viewportRef.current;
        const graph = graphRef.current;
        if (!width || !height || !graph || (before?.width === width && before.height === height)) return;
        const next = { width, height };
        const camera = instance.getCamera();
        const center = before ? resizeCamera(camera.getState(), before, next) : null;
        viewportRef.current = next;
        instance.resize();
        applyNetworkViewport(graph, positionsRef.current, next);
        if (center) camera.cancelAnimation().setState(center);
        instance.refresh();
      });
      observer.observe(container);
    } catch {
      if (!cancelled) setRendererError('The network graph could not start. Activity records remain available.');
    }
    return () => {
      cancelled = true;
      cancelLayout.current?.();
      cancelLayout.current = null;
      observer?.disconnect();
      if (sigma && sigmaRef.current === sigma) cameraRef.current = sigma.getCamera().getState();
      sigma?.kill();
      sigma = null;
      sigmaRef.current = null;
      graphRef.current = null;
      viewportRef.current = null;
      signatureRef.current = '';
    };
  }, [retryKey, store, resolvedTheme]);

  useEffect(() => {
    const sigma = sigmaRef.current;
    if (!sigma) return;
    const signature = graphSignature(snapshot);
    if (signature === signatureRef.current) return;
    cancelLayout.current?.();
    const { graph, viewport, forceLayout } = prepareGraph(snapshot, containerRef.current!);
    graphRef.current = graph;
    if (forceLayout) runLayout(graph);
    applyNetworkViewport(graph, positionsRef.current, viewport);
    sigma.setGraph(graph);
    signatureRef.current = signature;
    applyHighlight(sigma, graph, selectionRef.current);
  }, [snapshot]);

  useEffect(() => {
    const sigma = sigmaRef.current;
    const graph = graphRef.current;
    if (!sigma || !graph) return;
    applyHighlight(sigma, graph, selection);
  }, [selection?.type, selection?.id, snapshot]);

  return {
    containerRef,
    sigmaRef,
    graphRef,
    rendererError,
    retry: () => setRetryKey((value) => value + 1),
  };
}
