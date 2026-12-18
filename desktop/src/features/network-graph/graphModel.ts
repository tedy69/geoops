import Graph from 'graphology';
import type { Workspace } from '@/entities/contracts';

export type NetworkColors = {
  ink: string;
  support: string;
  edge: string;
  muted: string;
  panel: string;
  canvas: string;
  labelBackground: string;
};

function withAlpha(hex: string, alpha: number): string {
  const value = hex.trim().replace('#', '');
  if (!/^[0-9a-f]{6}$/i.test(value)) return hex;
  const red = Number.parseInt(value.slice(0, 2), 16);
  const green = Number.parseInt(value.slice(2, 4), 16);
  const blue = Number.parseInt(value.slice(4, 6), 16);
  return `rgba(${red}, ${green}, ${blue}, ${alpha})`;
}

export type NetworkNodeState = { isSelected: boolean; isNeighbor: boolean };
export type NetworkEdgeState = { isEmphasized: boolean };
export type NetworkGraphState = { hasSelection: boolean };

export type NodePosition = { x: number; y: number };

export function networkColors(): NetworkColors {
  const styles = getComputedStyle(document.documentElement);
  const token = (name: string) => styles.getPropertyValue(name).trim();
  const panel = token('--surface-panel');
  return {
    ink: token('--viz-ink'),
    support: token('--viz-support'),
    edge: token('--viz-support'),
    muted: token('--divider'),
    panel,
    canvas: token('--surface-canvas'),
    labelBackground: withAlpha(panel, 0.86),
  };
}

export function nodeSize(degree: number, type: 'asset' | 'facility'): number {
  const base = 3 + Math.sqrt(Math.max(0, degree)) * 1.4;
  return Math.min(9.5, base + (type === 'facility' ? 1 : 0));
}

export function edgeSize(weight: number): number {
  return Math.min(2.4, 0.75 + weight * 0.25);
}

export function graphSignature(snapshot: Workspace | null): string {
  if (!snapshot) return '';
  const nodes = snapshot.graph.nodes.map(({ id, label, degree }) => [id, label, degree]).sort();
  const edges = snapshot.graph.edges.map(({ id, source, target, kind, weight }) => `${id}:${source}:${target}:${kind}:${weight}`).sort();
  return JSON.stringify([nodes, edges]);
}

export function seedPosition(position: { x: number; y: number }, index: number, total: number): NodePosition {
  if (Math.abs(position.x) > 1e-9 || Math.abs(position.y) > 1e-9) {
    return { x: position.x * 100, y: position.y * 100 };
  }
  const angle = (index / Math.max(1, total)) * Math.PI * 2;
  return { x: Math.cos(angle) * 100, y: Math.sin(angle) * 100 };
}

export function cachePositions(graph: Graph, positions: Map<string, NodePosition>) {
  graph.forEachNode((node, attributes) => {
    if (typeof attributes.x === 'number' && typeof attributes.y === 'number') {
      positions.set(node, { x: attributes.x, y: attributes.y });
    }
  });
}

export function buildNetworkGraph(
  snapshot: Workspace | null,
  positions: Map<string, NodePosition>,
  colors: NetworkColors,
): Graph {
  const graph = new Graph({ type: 'undirected', multi: false });
  if (!snapshot) return graph;
  const total = Math.max(1, snapshot.graph.nodes.length);
  snapshot.graph.nodes.forEach((node, index) => {
    const cached = positions.get(node.id);
    const position = cached ?? seedPosition(node.position, index, total);
    const kind = node.entity.type;
    const size = nodeSize(node.degree, kind);
    graph.addNode(node.id, {
      x: position.x,
      y: position.y,
      size,
      baseSize: size,
      selectedSize: size * 1.4,
      shape: kind === 'facility' ? 'square' : 'circle',
      color: kind === 'facility' ? colors.ink : colors.support,
      label: node.label,
      kind,
      entityId: node.entity.id,
      degree: node.degree,
    });
  });
  for (const edge of snapshot.graph.edges) {
    if (!graph.hasNode(edge.source) || !graph.hasNode(edge.target)) continue;
    const dashed = edge.kind === 'coordination';
    const size = edgeSize(edge.weight);
    graph.addEdgeWithKey(edge.id, edge.source, edge.target, {
      kind: edge.kind,
      weight: edge.weight,
      size,
      emphasizedSize: size * 1.9,
      opacity: dashed ? 0.58 : 0.72,
      color: dashed ? 'transparent' : colors.edge,
      dashColor: dashed ? colors.edge : 'transparent',
      dashSize: dashed ? 6 : 0,
      emphasizedColor: dashed ? 'transparent' : colors.ink,
      emphasizedDashColor: dashed ? colors.ink : 'transparent',
    });
  }
  return graph;
}

