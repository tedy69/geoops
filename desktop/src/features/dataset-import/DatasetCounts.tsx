import type { DatasetSummary } from '@/entities/contracts';
import { formatCount } from '@/shared/lib/format';

export function DatasetCounts({ summary }: { summary: DatasetSummary }) {
  const items = [
    ['Activities', summary.activityCount],
    ['Assets', summary.assetCount],
    ['Facilities', summary.facilityCount],
    ['Relationships', summary.relationshipCount],
  ] as const;
  return (
    <dl className="grid grid-cols-2 gap-px overflow-hidden rounded-sm border border-divider bg-divider sm:grid-cols-4">
      {items.map(([label, value]) => (
        <div key={label} className="bg-surface-panel px-3 py-2">
          <dt className="text-label font-medium text-text-secondary">{label}</dt>
          <dd className="mt-0.5 text-xl leading-7 font-bold tabular-nums">{formatCount(value)}</dd>
        </div>
      ))}
    </dl>
  );
}
