import { ArrowLeftRight, Play, RotateCcw } from 'lucide-react';
import type { RefObject } from 'react';
import type { DatasetInfo } from '@/entities/contracts';
import { labelSlug } from '@/shared/lib/format';
import { Button } from '@/shared/components/ui/button';
import {
  Select, SelectContent, SelectItem, SelectTrigger, SelectValue,
} from '@/shared/components/ui/select';
import { DateField } from './DateField';
import { RegionCombobox } from './RegionCombobox';
import type { ScopeFields } from './scope';

type ScopeBarProps = {
  dataset: DatasetInfo;
  fields: ScopeFields;
  setFields: (fields: ScopeFields) => void;
  apply: () => void;
  clear: () => void;
  disabled: boolean;
  error: string | null;
  pending: boolean;
  status: string | null;
  onOpenComparison: () => void;
  timelineOpen: boolean;
  onToggleTimeline: () => void;
  timelineButtonRef: RefObject<HTMLButtonElement | null>;
  compareButtonRef?: RefObject<HTMLButtonElement | null>;
};

export function ScopeBar({ dataset, fields, setFields, apply, clear, disabled, error, pending, status, onOpenComparison, timelineOpen, onToggleTimeline, timelineButtonRef, compareButtonRef }: ScopeBarProps) {
  const update = (field: keyof ScopeFields, value: string) => setFields({ ...fields, [field]: value });
  return (
    <form
      className="mb-3 shrink-0"
      aria-label="Workspace filters"
      onSubmit={(event) => { event.preventDefault(); apply(); }}
    >
      <fieldset className="scope-fields" disabled={disabled}>
        <DateField id="scope-from" label="From" value={fields.from} disabled={disabled} onChange={(value) => update('from', value)} />
        <DateField id="scope-through" label="Through" value={fields.through} disabled={disabled} onChange={(value) => update('through', value)} />
        <div className="grid min-w-0 gap-1">
          <label id="scope-category-label" className="text-xs leading-4 font-semibold text-text-secondary">Category</label>
          <Select
            value={fields.category || 'all'}
            disabled={disabled}
            onValueChange={(value) => update('category', value === 'all' ? '' : value)}
          >
            <SelectTrigger id="scope-category" aria-labelledby="scope-category-label" className="w-full">
              <SelectValue placeholder="All categories" />
            </SelectTrigger>
            <SelectContent>
              <SelectItem value="all">All categories</SelectItem>
              {dataset.categories.map((category) => (
                <SelectItem key={category} value={category}>{labelSlug(category)}</SelectItem>
              ))}
            </SelectContent>
          </Select>
        </div>
        <RegionCombobox
          id="scope-region"
          label="Region"
          regionNames={dataset.regionNames}
          value={fields.region}
          disabled={disabled}
          onChange={(value) => update('region', value)}
        />
        <div className="scope-actions flex flex-wrap items-center gap-1">
          <Button ref={timelineButtonRef} type="button" variant={timelineOpen ? 'default' : 'outline'} disabled={disabled} aria-pressed={timelineOpen} onClick={onToggleTimeline}>
            <Play size={14} aria-hidden /> Timeline
          </Button>
          <Button ref={compareButtonRef} type="button" variant="outline" disabled={disabled} onClick={onOpenComparison}>
            <ArrowLeftRight size={14} aria-hidden /> Compare
          </Button>
          <Button type="submit">Apply filters</Button>
          <Button variant="ghost" onClick={clear}>
            <RotateCcw size={14} aria-hidden /> Clear filters
          </Button>
        </div>
      </fieldset>
      {(pending || status) && (
        <p className="mt-1 flex flex-wrap items-center gap-x-2 text-label" role="status">
          {pending && <span className="font-medium text-text-primary">Unapplied changes</span>}
          {status && <span className="text-text-secondary">{status}</span>}
        </p>
      )}
      {error && <p className="mt-2 text-[13px] font-medium text-text-primary" role="alert">{error}</p>}
    </form>
  );
}
