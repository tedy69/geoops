import { Database, Download, FolderOpen } from 'lucide-react';
import type { RefObject } from 'react';
import type { DatasetInfo, Workspace } from '@/entities/contracts';
import { formatCount } from '@/shared/lib/format';
import { Button } from '@/shared/components/ui/button';
import { Separator } from '@/shared/components/ui/separator';
import appIcon from '../../../../../shared/branding/app-icon.png';

type AppHeaderProps = {
  dataset: DatasetInfo | null;
  snapshot: Workspace | null;
  status: string;
  fileAction: string | null;
  datasetButtonRef: RefObject<HTMLButtonElement | null>;
  importButtonRef: RefObject<HTMLButtonElement | null>;
  onOpenDataset: () => void;
  onImport: () => void;
  onExportCsv: () => void;
};

export function AppHeader({
  dataset, snapshot, status, fileAction, datasetButtonRef, importButtonRef, onOpenDataset, onImport, onExportCsv,
}: AppHeaderProps) {
  const busy = fileAction !== null || status === 'loading';
  return (
    <header className="flex min-h-12 shrink-0 flex-wrap items-center justify-between gap-x-3 gap-y-2 border-b border-divider bg-surface-panel px-6 py-2 max-[768px]:px-4 max-[576px]:px-3">
      <div className="flex min-w-0 items-center gap-2">
        <img src={appIcon} width={24} height={24} alt="" className="shrink-0 rounded-sm" />
        <strong className="text-[17px] leading-5 font-bold tracking-[-0.035em]">GeoOps</strong>
        <Separator orientation="vertical" className="mx-1 h-4" />
        <h1 className="text-[13px] leading-5 font-medium text-text-secondary">Operations workspace</h1>
      </div>
      <div className="flex min-w-0 flex-wrap items-center gap-1.5">
        {dataset && (
          <Button
            ref={datasetButtonRef}
            variant="ghost"
            className="mr-1 h-9 min-w-0 max-w-[19rem] shrink justify-start gap-2 px-2 text-left max-[560px]:max-w-[12rem]"
            onClick={onOpenDataset}
            title="Dataset details"
            aria-label="Dataset details"
          >
            <Database size={16} aria-hidden className="text-text-secondary" />
            <span className="grid min-w-0 text-left">
              <strong className="truncate text-[13px] leading-4 font-semibold">{dataset.summary.metadata.label}</strong>
              <small className="truncate text-[11px] leading-4 font-medium text-text-secondary">
                {dataset.summary.metadata.synthetic ? 'Synthetic dataset' : 'Local dataset'} · {formatCount(dataset.summary.activityCount)} activities
              </small>
            </span>
          </Button>
        )}
        <Button
          ref={importButtonRef}
          variant="ghost"
          onClick={onImport}
          disabled={!dataset || busy}
        >
          <FolderOpen size={16} aria-hidden /> Import data
        </Button>
        <Button
          variant="outline"
          onClick={onExportCsv}
          disabled={!snapshot || status !== 'ready' || fileAction !== null}
        >
          <Download size={16} aria-hidden /> Export CSV
        </Button>
      </div>
    </header>
  );
}
