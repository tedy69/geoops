import { ArrowDown, ArrowUp, Minus } from 'lucide-react';
import { useMemo, useRef, useState } from 'react';
import type { ComparisonResponse, DatasetInfo, Filter } from '@/entities/contracts';
import { AppDialog } from '@/shared/components/layout/AppDialog';
import { Button } from '@/shared/components/ui/button';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/shared/components/ui/select';
import { DateField } from '@/features/filters/DateField';
import { formatCount, formatSigned, labelSlug } from '@/shared/lib/format';
import { useEChart } from '@/shared/hooks/useEChart';
import { useThemeStore } from '@/stores/theme';
import { useStore } from 'zustand';
import { buildComparisonChartOption } from './comparisonChart';
import {
  buildComparison, buildComparisonFilters, cohortPeriodLabel, cohortRegionLabel, defaultSelection,
  validatePeriodSelection, type ComparisonChange, type ComparisonMode, type ComparisonModel, type ComparisonSelection,
} from './comparisonModel';

function changeLabel(change: ComparisonChange) {
  const percent = change.percentChange === null ? 'baseline 0' : `${formatSigned(change.percentChange)}%`;
  return `${formatSigned(change.absolute)} · ${percent}`;
}

function direction(absolute: number): { label: string; Icon: typeof ArrowUp } {
  if (absolute > 0) return { label: 'Higher', Icon: ArrowUp };
  if (absolute < 0) return { label: 'Lower', Icon: ArrowDown };
  return { label: 'Unchanged', Icon: Minus };
}

function ComparisonTrend({ model, labels }: { model: ComparisonModel; labels: { primary: string; secondary: string } }) {
  const resolvedTheme = useStore(useThemeStore, (state) => state.resolved);
  const { hostRef, ready, failed } = useEChart({
    enabled: model.trend.length > 0,
    version: `comparison:${labels.primary}:${labels.secondary}:${model.trend.length}:${model.maxCount}:${resolvedTheme}`,
    buildOption: (width, height) => buildComparisonChartOption(model, labels, width, height),
  });
  if (!model.trend.length) {
    return <p className="text-[13px] text-text-secondary">No dated activities in either cohort for this selection.</p>;
  }
  return (
    <figure className="chart-figure h-52 min-h-44" data-chart="comparison" aria-busy={!ready && !failed || undefined}>
      <div
        ref={hostRef}
        className="chart-canvas"
        role="img"
        aria-label={`Daily comparison trend, shared scale. ${labels.primary} and ${labels.secondary}. Exact values are listed below the chart summary.`}
      />
      {failed && <p role="alert" className="absolute inset-x-3 top-[30%] text-[13px] text-text-secondary">The comparison chart could not render. The metric tables remain available.</p>}
    </figure>
  );
}

