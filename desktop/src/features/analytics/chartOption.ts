import { BarChart, LineChart, type BarSeriesOption, type LineSeriesOption } from 'echarts/charts';
import {
  GraphicComponent, GridComponent, LegendComponent, TooltipComponent,
  type GraphicComponentOption, type GridComponentOption, type LegendComponentOption,
  type TooltipComponentOption,
} from 'echarts/components';
import { use, type ComposeOption } from 'echarts/core';
import { CanvasRenderer } from 'echarts/renderers';
import type { ChartKind, Workspace } from '@/entities/contracts';
import { formatCount, fullDay, labelSlug, shortDay } from '@/shared/lib/format';

use([BarChart, LineChart, GraphicComponent, GridComponent, LegendComponent, TooltipComponent, CanvasRenderer]);

export type ChartOption = ComposeOption<
  BarSeriesOption | LineSeriesOption | GraphicComponentOption | GridComponentOption | LegendComponentOption | TooltipComponentOption
>;

export const chartTitles = { trend: 'Activity trend', categories: 'Activity by category' } as const;
export const chartDescriptions = { trend: 'Daily (WIB)', categories: 'Count' } as const;
export const exportNames = { trend: 'Save trend PNG', categories: 'Save category PNG' } as const;

export function chartColors() {
  const palette = getComputedStyle(document.documentElement);
  const token = (name: string) => palette.getPropertyValue(name).trim();
  return {
    paper: token('--surface-panel'), ink: token('--viz-ink'), support: token('--viz-support'),
    grid: token('--viz-grid'), boundary: token('--border-control'),
  };
}

export function buildChartOption(kind: ChartKind, snapshot: Workspace, dateRange: string, width: number, height: number): ChartOption {
  const colors = chartColors();
  const trend = kind === 'trend';
  const compact = height < 150;
  const longestLabel = Math.max(0, ...snapshot.categories.map(({ key }) => labelSlug(key).length));
  const naturalLabelWidth = Math.min(220, Math.ceil(longestLabel * 6.5) + 16);
  const categoryLabelWidth = Math.min(Math.max(96, naturalLabelWidth), Math.floor(width * 0.45));
  const top = compact ? 4 : 12;
  const bottom = 32;
  const plotHeight = height - top - bottom;
  const splitNumber = trend ? (plotHeight < 60 ? 2 : plotHeight < 90 ? 3 : 5) : (width < 540 ? 3 : 5);
  const axis = {
    axisLabel: { color: colors.support, fontSize: 12, hideOverlap: true },
    axisLine: { show: true, lineStyle: { color: colors.boundary } },
    axisTick: { show: false },
  };
  const valueAxis = {
    ...axis,
    type: 'value' as const,
    minInterval: 1,
    min: 0,
    splitNumber,
    axisLabel: { ...axis.axisLabel, showMinLabel: true, formatter: formatCount },
    splitLine: { lineStyle: { color: colors.grid, type: 'dashed' as const } },
  };
  return {
    animation: false,
    color: [colors.ink],
    backgroundColor: colors.paper,
    textStyle: { fontFamily: 'Plus Jakarta Sans, sans-serif', color: colors.ink },
    grid: {
      left: trend ? 46 : categoryLabelWidth, right: trend ? 20 : 44,
      top, bottom,
    },
    legend: {
      data: ['Activities'],
      selectedMode: false,
      left: 4,
      bottom: 0,
      padding: 0,
      itemWidth: 16,
      itemHeight: 8,
      textStyle: { color: colors.support, fontSize: 11 },
    },
    tooltip: {
      trigger: 'axis',
      renderMode: 'richText',
      backgroundColor: colors.paper,
      borderColor: colors.boundary,
      borderRadius: 4,
      shadowBlur: 0,
      confine: true,
      padding: [8, 10],
      textStyle: { color: colors.ink, fontSize: 12, fontFamily: 'Plus Jakarta Sans, sans-serif' },
      axisPointer: { type: 'line', lineStyle: { color: colors.boundary, type: 'dashed' } },
      formatter: (points) => {
        const point = Array.isArray(points) ? points[0] : points;
        if (typeof point?.value !== 'number') return '';
        const label = trend ? `${fullDay(point.name)} (WIB)` : point.name;
        return `${label}\n${formatCount(point.value)} ${point.value === 1 ? 'activity' : 'activities'}`;
      },
    },
    xAxis: trend ? {
      ...axis,
      type: 'category',
      boundaryGap: false,
      data: snapshot.trend.map(({ date }) => date),
      axisLabel: { ...axis.axisLabel, formatter: shortDay },
    } : valueAxis,
    yAxis: trend ? valueAxis : {
      ...axis,
      type: 'category',
      inverse: true,
      data: snapshot.categories.map(({ key }) => labelSlug(key)),
      axisLabel: { ...axis.axisLabel, interval: 0, width: categoryLabelWidth - 16, overflow: 'truncate' },
    },
    series: trend ? [{
      name: 'Activities',
      type: 'line',
      data: snapshot.trend.map(({ count }) => count),
      symbol: 'circle',
      symbolSize: 4,
      showSymbol: snapshot.trend.length <= 100,
      lineStyle: { color: colors.ink, width: 2, type: 'solid' },
      itemStyle: { color: colors.ink },
    }] : [{
      name: 'Activities',
      type: 'bar',
      data: snapshot.categories.map(({ count }) => count),
      barMaxWidth: Math.min(48, Math.max(4, Math.floor(plotHeight / Math.max(1, snapshot.categories.length) * 0.68))),
      itemStyle: { color: colors.support },
      label: {
        show: true,
        position: 'right',
        fontSize: 11,
        color: colors.ink,
        formatter: ({ value: count }) => typeof count === 'number' ? formatCount(count) : '',
      },
      labelLayout: { hideOverlap: true },
    }],
    graphic: {
      type: 'text',
      right: 4,
      bottom: 0,
      style: {
        text: dateRange,
        width: Math.max(60, width - 140),
        overflow: 'truncate',
        fill: colors.support,
        font: '11px Plus Jakarta Sans',
      },
      silent: true,
    },
  };
}
