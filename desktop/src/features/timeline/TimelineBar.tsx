import { Pause, Play, RotateCcw, X } from 'lucide-react';
import { useEffect, useLayoutEffect, useRef, useState } from 'react';
import type { DatasetInfo, Filter } from '@/entities/contracts';
import { Button } from '@/shared/components/ui/button';
import { IconButton } from '@/shared/components/layout/IconButton';
import { fullDay } from '@/shared/lib/format';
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
  const panel = useRef<HTMLElement>(null);

  useLayoutEffect(() => {
    panel.current?.focus();
  }, []);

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
  const hasWindows = !!range && range.maxStep > 0;
  const windowLabel = range ? timelineWindowLabel(range, position) : '';
  const currentWindow = range ? timelineWindow(range, position) : null;
  const sliderValueText = range && currentWindow
    ? `Window ${position + 1} of ${range.maxStep + 1}: ${timelineWindowLabel(range, position)} WIB`
    : undefined;
  const progress = hasWindows && range ? position / range.maxStep : 0;

  return (
    <section
      ref={panel}
      tabIndex={-1}
      aria-label="Timeline playback"
      className="timeline-panel mb-3"
      onKeyDown={(event) => {
        if (event.key !== 'Escape' || event.defaultPrevented || event.repeat) return;
        event.preventDefault();
        onClose();
      }}
    >
      <header className="timeline-panel-header">
        <div className="timeline-panel-heading">
          <h2 className="text-[13px] leading-4 font-semibold">Timeline playback</h2>
          {range && <span className="text-label text-text-secondary">{range.windowDays}-day window (WIB)</span>}
        </div>
        <IconButton label="Close timeline playback" icon={<X size={16} aria-hidden />} onClick={onClose} />
      </header>
      <div className="timeline-panel-playback">
        <div className="timeline-playback-actions">
          <Button variant="default" onClick={togglePlay} disabled={!hasWindows} aria-label={playing ? 'Pause timeline' : 'Play timeline'}>
            {playing ? <Pause size={16} aria-hidden /> : <Play size={16} aria-hidden />}
            {playing ? 'Pause' : 'Play'}
          </Button>
          <IconButton
            label="Reset timeline"
            icon={<RotateCcw size={16} aria-hidden />}
            variant="ghost"
            onClick={reset}
            disabled={!range}
          />
        </div>
        {range ? (
          <>
            <span className="timeline-panel-range">{windowLabel}</span>
            {hasWindows ? (
              <div className="timeline-slider-field">
                <div className="timeline-slider-wrap">
                  <div className="timeline-slider-track" aria-hidden="true">
                    <span className="timeline-slider-fill" style={{ width: `${progress * 100}%` }} />
                  </div>
                  <input
                    type="range"
                    className="timeline-slider"
                    aria-label="Timeline window position"
                    aria-valuetext={sliderValueText}
                    min={0}
                    max={range.maxStep}
                    step={1}
                    value={position}
                    onChange={(event) => seek(Number(event.target.value))}
                  />
                </div>
                <div className="timeline-panel-domain">
                  <span>{fullDay(range.start)}</span>
                  <span>{fullDay(range.endInclusive)}</span>
                </div>
              </div>
            ) : (
              <p className="timeline-panel-note">This date range fits in one bounded window.</p>
            )}
            <span className="timeline-panel-progress">{position + 1} / {range.maxStep + 1}</span>
            <span className="sr-only" aria-live="polite">{`${windowLabel}, window ${position + 1} of ${range.maxStep + 1}`}</span>
          </>
        ) : (
          <p className="timeline-panel-note">A date range is needed for timeline playback.</p>
        )}
        <div className="timeline-speed" role="group" aria-label="Playback speed">
          {playbackSpeeds.map((entry) => {
            const selected = speed === entry.value;
            return (
              <button
                key={entry.value}
                type="button"
                className="timeline-speed-button"
                aria-label={`${entry.label} speed`}
                aria-pressed={selected}
                onClick={() => setSpeed(entry.value)}
              >
                {entry.label}
              </button>
            );
          })}
        </div>
      </div>
    </section>
  );
}
