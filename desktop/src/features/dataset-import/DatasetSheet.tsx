import { RotateCcw, X } from 'lucide-react';
import { useRef, type RefObject } from 'react';
import type { DatasetInfo } from '@/entities/contracts';
import { Button } from '@/shared/components/ui/button';
import {
  Sheet, SheetContent, SheetDescription, SheetHeader, SheetTitle,
} from '@/shared/components/ui/sheet';
import { IconButton } from '@/shared/components/layout/IconButton';
import { DatasetCounts } from './DatasetCounts';

export function DatasetSheet({ dataset, open, busy, returnFocus, onClose, onRestore }: {
  dataset: DatasetInfo;
  open: boolean;
  busy: boolean;
  returnFocus?: RefObject<HTMLButtonElement | null>;
  onClose: () => void;
  onRestore: () => void;
}) {
  const canRestore = dataset.datasetRevision > 1 && dataset.summary.metadata.datasetId !== 'demo';
  const titleRef = useRef<HTMLHeadingElement>(null);
  return (
    <Sheet open={open} onOpenChange={(next) => { if (!next && !busy) onClose(); }}>
      <SheetContent
        side="right"
        showCloseButton={false}
        aria-describedby="dataset-sheet-description"
        onOpenAutoFocus={(event) => { event.preventDefault(); titleRef.current?.focus(); }}
        onCloseAutoFocus={(event) => {
          event.preventDefault();
          returnFocus?.current?.focus({ preventScroll: true });
        }}
      >
        <SheetHeader>
          <div className="flex items-start justify-between gap-3">
            <div className="min-w-0">
              <SheetTitle ref={titleRef} tabIndex={-1} className="focus:outline-none">Dataset details</SheetTitle>
              <SheetDescription id="dataset-sheet-description">
                {dataset.summary.metadata.synthetic ? 'Synthetic dataset' : 'Local dataset'} · Asia/Jakarta (WIB)
              </SheetDescription>
            </div>
            <IconButton
              label="Close dataset details"
              icon={<X size={16} aria-hidden />}
              onClick={onClose}
              disabled={busy}
            />
          </div>
        </SheetHeader>
        <div className="grid min-h-0 flex-1 content-start gap-4 overflow-auto p-4">
          <div>
            <h3 className="text-[15px] leading-5 font-semibold break-words">{dataset.summary.metadata.label}</h3>
            <p className="mt-1 text-[13px] leading-5 text-text-secondary">{dataset.summary.metadata.provenance}</p>
          </div>
          <DatasetCounts summary={dataset.summary} />
          <dl className="grid gap-2 text-[13px]">
            <div className="flex justify-between gap-3 border-b border-divider pb-2">
              <dt className="text-text-secondary">Schema version</dt>
              <dd className="font-medium tabular-nums">v{dataset.summary.metadata.schemaVersion}</dd>
            </div>
            <div className="flex justify-between gap-3 border-b border-divider pb-2">
              <dt className="text-text-secondary">Dataset version</dt>
              <dd className="font-medium tabular-nums">{dataset.summary.metadata.datasetVersion}</dd>
            </div>
            <div className="flex justify-between gap-3 border-b border-divider pb-2">
              <dt className="text-text-secondary">Session revision</dt>
              <dd className="font-medium tabular-nums">{dataset.datasetRevision}</dd>
            </div>
            <div className="flex justify-between gap-3">
              <dt className="text-text-secondary">Coverage</dt>
              <dd className="text-right font-medium tabular-nums">
                {dataset.summary.firstDate && dataset.summary.lastDate
                  ? `${dataset.summary.firstDate} to ${dataset.summary.lastDate}`
                  : 'No dated activities'}
              </dd>
            </div>
          </dl>
        </div>
        {canRestore && (
          <div className="flex justify-end border-t border-divider p-3">
            <Button variant="outline" onClick={onRestore} disabled={busy}>
              <RotateCcw size={14} aria-hidden /> Restore bundled demo
            </Button>
          </div>
        )}
      </SheetContent>
    </Sheet>
  );
}
