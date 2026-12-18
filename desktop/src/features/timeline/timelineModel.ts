import type { DatasetInfo, Filter } from '@/entities/contracts';
import { fullDay, shiftCalendarDay, shortDay } from '@/shared/lib/format';

export const TIMELINE_WINDOW_DAYS = 7;
export const playbackSpeeds = [
  { value: '0.5x', label: '0.5×', intervalMs: 1400 },
  { value: '1x', label: '1×', intervalMs: 700 },
  { value: '2x', label: '2×', intervalMs: 350 },
] as const;
export type PlaybackSpeed = typeof playbackSpeeds[number]['value'];

export type TimelineRange = {
  start: string;
  endInclusive: string;
  windowDays: number;
  maxStep: number;
};

export type TimelineWindow = { start: string; endInclusive: string };

function daysBetweenInclusive(start: string, endInclusive: string) {
  return Math.round((Date.parse(`${endInclusive}T00:00:00Z`) - Date.parse(`${start}T00:00:00Z`)) / 86_400_000) + 1;
}

export function timelineRange(filter: Filter, dataset: DatasetInfo): TimelineRange | null {
  const start = filter.startInclusive ?? dataset.summary.firstDate;
  const endInclusive = filter.endExclusive ? shiftCalendarDay(filter.endExclusive, -1) : dataset.summary.lastDate;
  if (!start || !endInclusive || endInclusive < start) return null;
  const totalDays = Math.max(1, daysBetweenInclusive(start, endInclusive));
  const windowDays = Math.min(TIMELINE_WINDOW_DAYS, totalDays);
  return { start, endInclusive, windowDays, maxStep: Math.max(0, totalDays - windowDays) };
}

export function timelineWindow(range: TimelineRange, index: number): TimelineWindow {
  const clamped = Math.max(0, Math.min(range.maxStep, Math.trunc(index)));
  const start = shiftCalendarDay(range.start, clamped);
  const endCandidate = shiftCalendarDay(start, range.windowDays - 1);
  return { start, endInclusive: endCandidate > range.endInclusive ? range.endInclusive : endCandidate };
}

export function timelineFilter(baseFilter: Filter, range: TimelineRange, index: number): Filter {
  const window = timelineWindow(range, index);
  return {
    startInclusive: window.start,
    endExclusive: shiftCalendarDay(window.endInclusive, 1),
    categories: baseFilter.categories,
    regionCodes: baseFilter.regionCodes,
  };
}

export function initialTimelineStep(baseFilter: Filter, range: TimelineRange): number {
  if (!baseFilter.startInclusive) return 0;
  const offset = Math.round((Date.parse(`${baseFilter.startInclusive}T00:00:00Z`) - Date.parse(`${range.start}T00:00:00Z`)) / 86_400_000);
  return Math.max(0, Math.min(range.maxStep, Number.isFinite(offset) ? offset : 0));
}

export function timelineWindowLabel(range: TimelineRange, index: number) {
  const window = timelineWindow(range, index);
  if (window.start === window.endInclusive) return fullDay(window.start);
  return window.start.slice(0, 4) === window.endInclusive.slice(0, 4)
    ? `${shortDay(window.start)} – ${fullDay(window.endInclusive)}`
    : `${fullDay(window.start)} – ${fullDay(window.endInclusive)}`;
}
