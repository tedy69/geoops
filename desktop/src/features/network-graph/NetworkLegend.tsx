import type { Workspace } from '@/entities/contracts';
import { WidgetFooter } from '@/shared/components/layout/Widget';
import { formatCount } from '@/shared/lib/format';

export function NetworkLegend({ snapshot }: { snapshot: Workspace }) {
  return (
    <WidgetFooter className="graph-legend">
      <div className="legend-list" role="group" aria-label="Network legend">
        <span className="legend-item"><span className="graph-legend-circle" aria-hidden />Asset</span>
        <span className="legend-item"><span className="graph-legend-square" aria-hidden />Facility</span>
        <span className="legend-item"><span className="graph-legend-line" aria-hidden />Shared service</span>
        <span className="legend-item"><span className="graph-legend-dash" aria-hidden />Coordination</span>
        <span className="legend-item"><span className="graph-legend-ring" aria-hidden />Selected</span>
      </div>
      <div className="legend-list text-label text-text-secondary tabular-nums">
        <span className="whitespace-nowrap">Size: degree and weight</span>
        <span className="whitespace-nowrap">{formatCount(snapshot.graph.nodes.length)} entities · {formatCount(snapshot.graph.edges.length)} links</span>
      </div>
    </WidgetFooter>
  );
}
