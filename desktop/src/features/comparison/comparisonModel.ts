import type { ComparisonSide, DatasetInfo, Filter } from '@/entities/contracts';
import { fullDay, labelSlug, shiftCalendarDay } from '@/shared/lib/format';

export type ComparisonMode = 'periods' | 'regions';
export type DateRangeSelection = { from: string; through: string };
export type ComparisonSelection = {
  periods: { primary: DateRangeSelection; secondary: DateRangeSelection };
  regions: { primary: string; secondary: string };
};

export type ComparisonChange = { absolute: number; percentChange: number | null };

export type ComparisonMetricRow = {
  id: 'activities' | 'activeAssets' | 'regions' | 'relationships';
  label: string;
  primary: number;
  secondary: number;
  absolute: number;
  percentChange: number | null;
};

export type ComparisonTrendRow = {
  date: string;
  primary: number | null;
  secondary: number | null;
};

export type ComparisonCategoryRow = {
  key: string;
  label: string;
  primary: number;
  secondary: number;
  absolute: number;
  percentChange: number | null;
};

export type ComparisonUnitRow = {
  unit: string;
  primary: number | null;
  secondary: number | null;
  absolute: number | null;
  percentChange: number | null;
};

export type ComparisonModel = {
  metrics: ComparisonMetricRow[];
  trend: ComparisonTrendRow[];
  categories: ComparisonCategoryRow[];
  valueTotals: ComparisonUnitRow[];
  maxCount: number;
};

export function computeChange(primary: number, secondary: number): ComparisonChange {
  const absolute = primary - secondary;
  return { absolute, percentChange: secondary === 0 ? null : (absolute / secondary) * 100 };
}

function rangeOf(trend: ComparisonSide['trend']): [string, string] | null {
  if (!trend.length) return null;
  return [trend[0].date, trend[trend.length - 1].date];
}

function valueOn(date: string, range: [string, string] | null, counts: Map<string, number>): number | null {
  if (!range || date < range[0] || date > range[1]) return null;
  return counts.get(date) ?? 0;
}

export function buildComparison(primary: ComparisonSide, secondary: ComparisonSide): ComparisonModel {
  const metrics: ComparisonMetricRow[] = [
    ['activities', 'Activities', primary.summary.activityCount, secondary.summary.activityCount],
    ['activeAssets', 'Active assets', primary.summary.activeAssetCount, secondary.summary.activeAssetCount],
    ['regions', 'Covered regions', primary.summary.regionCount, secondary.summary.regionCount],
    ['relationships', 'Relationships', primary.summary.relationshipCount, secondary.summary.relationshipCount],
  ].map(([id, label, first, second]) => {
    const change = computeChange(first as number, second as number);
    return { id: id as ComparisonMetricRow['id'], label: label as string, primary: first as number, secondary: second as number, ...change };
  });

  const primaryTrend = new Map(primary.trend.map(({ date, count }) => [date, count]));
  const secondaryTrend = new Map(secondary.trend.map(({ date, count }) => [date, count]));
  const primaryRange = rangeOf(primary.trend);
  const secondaryRange = rangeOf(secondary.trend);
  const dates = [...new Set([...primaryTrend.keys(), ...secondaryTrend.keys()])].sort();
  const trend: ComparisonTrendRow[] = dates.map((date) => ({
    date,
    primary: valueOn(date, primaryRange, primaryTrend),
    secondary: valueOn(date, secondaryRange, secondaryTrend),
  }));

  const primaryCategories = new Map(primary.categories.map(({ key, count }) => [key, count]));
  const secondaryCategories = new Map(secondary.categories.map(({ key, count }) => [key, count]));
  const categoryKeys = [...new Set([...primaryCategories.keys(), ...secondaryCategories.keys()])].sort();
  const categories: ComparisonCategoryRow[] = categoryKeys.map((key) => {
    const first = primaryCategories.get(key) ?? 0;
    const second = secondaryCategories.get(key) ?? 0;
    return { key, label: labelSlug(key), primary: first, secondary: second, ...computeChange(first, second) };
  });

  const primaryUnits = new Map((primary.valueTotals ?? []).map(({ unit, total }) => [unit, total]));
  const secondaryUnits = new Map((secondary.valueTotals ?? []).map(({ unit, total }) => [unit, total]));
  const units = [...new Set([...primaryUnits.keys(), ...secondaryUnits.keys()])].sort();
  const valueTotals: ComparisonUnitRow[] = units.map((unit) => {
    const first = primaryUnits.get(unit) ?? null;
    const second = secondaryUnits.get(unit) ?? null;
    if (first === null || second === null) {
      return { unit, primary: first, secondary: second, absolute: null, percentChange: null };
    }
    return { unit, primary: first, secondary: second, ...computeChange(first, second) };
  });

  const maxCount = Math.max(0, ...trend.flatMap((row) => [row.primary ?? 0, row.secondary ?? 0]));
  return { metrics, trend, categories, valueTotals, maxCount };
}

