import { invoke } from '@tauri-apps/api/core';
import { z } from 'zod';
import {
  schemas, type ChartKind, type Endpoint, type Filter, type Preview, type Scope, type Selection, type TableOptions,
} from '../entities/contracts';

export type {
  Activity, ActivityPage, ChartKind, ComparisonResponse, ComparisonSide, DatasetInfo, DatasetSummary, Endpoint,
  Filter, GraphNode, NodeDetail, Preview, RecordDetail, Scope, Selection, Sort, SortColumn, TableOptions, Workspace,
} from '../entities/contracts';

export class DesktopError extends Error {
  constructor(readonly code: string, message: string) {
    super(message);
  }
}

const serviceError = z.object({ code: z.string(), message: z.string().max(400) });
type Invoke = (command: string, args?: Record<string, unknown>) => Promise<unknown>;

export function createDesktopService(call: Invoke = invoke) {
  async function read<T>(command: string, schema: z.ZodType<T>, args?: Record<string, unknown>): Promise<T> {
    let payload: unknown;
    try {
      payload = await call(command, args);
    } catch (error) {
      const safe = serviceError.safeParse(error);
      if (safe.success) throw new DesktopError(safe.data.code, safe.data.message);
      throw new DesktopError('connection', 'GeoOps could not reach the desktop backend. Open the desktop app and try again.');
    }
    const parsed = schema.safeParse(payload);
    if (!parsed.success) throw new DesktopError('unexpected_response', 'GeoOps could not read the desktop response. Try again.');
    return parsed.data;
  }

  return {
    datasetInfo: () => read('dataset_info', schemas.datasetInfo),
    loadDefault: (expectedRevision: number) => read('load_default_dataset', schemas.datasetInfo, { expectedRevision }),
    workspace: (scope: Scope) => read('query_workspace', schemas.workspace, { scope }),
    compare: (datasetRevision: number, requestId: string, primary: Filter, secondary: Filter) =>
      read('compare_workspaces', schemas.comparisonResponse, { datasetRevision, requestId, primary, secondary }),
    page: (scope: Scope, options: TableOptions) => read('query_activity_page', schemas.scopedPage, { scope, options }),
    detail: (scope: Scope, selection: Selection) => read('get_record_detail', schemas.scopedDetail, { scope, selection }),
    nodeDetail: (scope: Scope, node: Endpoint) => read('get_node_detail', schemas.scopedNodeDetail, { scope, node }),
    preview: (expectedRevision: number) => read('preview_import', schemas.importResult, { expectedRevision }),
    commit: ({ previewId, baseRevision }: Preview) => read('commit_import', schemas.datasetInfo, { previewId, baseRevision }),
    discard: ({ previewId, baseRevision }: Preview) => read('discard_import', schemas.datasetInfo, { previewId, baseRevision }),
    exportCsv: (scope: Scope) => read('export_csv', schemas.csvExport, { scope, options: {} }),
    exportPng: (scope: Scope, chart: ChartKind, bytes: Uint8Array) => read(
      'save_chart_png', schemas.pngExport, { scope, chart, bytes: Array.from(bytes) },
    ),
  };
}

export type DesktopService = ReturnType<typeof createDesktopService>;
