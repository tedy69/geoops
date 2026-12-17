import { describe, expect, it, vi } from 'vitest';
import { createDesktopService, type Activity, type DatasetInfo, type Scope, type Workspace } from '../services/desktop';
import { formFilter } from '../features/workbench/ScopeBar';
import { pngBytes } from '../shared/format';
import { clearFilter, createWorkbenchStore, defaultTable } from './workbench';

const info: DatasetInfo = {
  datasetRevision: 1, categories: ['inspection'], regionNames: { 'ID-JK': 'Jakarta Raya' },
  summary: {
    metadata: { schemaVersion: 1, datasetId: 'demo', datasetVersion: 1, label: 'Synthetic fixture', synthetic: true,
      provenance: 'Test fixture', timeZone: 'Asia/Jakarta' },
    activityCount: 1, assetCount: 1, facilityCount: 1, relationshipCount: 0,
    firstDate: '2025-06-01', lastDate: '2025-06-01',
  },
};
const item: Activity = {
  id: 'EV-2', assetId: 'A-1', timestamp: '2025-05-31T17:00:00Z', regionCode: 'ID-JK', category: 'inspection',
  status: 'completed', coordinates: { longitude: 106, latitude: -6 }, value: 25, unit: 'minutes',
};

function snapshot(scope: Scope, shown: boolean = true): Workspace {
  return {
    ...scope, summary: { activityCount: shown ? 1 : 0, activeAssetCount: shown ? 1 : 0, regionCount: shown ? 1 : 0,
      relationshipCount: 0, comparison: null },
    trend: [], categories: [], regions: [], graph: { nodes: [], edges: [] },
    markers: shown ? [{ activityId: item.id, coordinates: item.coordinates }] : [],
    activityPage: { page: 0, pageSize: 25, totalCount: shown ? 1 : 0, items: shown ? [item] : [], assetNames: { 'A-1': 'Power cabinet' } },
  };
}

function delayed<T>() {
  let resolve!: (value: T) => void;
  const promise = new Promise<T>((done) => { resolve = done; });
  return { promise, resolve };
}

function setup() {
  const native = createDesktopService(vi.fn());
  const workspace = vi.fn(native.workspace).mockImplementation(async (scope) => snapshot(scope));
  const page = vi.fn(native.page).mockImplementation(async (scope, opts) => ({
    scope, result: { ...snapshot(scope).activityPage, page: opts.page },
  }));
  const service = {
    ...native, datasetInfo: vi.fn(native.datasetInfo).mockResolvedValue(info), workspace, page,
  };
  return { service, store: createWorkbenchStore(service) };
}

describe('desktop workbench', () => {
  it('keeps the newest revisioned workspace when requests finish out of order', async () => {
    const { store, service } = setup();
    await store.getState().initialize();
    const pending = delayed<Workspace>();
    service.workspace.mockImplementationOnce(() => pending.promise);
    const older = store.getState().applyFilter({ ...clearFilter, regionCodes: ['ID-JK'] });
    const olderScope = service.workspace.mock.calls.at(-1)![0];
    await store.getState().applyFilter({ ...clearFilter, categories: ['inspection'] });
    const latest = store.getState().snapshot;
    pending.resolve(snapshot(olderScope, false));
    await older;
    expect(store.getState().snapshot).toBe(latest);
    expect(latest?.filter.categories).toEqual(['inspection']);
  });

  it('rejects an old table response without changing workspace totals', async () => {
    const { store, service } = setup();
    await store.getState().initialize();
    const pending = delayed<Awaited<ReturnType<typeof service.page>>>();
    service.page.mockImplementationOnce(() => pending.promise);
    const old = store.getState().requestTable({ ...defaultTable, search: 'Power' });
    const [scope] = service.page.mock.calls.at(-1)!;
    await store.getState().requestTable({ ...defaultTable, search: 'Jakarta', page: 1 });
    pending.resolve({ scope, result: snapshot(scope).activityPage });
    await old;
    expect(store.getState().table?.page).toBe(1);
    expect(store.getState().snapshot?.summary.activityCount).toBe(1);
    expect(store.getState().snapshot?.filter).toEqual(clearFilter);
  });

  it('preserves the active workspace during failed import and activates only after apply', async () => {
    const { store, service } = setup();
    await store.getState().initialize();
    const before = store.getState().snapshot;
    service.preview = vi.fn(service.preview).mockRejectedValueOnce(new Error('bad file'))
      .mockResolvedValue({ status: 'ready', previewId: 3, baseRevision: 1, summary: info.summary });
    service.commit = vi.fn(service.commit).mockResolvedValue({ ...info, datasetRevision: 2 });
    await store.getState().previewImport();
    expect(store.getState().snapshot).toBe(before);
    expect(store.getState().notice?.kind).toBe('error');
    await store.getState().previewImport();
    expect(store.getState().dataset?.datasetRevision).toBe(1);
    await store.getState().applyImport();
    expect(store.getState().dataset?.datasetRevision).toBe(2);
    expect(store.getState().snapshot?.datasetRevision).toBe(2);
    expect(store.getState().preview).toBeNull();
  });

  it('clears a selected activity only when the applied scope excludes it', async () => {
    const { store, service } = setup();
    await store.getState().initialize();
    service.detail = vi.fn(service.detail).mockImplementation(async (scope) => ({
      scope, result: {
        type: 'activity', activity: item,
        asset: { id: 'A-1', name: 'Power cabinet', facilityId: 'F-1', regionCode: 'ID-JK', coordinates: item.coordinates },
        facility: { id: 'F-1', name: 'Jakarta service hub', regionCode: 'ID-JK', coordinates: item.coordinates },
      },
    }));
    await store.getState().select({ type: 'activity', id: item.id });
    expect(store.getState().snapshot?.filter).toEqual(clearFilter);
    await store.getState().applyFilter({ ...clearFilter, categories: ['inspection'] });
    expect(store.getState().selection?.id).toBe(item.id);
    service.workspace.mockImplementationOnce(async (scope) => snapshot(scope, false));
    await store.getState().applyFilter({ ...clearFilter, categories: ['inventory-check'] });
    expect(store.getState().selection).toBeNull();
    expect(store.getState().detail).toBeNull();
  });

  it('turns the inclusive date field into the next Jakarta calendar boundary', () => {
    expect(formFilter({ from: '2024-02-01', through: '2024-02-29', category: 'inspection', region: 'ID-JK' }))
      .toEqual({ startInclusive: '2024-02-01', endExclusive: '2024-03-01', categories: ['inspection'], regionCodes: ['ID-JK'] });
  });

  it('validates response shape at the IPC boundary and accepts PNG data URLs', async () => {
    await expect(createDesktopService(async () => ({})).datasetInfo()).rejects.toMatchObject({ code: 'unexpected_response' });
    expect(Array.from(pngBytes('data:image/png;base64,iVBORw0KGgo='))).toEqual([137, 80, 78, 71, 13, 10, 26, 10]);
    expect(() => pngBytes('data:image/jpeg;base64,AAAA')).toThrow('PNG');
  });
});
