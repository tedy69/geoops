import { createStore } from 'zustand/vanilla';
import {
  createDesktopService, DesktopError, type ActivityPage, type ChartKind, type ComparisonResponse, type DatasetInfo,
  type DesktopService, type Filter, type NodeDetail, type Preview, type RecordDetail, type Scope, type Selection,
  type TableOptions, type Workspace,
} from '../services/desktop';
import { formatCount } from '../shared/lib/format';

export const clearFilter: Filter = { startInclusive: null, endExclusive: null, categories: [], regionCodes: [] };
export const defaultTable: TableOptions = { page: 0, pageSize: 25, search: '', sort: { column: 'timestamp', direction: 'desc' } };
type Status = 'idle' | 'loading' | 'ready' | 'error';
type FileAction = 'preview' | 'commit' | 'discard' | 'csv' | 'png' | 'restore';
export type Notice = { kind: 'error' | 'info'; message: string };

type Workbench = {
  dataset: DatasetInfo | null;
  snapshot: Workspace | null;
  requestedFilter: Filter;
  workspaceStatus: Status;
  workspaceError: string | null;
  table: ActivityPage | null;
  tableOptions: TableOptions;
  tableStatus: Status;
  tableError: string | null;
  selection: Selection | null;
  detail: RecordDetail | null;
  detailStatus: Status;
  detailError: string | null;
  nodeDetail: NodeDetail['result'] | null;
  nodeDetailStatus: Status;
  nodeDetailError: string | null;
  preview: Preview | null;
  fileAction: FileAction | null;
  notice: Notice | null;
  comparison: ComparisonResponse | null;
  comparisonStatus: Status;
  comparisonError: string | null;
  initialize(): Promise<void>;
  retryWorkspace(): Promise<void>;
  applyFilter(filter: Filter): Promise<void>;
  requestTable(options: TableOptions): Promise<void>;
  select(selection: Selection): Promise<void>;
  closeSelection(): void;
  previewImport(): Promise<void>;
  applyImport(): Promise<void>;
  discardImport(): Promise<void>;
  restoreDemo(): Promise<void>;
  exportCsv(): Promise<void>;
  exportPng(chart: ChartKind, bytes: Uint8Array): Promise<void>;
  compare(primary: Filter, secondary: Filter): Promise<void>;
  clearComparison(): void;
  dismissNotice(): void;
  showFileError(message: string): void;
};

const message = (error: unknown) => error instanceof DesktopError ? error.message : 'GeoOps could not complete the request. Try again.';
const sameScope = (a: Scope, b: Scope) => a.datasetRevision === b.datasetRevision && a.queryId === b.queryId;
const snapshotScope = ({ datasetRevision, queryId, filter }: Workspace): Scope => ({ datasetRevision, queryId, filter });
const standardPage = ({ page, pageSize, search, sort }: TableOptions) =>
  page === 0 && pageSize === defaultTable.pageSize && !search && sort.column === 'timestamp' && sort.direction === 'desc';

function visible(snapshot: Workspace, selection: Selection) {
  if (selection.type === 'activity') return snapshot.markers.some(({ activityId }) => activityId === selection.id);
  return snapshot.graph.nodes.some(({ entity }) => entity.type === selection.type && entity.id === selection.id);
}

