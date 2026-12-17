import type { Workspace } from '../../services/desktop';
import { formatCount, formatSigned } from '../../shared/format';

function comparisonText(comparison: NonNullable<Workspace['summary']['comparison']>) {
  return comparison.percentChange === null
    ? `${formatSigned(comparison.absoluteChange)} vs 0 in prior period`
    : `${formatSigned(comparison.percentChange)}% vs prior period`;
}

export function Kpis({ snapshot }: { snapshot: Workspace | null }) {
  const summary = snapshot?.summary;
  return (
    <dl className="kpi-band" aria-label="Workspace totals">
      <div className="kpi-primary"><dt>Activities</dt>
        <dd>{summary ? formatCount(summary.activityCount) : '–'}
          {summary?.comparison && <span className="comparison">{comparisonText(summary.comparison)}</span>}
        </dd>
      </div>
      <div><dt>Active assets</dt><dd>{summary ? formatCount(summary.activeAssetCount) : '–'}</dd></div>
      <div><dt>Covered regions</dt><dd>{summary ? formatCount(summary.regionCount) : '–'}</dd></div>
      <div><dt>Relationships</dt><dd>{summary ? formatCount(summary.relationshipCount) : '–'}</dd></div>
    </dl>
  );
}
