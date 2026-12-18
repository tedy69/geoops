import { describe, expect, it } from 'vitest';
import type { DatasetInfo, Filter } from '@/entities/contracts';
import { formFilter, hasUnappliedChanges, initialFields, scopeDates } from './scope';

const dataset: DatasetInfo = {
  datasetRevision: 1,
  summary: {
    metadata: {
      schemaVersion: 1,
      datasetId: 'demo',
      datasetVersion: 1,
      label: 'Demo',
      synthetic: true,
      provenance: 'Fixture',
      timeZone: 'Asia/Jakarta',
    },
    activityCount: 2000,
    assetCount: 200,
    facilityCount: 24,
    relationshipCount: 399,
    firstDate: '2025-07-01',
    lastDate: '2025-09-30',
  },
  categories: ['inspection', 'incident-response'],
  regionNames: { 'ID-JK': 'Jakarta Raya' },
};

const clear: Filter = { startInclusive: null, endExclusive: null, categories: [], regionCodes: [] };

describe('filter scope helpers', () => {
  it('treats the initial full-range draft and the cleared applied filter as unchanged', () => {
    const fields = initialFields(dataset);
    expect(hasUnappliedChanges(fields, clear, dataset)).toBe(false);
  });

  it('detects unapplied draft edits and treats them as applied once submitted', () => {
    const fields = { ...initialFields(dataset), category: 'inspection' };
    expect(hasUnappliedChanges(fields, clear, dataset)).toBe(true);
    const applied = formFilter(fields);
    expect(hasUnappliedChanges(fields, applied, dataset)).toBe(false);
  });

  it('normalizes empty draft dates to the dataset range', () => {
    const empty = { from: '', through: '', category: '', region: '' };
    expect(hasUnappliedChanges(empty, clear, dataset)).toBe(false);
  });

  it('reports the applied date range used by chart metadata and exports', () => {
    expect(scopeDates(clear, dataset)).toBe('1 Jul 2025 to 30 Sept 2025');
    expect(scopeDates({ ...clear, startInclusive: '2025-08-01', endExclusive: '2025-09-01' }, dataset))
      .toBe('1 Aug 2025 to 31 Aug 2025');
  });
});
