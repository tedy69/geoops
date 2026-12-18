import { describe, expect, it } from 'vitest';
import type { Workspace } from '@/entities/contracts';
import {
  buildNetworkGraph, cachePositions, edgeSize, graphSignature, graphStyles, matchNodes,
  nodeSize, seedPosition, type NetworkColors,
} from './graphModel';
import { applyNetworkViewport, facilityLayout, resizeCamera } from './graphLayout';

const colors: NetworkColors = {
  ink: '#000000', support: '#404040', edge: '#737373', muted: '#B3B3B3', panel: '#FFFFFF', canvas: '#FFFFFF', labelBackground: 'rgba(255, 255, 255, 0.86)',
};

function graphSnapshot(options: { includeEdges?: boolean } = {}): Workspace {
  const includeEdges = options.includeEdges ?? true;
  return {
    datasetRevision: 1, queryId: 'q', filter: { startInclusive: null, endExclusive: null, categories: [], regionCodes: [] },
    summary: { activityCount: 1, activeAssetCount: 2, regionCount: 1, relationshipCount: includeEdges ? 2 : 0, comparison: null },
    categories: [], regions: [], trend: [], markers: [],
    graph: {
      nodes: [
        { id: 'asset:A-1', entity: { type: 'asset', id: 'A-1' }, label: 'Power cabinet 1', degree: 2, degreeCentrality: 0.5, position: { x: 1, y: 0 } },
        { id: 'asset:A-2', entity: { type: 'asset', id: 'A-2' }, label: 'Power cabinet 2', degree: 1, degreeCentrality: 0.25, position: { x: 0, y: 1 } },
        { id: 'facility:F-1', entity: { type: 'facility', id: 'F-1' }, label: 'Jakarta service hub 1', degree: 2, degreeCentrality: 0.5, position: { x: 0, y: 0 } },
      ],
      edges: includeEdges ? [
        { id: 'R-S-1', source: 'asset:A-1', target: 'facility:F-1', kind: 'shared-service', weight: 3 },
        { id: 'R-C-1', source: 'asset:A-1', target: 'asset:A-2', kind: 'coordination', weight: 1 },
      ] : [],
    },
    activityPage: { page: 0, pageSize: 25, totalCount: 0, items: [], assetNames: {} },
  };
}

