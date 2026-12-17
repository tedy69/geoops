import type { DatasetInfo, Filter } from '../../services/desktop';
import { Button } from '../../shared/ui';
import { fullDay, labelSlug, shiftCalendarDay } from '../../shared/format';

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

export function ScopeBar({ dataset, fields, setFields, apply, clear, disabled, error }: {
  dataset: DatasetInfo; fields: ScopeFields; setFields: (fields: ScopeFields) => void;
  apply: () => void; clear: () => void; disabled: boolean; error: string | null;
}) {
  const update = (field: keyof ScopeFields, value: string) => setFields({ ...fields, [field]: value });
  const countries = Object.entries(dataset.regionNames).sort((left, right) => left[1].localeCompare(right[1], 'en'));
  return (
    <form className="scope-form" aria-label="Workspace filters" onSubmit={(event) => { event.preventDefault(); apply(); }}>
      <fieldset className="scope-fields" disabled={disabled}>
        <label><span>From</span><input type="date" aria-label="From date" value={fields.from} onChange={(event) => update('from', event.target.value)} /></label>
        <label><span>Through</span><input type="date" aria-label="Through date" value={fields.through} onChange={(event) => update('through', event.target.value)} /></label>
        <label className="scope-select"><span>Category</span><select value={fields.category} onChange={(event) => update('category', event.target.value)}>
          <option value="">All categories</option>
          {dataset.categories.map((category) => <option key={category} value={category}>{labelSlug(category)}</option>)}
        </select></label>
        <label className="scope-select"><span>Region</span><select value={fields.region} onChange={(event) => update('region', event.target.value)}>
          <option value="">All regions</option>
          {countries.map(([code, name]) => <option key={code} value={code}>{name}</option>)}
        </select></label>
        <div className="scope-actions">
          <Button type="submit" variant="primary">Apply filters</Button>
          <Button variant="ghost" onClick={clear}>Clear filters</Button>
        </div>
      </fieldset>
      {error && <p className="scope-error" role="alert">{error}</p>}
    </form>
  );
}
