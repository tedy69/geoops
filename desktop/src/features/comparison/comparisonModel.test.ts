import { describe, expect, it } from 'vitest';
import type { ComparisonSide, DatasetInfo, Filter } from '@/entities/contracts';
import {
  buildComparison, buildComparisonFilters, computeChange, defaultSelection, validatePeriodSelection,
} from './comparisonModel';

const dataset: DatasetInfo = {
  datasetRevision: 1,
  categories: ['inspection'],
  regionNames: { 'ID-JB': 'Jawa Barat', 'ID-JK': 'Jakarta Raya' },
  summary: {
    metadata: { schemaVersion: 1, datasetId: 'fixture', datasetVersion: 1, label: 'Fixture', synthetic: true, provenance: 'Test', timeZone: 'Asia/Jakarta' },
    activityCount: 4, assetCount: 2, facilityCount: 1, relationshipCount: 1, firstDate: '2025-05-31', lastDate: '2025-07-01',
  },
};


function side(activities: number, trend: ComparisonSide['trend'], values: ComparisonSide['valueTotals']): ComparisonSide {
  return {
    summary: { activityCount: activities, activeAssetCount: activities ? 1 : 0, regionCount: activities ? 1 : 0, relationshipCount: activities ? 1 : 0, comparison: null },
    trend,
    categories: activities ? [{ key: 'inspection', count: activities }] : [],
    regions: activities ? [{ key: 'ID-JK', count: activities }] : [],
    valueTotals: values,
  };
}

describe('comparison model', () => {
  it('computes absolute and percentage changes without dividing by zero', () => {
    expect(computeChange(3, 1)).toEqual({ absolute: 2, percentChange: 200 });
    expect(computeChange(1, 0)).toEqual({ absolute: 1, percentChange: null });
    expect(computeChange(0, 0)).toEqual({ absolute: 0, percentChange: null });
  });

  it('aligns trend dates, handles empty sides and preserves separate units', () => {
    const primary = side(3, [{ date: '2025-06-01', count: 1 }, { date: '2025-06-02', count: 2 }], [{ unit: 'items', total: 4 }, { unit: 'minutes', total: 30 }]);
    const secondary = side(0, [{ date: '2025-06-01', count: 0 }], []);
    const result = buildComparison(primary, secondary);
    expect(result.metrics[0]).toMatchObject({ id: 'activities', primary: 3, secondary: 0, absolute: 3, percentChange: null });
    expect(result.trend).toEqual([
      { date: '2025-06-01', primary: 1, secondary: 0 },
      { date: '2025-06-02', primary: 2, secondary: null },
    ]);
    expect(result.categories[0]).toMatchObject({ key: 'inspection', primary: 3, secondary: 0, absolute: 3, percentChange: null });
    expect(result.valueTotals).toEqual([
      { unit: 'items', primary: 4, secondary: null, absolute: null, percentChange: null },
      { unit: 'minutes', primary: 30, secondary: null, absolute: null, percentChange: null },
    ]);
    expect(result.maxCount).toBe(2);
  });

  it('builds independent period and region filters with shared category/region constraints', () => {
    const applied: Filter = { startInclusive: '2025-06-01', endExclusive: '2025-07-01', categories: ['inspection'], regionCodes: ['ID-JK'] };
    const defaults = defaultSelection(dataset, applied);
    expect(defaults.periods.primary).toEqual({ from: '2025-06-01', through: '2025-06-30' });
    expect(defaults.periods.secondary).toEqual({ from: '2025-05-02', through: '2025-05-31' });
    expect(defaults.regions).toEqual({ primary: 'ID-JK', secondary: 'ID-JB' });
    const periods = buildComparisonFilters('periods', defaults, applied);
    expect(periods.primary).toMatchObject({ startInclusive: '2025-06-01', endExclusive: '2025-07-01', categories: ['inspection'], regionCodes: ['ID-JK'] });
    expect(periods.secondary).toMatchObject({ startInclusive: '2025-05-02', endExclusive: '2025-06-01' });
    const regions = buildComparisonFilters('regions', defaults, applied);
    expect(regions.primary.regionCodes).toEqual(['ID-JK']);
    expect(regions.secondary.regionCodes).toEqual(['ID-JB']);
    expect(regions.primary.startInclusive).toBe('2025-06-01');
    expect(validatePeriodSelection({ from: '2025-07-01', through: '2025-06-01' })).toBeTruthy();
    expect(validatePeriodSelection({ from: '2025-06-01', through: '2025-06-30' })).toBeNull();
  });
});
