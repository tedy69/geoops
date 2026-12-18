import { layerBorder } from '@sigma/node-border';
import type Graph from 'graphology';
import Sigma from 'sigma';
import { layerDashed, layerFill, layerPlain, pathLine, sdfCircle, sdfSquare } from 'sigma/rendering';
import type { Endpoint } from '@/entities/contracts';
import {
  graphStyles, type NetworkColors, type NetworkEdgeState, type NetworkGraphState, type NetworkNodeState,
} from './graphModel';

export type NetworkSigma = Sigma<
  Record<string, unknown>,
  Record<string, unknown>,
  Record<string, unknown>,
  NetworkNodeState,
  NetworkEdgeState,
  NetworkGraphState
>;

export type EntitySelection = Endpoint | null;

export function createNetworkSigma(container: HTMLElement, graph: Graph, colors: NetworkColors): NetworkSigma {
  return new Sigma(graph, container, {
    customNodeState: { isSelected: false, isNeighbor: false },
    customEdgeState: { isEmphasized: false },
    customGraphState: { hasSelection: false },
    primitives: {
      nodes: {
        shapes: [sdfCircle(), sdfSquare()],
        variables: {
          ringOuterSize: { type: 'number', default: 0 },
          ringSize: { type: 'number', default: 0 },
        },
        layers: [
          layerFill(),
          layerBorder({
            borders: [
              { size: { attribute: 'ringOuterSize' }, color: colors.ink, mode: 'relative' },
              { size: { attribute: 'ringSize' }, color: colors.canvas, mode: 'relative' },
              { size: 0, color: { attribute: 'color' }, fill: true },
            ],
          }),
        ],
        label: { margin: 4, font: { family: 'Plus Jakarta Sans', size: 12 } },
      },
      edges: {
        paths: [pathLine()],
        variables: {
          dashColor: { type: 'color', default: 'transparent' },
          dashSize: { type: 'number', default: 0 },
        },
        layers: [
          layerPlain(),
          layerDashed({
            dashColor: { attribute: 'dashColor' },
            dashSize: { attribute: 'dashSize' },
            gapSize: { value: 6 },
            cap: 'butt',
          }),
        ],
      },
    },
    styles: graphStyles(colors),
    settings: {
      renderLabels: true,
      renderEdgeLabels: false,
      hideEdgesOnMove: false,
      hideLabelsOnMove: true,
      labelDensity: 0.45,
      labelGridCellSize: 112,
      labelRenderedSizeThreshold: 10,
      minEdgeThickness: 0.75,
      minNodeSize: 0,
      itemSizesReference: 'screen',
      autoRescale: false,
      enableCameraRotation: false,
      enableCameraMouseRotation: false,
      enableNodeDrag: false,
      allowInvalidContainer: true,
      zoomDuration: 180,
    },
  });
}

export function applyHighlight(sigma: NetworkSigma, graph: Graph, selection: EntitySelection) {
  const wanted = selection ? `${selection.type}:${selection.id}` : null;
  const selected = wanted && graph.hasNode(wanted) ? wanted : null;
  const neighbors = new Set<string>(selected ? graph.neighbors(selected) : []);
  const allNodes = graph.nodes();
  const plainNodes = allNodes.filter((node) => node !== selected && !neighbors.has(node));
  if (plainNodes.length) sigma.setNodesState(plainNodes, { isSelected: false, isNeighbor: false });
  sigma.setNodesState(selected ? [selected] : [], { isSelected: true, isNeighbor: false });
  sigma.setNodesState([...neighbors], { isSelected: false, isNeighbor: true });
  const emphasized = new Set<string>(selected ? graph.edges(selected) : []);
  const allEdges = graph.edges();
  const plainEdges = allEdges.filter((edge) => !emphasized.has(edge));
  if (plainEdges.length) sigma.setEdgesState(plainEdges, { isEmphasized: false });
  sigma.setEdgesState([...emphasized], { isEmphasized: true });
  sigma.setGraphState({ hasSelection: !!selected });
}