function CompareTable({ title, rows, primaryLabel, secondaryLabel }: {
  title: string;
  rows: { key: string; label: string; primary: string; secondary: string; change: string }[];
  primaryLabel: string;
  secondaryLabel: string;
}) {
  if (!rows.length) return null;
  return (
    <section aria-labelledby={`compare-${title.replace(/\s+/g, '-').toLowerCase()}`} className="min-w-0">
      <h3 id={`compare-${title.replace(/\s+/g, '-').toLowerCase()}`} className="mb-1 text-[13px] font-semibold">{title}</h3>
      <div className="overflow-x-auto border-t border-divider">
        <table className="w-full border-collapse text-[13px]">
          <thead>
            <tr className="text-left text-label text-text-secondary">
              <th scope="col" className="py-1.5 pr-3 font-semibold">Field</th>
              <th scope="col" className="py-1.5 pr-3 text-right font-semibold">{primaryLabel}</th>
              <th scope="col" className="py-1.5 pr-3 text-right font-semibold">{secondaryLabel}</th>
              <th scope="col" className="py-1.5 text-right font-semibold">Change</th>
            </tr>
          </thead>
          <tbody>
            {rows.map((row) => (
              <tr key={row.key} className="border-t border-divider align-top">
                <th scope="row" className="py-1.5 pr-3 text-left font-medium">{row.label}</th>
                <td className="py-1.5 pr-3 text-right tabular-nums">{row.primary}</td>
                <td className="py-1.5 pr-3 text-right tabular-nums">{row.secondary}</td>
                <td className="py-1.5 text-right tabular-nums text-text-secondary">{row.change}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </section>
  );
}

export function ComparisonDialog({
  dataset, appliedFilter, comparison, status, error, returnFocus, onClose, onCompare,
}: {
  dataset: DatasetInfo;
  appliedFilter: Filter;
  comparison: ComparisonResponse | null;
  status: 'idle' | 'loading' | 'ready' | 'error';
  error: string | null;
  returnFocus: React.RefObject<HTMLButtonElement | null>;
  onClose: () => void;
  onCompare: (primary: Filter, secondary: Filter) => Promise<void>;
}) {
  const [mode, setMode] = useState<ComparisonMode>('periods');
  const [selection, setSelection] = useState<ComparisonSelection>(() => defaultSelection(dataset, appliedFilter));
  const [formError, setFormError] = useState<string | null>(null);
  const [submittedKey, setSubmittedKey] = useState<string | null>(null);
  const compareButton = useRef<HTMLButtonElement>(null);
  const filters = useMemo(() => buildComparisonFilters(mode, selection, appliedFilter), [mode, selection, appliedFilter]);
  const currentKey = JSON.stringify(filters);
  const model = useMemo(
    () => comparison ? buildComparison(comparison.primary, comparison.secondary) : null,
    [comparison],
  );
  const regions = useMemo(
    () => Object.entries(dataset.regionNames).sort(([, left], [, right]) => left.localeCompare(right)),
    [dataset.regionNames],
  );
  const labels = mode === 'periods'
    ? { primary: 'Cohort A periods', secondary: 'Cohort B periods' }
    : { primary: `Cohort A · ${cohortRegionLabel(selection.regions.primary, dataset)}`, secondary: `Cohort B · ${cohortRegionLabel(selection.regions.secondary, dataset)}` };
  const cohortLabel = (side: 'primary' | 'secondary') => {
    if (mode === 'periods') return cohortPeriodLabel(selection.periods[side]);
    return cohortRegionLabel(selection.regions[side], dataset);
  };
  const updateRange = (side: 'primary' | 'secondary', field: 'from' | 'through', value: string) => {
    setSelection((current) => ({
      ...current,
      periods: { ...current.periods, [side]: { ...current.periods[side], [field]: value } },
    }));
    setSubmittedKey(null);
  };
  const updateRegion = (side: 'primary' | 'secondary', value: string) => {
    setSelection((current) => ({ ...current, regions: { ...current.regions, [side]: value } }));
    setSubmittedKey(null);
  };
  const submit = async () => {
    if (mode === 'periods') {
      const validation = validatePeriodSelection(selection.periods.primary) ?? validatePeriodSelection(selection.periods.secondary);
      if (validation) { setFormError(validation); return; }
    }
    setFormError(null);
    setSubmittedKey(currentKey);
    await onCompare(filters.primary, filters.secondary);
  };
  const showResult = model && comparison && submittedKey === currentKey;
  const stale = model && submittedKey !== currentKey;

  return (
    <AppDialog
      title="Compare cohorts"
      description="Compare two periods or two regions using the same analytics rules. Global category and region filters apply unless a region cohort overrides the region."
      wide
      onClose={onClose}
      returnFocus={returnFocus}
      busy={status === 'loading'}
    >
      <div className="max-h-[78vh] overflow-y-auto">
        <div className="grid gap-3 p-4">
          <div role="group" aria-label="Comparison mode" className="flex gap-1">
            <Button variant={mode === 'periods' ? 'default' : 'outline'} aria-pressed={mode === 'periods'} onClick={() => { setMode('periods'); setSubmittedKey(null); }}>Periods</Button>
            <Button variant={mode === 'regions' ? 'default' : 'outline'} aria-pressed={mode === 'regions'} onClick={() => { setMode('regions'); setSubmittedKey(null); }}>Regions</Button>
          </div>
          {mode === 'periods' ? (
            <div className="grid gap-3 sm:grid-cols-2">
              {(['primary', 'secondary'] as const).map((side) => (
                <fieldset key={side} className="min-w-0 rounded-sm border border-divider p-3">
                  <legend className="px-1 text-[13px] font-semibold">{side === 'primary' ? 'Cohort A' : 'Cohort B'}</legend>
                  <div className="grid gap-2 sm:grid-cols-2">
                    <DateField
                      id={`compare-${side}-from`}
                      label={side === 'primary' ? 'Cohort A from' : 'Cohort B from'}
                      value={selection.periods[side].from}
                      onChange={(value) => updateRange(side, 'from', value)}
                    />
                    <DateField
                      id={`compare-${side}-through`}
                      label={side === 'primary' ? 'Cohort A through' : 'Cohort B through'}
                      value={selection.periods[side].through}
                      onChange={(value) => updateRange(side, 'through', value)}
                    />
                  </div>
                </fieldset>
              ))}
            </div>
          ) : (
            <div className="grid gap-3 sm:grid-cols-2">
              {(['primary', 'secondary'] as const).map((side) => (
                <div key={side} className="grid gap-1">
                  <label id={`compare-${side}-region-label`} className="text-xs leading-4 font-semibold text-text-secondary">
                    {side === 'primary' ? 'Cohort A region' : 'Cohort B region'}
                  </label>
                  <Select value={selection.regions[side]} onValueChange={(value) => updateRegion(side, value)}>
                    <SelectTrigger aria-labelledby={`compare-${side}-region-label`} className="w-full">
                      <SelectValue placeholder="Choose region" />
                    </SelectTrigger>
                    <SelectContent>
                      {regions.map(([code, name]) => <SelectItem key={code} value={code}>{name}</SelectItem>)}
                    </SelectContent>
                  </Select>
                </div>
              ))}
            </div>
          )}
          <div className="flex flex-wrap items-center justify-between gap-2 border-t border-divider pt-3">
            <p className="text-label text-text-secondary">
              Global categories: {appliedFilter.categories.length ? appliedFilter.categories.map(labelSlug).join(', ') : 'All categories'}
              {mode === 'periods' && appliedFilter.regionCodes.length ? ` · ${appliedFilter.regionCodes.map((code) => dataset.regionNames[code] ?? code).join(', ')}` : ''}
            </p>
            <Button ref={compareButton} onClick={() => { void submit(); }} disabled={status === 'loading'}>
              {status === 'loading' ? 'Comparing…' : 'Compare'}
            </Button>
          </div>
          {formError && <p role="alert" className="text-[13px] font-medium">{formError}</p>}
          {error && <p role="alert" className="text-[13px] font-medium">{error}</p>}
          {stale && <p role="status" className="text-[13px] text-text-secondary">Cohort selections changed. Select Compare to refresh the comparison.</p>}
          {status === 'ready' && showResult && model && (
            <div className="grid gap-4">
              <div className="grid gap-2 sm:grid-cols-2">
                {(['primary', 'secondary'] as const).map((side) => {
                  const snapshot = comparison[side];
                  return (
                    <section key={side} aria-label={side === 'primary' ? 'Cohort A summary' : 'Cohort B summary'} className="rounded-sm border border-divider bg-surface-subtle p-3">
                      <h3 className="text-[13px] font-semibold">{side === 'primary' ? 'Cohort A' : 'Cohort B'}</h3>
                      <p className="mt-0.5 text-label text-text-secondary">{cohortLabel(side)}</p>
                      <p className="mt-1 text-[13px] tabular-nums">
                        {formatCount(snapshot.summary.activityCount)} activities · {formatCount(snapshot.summary.activeAssetCount)} active assets
                      </p>
                      {snapshot.summary.activityCount === 0 && (
                        <p className="mt-1 text-label text-text-secondary">No activities in this cohort for the selected filters.</p>
                      )}
                    </section>
                  );
                })}
              </div>
              <div className="grid gap-2 sm:grid-cols-2" role="list" aria-label="Comparison totals">
                {model.metrics.map((metric) => {
                  const info = direction(metric.absolute);
                  const Icon = info.Icon;
                  return (
                    <article key={metric.id} role="listitem" className="rounded-sm border border-divider p-3">
                      <h3 className="text-label font-semibold text-text-secondary">{metric.label}</h3>
                      <div className="mt-1 flex items-baseline justify-between gap-3 text-[13px] tabular-nums">
                        <span>Cohort A: <strong>{formatCount(metric.primary)}</strong></span>
                        <span>Cohort B: <strong>{formatCount(metric.secondary)}</strong></span>
                      </div>
                      <p className="mt-1 flex items-center gap-1 text-label text-text-secondary">
                        <Icon size={14} aria-hidden /> {info.label} · {changeLabel({ absolute: metric.absolute, percentChange: metric.percentChange })}
                      </p>
                    </article>
                  );
                })}
              </div>
              <section aria-labelledby="comparison-trend-title" className="min-w-0">
                <h3 id="comparison-trend-title" className="mb-1 text-[13px] font-semibold">Daily activity comparison</h3>
                <ComparisonTrend model={model} labels={labels} />
              </section>
              <CompareTable
                title="Category comparison"
                rows={model.categories.map((row) => ({
                  key: row.key, label: row.label,
                  primary: formatCount(row.primary), secondary: formatCount(row.secondary),
                  change: changeLabel(row),
                }))}
                primaryLabel="Cohort A"
                secondaryLabel="Cohort B"
              />
              <CompareTable
                title="Value totals by unit"
                rows={model.valueTotals.map((row) => ({
                  key: row.unit, label: row.unit,
                  primary: row.primary === null ? 'No data' : formatCount(row.primary),
                  secondary: row.secondary === null ? 'No data' : formatCount(row.secondary),
                  change: row.absolute === null ? 'Not comparable' : changeLabel({ absolute: row.absolute, percentChange: row.percentChange }),
                }))}
                primaryLabel="Cohort A"
                secondaryLabel="Cohort B"
              />
            </div>
          )}
        </div>
      </div>
    </AppDialog>
  );
}
