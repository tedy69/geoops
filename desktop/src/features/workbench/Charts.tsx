import { BarChart, LineChart, type BarSeriesOption, type LineSeriesOption } from 'echarts/charts';
import {
  GraphicComponent, GridComponent, LegendComponent, TitleComponent, TooltipComponent,
  type GraphicComponentOption, type GridComponentOption, type LegendComponentOption, type TitleComponentOption, type TooltipComponentOption,
} from 'echarts/components';
import { init, use, type ComposeOption, type EChartsType } from 'echarts/core';
import { CanvasRenderer } from 'echarts/renderers';
import { Download, TableProperties } from 'lucide-react';
import { useEffect, useRef, useState } from 'react';
import type { ChartKind, Workspace } from '../../services/desktop';
import { formatCount, fullDay, labelSlug, pngBytes, shortDay } from '../../shared/format';
import { Button, Modal } from '../../shared/ui';

use([BarChart, LineChart, GraphicComponent, GridComponent, LegendComponent, TitleComponent, TooltipComponent, CanvasRenderer]);
type ChartOption = ComposeOption<BarSeriesOption | LineSeriesOption | GraphicComponentOption | GridComponentOption | LegendComponentOption | TitleComponentOption | TooltipComponentOption>;

const titles = { trend: 'Activity trend', categories: 'Activity by category' };
const exportNames = { trend: 'Save trend PNG', categories: 'Save category PNG' };

function chartColors() {
  const palette = getComputedStyle(document.documentElement);
  const token = (name: string) => palette.getPropertyValue(name).trim();
  return {
    paper: token('--surface-panel'), ink: token('--viz-ink'), support: token('--viz-support'),
    grid: token('--viz-grid'), boundary: token('--border-control'),
  };
}

function chartOption(kind: ChartKind, snapshot: Workspace, dateRange: string, width: number): ChartOption {
  const colors = chartColors();
  const trend = kind === 'trend';
  const axis = {
    axisLabel: { color: colors.support, fontSize: 11, hideOverlap: true },
    axisLine: { show: true, lineStyle: { color: colors.boundary } },
    axisTick: { show: false },
  };
  const value = {
    ...axis, type: 'value' as const, minInterval: 1, min: 0, splitNumber: 4,
    axisLabel: { ...axis.axisLabel, showMinLabel: true },
    splitLine: { lineStyle: { color: colors.grid, type: 'dashed' as const } },
  };
  return {
    animation: false,
    color: [colors.ink],
    backgroundColor: colors.paper,
    textStyle: { fontFamily: 'Plus Jakarta Sans, sans-serif', color: colors.ink },
    title: {
      text: titles[kind], subtext: trend ? 'Activity count by day (WIB)' : 'Activity count',
      left: 3, top: 0, itemGap: 5,
      textStyle: { color: colors.ink, fontSize: 13, fontWeight: 700 },
      subtextStyle: { color: colors.support, fontSize: 11 },
    },
    grid: { left: trend ? 41 : Math.min(158, Math.floor(width * 0.44)), right: trend ? 18 : 34, top: 44, bottom: 34 },
    legend: {
      data: ['Activities'], selectedMode: false, left: 8, bottom: 0,
      padding: 0, itemWidth: 15, itemHeight: 7, textStyle: { color: colors.support, fontSize: 10 },
    },
    tooltip: {
      trigger: 'axis', renderMode: 'richText', backgroundColor: colors.paper, borderColor: colors.boundary,
      textStyle: { color: colors.ink }, axisPointer: { type: 'line', lineStyle: { color: colors.boundary, type: 'dashed' } },
    },
    xAxis: trend ? {
      ...axis, type: 'category', boundaryGap: false, data: snapshot.trend.map(({ date }) => date),
      axisLabel: { ...axis.axisLabel, formatter: shortDay },
    } : value,
    yAxis: trend ? value : {
      ...axis, type: 'category', inverse: true, data: snapshot.categories.map(({ key }) => labelSlug(key)),
      axisLabel: { ...axis.axisLabel, interval: 0, hideOverlap: false, width: Math.min(146, Math.floor(width * 0.44) - 12), overflow: 'truncate' },
    },
    series: trend ? [{
      name: 'Activities', type: 'line', data: snapshot.trend.map(({ count }) => count),
      symbol: 'circle', symbolSize: 4, showSymbol: snapshot.trend.length <= 100,
      lineStyle: { color: colors.ink, width: 2, type: 'solid' }, itemStyle: { color: colors.ink },
      tooltip: { valueFormatter: (amount) => String(amount) + ' activities' },
    }] : [{
      name: 'Activities', type: 'bar', data: snapshot.categories.map(({ count }) => count),
      barMaxWidth: 18, itemStyle: { color: colors.support },
      label: { show: true, position: 'right', fontSize: 10, color: colors.ink },
    }],
    graphic: {
      type: 'text', right: 18, bottom: 0,
      style: { text: dateRange, width: width - 104, overflow: 'truncate', fill: colors.support, font: '10px Plus Jakarta Sans' },
      silent: true,
    },
  };
}