function dayCount(from: string, through: string) {
  const start = Date.parse(`${from}T00:00:00Z`);
  const end = Date.parse(`${through}T00:00:00Z`);
  return Math.round((end - start) / 86_400_000) + 1;
}

export function defaultSelection(dataset: DatasetInfo, applied: Filter): ComparisonSelection {
  const first = dataset.summary.firstDate ?? '';
  const last = dataset.summary.lastDate ?? '';
  let primary: DateRangeSelection;
  let secondary: DateRangeSelection;
  const appliedCustom = applied.startInclusive !== null || applied.endExclusive !== null;
  if (first && last && !appliedCustom) {
    const total = Math.max(1, dayCount(first, last));
    const later = Math.max(1, Math.ceil(total / 2));
    primary = { from: shiftCalendarDay(last, -(later - 1)), through: last };
    const earlierEnd = shiftCalendarDay(primary.from, -1);
    secondary = { from: first, through: earlierEnd >= first ? earlierEnd : primary.through };
  } else {
    primary = {
      from: applied.startInclusive ?? first,
      through: applied.endExclusive ? shiftCalendarDay(applied.endExclusive, -1) : last,
    };
    const span = primary.from && primary.through ? Math.max(1, dayCount(primary.from, primary.through)) : 1;
    const earlierThrough = primary.from ? shiftCalendarDay(primary.from, -1) : '';
    secondary = {
      from: earlierThrough ? shiftCalendarDay(earlierThrough, -(span - 1)) : '',
      through: earlierThrough,
    };
  }
  const names = Object.keys(dataset.regionNames).sort((left, right) => {
    const byName = dataset.regionNames[left].localeCompare(dataset.regionNames[right]);
    return byName || left.localeCompare(right);
  });
  const primaryRegion = applied.regionCodes[0] ?? names[0] ?? '';
  const secondaryRegion = names.find((code) => code !== primaryRegion) ?? primaryRegion;
  return {
    periods: { primary, secondary },
    regions: { primary: primaryRegion, secondary: secondaryRegion },
  };
}

export function filterForRange(range: DateRangeSelection, base: Filter): Filter {
  return {
    startInclusive: range.from || null,
    endExclusive: range.through ? shiftCalendarDay(range.through, 1) : null,
    categories: base.categories,
    regionCodes: base.regionCodes,
  };
}

export function buildComparisonFilters(mode: ComparisonMode, selection: ComparisonSelection, applied: Filter): { primary: Filter; secondary: Filter } {
  if (mode === 'periods') {
    return {
      primary: filterForRange(selection.periods.primary, applied),
      secondary: filterForRange(selection.periods.secondary, applied),
    };
  }
  return {
    primary: { ...applied, regionCodes: selection.regions.primary ? [selection.regions.primary] : [] },
    secondary: { ...applied, regionCodes: selection.regions.secondary ? [selection.regions.secondary] : [] },
  };
}

export function validatePeriodSelection(range: DateRangeSelection): string | null {
  if (!range.from || !range.through) return 'Choose a from and through date for both cohorts.';
  if (range.from > range.through) return 'Each through date must be on or after its from date.';
  return null;
}

export function cohortPeriodLabel(range: DateRangeSelection): string {
  if (!range.from || !range.through) return 'No date range';
  return `${fullDay(range.from)} to ${fullDay(range.through)}`;
}

export function cohortRegionLabel(code: string, dataset: DatasetInfo): string {
  return code ? dataset.regionNames[code] ?? code : 'All regions';
}
