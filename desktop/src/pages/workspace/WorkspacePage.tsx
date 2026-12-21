import { AlertCircle } from 'lucide-react';
import { useEffect, useRef, useState } from 'react';
import { useStore } from 'zustand';
import { workbenchStore } from '@/stores/workbench';
import { AppHeader } from '@/shared/components/layout/AppHeader';
import { NoticeBar } from '@/shared/components/layout/NoticeBar';
import { useNoticeToaster } from '@/shared/hooks/useNoticeToaster';
import { Button } from '@/shared/components/ui/button';
import { Empty, EmptyContent, EmptyDescription, EmptyHeader, EmptyMedia, EmptyTitle } from '@/shared/components/ui/empty';
import { Skeleton } from '@/shared/components/ui/skeleton';
import { KpiStrip } from '@/features/dashboard/KpiStrip';
import { DatasetSheet } from '@/features/dataset-import/DatasetSheet';
import { ImportPreviewDialog } from '@/features/dataset-import/ImportPreviewDialog';
import { WorkspaceBody } from './WorkspaceBody';

function InitialWorkspace({ loading, error, onRetry }: { loading: boolean; error: string | null; onRetry: () => void }) {
  if (error) {
    return (
      <div role="alert" className="flex min-h-0 flex-1 items-center justify-center p-4">
        <Empty className="border-0 p-6 md:p-8">
          <EmptyHeader>
            <EmptyMedia><AlertCircle size={22} aria-hidden /></EmptyMedia>
            <EmptyTitle className="text-panel font-semibold">Workspace unavailable</EmptyTitle>
            <EmptyDescription>{error}</EmptyDescription>
          </EmptyHeader>
          <EmptyContent>
            <Button onClick={onRetry}>Retry workspace</Button>
          </EmptyContent>
        </Empty>
      </div>
    );
  }
  return (
    <div className="flex min-h-0 flex-1 flex-col" aria-busy={loading}>
      <p role="status" className="mb-2 text-label font-medium text-text-secondary">Loading workspace…</p>
      <KpiStrip snapshot={null} loading={loading} />
      <div className="mt-3 grid min-h-0 flex-1 gap-3" aria-hidden>
        <div className="grid grid-cols-[1.5fr_1fr] gap-3">
          <Skeleton className="h-16 w-full rounded-sm" />
          <Skeleton className="h-16 w-full rounded-sm" />
        </div>
        <div className="grid min-h-0 grid-cols-1 gap-3 md:grid-cols-2">
          <Skeleton className="min-h-64 w-full rounded-sm" />
          <Skeleton className="min-h-64 w-full rounded-sm" />
        </div>
      </div>
    </div>
  );
}

export function WorkspacePage() {
  const dataset = useStore(workbenchStore, (state) => state.dataset);
  const snapshot = useStore(workbenchStore, (state) => state.snapshot);
  const status = useStore(workbenchStore, (state) => state.workspaceStatus);
  const error = useStore(workbenchStore, (state) => state.workspaceError);
  const fileAction = useStore(workbenchStore, (state) => state.fileAction);
  const preview = useStore(workbenchStore, (state) => state.preview);
  const notice = useStore(workbenchStore, (state) => state.notice);
  const [infoOpen, setInfoOpen] = useState(false);
  const datasetButton = useRef<HTMLButtonElement>(null);
  const importTrigger = useRef<HTMLButtonElement>(null);
  const actions = workbenchStore.getState();

  useEffect(() => { void workbenchStore.getState().initialize(); }, []);
  useNoticeToaster(notice);

  return (
    <>
      <AppHeader
        dataset={dataset}
        snapshot={snapshot}
        status={status}
        fileAction={fileAction}
        datasetButtonRef={datasetButton}
        importTriggerRef={importTrigger}
        onOpenDataset={() => setInfoOpen(true)}
        onImport={() => { void actions.previewImport(); }}
        onExportCsv={() => { void actions.exportCsv(); }}
      />
      <main className="workspace" aria-label="GeoOps workbench">
        {notice?.kind === 'error' && !preview && (
          <div className="mb-2 shrink-0">
            <NoticeBar message={notice.message} onDismiss={actions.dismissNotice} />
          </div>
        )}
        {!notice && fileAction && !preview && (
          <p className="mb-2 shrink-0 text-label text-text-secondary" role="status">Waiting for the file dialog…</p>
        )}
        {dataset ? (
          <WorkspaceBody key={dataset.datasetRevision} dataset={dataset} />
        ) : (
          <InitialWorkspace
            loading={status === 'loading' || status === 'idle'}
            error={error}
            onRetry={() => { void actions.initialize(); }}
          />
        )}
      </main>
      {infoOpen && dataset && (
        <DatasetSheet
          dataset={dataset}
          open={infoOpen}
          busy={fileAction === 'restore'}
          returnFocus={datasetButton}
          onClose={() => setInfoOpen(false)}
          onRestore={() => { setInfoOpen(false); void actions.restoreDemo(); }}
        />
      )}
      {preview && (
        <ImportPreviewDialog
          preview={preview}
          busy={fileAction !== null}
          error={notice?.kind === 'error' ? notice.message : null}
          returnFocus={() => importTrigger.current?.isConnected && !importTrigger.current.disabled
            ? importTrigger.current
            : document.querySelector<HTMLButtonElement>('[data-header-action="import"]')}
          onDiscard={() => { void actions.discardImport(); }}
          onApply={() => { void actions.applyImport(); }}
        />
      )}
    </>
  );
}
