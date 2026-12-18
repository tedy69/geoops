import type Graph from 'graphology';
import type { Workspace } from '@/entities/contracts';
import type { NodePosition } from './graphModel';

export type Viewport = { width: number; height: number };
const order = new Intl.Collator('en', { numeric: true });
const padding = 16;

export function facilityLayout({ nodes, edges }: Workspace['graph'], { width, height }: Viewport) {
  const sorted = [...nodes].sort((left, right) => order.compare(left.id, right.id));
  const facilities = new Set(sorted.filter(({ entity }) => entity.type === 'facility').map(({ id }) => id));
  const assets = new Set(sorted.filter(({ entity }) => entity.type === 'asset').map(({ id }) => id));
  const serviceLinks = new Map<string, string | null>();
  for (const { source, target, kind } of edges) {
    if (kind !== 'shared-service') continue;
    const [facility, asset] = facilities.has(source) ? [source, target] : [target, source];
    if (!facilities.has(facility) || !assets.has(asset)) continue;
    serviceLinks.set(asset, serviceLinks.has(asset) ? null : facility);
  }

  const groups = new Map<string, string[]>();
  for (const { id } of sorted) {
    const anchor = serviceLinks.get(id) ?? id;
    const group = groups.get(anchor) ?? [];
    if (anchor !== id) group.push(id);
    groups.set(anchor, group);
  }

  const links = new Map([...groups.keys()].map((id) => [id, new Map<string, number>()]));
  for (const { source, target } of edges) {
    const left = serviceLinks.get(source) ?? source;
    const right = serviceLinks.get(target) ?? target;
    if (left === right) continue;
    const from = links.get(left);
    const to = links.get(right);
    if (!from || !to) continue;
    const count = (from.get(right) ?? 0) + 1;
    from.set(right, count);
    to.set(left, count);
  }
  const remaining = new Set([...groups.keys()].sort(order.compare));
  const ordered: string[] = [];
  let next: string | undefined;
  while (remaining.size) {
    const anchor = next ?? remaining.values().next().value!;
    remaining.delete(anchor);
    ordered.push(anchor);
    next = [...links.get(anchor)!]
      .filter(([neighbor]) => remaining.has(neighbor))
      .sort(([a, aCount], [b, bCount]) => bCount - aCount || order.compare(a, b))[0]?.[0];
  }

  const columns = Math.max(1, Math.min(ordered.length, Math.round(Math.sqrt(ordered.length * width / height))));
  const rows = Math.max(1, Math.ceil(ordered.length / columns));
  const cellWidth = 1 / columns;
  const cellHeight = 1 / rows;
  const positions = new Map<string, NodePosition>();
  ordered.forEach((anchor, index) => {
    const row = Math.floor(index / columns);
    const count = Math.min(columns, ordered.length - row * columns);
    const offset = index % columns;
    const column = row % 2 ? count - offset - 1 : offset;
    const x = (column + (columns - count) / 2 + 0.5) * cellWidth;
    const y = 1 - (row + 0.5) * cellHeight;
    positions.set(anchor, { x, y });
    const members = groups.get(anchor)!;
    const rings = Math.ceil((Math.sqrt(1 + 4 * members.length / 6) - 1) / 2);
    let start = 0;
    for (let ring = 1; start < members.length; ring += 1) {
      const length = Math.min(12 * ring, members.length - start);
      const radius = 0.39 * ring / rings;
      for (let slot = 0; slot < length; slot += 1) {
        const direction = column % 2 ? -1 : 1;
        const angle = Math.PI / 2 + direction * 2 * Math.PI * slot / length;
        positions.set(members[start + slot], {
          x: x + Math.cos(angle) * cellWidth * radius,
          y: y + Math.sin(angle) * cellHeight * radius,
        });
      }
      start += length;
    }
  });
  return { positions: normalizePositions(positions), hasServiceGroups: groups.size < nodes.length };
}

export function normalizePositions(positions: ReadonlyMap<string, NodePosition>) {
  let minX = Infinity;
  let maxX = -Infinity;
  let minY = Infinity;
  let maxY = -Infinity;
  for (const { x, y } of positions.values()) {
    minX = Math.min(minX, x);
    maxX = Math.max(maxX, x);
    minY = Math.min(minY, y);
    maxY = Math.max(maxY, y);
  }
  return new Map([...positions].map(([id, { x, y }]) => [id, {
    x: maxX === minX ? 0.5 : (x - minX) / (maxX - minX),
    y: maxY === minY ? 0.5 : (y - minY) / (maxY - minY),
  }]));
}

function drawableSize(length: number) {
  return Math.max(1, length - 2 * padding);
}

export function applyNetworkViewport(graph: Graph, positions: ReadonlyMap<string, NodePosition>, viewport: Viewport) {
  const width = drawableSize(viewport.width);
  const height = drawableSize(viewport.height);
  const sizeScale = Math.min(1, Math.sqrt(width * height / Math.max(1, graph.order)) / 24);
  graph.updateEachNodeAttributes((id, attributes) => {
    const { x, y } = positions.get(id)!;
    const size = attributes.baseSize * sizeScale;
    return { ...attributes, x: (x - 0.5) * width, y: (y - 0.5) * height, size, selectedSize: size * 1.4 };
  }, { attributes: ['x', 'y', 'size', 'selectedSize'] });
}

export function resizeCamera(center: NodePosition, before: Viewport, after: Viewport) {
  // Sigma normalizes both camera axes by the longer canvas dimension.
  const scale = Math.max(before.width, before.height) / Math.max(after.width, after.height);
  return {
    x: 0.5 + (center.x - 0.5) * scale * drawableSize(after.width) / drawableSize(before.width),
    y: 0.5 + (center.y - 0.5) * scale * drawableSize(after.height) / drawableSize(before.height),
  };
}
