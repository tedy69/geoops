import type { RefObject } from 'react';
import type { Preview } from '@/entities/contracts';
import { AppDialog } from '@/shared/components/layout/AppDialog';
import { Button } from '@/shared/components/ui/button';
import { DatasetCounts } from './DatasetCounts';

export function ImportPreviewDialog({ preview, busy, error, returnFocus, onDiscard, onApply }: {
  preview: Preview;
  busy: boolean;
  error: string | null;
  returnFocus: RefObject<HTMLElement | null> | (() => HTMLElement | null);
  onDiscard: () => void;
  onApply: () => void;
}) {
  return (
    <AppDialog title="Import preview" onClose={onDiscard} returnFocus={returnFocus} busy={busy}>
      <div className="grid gap-3 break-words p-4">
        <div>
          <h3 className="text-[15px] leading-5 font-semibold break-words">{preview.summary.metadata.label}</h3>
          <p className="mt-1 text-[13px] text-text-secondary">
            {preview.summary.metadata.synthetic ? 'Synthetic dataset' : 'Local dataset'} · Asia/Jakarta (WIB)
          </p>
          <p className="mt-2 text-[13px] leading-5 text-text-secondary">{preview.summary.metadata.provenance}</p>
        </div>
        <DatasetCounts summary={preview.summary} />
        <p className="text-[13px] text-text-secondary">Apply to replace the active dataset for this session.</p>
        {error && <p role="alert" className="text-[13px] font-medium text-text-primary">{error}</p>}
      </div>
      <div className="flex justify-end gap-2 border-t border-divider px-4 py-3">
        <Button variant="outline" onClick={onDiscard} disabled={busy}>Discard</Button>
        <Button onClick={onApply} disabled={busy}>Apply import</Button>
      </div>
    </AppDialog>
  );
}
