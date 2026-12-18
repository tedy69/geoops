import { X } from 'lucide-react';
import type { Endpoint, GraphNode, NodeDetail } from '@/entities/contracts';
import { IconButton } from '@/shared/components/layout/IconButton';
import { Button } from '@/shared/components/ui/button';
import { Skeleton } from '@/shared/components/ui/skeleton';
import { formatCount, labelSlug } from '@/shared/lib/format';

type RequestStatus = 'idle' | 'loading' | 'ready' | 'error';

export function NetworkInspector({ selectedNode, detail, status, error, onClose, onRetry, onSelectNeighbor }: {
  selectedNode: Endpoint;
  detail: NodeDetail['result'] | null;
  status: RequestStatus;
  error: string | null;
  onClose: () => void;
  onRetry: () => void;
  onSelectNeighbor: (neighbor: GraphNode) => void;
}) {
  return (
    <aside
      className="graph-inspector"
      aria-label="Network node details"
      onKeyDown={(event) => {
        if (event.key === 'Escape') {
          event.stopPropagation();
          onClose();
        }
      }}
    >
      <header className="flex items-start justify-between gap-2 border-b border-divider bg-surface-subtle px-3 py-2">
        <div className="min-w-0">
          <p className="text-label font-medium text-text-secondary">{labelSlug(selectedNode.type)} in network</p>
          <h3 className="text-[14px] leading-5 font-semibold break-words">
            {detail?.node.label ?? selectedNode.id}
          </h3>
          <p className="text-label text-text-secondary">{selectedNode.type === 'asset' ? 'Asset' : 'Facility'} {selectedNode.id}</p>
        </div>
        <IconButton
          label="Close network inspector"
          icon={<X size={15} aria-hidden />}
          onClick={onClose}
        />
      </header>
      <div className="min-h-0 flex-1 overflow-auto p-3 text-[12px] leading-4">
        {status === 'loading' && (
          <div className="grid gap-2" role="status">
            <span className="sr-only">Loading node details…</span>
            {Array.from({ length: 4 }, (_, index) => <Skeleton key={index} className="h-6 w-full" aria-hidden />)}
          </div>
        )}
        {status === 'error' && (
          <div role="alert" className="grid gap-2 text-text-secondary">
            <span>{error}</span>
            <Button size="sm" onClick={onRetry}>Retry node details</Button>
          </div>
        )}
        {detail && status === 'ready' && (
          <>
            <dl className="grid grid-cols-2 gap-x-2 gap-y-1.5">
              <div><dt className="text-label text-text-secondary">Degree</dt><dd className="font-semibold tabular-nums">{formatCount(detail.node.degree)}</dd></div>
              <div><dt className="text-label text-text-secondary">Centrality</dt><dd className="font-semibold tabular-nums">{detail.node.degreeCentrality.toFixed(3)}</dd></div>
              <div><dt className="text-label text-text-secondary">Component</dt><dd className="font-semibold tabular-nums">{formatCount(detail.componentSize)} {detail.componentSize === 1 ? 'entity' : 'entities'}</dd></div>
            </dl>
            <section className="mt-3" aria-labelledby="network-connections">
              <h4 id="network-connections" className="text-label font-semibold text-text-secondary">
                Connections ({detail.neighbors.length})
              </h4>
              {detail.neighbors.length ? (
                <ul className="mt-1.5 grid gap-1">
                  {detail.neighbors.map((neighbor) => (
                    <li key={neighbor.id}>
                      <button
                        type="button"
                        className="graph-neighbor"
                        onClick={() => onSelectNeighbor(neighbor)}
                      >
                        <span className="truncate font-medium">{neighbor.label}</span>
                        <span className="shrink-0 text-label text-text-secondary">{labelSlug(neighbor.entity.type)} {neighbor.entity.id}</span>
                      </button>
                    </li>
                  ))}
                </ul>
              ) : (
                <p className="mt-1.5 text-text-secondary">No direct connections in this scope.</p>
              )}
            </section>
          </>
        )}
      </div>
    </aside>
  );
}