describe('network graph model', () => {
  it('bounds node and edge sizes while encoding degree and weight', () => {
    expect(nodeSize(0, 'asset')).toBeLessThan(nodeSize(9, 'asset'));
    expect(nodeSize(9, 'asset')).toBeLessThanOrEqual(9.5);
    expect(nodeSize(9, 'facility')).toBeGreaterThan(nodeSize(9, 'asset'));
    expect(nodeSize(1000, 'facility')).toBeLessThanOrEqual(9.5);
    expect(edgeSize(1)).toBeLessThan(edgeSize(4));
    expect(edgeSize(100)).toBeLessThanOrEqual(2.8);
    expect(seedPosition({ x: 0, y: 0 }, 0, 4)).toEqual(expect.objectContaining({ x: 100 }));
    expect(seedPosition({ x: 2, y: -3 }, 0, 4)).toEqual({ x: 200, y: -300 });
  });

  it('builds shapes and solid or dashed relationship semantics from authoritative nodes and edges', () => {
    const positions = new Map<string, { x: number; y: number }>();
    const graph = buildNetworkGraph(graphSnapshot(), positions, colors);
    expect(graph.order).toBe(3);
    expect(graph.size).toBe(2);
    expect(graph.getNodeAttribute('asset:A-1', 'shape')).toBe('circle');
    expect(graph.getNodeAttribute('facility:F-1', 'shape')).toBe('square');
    expect(graph.getNodeAttribute('facility:F-1', 'color')).toBe(colors.ink);
    const shared = graph.getEdgeAttributes('R-S-1');
    const coordination = graph.getEdgeAttributes('R-C-1');
    expect(shared).toMatchObject({ color: colors.edge, dashColor: 'transparent', dashSize: 0 });
    expect(coordination).toMatchObject({ color: 'transparent', dashColor: colors.edge, dashSize: 6 });
    expect(shared.emphasizedSize).toBeGreaterThan(shared.size);
    expect(shared.emphasizedColor).toBe(colors.ink);
  });

  it('retains cached positions for nodes that survive filters and shows isolated nodes without invented edges', () => {
    const positions = new Map([['asset:A-1', { x: 12, y: 34 }]]);
    const graph = buildNetworkGraph(graphSnapshot(), positions, colors);
    expect(graph.getNodeAttributes('asset:A-1')).toMatchObject({ x: 12, y: 34 });
    cachePositions(graph, positions);
    expect(positions.get('asset:A-2')).toEqual({ x: 0, y: 100 });
    const isolated = buildNetworkGraph(graphSnapshot({ includeEdges: false }), new Map(), colors);
    expect(isolated.order).toBe(3);
    expect(isolated.size).toBe(0);
    expect(graphSignature(graphSnapshot())).not.toBe(graphSignature(graphSnapshot({ includeEdges: false })));
  });

  it('anchors only explicit service links and preserves their arrangement through viewport changes', () => {
    const snapshot = graphSnapshot();
    const normal = { width: 424, height: 160 };
    const full = { width: 976, height: 640 };
    const layout = facilityLayout(snapshot.graph, normal);
    const graph = buildNetworkGraph(snapshot, new Map(), colors);
    expect(layout.hasServiceGroups).toBe(true);
    expect(facilityLayout(graphSnapshot({ includeEdges: false }).graph, normal).hasServiceGroups).toBe(false);
    expect(new Set([...layout.positions.values()].map(({ x, y }) => `${x}/${y}`)).size).toBe(graph.order);
    applyNetworkViewport(graph, layout.positions, normal);
    const before = graph.getNodeAttributes('asset:A-1');
    applyNetworkViewport(graph, layout.positions, full);
    const after = graph.getNodeAttributes('asset:A-1');
    expect(after.x / (full.width - 32)).toBeCloseTo(before.x / (normal.width - 32));
    expect(after.y / (full.height - 32)).toBeCloseTo(before.y / (normal.height - 32));
    const center = { x: 0.66, y: 0.57 };
    const restored = resizeCamera(resizeCamera(center, normal, full), full, normal);
    expect(restored.x).toBeCloseTo(center.x);
    expect(restored.y).toBeCloseTo(center.y);
    const reversed = graphSnapshot();
    reversed.graph.nodes = [...reversed.graph.nodes].reverse();
    reversed.graph.edges = [...reversed.graph.edges].reverse();
    expect(graphSignature(reversed)).toBe(graphSignature(snapshot));
    expect(facilityLayout(reversed.graph, normal).positions).toEqual(layout.positions);
  });

  it('matches nodes case-insensitively and includes selected label and neighbor styles', () => {
    const nodes = graphSnapshot().graph.nodes;
    expect(matchNodes(nodes, 'jakarta')).toEqual([nodes[2]]);
    expect(matchNodes(nodes, 'a-2')).toEqual([nodes[1]]);
    expect(matchNodes(nodes, 'FACILITY jakarta f-1')).toEqual([nodes[2]]);
    expect(matchNodes(nodes, 'asset:a-1')).toEqual([nodes[0]]);
    expect(matchNodes(nodes, 'missing')).toEqual([]);
    expect(matchNodes(nodes, '  ')).toEqual([]);
    const styles = graphStyles(colors);
    expect(JSON.stringify(styles.nodes)).toContain('isSelected');
    expect(JSON.stringify(styles.nodes)).toContain('labelVisibility');
    expect(JSON.stringify(styles.edges)).toContain('emphasizedSize');
  });
});
