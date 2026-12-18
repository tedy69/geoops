import type Graph from 'graphology';
import { prefersReducedMotion } from '@/shared/lib/motion';
import type { NodePosition } from './graphModel';
import type { NetworkSigma } from './networkSigma';

function aimCamera(sigma: NetworkSigma, point: NodePosition, screenCenter: NodePosition, ratio: number) {
  const target = sigma.graphToFramedGraph(point);
  const camera = sigma.getCamera();
  const visibleCenter = sigma.viewportToFramedGraph(screenCenter, { cameraState: { ...target, angle: 0, ratio } });
  const next = { x: 2 * target.x - visibleCenter.x, y: 2 * target.y - visibleCenter.y, ratio };
  if (prefersReducedMotion()) camera.cancelAnimation().setState(next);
  else void camera.animate(next, { duration: 220 });
}

export function focusNetworkNode(sigma: NetworkSigma, graph: Graph, nodeId: string) {
  const point = graph.getNodeAttributes(nodeId) as NodePosition;
  const { width, height } = sigma.getDimensions();
  const inspectorLeft = width - Math.min(width * 0.52, 248) - 48;
  aimCamera(sigma, point, { x: inspectorLeft / 2, y: Math.max(56, height / 2) }, Math.min(sigma.getCamera().ratio, 0.55));
}

export function zoomNetwork(sigma: NetworkSigma | null, direction: 'in' | 'out') {
  if (!sigma) return;
  const options = { duration: prefersReducedMotion() ? 0 : 160 };
  if (direction === 'in') void sigma.getCamera().zoomIn(options);
  else void sigma.getCamera().zoomOut(options);
}

export function fitNetwork(sigma: NetworkSigma | null, graph: Graph | null, hasInspector: boolean) {
  if (!sigma || !graph?.order) return;
  let left = Infinity;
  let right = -Infinity;
  let bottom = Infinity;
  let top = -Infinity;
  graph.forEachNode((_id, { x, y, size }) => {
    left = Math.min(left, x - size);
    right = Math.max(right, x + size);
    bottom = Math.min(bottom, y - size);
    top = Math.max(top, y + size);
  });
  const { width, height } = sigma.getDimensions();
  const inspectorWidth = hasInspector ? Math.min(width * 0.52, 248) + 8 : 0;
  const visibleWidth = Math.max(1, width - inspectorWidth - 64);
  const visibleHeight = Math.max(1, height - 64);
  const ratio = Math.max(0.4, (right - left) / visibleWidth, (top - bottom) / visibleHeight);
  aimCamera(sigma, { x: (left + right) / 2, y: (top + bottom) / 2 },
    { x: 16 + visibleWidth / 2, y: 48 + visibleHeight / 2 }, ratio);
}
