import type { LineSeriesOption } from 'echarts/charts';
import type { ChartOption } from '@/features/analytics/chartOption';
import { chartColors } from '@/features/analytics/chartOption';
import { formatCount, fullDay, shortDay } from '@/shared/lib/format';
import type { ComparisonModel } from './comparisonModel';

export function buildComparisonChartOption(
  model: ComparisonModel,
  labels: { primary: string; secondary: string },
  width: number,
  height: number,
): ChartOption {
  const colors = chartColors();
  const plotHeight = height - 40;
  const splitNumber = plotHeight < 70 ? 2 : plotHeight < 110 ? 3 : 5;
  const axis = {
    axisLabel: { color: colors.support, fontSize: 11, hideOverlap: true },
    axisLine: { show: true, lineStyle: { color: colors.boundary } },
    axisTick: { show: false },
  };
  const series: LineSeriesOption[] = [
    {
      name: labels.primary,
      type: 'line',
      data: model.trend.map((row) => row.primary),
      connectNulls: false,
      symbol: 'circle',
      symbolSize: 5,
      showSymbol: model.trend.length <= 45,
      lineStyle: { color: colors.ink, width: 2, type: 'solid' },
      itemStyle: { color: colors.ink },
    },
    {
      name: labels.secondary,
      type: 'line',
      data: model.trend.map((row) => row.secondary),
      connectNulls: false,
      symbol: 'diamond',
      symbolSize: 6,
      showSymbol: model.trend.length <= 45,
      lineStyle: { color: colors.support, width: 2, type: 'dashed' },
      itemStyle: { color: colors.paper, borderColor: colors.support, borderWidth: 1.5 },
    },
  ];
  return {
    animation: false,
    color: [colors.ink, colors.support],
    backgroundColor: colors.paper,
    textStyle: { fontFamily: 'Plus Jakarta Sans, sans-serif', color: colors.ink },
    grid: { left: 42, right: 16, top: 10, bottom: 40 },
    legend: {
      data: [labels.primary, labels.secondary],
      selectedMode: false,
      left: 4,
      bottom: 0,
      padding: 0,
      itemWidth: 20,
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
        const list = Array.isArray(points) ? points : [points];
        const date = list[0]?.name;
        const lines = list.map((point) => {
          const value = typeof point.value === 'number' ? `${formatCount(point.value)} ${point.value === 1 ? 'activity' : 'activities'}` : 'No data';
          return `${point.seriesName}: ${value}`;
        });
        return [`${date ? fullDay(date) : ''} (WIB)`, ...lines].join('\n');
      },
    },
    xAxis: {
      ...axis,
      type: 'category',
      boundaryGap: false,
      data: model.trend.map(({ date }) => date),
      axisLabel: { ...axis.axisLabel, formatter: shortDay },
    },
    yAxis: {
      ...axis,
      type: 'value',
      min: 0,
      max: model.maxCount > 0 ? undefined : 1,
      minInterval: 1,
      splitNumber,
      axisLabel: { ...axis.axisLabel, showMinLabel: true, formatter: formatCount },
      splitLine: { lineStyle: { color: colors.grid, type: 'solid' } },
    },
    series,
    graphic: {
      type: 'text',
      right: 4,
      bottom: 36,
      style: {
        text: width < 480 ? 'Daily count · shared scale' : 'Daily activity count (WIB) · shared scale',
        fill: colors.support,
        font: '11px Plus Jakarta Sans',
      },
      silent: true,
    },
  };
}

