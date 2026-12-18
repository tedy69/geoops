import type { DatasetInfo, Filter } from '@/entities/contracts';
import { fullDay, shiftCalendarDay } from '@/shared/lib/format';

export type ScopeFields = { from: string; through: string; category: string; region: string };

export function initialFields(dataset: DatasetInfo): ScopeFields {
  return { from: dataset.summary.firstDate ?? '', through: dataset.summary.lastDate ?? '', category: '', region: '' };
}

export function formFilter(fields: ScopeFields): Filter {
  return {
    startInclusive: fields.from || null,
    endExclusive: fields.through ? shiftCalendarDay(fields.through, 1) : null,
    categories: fields.category ? [fields.category] : [],
    regionCodes: fields.region ? [fields.region] : [],
  };
}

export function scopeDates(filter: Filter, dataset: DatasetInfo) {
  const start = filter.startInclusive ?? dataset.summary.firstDate;
  const end = filter.endExclusive ? shiftCalendarDay(filter.endExclusive, -1) : dataset.summary.lastDate;
  return start && end ? `${fullDay(start)} to ${fullDay(end)}` : 'All dates';
}

function appliedFields(filter: Filter, dataset: DatasetInfo): ScopeFields {
  return {
    from: filter.startInclusive ?? dataset.summary.firstDate ?? '',
    through: filter.endExclusive ? shiftCalendarDay(filter.endExclusive, -1) : dataset.summary.lastDate ?? '',
    category: filter.categories[0] ?? '',
    region: filter.regionCodes[0] ?? '',
  };
}

function normalizedDraftFields(fields: ScopeFields, dataset: DatasetInfo): ScopeFields {
  return {
    from: fields.from || dataset.summary.firstDate || '',
    through: fields.through || dataset.summary.lastDate || '',
    category: fields.category,
    region: fields.region,
  };
}

export function hasUnappliedChanges(fields: ScopeFields, applied: Filter, dataset: DatasetInfo): boolean {
  const draft = normalizedDraftFields(fields, dataset);
  const committed = appliedFields(applied, dataset);
  return draft.from !== committed.from
    || draft.through !== committed.through
    || draft.category !== committed.category
    || draft.region !== committed.region;
}
