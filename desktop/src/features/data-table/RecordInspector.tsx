import { X } from 'lucide-react';
import { useLayoutEffect, useRef } from 'react';
import { useStore } from 'zustand';
import type { RecordDetail, Selection } from '@/entities/contracts';
import { formatCount, labelSlug, timestamp } from '@/shared/lib/format';
import { Button } from '@/shared/components/ui/button';
import { Skeleton } from '@/shared/components/ui/skeleton';
import { IconButton } from '@/shared/components/layout/IconButton';
import type { createWorkbenchStore } from '@/stores/workbench';
import { statusIcons } from './status';

type Store = ReturnType<typeof createWorkbenchStore>;

export function RecordInspector({ store, selection, originalRecord }: {
  store: Store;
  selection: Selection;
  originalRecord: string | null;
}) {
  const detail = useStore(store, (state) => state.detail);
  const detailStatus = useStore(store, (state) => state.detailStatus);
  const detailError = useStore(store, (state) => state.detailError);
  const dataset = useStore(store, (state) => state.dataset);
  const closeRef = useRef<HTMLButtonElement>(null);
  useLayoutEffect(() => { closeRef.current?.focus({ preventScroll: true }); }, [selection.id]);
  const close = () => store.getState().closeSelection();

  return (
    <aside
      className="inspector"
      aria-label={labelSlug(selection.type) + ' details'}
      onKeyDown={(event) => {
        if (event.key === 'Escape') {
          event.stopPropagation();
          close();
        }
      }}
    >
      <header className="flex items-start justify-between gap-2 border-b border-divider bg-surface-subtle px-3 py-2.5">
        <div className="min-w-0">
          <p className="text-label font-medium text-text-secondary">{labelSlug(selection.type)} details</p>
          <h3 className="text-[15px] leading-5 font-semibold break-words">{selection.id}</h3>
        </div>
        <IconButton
          ref={closeRef}
          label="Close record inspector"
          icon={<X size={16} aria-hidden />}
          onClick={close}
        />
      </header>
      <div className="min-h-0 flex-1 overflow-auto p-3">
        {detailStatus === 'loading' && (
          <div className="grid gap-2" role="status">
            <span className="sr-only">Loading details…</span>
            {Array.from({ length: 6 }, (_, index) => <Skeleton key={index} className="h-8 w-full" aria-hidden />)}
          </div>
        )}
        {detailStatus === 'error' && (
          <div role="alert" className="grid gap-2 text-[13px] text-text-secondary">
            <span>{detailError}</span>
            <Button size="sm" onClick={() => { void store.getState().select(selection); }}>Retry details</Button>
          </div>
        )}
        {detail && <DetailFields detail={detail} names={dataset?.regionNames ?? {}} />}
        <div className="mt-3 flex flex-wrap gap-1.5">
          {detail?.type === 'activity' && (
            <Button size="sm" variant="outline" onClick={() => { void store.getState().select({ type: 'asset', id: detail.asset.id }); }}>
              View asset
            </Button>
          )}
          {detail?.type === 'asset' && originalRecord && (
            <Button size="sm" variant="outline" onClick={() => { void store.getState().select({ type: 'activity', id: originalRecord }); }}>
              Back to record
            </Button>
          )}
        </div>
      </div>
    </aside>
  );
}

function DetailFields({ detail, names }: { detail: RecordDetail; names: Record<string, string> }) {
  const location = detail.type === 'activity' ? detail.activity : detail.type === 'asset' ? detail.asset : detail.facility;
  const fields: [string, string][] = [];
  if (detail.type === 'activity') {
    const record = detail.activity;
    const StatusIcon = statusIcons[record.status];
    fields.push(
      ['Time', timestamp(record.timestamp)],
      ['Category', labelSlug(record.category)],
      ['Status', labelSlug(record.status)],
      ['Value', `${formatCount(record.value)} ${record.unit}`],
    );
    fields.push(['Asset', detail.asset.name]);
    fields.push(['Facility', detail.facility.name], ['Region', names[location.regionCode] ?? location.regionCode],
      ['Coordinates', `${location.coordinates.latitude.toFixed(5)}, ${location.coordinates.longitude.toFixed(5)}`]);
    return (
      <dl className="grid gap-0 text-[13px]">
        {fields.map(([key, value]) => (
          <div key={key} className="border-b border-divider py-2">
            <dt className="text-label font-medium text-text-secondary">{key}</dt>
            <dd className="mt-0.5 font-medium break-words">
              {key === 'Status' ? (
                <span className="flex items-center gap-1.5"><StatusIcon size={14} aria-hidden />{value}</span>
              ) : value}
            </dd>
          </div>
        ))}
      </dl>
    );
  }
  if (detail.type === 'asset') {
    fields.push(['Asset', detail.asset.name], ['Facility', detail.facility.name]);
  } else {
    fields.push(['Facility', detail.facility.name]);
  }
  fields.push(
    ['Region', names[location.regionCode] ?? location.regionCode],
    ['Coordinates', `${location.coordinates.latitude.toFixed(5)}, ${location.coordinates.longitude.toFixed(5)}`],
  );
  return (
    <dl className="grid gap-0 text-[13px]">
      {fields.map(([key, value]) => (
        <div key={key} className="border-b border-divider py-2">
          <dt className="text-label font-medium text-text-secondary">{key}</dt>
          <dd className="mt-0.5 font-medium break-words">{value}</dd>
        </div>
      ))}
    </dl>
  );
}
