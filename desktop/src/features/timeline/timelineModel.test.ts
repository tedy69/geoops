import { describe, expect, it } from 'vitest';
import type { DatasetInfo, Filter } from '@/entities/contracts';
import {
  initialTimelineStep, playbackSpeeds, timelineFilter, timelineRange, timelineWindow, timelineWindowLabel,
} from './timelineModel';

const dataset: DatasetInfo = {
  datasetRevision: 1, categories: [], regionNames: {},
  summary: {
    metadata: { schemaVersion: 1, datasetId: 'fixture', datasetVersion: 1, label: 'Fixture', synthetic: true, provenance: 'Test', timeZone: 'Asia/Jakarta' },
    activityCount: 4, assetCount: 2, facilityCount: 1, relationshipCount: 1, firstDate: '2025-05-31', lastDate: '2025-07-01',
  },
};
const all: Filter = { startInclusive: null, endExclusive: null, categories: [], regionCodes: [] };

describe('desktop timeline playback model', () => {
  it('builds a bounded seven-day window while preserving facet filters', () => {
    const base: Filter = { ...all, categories: ['inspection'], regionCodes: ['ID-JK'] };
    const range = timelineRange(base, dataset)!;
    expect(range.windowDays).toBe(7);
    expect(range.maxStep).toBe(25);
    expect(timelineWindow(range, 0)).toEqual({ start: '2025-05-31', endInclusive: '2025-06-06' });
    expect(timelineWindow(range, 25).endInclusive).toBe('2025-07-01');
    expect(timelineFilter(base, range, 0)).toMatchObject({
      startInclusive: '2025-05-31', endExclusive: '2025-06-07', categories: ['inspection'], regionCodes: ['ID-JK'],
    });
    expect(initialTimelineStep({ ...all, startInclusive: '2025-06-02' }, range)).toBe(2);
    expect(timelineWindowLabel(range, 0)).toBe('31 May – 6 Jun 2025');
    expect(timelineWindowLabel(range, 25)).toBe('25 Jun – 1 Jul 2025');
    expect(playbackSpeeds.map(({ label }) => label)).toEqual(['0.5×', '1×', '2×']);
    expect(playbackSpeeds.map(({ intervalMs }) => intervalMs)).toEqual([1400, 700, 350]);
  });

  it('clamps seeks and supports a range fitting in one window', () => {
    const range = timelineRange(all, dataset)!;
    expect(timelineWindow(range, -5).start).toBe('2025-05-31');
    expect(timelineWindow(range, 999).endInclusive).toBe('2025-07-01');
    const short = timelineRange({ ...all, startInclusive: '2025-06-01', endExclusive: '2025-06-03' }, dataset)!;
    expect(short.windowDays).toBe(2);
    expect(short.maxStep).toBe(0);
    expect(timelineWindow(short, 10)).toEqual({ start: '2025-06-01', endInclusive: '2025-06-02' });
    expect(timelineRange(all, { ...dataset, summary: { ...dataset.summary, firstDate: null, lastDate: null } })).toBeNull();
  });
});
