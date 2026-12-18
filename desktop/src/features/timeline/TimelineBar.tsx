import { Pause, Play, RotateCcw, X } from 'lucide-react';
import { useEffect, useRef, useState } from 'react';
import type { DatasetInfo, Filter } from '@/entities/contracts';
import { Button } from '@/shared/components/ui/button';
import { IconButton } from '@/shared/components/layout/IconButton';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/shared/components/ui/select';
import {
  initialTimelineStep, playbackSpeeds, timelineFilter, timelineRange, timelineWindow, timelineWindowLabel, type PlaybackSpeed,
} from './timelineModel';

export function TimelineBar({
  baseFilter, dataset, onApplyFilter, onClose,
}: {
  baseFilter: Filter;
  dataset: DatasetInfo;
  onApplyFilter: (filter: Filter) => void;
  onClose: () => void;
}) {
  const range = timelineRange(baseFilter, dataset);
  const [position, setPosition] = useState(() => (range ? initialTimelineStep(baseFilter, range) : 0));
  const [playing, setPlaying] = useState(false);
  const [speed, setSpeed] = useState<PlaybackSpeed>('1x');
  const timer = useRef<number | null>(null);
  const applyWindow = (index: number) => {
    if (!range) return;
    onApplyFilter(timelineFilter(baseFilter, range, index));
  };

  // Apply only the initial window when playback opens.
  useEffect(() => {
    applyWindow(position);
  }, []);

  useEffect(() => {
    if (!range || !playing) return;
    const selectedSpeed = playbackSpeeds.find((entry) => entry.value === speed) ?? playbackSpeeds[1];
    timer.current = window.setTimeout(() => {
      if (position >= range.maxStep) {
        setPlaying(false);
        return;
      }
      const next = position + 1;
      setPosition(next);
      applyWindow(next);
      if (next >= range.maxStep) setPlaying(false);
    }, selectedSpeed.intervalMs);
    return () => {
      if (timer.current !== null) window.clearTimeout(timer.current);
      timer.current = null;
    };
  }, [playing, position, speed, range?.maxStep]);



  useEffect(() => () => {
    if (timer.current !== null) window.clearTimeout(timer.current);
  }, []);

  const togglePlay = () => {
    if (!range || range.maxStep <= 0) return;
    if (playing) {
      setPlaying(false);
      return;
    }
    if (position >= range.maxStep) {
      setPosition(0);
      applyWindow(0);
    }
    setPlaying(true);
  };
  const reset = () => {
    if (!range) return;
    setPlaying(false);
    setPosition(0);
    applyWindow(0);
  };
  const seek = (next: number) => {
    if (!range) return;
    const clamped = Math.max(0, Math.min(range.maxStep, Math.trunc(next)));
    setPlaying(false);
    setPosition(clamped);
    applyWindow(clamped);
  };
  const windowLabel = range ? timelineWindowLabel(range, position) : '';
  const currentWindow = range ? timelineWindow(range, position) : null;

  return (
    <section aria-label="Timeline playback" className="mb-3 flex flex-wrap items-center gap-x-3 gap-y-2 rounded-sm border border-divider bg-surface-subtle px-3 py-2">
      <div className="flex min-w-0 flex-wrap items-center gap-2">
        <h2 className="text-[13px] font-semibold">Timeline playback</h2>
        <span className="text-label text-text-secondary">
          {range ? `${range.windowDays}-day window (WIB) · ${windowLabel}` : 'A date range is needed for timeline playback.'}
        </span>
      </div>
      <div className="flex items-center gap-1">
        <Button size="sm" variant="outline" onClick={togglePlay} disabled={!range || range.maxStep <= 0} aria-label={playing ? 'Pause timeline' : 'Play timeline'}>
          {playing ? <Pause size={14} aria-hidden /> : <Play size={14} aria-hidden />}
          {playing ? 'Pause' : 'Play'}
        </Button>
        <Button size="sm" variant="outline" onClick={reset} disabled={!range} aria-label="Reset timeline">
          <RotateCcw size={14} aria-hidden /> Reset
        </Button>
        <Select value={speed} onValueChange={(value) => setSpeed(value as PlaybackSpeed)}>
          <SelectTrigger aria-label="Playback speed" className="h-7 w-[4.8rem]">
            <SelectValue />
          </SelectTrigger>
          <SelectContent>
            {playbackSpeeds.map((entry) => <SelectItem key={entry.value} value={entry.value}>{entry.label} speed</SelectItem>)}
          </SelectContent>
        </Select>
      </div>
      <div className="flex min-w-48 flex-1 items-center gap-2">
        <input
          type="range"
          className="timeline-slider h-7 min-w-24 flex-1"
          aria-label="Timeline window position"
          min={0}
          max={Math.max(range?.maxStep ?? 0, 1)}
          step={1}
          value={position}
          disabled={!range || range.maxStep <= 0}
          onChange={(event) => seek(Number(event.target.value))}
        />
        <span className="text-label whitespace-nowrap text-text-secondary tabular-nums" aria-live="polite">
          {range ? `Window ${position + 1} of ${range.maxStep + 1}` : 'Unavailable'}
          {currentWindow ? ` · ${currentWindow.start} to ${currentWindow.endInclusive}` : ''}
        </span>
      </div>
      <IconButton label="Close timeline playback" icon={<X size={16} aria-hidden />} onClick={onClose} />
    </section>
  );
}
