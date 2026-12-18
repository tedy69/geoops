import type { Workspace } from '@/entities/contracts';
import { formatCount, formatSigned } from '@/shared/lib/format';
import { Skeleton } from '@/shared/components/ui/skeleton';

function comparisonText(comparison: NonNullable<Workspace['summary']['comparison']>) {
  return comparison.percentChange === null
    ? `${formatSigned(comparison.absoluteChange)} vs 0 in prior period`
    : `${formatSigned(comparison.percentChange)}% vs prior period`;
}

function Metric({ label, value, primary = false, loading = false, comparison }: {
  label: string;
  value?: number;
  primary?: boolean;
  loading?: boolean;
  comparison?: NonNullable<Workspace['summary']['comparison']>;
}) {
  return (
    <div className={primary ? 'kpi-primary' : undefined}>
      <dt className="text-label font-semibold text-text-secondary">{label}</dt>
      <dd className="kpi-value">
        {loading ? <Skeleton className="my-2 h-5 w-20" aria-hidden /> : value === undefined ? '–' : formatCount(value)}
        {primary && !loading && comparison && (
          <span className="block text-label leading-4 font-medium tracking-normal text-text-secondary">
            {comparisonText(comparison)}
          </span>
        )}
      </dd>
    </div>
  );
}

export function KpiStrip({ snapshot, loading = false }: { snapshot: Workspace | null; loading?: boolean }) {
  const summary = snapshot?.summary;
  return (
    <dl className="kpi-band shrink-0" aria-label="Workspace totals" aria-busy={loading}>
      <Metric primary label="Activities" value={summary?.activityCount} loading={loading && !summary} comparison={summary?.comparison ?? undefined} />
      <Metric label="Active assets" value={summary?.activeAssetCount} loading={loading && !summary} />
      <Metric label="Covered regions" value={summary?.regionCount} loading={loading && !summary} />
      <Metric label="Relationships" value={summary?.relationshipCount} loading={loading && !summary} />
    </dl>
  );
}