function Chart({ kind, snapshot, range, disabled, save, onError }: {
  kind: ChartKind; snapshot: Workspace; range: string; disabled: boolean;
  save: (kind: ChartKind, bytes: Uint8Array) => void; onError: (message: string) => void;
}) {
  const host = useRef<HTMLDivElement>(null);
  const chart = useRef<EChartsType | null>(null);
  const [ready, setReady] = useState(false);
  const [failed, setFailed] = useState(false);
  useEffect(() => {
    const element = host.current;
    if (!element) return;
    let alive = true;
    let fontsReady = false;
    function render() {
      if (!alive || !element || !element.clientWidth || !element.clientHeight) return;
      const instance = chart.current ?? init(element, undefined, { renderer: 'canvas' });
      chart.current = instance;
      instance.resize();
      instance.setOption(chartOption(kind, snapshot, range, element.clientWidth), { notMerge: true });
      setReady(true);
    }
    const observer = new ResizeObserver(() => {
      if (fontsReady) render();
    });
    observer.observe(element);
    void document.fonts.ready.then(() => { fontsReady = true; render(); }).catch(() => { if (alive) setFailed(true); });
    return () => {
      alive = false;
      observer.disconnect();
      chart.current?.dispose();
      chart.current = null;
    };
  }, [kind, snapshot, range]);
  const handleSave = () => {
    const instance = chart.current;
    if (!instance) return;
    try {
      const pixelRatio = Math.min(2, 4096 / Math.max(instance.getWidth(), instance.getHeight()));
      save(kind, pngBytes(instance.getDataURL({ type: 'png', pixelRatio, backgroundColor: chartColors().paper })));
    } catch {
      onError('GeoOps could not render this chart as PNG. Try again.');
    }
  };
  return (
    <figure className="chart-figure">
      <div ref={host} className="chart-canvas" role="img" aria-label={titles[kind] + '. Exact values are available under Chart data.'} />
      {failed && <p role="alert">This chart could not render. Open Chart data to read its values.</p>}
      <Button className="chart-export" variant="ghost" aria-label={exportNames[kind]} title={exportNames[kind]}
        disabled={disabled || !ready || failed} onClick={handleSave}>
        <Download size={14} aria-hidden /> PNG
      </Button>
    </figure>
  );
}

export function ChartActions({ snapshot, onData }: { snapshot: Workspace | null; onData: () => void }) {
  return <Button variant="ghost" onClick={onData} disabled={!snapshot?.summary.activityCount}><TableProperties size={15} aria-hidden /> Chart data</Button>;
}

export function Charts({ snapshot, range, busy, save, onError }: {
  snapshot: Workspace | null; range: string; busy: boolean;
  save: (kind: ChartKind, bytes: Uint8Array) => void; onError: (message: string) => void;
}) {
  if (!snapshot?.summary.activityCount) {
    return <div className="panel-empty">{snapshot ? 'No activities to chart for this scope.' : 'Charts will appear when data loads.'}</div>;
  }
  return <div className="chart-grid">
    <Chart key={snapshot.queryId + '-trend'} kind="trend" snapshot={snapshot} range={range} disabled={busy} save={save} onError={onError} />
    <Chart key={snapshot.queryId + '-categories'} kind="categories" snapshot={snapshot} range={range} disabled={busy} save={save} onError={onError} />
  </div>;
}

export function ChartDataDialog({ snapshot, close }: { snapshot: Workspace; close: () => void }) {
  return (
    <Modal title="Chart data" onClose={close} wide>
      <div className="chart-data-grid">
        <table className="data-values"><caption>Activity trend</caption>
          <thead><tr><th scope="col">Date (WIB)</th><th scope="col">Activities</th></tr></thead>
          <tbody>{snapshot.trend.map(({ date, count }) => <tr key={date}><td>{fullDay(date)}</td><td>{formatCount(count)}</td></tr>)}</tbody>
        </table>
        <table className="data-values"><caption>Activity by category</caption>
          <thead><tr><th scope="col">Category</th><th scope="col">Activities</th></tr></thead>
          <tbody>{snapshot.categories.map(({ key, count }) => <tr key={key}><td>{labelSlug(key)}</td><td>{formatCount(count)}</td></tr>)}</tbody>
        </table>
      </div>
    </Modal>
  );
}
