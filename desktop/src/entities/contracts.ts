import { z } from 'zod'

const count = z.number().int().nonnegative()
const coordinates = z.object({ longitude: z.number().min(-180).max(180), latitude: z.number().min(-90).max(90) })
const metadata = z.object({
  schemaVersion: z.literal(1), datasetId: z.string(), datasetVersion: count, label: z.string(),
  synthetic: z.boolean(), provenance: z.string(), timeZone: z.literal('Asia/Jakarta'),
})
const datasetSummary = z.object({
  metadata, activityCount: count, assetCount: count, facilityCount: count, relationshipCount: count,
  firstDate: z.string().nullable(), lastDate: z.string().nullable(),
})
const datasetInfo = z.object({
  datasetRevision: count, summary: datasetSummary, categories: z.array(z.string()),
  regionNames: z.record(z.string(), z.string()),
})
const filter = z.object({
  startInclusive: z.string().nullable(), endExclusive: z.string().nullable(),
  categories: z.array(z.string()), regionCodes: z.array(z.string()),
})
const scope = z.object({ datasetRevision: count, queryId: z.string(), filter })
const status = z.enum(['completed', 'scheduled', 'needs-review'])
const activity = z.object({
  id: z.string(), assetId: z.string(), timestamp: z.string(), regionCode: z.string(),
  category: z.string(), status, coordinates, value: z.number(), unit: z.string(),
})
const facility = z.object({ id: z.string(), name: z.string(), regionCode: z.string(), coordinates })
const asset = facility.extend({ facilityId: z.string() })
const activityPage = z.object({
  page: count, pageSize: z.number().int().min(1).max(100), totalCount: count,
  items: z.array(activity).max(100), assetNames: z.record(z.string(), z.string()),
})
const group = z.object({ key: z.string(), count })
const endpoint = z.object({ type: z.enum(['asset', 'facility']), id: z.string() })
const graphNode = z.object({
  id: z.string(), entity: endpoint, label: z.string(), degree: count, degreeCentrality: z.number(),
  position: z.object({ x: z.number(), y: z.number() }),
})
const graph = z.object({
  nodes: z.array(graphNode),
  edges: z.array(z.object({
    id: z.string(), source: z.string(), target: z.string(),
    kind: z.enum(['shared-service', 'coordination']), weight: z.number().positive(),
  })),
})
const workspace = scope.extend({
  summary: z.object({
    activityCount: count, activeAssetCount: count, regionCount: count, relationshipCount: count,
    comparison: z.object({ previousCount: count, absoluteChange: z.number().int(), percentChange: z.number().nullable() }).nullable(),
  }),
  categories: z.array(group), regions: z.array(group),
  trend: z.array(z.object({ date: z.string(), count })),
  valueTotals: z.array(z.object({ unit: z.string(), total: z.number().nullable() })).optional(),
  markers: z.array(z.object({ activityId: z.string(), coordinates })),
  graph, activityPage,
})
const detail = z.discriminatedUnion('type', [
  z.object({ type: z.literal('activity'), activity, asset, facility }),
  z.object({ type: z.literal('asset'), asset, facility }),
  z.object({ type: z.literal('facility'), facility }),
])
const scopedPage = z.object({ scope, result: activityPage })
const scopedDetail = z.object({ scope, result: detail })
const scopedNodeDetail = z.object({
  scope,
  result: z.object({ node: graphNode, neighbors: z.array(graphNode), componentSize: count }),
})
const comparisonSide = z.object({
  summary: workspace.shape.summary,
  trend: workspace.shape.trend,
  categories: workspace.shape.categories,
  regions: workspace.shape.regions,
  valueTotals: workspace.shape.valueTotals.default([]),
})
const comparisonResponse = z.object({
  datasetRevision: count,
  requestId: z.string(),
  primary: comparisonSide,
  secondary: comparisonSide,
})
const cancelled = z.object({ status: z.literal('cancelled') })
const importResult = z.discriminatedUnion('status', [
  cancelled,
  z.object({
    status: z.literal('ready'), previewId: count, baseRevision: count, summary: datasetSummary,
  }),
])
const csvExport = z.discriminatedUnion('status', [
  cancelled, z.object({ status: z.literal('saved'), rowCount: count, scope }),
])
const pngExport = z.discriminatedUnion('status', [
  cancelled, z.object({ status: z.literal('saved') }),
])

export const schemas = {
  datasetInfo, workspace, comparisonResponse, scopedPage, scopedDetail, scopedNodeDetail, importResult, csvExport, pngExport,
}

export type DatasetInfo = z.infer<typeof datasetInfo>
export type DatasetSummary = z.infer<typeof datasetSummary>
export type Filter = z.infer<typeof filter>
export type Scope = z.infer<typeof scope>
export type Workspace = z.infer<typeof workspace>
export type ComparisonSide = z.infer<typeof comparisonSide>
export type ComparisonResponse = z.infer<typeof comparisonResponse>
export type Activity = z.infer<typeof activity>
export type ActivityPage = z.infer<typeof activityPage>
export type RecordDetail = z.infer<typeof detail>
export type NodeDetail = z.infer<typeof scopedNodeDetail>
export type GraphNode = z.infer<typeof graphNode>
export type Endpoint = z.infer<typeof endpoint>
export type Preview = Extract<z.infer<typeof importResult>, { status: 'ready' }>
export type Selection = { type: RecordDetail['type']; id: string }
export type ChartKind = 'trend' | 'categories'
export type SortColumn = 'timestamp' | 'activityId' | 'asset' | 'region' | 'category' | 'status' | 'value'
export type Sort = { column: SortColumn; direction: 'asc' | 'desc' }
export type TableOptions = { page: number; pageSize: number; search: string; sort: Sort }
