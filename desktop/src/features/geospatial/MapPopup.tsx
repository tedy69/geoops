import { X } from 'lucide-react';
import type { RecordDetail } from '@/entities/contracts';
import { statusIcons } from '@/features/data-table/status';
import { IconButton } from '@/shared/components/layout/IconButton';
import { formatCount, labelSlug, timestamp } from '@/shared/lib/format';
import type { MapPopupPosition } from './mapScene';

export function MapPopup({ activityId, position, detail, detailStatus, detailError, onClose }: {
  activityId: string;
  position: MapPopupPosition;
  detail: Extract<RecordDetail, { type: 'activity' }> | null;
  detailStatus: 'idle' | 'loading' | 'ready' | 'error';
  detailError: string | null;
  onClose: () => void;
}) {
  return (
    <aside
      className="map-popup"
      data-placement={position.placement}
      style={{ left: position.left, top: position.top }}
      aria-label="Activity map details"
    >
      <header className="flex items-start justify-between gap-2 border-b border-divider pb-1.5">
        <h3 className="min-w-0 text-[13px] leading-5 break-words">
          <span className="font-medium text-text-secondary">Activity </span>
          <strong className="font-semibold">{activityId}</strong>
        </h3>
        <IconButton
          size="icon-xs"
          label="Close map popup"
          icon={<X size={14} aria-hidden />}
          onClick={onClose}
        />
      </header>
      <div className="pt-1.5 text-[12px] leading-4">
        {detailStatus === 'loading' && <p role="status" className="text-text-secondary">Loading details…</p>}
        {detailStatus === 'error' && <p role="alert" className="text-text-secondary">{detailError}</p>}
        {detail && (
          <dl className="grid gap-0.5">
            <div className="flex justify-between gap-3"><dt className="text-text-secondary">Time</dt><dd className="text-right font-medium">{timestamp(detail.activity.timestamp)}</dd></div>
            <div className="flex justify-between gap-3"><dt className="text-text-secondary">Asset</dt><dd className="truncate text-right font-medium" title={detail.asset.name}>{detail.asset.name}</dd></div>
            <div className="flex justify-between gap-3"><dt className="text-text-secondary">Category</dt><dd className="text-right font-medium">{labelSlug(detail.activity.category)}</dd></div>
            <div className="flex justify-between gap-3"><dt className="text-text-secondary">Status</dt><dd className="flex items-center justify-end gap-1 text-right font-medium">
              {(() => { const StatusIcon = statusIcons[detail.activity.status]; return <StatusIcon size={13} aria-hidden />; })()}
              {labelSlug(detail.activity.status)}
            </dd></div>
            <div className="flex justify-between gap-3"><dt className="text-text-secondary">Value</dt><dd className="text-right font-medium tabular-nums">{formatCount(detail.activity.value)} {detail.activity.unit}</dd></div>
          </dl>
        )}
      </div>
    </aside>
  );
}
