import { CalendarDays } from 'lucide-react';
import { useEffect, useRef, useState } from 'react';
import { Calendar } from '@/shared/components/ui/calendar';
import { Input } from '@/shared/components/ui/input';
import { Popover, PopoverContent, PopoverTrigger } from '@/shared/components/ui/popover';
import { Button } from '@/shared/components/ui/button';
import { calendarDate, toCalendarValue } from '@/shared/lib/format';

type DateFieldProps = {
  id: string;
  label: string;
  value: string;
  disabled?: boolean;
  onChange: (value: string) => void;
};

export function DateField({ id, label, value, disabled = false, onChange }: DateFieldProps) {
  const [open, setOpen] = useState(false);
  const controlRef = useRef<HTMLDivElement>(null);
  const selected = value ? calendarDate(value) : undefined;

  useEffect(() => {
    if (!open) return;
    const dismissOutside = (event: PointerEvent) => {
      const target = event.target as Element | null;
      if (controlRef.current?.contains(target) || target?.closest('[data-slot="popover-content"]')) return;
      setOpen(false);
    };
    document.addEventListener('pointerdown', dismissOutside, true);
    return () => document.removeEventListener('pointerdown', dismissOutside, true);
  }, [open]);

  return (
    <div className="grid min-w-0 gap-1">
      <label htmlFor={id} className="text-xs leading-4 font-semibold text-text-secondary">{label}</label>
      <div ref={controlRef} className="relative min-w-0">
        <Input
          id={id}
          type="date"
          aria-label={`${label} date`}
          value={value}
          disabled={disabled}
          onChange={(event) => onChange(event.target.value)}
          className="date-input pr-8 tabular-nums"
        />
        <Popover open={open} onOpenChange={setOpen}>
          <PopoverTrigger asChild>
            <Button
              variant="ghost"
              size="icon-xs"
              className="absolute top-1/2 right-0.5 -translate-y-1/2 text-text-secondary"
              aria-label={`Open ${label.toLowerCase()} calendar`}
              title={`Open ${label.toLowerCase()} calendar`}
              disabled={disabled}
            >
              <CalendarDays size={14} aria-hidden />
            </Button>
          </PopoverTrigger>
          <PopoverContent align="start" className="w-auto rounded-sm border-border-control bg-surface-panel p-0 shadow-none">
            <Calendar
              mode="single"
              selected={selected}
              defaultMonth={selected}
              disabled={disabled}
              onSelect={(date) => {
                if (!date) return;
                onChange(toCalendarValue(date));
                setOpen(false);
              }}
            />
          </PopoverContent>
        </Popover>
      </div>
    </div>
  );
}
