import { flexRender, getCoreRowModel, useReactTable, type ColumnDef } from '@tanstack/react-table';
import { ArrowDown, ArrowUp, ArrowUpDown, Check, ChevronLeft, ChevronRight, CircleAlert, Clock3, Search, X } from 'lucide-react';
import { useEffect, useLayoutEffect, useRef, useState } from 'react';
import { useStore } from 'zustand';
import type { Activity, RecordDetail, Selection, SortColumn } from '../../services/desktop';
import { formatCount, labelSlug, shortTimestamp, timestamp } from '../../shared/format';
import { Button } from '../../shared/ui';
import type { createWorkbenchStore } from '../../stores/workbench';

type Store = ReturnType<typeof createWorkbenchStore>;
const emptyRows: Activity[] = [];
const columns: ColumnDef<Activity>[] = [
  { id: 'activityId', accessorKey: 'id', header: 'Record' },
  { id: 'timestamp', accessorKey: 'timestamp', header: 'Date (WIB)' },
  { id: 'asset', accessorKey: 'assetId', header: 'Asset' },
  { id: 'category', accessorKey: 'category', header: 'Category' },
  { id: 'status', accessorKey: 'status', header: 'Status' },
];
const columnKeys = new Set<string>(['activityId', 'timestamp', 'asset', 'category', 'status']);
const sortable = (key: string): key is SortColumn => columnKeys.has(key);
const statusIcon = { completed: Check, scheduled: Clock3, 'needs-review': CircleAlert };

export function Records({ store }: { store: Store }) {
  const table = useStore(store, (state) => state.table);
  const options = useStore(store, (state) => state.tableOptions);
  const tableStatus = useStore(store, (state) => state.tableStatus);
  const tableError = useStore(store, (state) => state.tableError);
  const workspaceStatus = useStore(store, (state) => state.workspaceStatus);
  const selection = useStore(store, (state) => state.selection);
  const [searchDraft, setSearchDraft] = useState(options.search);
  const originButton = useRef<HTMLButtonElement | null>(null);
  const searchInput = useRef<HTMLInputElement>(null);
  const originalRecord = useRef<string | null>(null);
  const blocked = workspaceStatus !== 'ready';

  useEffect(() => {
    if (blocked || searchDraft === options.search) return;
    const timer = setTimeout(() => { void store.getState().requestTable({ ...options, page: 0, search: searchDraft }); }, 230);
    return () => clearTimeout(timer);
  }, [blocked, options, searchDraft, store]);

  useEffect(() => {
    if (!selection && originButton.current) {
      (originButton.current.isConnected ? originButton.current : searchInput.current)?.focus({ preventScroll: true });
      originButton.current = null;
      originalRecord.current = null;
    }
  }, [selection]);

  const instance = useReactTable({
    data: table?.items ?? emptyRows, columns, getRowId: (row) => row.id,
    getCoreRowModel: getCoreRowModel(), manualSorting: true, manualPagination: true,
    state: { sorting: [{ id: options.sort.column, desc: options.sort.direction === 'desc' }] },
  });

  const busy = blocked || tableStatus === 'loading';
  const first = table?.totalCount && table.items.length ? table.page * table.pageSize + 1 : 0;
  const last = first ? first + (table?.items.length ?? 0) - 1 : 0;
  const requestPage = (page: number) => store.getState().requestTable({ ...options, page });
  const sort = (id: string) => {
    if (!sortable(id)) return;
    const direction = options.sort.column === id && options.sort.direction === 'asc' ? 'desc' : 'asc';
    void store.getState().requestTable({ ...options, page: 0, sort: { column: id, direction } });
  };

  return (
    <div className="records-content">
      <form className="record-tools" role="search" aria-label="Search activities" onSubmit={(event) => {
        event.preventDefault();
        if (!blocked && searchDraft !== options.search) void store.getState().requestTable({ ...options, page: 0, search: searchDraft });
      }}>
        <label htmlFor="record-search">Search records</label>
        <div className="search-field">
          <Search size={15} aria-hidden />
          <input id="record-search" ref={searchInput} value={searchDraft} onChange={(event) => setSearchDraft(event.target.value)}
            type="search" maxLength={160} placeholder="Record, asset, category or region" disabled={blocked} />
          {searchDraft && <Button variant="ghost" className="icon-control" aria-label="Clear record search" onClick={() => {
            setSearchDraft('');
            void store.getState().requestTable({ ...options, page: 0, search: '' });
            searchInput.current?.focus();
          }} disabled={blocked}><X size={14} aria-hidden /></Button>}
        </div>
      </form>
      <div className="table-scroll" aria-busy={busy} tabIndex={0} role="region" aria-label="Scrollable activity records">
        <table className="record-table" aria-label="Activity records">
          <colgroup><col className="id-col" /><col className="date-col" /><col className="asset-col" /><col className="category-col" /><col className="status-col" /></colgroup>
          <thead>{instance.getHeaderGroups().map((group) => <tr key={group.id}>{group.headers.map((header) => {
            const order = header.column.getIsSorted();
            const SortIcon = order === 'asc' ? ArrowUp : order === 'desc' ? ArrowDown : ArrowUpDown;
            return (
              <th key={header.id} scope="col" aria-sort={order === 'asc' ? 'ascending' : order === 'desc' ? 'descending' : undefined}>
                <button type="button" onClick={() => sort(header.column.id)} disabled={busy}
                  aria-label={`Sort by ${String(header.column.columnDef.header)}`}>
                  {flexRender(header.column.columnDef.header, header.getContext())}<SortIcon size={12} aria-hidden />
                </button>
              </th>
            );
          })}</tr>)}</thead>
          <tbody>{instance.getRowModel().rows.map(({ original: row }) => {
            const selected = selection?.type === 'activity' && selection.id === row.id;
            const asset = table?.assetNames[row.assetId] ?? row.assetId;
            const StatusIcon = statusIcon[row.status];
            return <tr key={row.id} data-selected={selected || undefined}>
              <td><button className="record-link" type="button" disabled={blocked} aria-current={selected ? 'true' : undefined}
                aria-label={`Open record ${row.id}`} onClick={(event) => {
                  originButton.current = event.currentTarget;
                  originalRecord.current = row.id;
                  void store.getState().select({ type: 'activity', id: row.id });
                }}>{row.id}</button></td>
              <td><time dateTime={row.timestamp} title={timestamp(row.timestamp)}>{shortTimestamp(row.timestamp)}</time></td>
              <td className="truncate-cell" title={asset}>{asset}</td>
              <td className="truncate-cell" title={labelSlug(row.category)}>{labelSlug(row.category)}</td>
              <td title={labelSlug(row.status)}><span className="record-status"><StatusIcon size={13} aria-hidden />
                <span>{labelSlug(row.status)}</span></span></td>
            </tr>;
          })}</tbody>
        </table>
        {tableStatus === 'error' && <div className="table-message" role="alert">{tableError}
          <Button onClick={() => { void store.getState().requestTable(options); }}>Retry records</Button>
        </div>}
        {tableStatus === 'loading' && !table && <p role="status" className="table-message">Loading records…</p>}
        {tableStatus === 'ready' && !table?.items.length && <p className="table-message">
          {options.search ? 'No records match this search.' : 'No records match this scope.'}
        </p>}
      </div>
      <footer className="record-footer">
        <span aria-live="polite">{tableStatus === 'loading' ? 'Updating records…' :
          first ? `${formatCount(first)}–${formatCount(last)} of ${formatCount(table?.totalCount ?? 0)}` : '0 records'}</span>
        <div className="flex gap-1">
          <Button className="icon-control" aria-label="Previous page" title="Previous page" disabled={busy || !table?.page}
            onClick={() => { void requestPage((table?.page ?? 0) - 1); }}><ChevronLeft size={17} aria-hidden /></Button>
          <Button className="icon-control" aria-label="Next page" title="Next page" disabled={busy || !table || last >= table.totalCount}
            onClick={() => { void requestPage((table?.page ?? 0) + 1); }}><ChevronRight size={17} aria-hidden /></Button>
        </div>
      </footer>
      {selection && <Inspector store={store} selection={selection} originalRecord={originalRecord.current} />}
    </div>
  );
}

