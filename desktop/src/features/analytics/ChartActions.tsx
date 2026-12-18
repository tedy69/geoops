import { Download, TableProperties } from 'lucide-react';
import type { RefObject } from 'react';
import type { Workspace } from '@/entities/contracts';
import { IconButton } from '@/shared/components/layout/IconButton';
import { Button } from '@/shared/components/ui/button';

export function ChartActions({ snapshot, pngLabel, onData, onSave, pngDisabled, dataButtonRef }: {
  snapshot: Workspace | null;
  pngLabel: string;
  onData: () => void;
  onSave: () => void;
  pngDisabled: boolean;
  dataButtonRef?: RefObject<HTMLButtonElement | null>;
}) {
  return (
    <>
      <Button
        ref={dataButtonRef}
        variant="ghost"
        size="sm"
        className="h-8 px-2"
        onClick={onData}
        disabled={!snapshot?.summary.activityCount}
      >
        <TableProperties size={16} aria-hidden /> Chart data
      </Button>
      <IconButton
        label={pngLabel}
        icon={<Download size={16} aria-hidden />}
        showLabel
        visibleLabel="PNG"
        size="sm"
        className="h-8 px-2"
        disabled={pngDisabled}
        onClick={onSave}
      />
    </>
  );
}
