import { ChevronDown, Database, Download, FolderOpen, Monitor, Moon, Sun } from 'lucide-react';
import { useSyncExternalStore, type RefObject } from 'react';
import { useStore } from 'zustand';
import type { DatasetInfo, Workspace } from '@/entities/contracts';
import { Button } from '@/shared/components/ui/button';
import {
  DropdownMenu, DropdownMenuContent, DropdownMenuItem, DropdownMenuRadioGroup,
  DropdownMenuRadioItem, DropdownMenuTrigger,
} from '@/shared/components/ui/dropdown-menu';
import { IconButton } from '@/shared/components/layout/IconButton';
import { useThemeStore } from '@/stores/theme';
import type { ThemeMode } from '@/shared/theme/theme';
import appIcon from '../../../../../shared/branding/app-icon.png';

type AppHeaderProps = {
  dataset: DatasetInfo | null;
  snapshot: Workspace | null;
  status: string;
  fileAction: string | null;
  datasetButtonRef: RefObject<HTMLButtonElement | null>;
  importTriggerRef: RefObject<HTMLButtonElement | null>;
  onOpenDataset: () => void;
  onImport: () => void;
  onExportCsv: () => void;
};

const compactHeader = '(max-width: 768px)';
const appearanceOptions = [
  { mode: 'system', label: 'System', icon: Monitor },
  { mode: 'light', label: 'Light', icon: Sun },
  { mode: 'dark', label: 'Dark', icon: Moon },
] as const;

function subscribeToCompactHeader(listener: () => void) {
  const media = window.matchMedia(compactHeader);
  media.addEventListener('change', listener);
  return () => media.removeEventListener('change', listener);
}

function isCompactHeader() {
  return window.matchMedia(compactHeader).matches;
}

export function AppHeader({
  dataset, snapshot, status, fileAction, datasetButtonRef, importTriggerRef, onOpenDataset, onImport, onExportCsv,
}: AppHeaderProps) {
  const importDisabled = !dataset || fileAction !== null || status === 'loading';
  const exportDisabled = !snapshot || status !== 'ready' || fileAction !== null;
  const compact = useSyncExternalStore(subscribeToCompactHeader, isCompactHeader);
  const themeMode = useStore(useThemeStore, (state) => state.mode);
  const setThemeMode = useStore(useThemeStore, (state) => state.setMode);
  const AppearanceIcon = themeMode === 'dark' ? Moon : themeMode === 'light' ? Sun : Monitor;
  return (
    <header className="flex min-h-12 shrink-0 flex-wrap items-center justify-between gap-x-3 gap-y-2 border-b border-divider bg-surface-panel px-6 py-2 max-[768px]:px-4 max-[576px]:px-3">
      <div className="flex min-w-0 items-center gap-2">
        <img src={appIcon} width={24} height={24} alt="" className="shrink-0 rounded-sm" />
        <h1 className="text-[17px] leading-5 font-bold tracking-[-0.035em]">GeoOps</h1>
      </div>
      <div className="flex min-w-0 flex-wrap items-center gap-2">
        <DropdownMenu>
          <DropdownMenuTrigger asChild>
            <IconButton
              label="Appearance"
              icon={<AppearanceIcon aria-hidden />}
              variant="outline"
              className="max-[768px]:size-11"
            />
          </DropdownMenuTrigger>
          <DropdownMenuContent>
            <DropdownMenuRadioGroup value={themeMode} onValueChange={(mode) => setThemeMode(mode as ThemeMode)}>
              {appearanceOptions.map(({ mode, label, icon: Icon }) => (
                <DropdownMenuRadioItem key={mode} value={mode}>
                  <Icon aria-hidden /> {label}
                </DropdownMenuRadioItem>
              ))}
            </DropdownMenuRadioGroup>
          </DropdownMenuContent>
        </DropdownMenu>
        {dataset && (
          <Button
            ref={datasetButtonRef}
            variant="ghost"
            className="px-2 max-[768px]:h-11"
            onClick={onOpenDataset}
            title="Dataset details"
          >
            <Database size={16} aria-hidden className="text-text-secondary" />
            {dataset.summary.metadata.synthetic ? 'Synthetic dataset' : 'Local dataset'}
            <span className="sr-only"> details</span>
          </Button>
        )}
        {compact ? (
          <DropdownMenu modal={false}>
            <DropdownMenuTrigger asChild>
              <Button ref={importTriggerRef} data-header-action="import" variant="outline" className="h-11">
                Files <ChevronDown aria-hidden />
              </Button>
            </DropdownMenuTrigger>
            <DropdownMenuContent>
              <DropdownMenuItem disabled={importDisabled} onSelect={onImport}>
                <FolderOpen aria-hidden /> Import data
              </DropdownMenuItem>
              <DropdownMenuItem disabled={exportDisabled} onSelect={onExportCsv}>
                <Download aria-hidden /> Export CSV
              </DropdownMenuItem>
            </DropdownMenuContent>
          </DropdownMenu>
        ) : (
          <>
            <Button ref={importTriggerRef} data-header-action="import" variant="ghost" onClick={onImport} disabled={importDisabled}>
              <FolderOpen size={16} aria-hidden /> Import data
            </Button>
            <Button variant="outline" onClick={onExportCsv} disabled={exportDisabled}>
              <Download size={16} aria-hidden /> Export CSV
            </Button>
          </>
        )}
      </div>
    </header>
  );
}