function Inspector({ store, selection, originalRecord }: { store: Store; selection: Selection; originalRecord: string | null }) {
  const detail = useStore(store, (state) => state.detail);
  const detailStatus = useStore(store, (state) => state.detailStatus);
  const detailError = useStore(store, (state) => state.detailError);
  const dataset = useStore(store, (state) => state.dataset);
  const closeRef = useRef<HTMLButtonElement>(null);
  useLayoutEffect(() => { closeRef.current?.focus({ preventScroll: true }); }, []);
  const close = () => store.getState().closeSelection();
  return <aside className="inspector" aria-label={labelSlug(selection.type) + ' details'} onKeyDown={(event) => {
    if (event.key === 'Escape') { event.stopPropagation(); close(); }
  }}>
    <header className="inspector-header">
      <div><p>{labelSlug(selection.type)} details</p><h3>{selection.id}</h3></div>
      <Button ref={closeRef} className="icon-control" variant="ghost" aria-label="Close record inspector" onClick={close}><X size={17} aria-hidden /></Button>
    </header>
    <div className="inspector-body">
      {detailStatus === 'loading' && <p role="status">Loading details…</p>}
      {detailStatus === 'error' && <div role="alert" className="table-message">{detailError}
        <Button onClick={() => { void store.getState().select(selection); }}>Retry details</Button></div>}
      {detail && <DetailFields detail={detail} names={dataset?.regionNames ?? {}} />}
      {detail?.type === 'activity' && <Button onClick={() => { void store.getState().select({ type: 'asset', id: detail.asset.id }); }}>View asset</Button>}
      {detail?.type === 'asset' && originalRecord && <Button onClick={() => { void store.getState().select({ type: 'activity', id: originalRecord }); }}>Back to record</Button>}
    </div>
  </aside>;
}

function DetailFields({ detail, names }: { detail: RecordDetail; names: Record<string, string> }) {
  const location = detail.type === 'activity' ? detail.activity : detail.type === 'asset' ? detail.asset : detail.facility;
  const fields: [string, string][] = [];
  if (detail.type === 'activity') {
    const record = detail.activity;
    fields.push(['Time', timestamp(record.timestamp)], ['Category', labelSlug(record.category)], ['Status', labelSlug(record.status)],
      ['Value', `${formatCount(record.value)} ${record.unit}`]);
  }
  if (detail.type !== 'facility') fields.push(['Asset', detail.asset.name]);
  fields.push(['Facility', detail.facility.name], ['Region', names[location.regionCode] ?? location.regionCode],
    ['Coordinates', `${location.coordinates.latitude.toFixed(5)}, ${location.coordinates.longitude.toFixed(5)}`]);
  return <dl className="inspector-fields">{fields.map(([key, value]) => <div key={key}><dt>{key}</dt><dd>{value}</dd></div>)}</dl>;
}
