import { BarChart3 } from 'lucide-react';
import type { RefObject } from 'react';
import type { ChartKind, Workspace } from '@/entities/contracts';
import { Empty, EmptyDescription, EmptyHeader, EmptyMedia, EmptyTitle } from '@/shared/components/ui/empty';
import { Skeleton } from '@/shared/components/ui/skeleton';
import { chartDescriptions, chartTitles } from './chartOption';

type ChartFigureProps = {
  kind: ChartKind;
  snapshot: Workspace | null;
  loading: boolean;
  hostRef: RefObject<HTMLDivElement | null>;
  failed: boolean;
};

export function ChartFigure({ kind, snapshot, loading, hostRef, failed }: ChartFigureProps) {
  const populated = !!snapshot && snapshot.summary.activityCount > 0;
  const showLoading = loading && !snapshot;
  const showEmpty = !loading && !populated;

  return (
    <figure className="chart-figure" data-chart={kind} aria-busy={showLoading || undefined}>
      <div
        ref={hostRef}
        className="chart-canvas"
        role="img"
        aria-label={`${chartTitles[kind]}. ${chartDescriptions[kind]}. Exact values are available under Chart data.`}
        aria-hidden={showLoading || showEmpty || undefined}
      />
      {showLoading && (
        <div className="chart-state" role="status">
          <Skeleton className="h-4 w-32" aria-hidden />
          <Skeleton className="h-4 w-48" aria-hidden />
          <Skeleton className="mt-2 h-[min(55%,11rem)] w-full max-w-md" aria-hidden />
          <span className="sr-only">Loading {chartTitles[kind]}…</span>
        </div>
      )}
      {showEmpty && (
        <div className="chart-state">
          <Empty className="border-0 p-4 md:p-6">
            <EmptyHeader>
              <EmptyMedia>
                <BarChart3 size={22} aria-hidden />
              </EmptyMedia>
              <EmptyTitle className="text-panel font-semibold">
                {snapshot ? 'No activities to chart' : 'Charts will appear when data loads.'}
              </EmptyTitle>
              {snapshot && <EmptyDescription>Adjust the scope or clear filters to chart activity.</EmptyDescription>}
            </EmptyHeader>
          </Empty>
        </div>
      )}
      {failed && <p role="alert" className="absolute inset-x-3 top-[30%] text-[13px] text-text-secondary">This chart could not render. Open Chart data to read its values.</p>}
    </figure>
  );
}