export function createWorkbenchStore(service: DesktopService) {
  let workspaceRequest = 0;
  let pageRequest = 0;
  let detailRequest = 0;
  let comparisonRequest = 0;
  let reloadDataset = false;

  return createStore<Workbench>((set, get) => {
    async function loadWorkspace(dataset: DatasetInfo, filter: Filter) {
      const request = ++workspaceRequest;
      ++pageRequest;
      ++detailRequest;
      reloadDataset = false;
      set({ requestedFilter: filter, workspaceStatus: 'loading', workspaceError: null });
      const scope: Scope = { datasetRevision: dataset.datasetRevision, queryId: `workspace-${request}`, filter };
      try {
        const snapshot = await service.workspace(scope);
        if (request !== workspaceRequest) return;
        if (!sameScope(snapshot, scope)) throw new DesktopError('scope', 'GeoOps received an older workspace. Try again.');
        const { selection, detail, tableOptions } = get();
        const retained = selection && visible(snapshot, selection) ? selection : null;
        const options = { ...tableOptions, page: 0 };
        set({
          snapshot, workspaceStatus: 'ready', workspaceError: null, tableOptions: options,
          table: standardPage(options) ? snapshot.activityPage : null,
          tableStatus: standardPage(options) ? 'ready' : 'loading', tableError: null,
          selection: retained, detail: retained ? detail : null,
          detailStatus: retained && detail ? 'ready' : 'idle', detailError: null,
          nodeDetail: null, nodeDetailStatus: 'idle', nodeDetailError: null,
        });
        if (!standardPage(options)) void get().requestTable(options);
        if (retained) void get().select(retained);
      } catch (error) {
        if (request === workspaceRequest) {
          reloadDataset = error instanceof DesktopError && error.code === 'stale_revision';
          set({ workspaceStatus: 'error', workspaceError: message(error) });
        }
      }
    }

    async function activate(dataset: DatasetInfo) {
      comparisonRequest += 1;
      set({
        dataset, snapshot: null, preview: null, selection: null, detail: null, detailStatus: 'idle', detailError: null,
        nodeDetail: null, nodeDetailStatus: 'idle', nodeDetailError: null,
        table: null, tableOptions: defaultTable, tableStatus: 'idle', tableError: null,
        comparison: null, comparisonStatus: 'idle', comparisonError: null,
      });
      await loadWorkspace(dataset, clearFilter);
    }

    async function fileTask(action: FileAction, run: () => Promise<void>) {
      if (get().fileAction) return;
      set({ fileAction: action, notice: null });
      try { await run(); }
      catch (error) { set({ notice: { kind: 'error', message: message(error) } }); }
      finally { set({ fileAction: null }); }
    }

    const notice = (text: string) => set({ notice: { kind: 'info', message: text } });

    return {
      dataset: null, snapshot: null, requestedFilter: clearFilter, workspaceStatus: 'idle', workspaceError: null,
      table: null, tableOptions: defaultTable, tableStatus: 'idle', tableError: null,
      selection: null, detail: null, detailStatus: 'idle', detailError: null,
      nodeDetail: null, nodeDetailStatus: 'idle', nodeDetailError: null, preview: null, fileAction: null, notice: null,
      comparison: null, comparisonStatus: 'idle', comparisonError: null,

      async initialize() {
        if (get().workspaceStatus === 'loading') return;
        const request = ++workspaceRequest;
        set({ workspaceStatus: 'loading', workspaceError: null });
        try {
          const dataset = await service.datasetInfo();
          if (request === workspaceRequest) await activate(dataset);
        } catch (error) {
          if (request === workspaceRequest) set({ workspaceStatus: 'error', workspaceError: message(error) });
        }
      },

      async applyFilter(filter) {
        const { dataset, fileAction } = get();
        if (dataset && fileAction !== 'commit' && fileAction !== 'restore') await loadWorkspace(dataset, filter);
      },

      async retryWorkspace() {
        const { dataset, requestedFilter } = get();
        if (!dataset || reloadDataset) await get().initialize();
        else await loadWorkspace(dataset, requestedFilter);
      },

      async requestTable(options) {
        const { snapshot, workspaceStatus } = get();
        if (!snapshot || workspaceStatus !== 'ready') return;
        const request = ++pageRequest;
        const scope = snapshotScope(snapshot);
        set({ tableOptions: options, tableStatus: 'loading', tableError: null });
        try {
          const response = await service.page(scope, options);
          if (request !== pageRequest) return;
          if (!sameScope(response.scope, scope)) throw new DesktopError('scope', 'GeoOps received an older table page. Try again.');
          set({ table: response.result, tableStatus: 'ready' });
        } catch (error) {
          if (request === pageRequest) set({ tableStatus: 'error', tableError: message(error) });
        }
      },

      async select(selection) {
        const { snapshot, workspaceStatus } = get();
        if (!snapshot || workspaceStatus !== 'ready') return;
        const request = ++detailRequest;
        const scope = snapshotScope(snapshot);
        const hasNode = selection.type !== 'activity';
        set({
          selection, detail: null, detailStatus: 'loading', detailError: null,
          nodeDetail: null, nodeDetailStatus: hasNode ? 'loading' : 'idle', nodeDetailError: null,
        });
        try {
          const response = await service.detail(scope, selection);
          if (request !== detailRequest) return;
          if (!sameScope(response.scope, scope)) throw new DesktopError('scope', 'GeoOps received older record details. Try again.');
          set({ detail: response.result, detailStatus: 'ready' });
        } catch (error) {
          if (request === detailRequest) set({ detailStatus: 'error', detailError: message(error) });
        }
        if (selection.type === 'activity') return;
        try {
          const response = await service.nodeDetail(scope, { type: selection.type, id: selection.id });
          if (request !== detailRequest) return;
          if (!sameScope(response.scope, scope)) throw new DesktopError('scope', 'GeoOps received older network details. Try again.');
          set({ nodeDetail: response.result, nodeDetailStatus: 'ready' });
        } catch (error) {
          if (request === detailRequest) set({ nodeDetailStatus: 'error', nodeDetailError: message(error) });
        }
      },

      closeSelection() {
        ++detailRequest;
        set({
          selection: null, detail: null, detailStatus: 'idle', detailError: null,
          nodeDetail: null, nodeDetailStatus: 'idle', nodeDetailError: null,
        });
      },

      async previewImport() {
        const { dataset } = get();
        if (!dataset) return;
        await fileTask('preview', async () => {
          const result = await service.preview(dataset.datasetRevision);
          if (result.status === 'cancelled') notice('Import cancelled.');
          else set({ preview: result });
        });
      },

      async applyImport() {
        const { preview } = get();
        if (!preview) return;
        await fileTask('commit', async () => {
          const dataset = await service.commit(preview);
          await activate(dataset);
          notice(`Imported ${formatCount(dataset.summary.activityCount)} activities.`);
        });
      },

      async discardImport() {
        const { preview } = get();
        if (!preview || get().fileAction) return;
        await fileTask('discard', async () => {
          try {
            await service.discard(preview);
            notice('Import discarded.');
          } finally {
            set({ preview: null });
          }
        });
      },

      async restoreDemo() {
        const { dataset } = get();
        if (!dataset) return;
        await fileTask('restore', async () => {
          await activate(await service.loadDefault(dataset.datasetRevision));
          notice('Bundled demo restored.');
        });
      },

      async exportCsv() {
        const { snapshot, workspaceStatus } = get();
        if (!snapshot || workspaceStatus !== 'ready') return;
        await fileTask('csv', async () => {
          const result = await service.exportCsv(snapshotScope(snapshot));
          notice(result.status === 'cancelled' ? 'CSV save cancelled.' : `Saved ${formatCount(result.rowCount)} activities to CSV.`);
        });
      },

      async exportPng(chart, bytes) {
        const { snapshot, workspaceStatus } = get();
        if (!snapshot || workspaceStatus !== 'ready') return;
        await fileTask('png', async () => {
          const result = await service.exportPng(snapshotScope(snapshot), chart, bytes);
          notice(result.status === 'cancelled' ? 'PNG save cancelled.' : 'Chart saved as PNG.');
        });
      },

      async compare(primary, secondary) {
        const { dataset } = get();
        if (!dataset) return;
        const request = ++comparisonRequest;
        const requestId = `compare-${request}`;
        set({ comparisonStatus: 'loading', comparisonError: null });
        try {
          const response = await service.compare(dataset.datasetRevision, requestId, primary, secondary);
          if (request !== comparisonRequest) return;
          if (response.datasetRevision !== dataset.datasetRevision || response.requestId !== requestId) {
            throw new DesktopError('scope', 'GeoOps received an older comparison. Try again.');
          }
          set({ comparison: response, comparisonStatus: 'ready', comparisonError: null });
        } catch (error) {
          if (request === comparisonRequest) {
            set({ comparisonStatus: 'error', comparisonError: message(error) });
          }
        }
      },

      clearComparison() {
        comparisonRequest += 1;
        set({ comparison: null, comparisonStatus: 'idle', comparisonError: null });
      },

      dismissNotice: () => set({ notice: null }),
      showFileError: (text) => set({ notice: { kind: 'error', message: text } }),
    };
  });
}

export const workbenchStore = createWorkbenchStore(createDesktopService());