export function matchNodes(nodes: Workspace['graph']['nodes'], query: string) {
  const text = query.trim().toLowerCase();
  if (!text) return [];
  const terms = text.split(/\s+/);
  const exact = [];
  const partial = [];
  const combined = [];
  for (const node of nodes) {
    const fields = [node.label, node.id, node.entity.id, node.entity.type].map((field) => field.toLowerCase());
    if (fields.includes(text)) exact.push(node);
    else if (fields.some((field) => field.includes(text))) partial.push(node);
    else if (terms.every((term) => fields.some((field) => field.includes(term)))) combined.push(node);
  }
  return exact.length || partial.length ? [...exact, ...partial] : combined;
}

export function graphStyles(colors: NetworkColors) {
  return {
    nodes: [
      {
        x: { attribute: 'x' },
        y: { attribute: 'y' },
        shape: { attribute: 'shape' },
        color: { attribute: 'color' },
        size: { attribute: 'size' },
        depth: 'nodes' as const,
        visibility: { whenState: 'isHidden' as const, then: 'hidden' as const, else: 'visible' as const },
        label: { attribute: 'label' },
        labelColor: colors.ink,
        labelSize: 12,
        labelFont: "'Plus Jakarta Sans', sans-serif",
        labelPosition: 'right' as const,
        labelVisibility: 'hidden' as const,
        labelBackgroundColor: colors.labelBackground,
        labelBackgroundPadding: 2,
        ringOuterSize: 0,
        ringSize: 0,
        cursor: 'pointer',
      },
      {
        when: (attributes: Record<string, unknown>) => attributes.kind === 'facility',
        then: { labelVisibility: 'auto' as const },
      },
      {
        whenState: 'isNeighbor' as const,
        then: { depth: 'topNodes', ringOuterSize: 0.16, ringSize: 0.1 },
      },
      {
        whenState: 'isSelected' as const,
        then: {
          depth: 'topNodes', labelVisibility: 'visible' as const, labelPosition: 'left' as const,
          size: { attribute: 'selectedSize' }, ringOuterSize: 0.3, ringSize: 0.18,
        },
      },
      {
        when: (
          _attributes: Record<string, unknown>,
          state: NetworkNodeState,
          graphState: NetworkGraphState,
        ) => graphState.hasSelection && !state.isSelected && !state.isNeighbor,
        then: { color: colors.muted, opacity: 0.45, labelVisibility: 'hidden' as const },
      },
      {
        whenState: 'isHovered' as const,
        then: {
          depth: 'topNodes', labelVisibility: 'visible' as const,
          ringOuterSize: 0.16, ringSize: 0.1, color: { attribute: 'color' }, opacity: 1,
        },
      },
    ],
    edges: [
      {
        path: 'line',
        color: { attribute: 'color' },
        size: { attribute: 'size' },
        opacity: { attribute: 'opacity' },
        depth: 'edges' as const,
        visibility: { whenState: 'isHidden' as const, then: 'hidden' as const, else: 'visible' as const },
        zIndex: 0,
        dashColor: { attribute: 'dashColor' },
        dashSize: { attribute: 'dashSize' },
      },
      {
        whenState: 'isEmphasized' as const,
        then: {
          depth: 'topEdges', opacity: 1, size: { attribute: 'emphasizedSize' }, zIndex: 10,
          color: { attribute: 'emphasizedColor' }, dashColor: { attribute: 'emphasizedDashColor' },
        },
      },
      {
        when: (
          _attributes: Record<string, unknown>,
          state: NetworkEdgeState,
          graphState: NetworkGraphState,
        ) => graphState.hasSelection && !state.isEmphasized,
         then: { opacity: 0.12 },
      },
    ],
    stage: {
      background: colors.canvas,
      cursor: 'grab',
    },
  };
}
