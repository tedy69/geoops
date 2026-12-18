import { useMemo } from 'react';
import {
  Combobox, ComboboxContent, ComboboxEmpty, ComboboxInput, ComboboxItem, ComboboxList,
} from '@/shared/components/ui/combobox';

type RegionOption = { value: string; label: string };

type RegionComboboxProps = {
  id: string;
  label: string;
  regionNames: Record<string, string>;
  value: string;
  disabled?: boolean;
  onChange: (value: string) => void;
};

export function RegionCombobox({ id, label, regionNames, value, disabled = false, onChange }: RegionComboboxProps) {
  const options = useMemo<RegionOption[]>(() => [
    { value: '', label: 'All regions' },
    ...Object.entries(regionNames)
      .sort((left, right) => left[1].localeCompare(right[1], 'en'))
      .map(([code, name]) => ({ value: code, label: name })),
  ], [regionNames]);
  const selected = options.find((option) => option.value === value) ?? options[0];

  return (
    <div className="grid min-w-0 gap-1">
      <label htmlFor={id} className="text-xs leading-4 font-semibold text-text-secondary">{label}</label>
      <Combobox<RegionOption>
        items={options}
        value={selected}
        disabled={disabled}
        onValueChange={(option) => onChange(option?.value ?? '')}
        isItemEqualToValue={(item, current) => item.value === current.value}
        itemToStringLabel={(item) => item.label}
        itemToStringValue={(item) => item.value}
      >
        <ComboboxInput
          id={id}
          aria-label={label}
          placeholder="All regions"
          disabled={disabled}
          triggerLabel={`Toggle ${label.toLowerCase()} options`}
          onFocus={(event) => event.currentTarget.select()}
          className="h-8 w-full rounded-sm border-border-control bg-surface-panel shadow-none hover:bg-surface-hover"
        />
        <ComboboxContent className="rounded-sm border border-border-control bg-surface-panel p-0 shadow-md">
          <ComboboxEmpty>No regions found.</ComboboxEmpty>
          <ComboboxList className="max-h-64 p-1">
            {(option: RegionOption) => (
              <ComboboxItem
                key={option.value || 'all'}
                value={option}
                className="cursor-pointer rounded-sm px-2 py-1.5 text-[13px] text-text-primary data-highlighted:bg-surface-hover data-highlighted:text-text-primary"
              >
                {option.label}
              </ComboboxItem>
            )}
          </ComboboxList>
        </ComboboxContent>
      </Combobox>
    </div>
  );
}
