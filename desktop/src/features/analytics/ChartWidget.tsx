import type { ReactNode, RefObject } from 'react';
import { useStore } from 'zustand';
import { Widget } from '@/shared/components/layout/Widget';
import { useThemeStore } from '@/stores/theme';
import { useEChart } from '@/shared/hooks/useEChart';
import type { ChartKind, Workspace } from '@/entities/contracts';
import { exportChartPng } from '@/features/data-export/exportChartPng';
import { ChartActions } from './ChartActions';
import { ChartFigure } from './ChartFigure';
import { buildChartOption, chartColors, exportNames } from './chartOption';

type ChartWidgetProps = {
  kind: ChartKind;
  title: string;
  description: string;
  icon: ReactNode;
  snapshot: Workspace | null;
  range: string;
  loading: boolean;
  disabled: boolean;
  fullscreen: boolean;
  onToggleFullscreen: () => void;
  onOpenData: () => void;
  dataButtonRef: RefObject<HTMLButtonElement | null>;
  save: (kind: ChartKind, bytes: Uint8Array) => void;
  onError: (message: string) => void;
};

export function ChartWidget({
  kind, title, description, icon, snapshot, range, loading, disabled, fullscreen,
  onToggleFullscreen, onOpenData, dataButtonRef, save, onError,
}: ChartWidgetProps) {
  const populated = !!snapshot && snapshot.summary.activityCount > 0;
  const resolvedTheme = useStore(useThemeStore, (state) => state.resolved);
  const version = `${kind}:${snapshot?.queryId ?? 'none'}:${range}:${resolvedTheme}`;
  const { hostRef, instanceRef, ready, failed } = useEChart({
    enabled: populated,
    version,
    buildOption: (width, height) => buildChartOption(kind, snapshot!, range, width, height),
  });

  const handleSave = () => {
    const instance = instanceRef.current;
    if (!instance || !populated) return;
    try {
      save(kind, exportChartPng(instance, title, chartColors()));
    } catch {
      onError('GeoOps could not render this chart as PNG. Try again.');
    }
  };

  const pngDisabled = disabled || !ready || failed || !populated;

  return (
    <Widget
      id={kind}
      title={title}
      icon={icon}
      meta={description}
      actions={(
        <ChartActions
          snapshot={snapshot}
          pngLabel={exportNames[kind]}
          onData={onOpenData}
          onSave={handleSave}
          pngDisabled={pngDisabled}
          dataButtonRef={dataButtonRef}
        />
      )}
      fullscreen={fullscreen}
      onToggleFullscreen={onToggleFullscreen}
    >
      <ChartFigure kind={kind} snapshot={snapshot} loading={loading} hostRef={hostRef} failed={failed} />
    </Widget>
  );
}
