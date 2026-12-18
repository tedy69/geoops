import { flexRender, getCoreRowModel, useReactTable, type ColumnDef } from '@tanstack/react-table';
import { ArrowDown, ArrowUp, ArrowUpDown, ChevronLeft, ChevronRight, Columns3, Search, SearchX, Table2, X } from 'lucide-react';
import { useEffect, useLayoutEffect, useRef, useState } from 'react';
import { useStore } from 'zustand';
import type { Activity, SortColumn } from '@/entities/contracts';
import { formatCount, labelSlug, shortTimestamp, timestamp } from '@/shared/lib/format';
import { Button } from '@/shared/components/ui/button';
import { Empty, EmptyDescription, EmptyHeader, EmptyMedia, EmptyTitle } from '@/shared/components/ui/empty';
import { Input } from '@/shared/components/ui/input';
import { Skeleton } from '@/shared/components/ui/skeleton';
import { Popover, PopoverContent, PopoverTrigger } from '@/shared/components/ui/popover';
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/shared/components/ui/table';
import type { createWorkbenchStore } from '@/stores/workbench';
import { IconButton } from '@/shared/components/layout/IconButton';
import { Widget, WidgetFooter } from '@/shared/components/layout/Widget';
import { RecordInspector } from './RecordInspector';
import { statusIcons } from './status';

type Store = ReturnType<typeof createWorkbenchStore>;
const emptyRows: Activity[] = [];
const columns: ColumnDef<Activity>[] = [
  { id: 'activityId', accessorKey: 'id', header: 'Record' },
  { id: 'timestamp', accessorKey: 'timestamp', header: 'Date (WIB)' },
  { id: 'asset', accessorKey: 'assetId', header: 'Asset' },
  { id: 'category', accessorKey: 'category', header: 'Category' },
  { id: 'status', accessorKey: 'status', header: 'Status' },
  { id: 'region', accessorKey: 'regionCode', header: 'Region' },
  { id: 'value', accessorKey: 'value', header: 'Value' },
];
const columnKeys = new Set(columns.map(({ id }) => id));
const sortable = (key: string): key is SortColumn => columnKeys.has(key);
const optionalColumns = [{ id: 'region', label: 'Region' }, { id: 'value', label: 'Value' }] as const;
const valueNumber = new Intl.NumberFormat('en-US', { maximumSignificantDigits: 21 });

export function RecordsPanel({ store, fullscreen, onToggleFullscreen }: {
  store: Store;
  fullscreen: boolean;
  onToggleFullscreen: () => void;
}) {
  const table = useStore(store, (state) => state.table);
  const options = useStore(store, (state) => state.tableOptions);
  const tableStatus = useStore(store, (state) => state.tableStatus);
  const tableError = useStore(store, (state) => state.tableError);
  const workspaceStatus = useStore(store, (state) => state.workspaceStatus);
  const selection = useStore(store, (state) => state.selection);
  const regionNames = useStore(store, (state) => state.dataset?.regionNames);
  const [searchDraft, setSearchDraft] = useState(options.search);
  const [columnChoices, setColumnChoices] = useState<Partial<Record<'region' | 'value', boolean>>>({});
  const originButton = useRef<HTMLButtonElement | null>(null);
  const searchInput = useRef<HTMLInputElement>(null);
  const scrollArea = useRef<HTMLDivElement>(null);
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

  useLayoutEffect(() => {
    if (scrollArea.current) scrollArea.current.scrollTop = 0;
  }, [table]);

  const columnVisibility = {
    region: columnChoices.region ?? (fullscreen || options.sort.column === 'region'),
    value: columnChoices.value ?? (fullscreen || options.sort.column === 'value'),
  };
  const instance = useReactTable({
    data: table?.items ?? emptyRows,
    columns,
    getRowId: (row) => row.id,
    getCoreRowModel: getCoreRowModel(),
    manualSorting: true,
    manualPagination: true,
    state: { columnVisibility, sorting: [{ id: options.sort.column, desc: options.sort.direction === 'desc' }] },
  });

  const busy = blocked || tableStatus === 'loading';
  const loadingRows = !table && busy;
  const first = table?.totalCount && table.items.length ? table.page * table.pageSize + 1 : 0;
  const last = first ? first + (table?.items.length ?? 0) - 1 : 0;
  const pageCount = table ? Math.max(1, Math.ceil(table.totalCount / table.pageSize)) : 1;
  const requestPage = (page: number) => store.getState().requestTable({ ...options, page });
  const sort = (id: string) => {
    if (!sortable(id)) return;
    const direction = options.sort.column === id && options.sort.direction === 'asc' ? 'desc' : 'asc';
    void store.getState().requestTable({ ...options, page: 0, sort: { column: id, direction } });
  };

  const columnAction = (
    <Popover>
      <PopoverTrigger asChild>
        <Button variant="ghost" size="sm" className="h-8 px-2"><Columns3 size={16} aria-hidden /> Columns</Button>
      </PopoverTrigger>
      <PopoverContent aria-label="Record columns" align="end" className="w-40 p-2">
        {optionalColumns.map(({ id, label }) => (
          <label key={id} className="flex min-h-8 cursor-pointer items-center gap-2 rounded-sm px-2 text-[13px] hover:bg-surface-hover">
            <input
              type="checkbox"
              className="size-4 cursor-pointer accent-action-primary"
              checked={columnVisibility[id]}
              onChange={(event) => setColumnChoices({ ...columnChoices, [id]: event.target.checked })}
            />
            {label}
          </label>
        ))}
      </PopoverContent>
    </Popover>
  );

  const content = (
    <div className="relative flex min-h-0 flex-1 flex-col">
      <form
        className="flex shrink-0 items-center gap-2 px-3 py-2"
        role="search"
        aria-label="Search activities"
        onSubmit={(event) => {
          event.preventDefault();
          if (!blocked && searchDraft !== options.search) {
            void store.getState().requestTable({ ...options, page: 0, search: searchDraft });
          }
        }}
      >
        <label htmlFor="record-search" className="sr-only">Search records</label>
        <div className="relative min-w-0 max-w-[22rem] flex-1">
          <Search size={15} className="pointer-events-none absolute top-1/2 left-2.5 -translate-y-1/2 text-text-secondary" aria-hidden />
          <Input
            id="record-search"
            ref={searchInput}
            value={searchDraft}
            onChange={(event) => setSearchDraft(event.target.value)}
            type="search"
            maxLength={160}
            placeholder="Record, asset or region"
            disabled={blocked}
            className="h-8 pr-8 pl-8 text-[13px] [&::-webkit-search-cancel-button]:appearance-none"
          />
          {searchDraft && (
            <IconButton
              label="Clear record search"
              icon={<X size={14} aria-hidden />}
              className="absolute top-1/2 right-0.5 size-7 -translate-y-1/2"
              onClick={() => {
                setSearchDraft('');
                void store.getState().requestTable({ ...options, page: 0, search: '' });
                searchInput.current?.focus();
              }}
              disabled={blocked}
            />
          )}
        </div>
      </form>
      <div
        ref={scrollArea}
        className="table-scroll"
        aria-busy={busy}
        tabIndex={0}
        role="region"
        aria-label="Scrollable activity records"
      >
        <Table className="record-table" aria-label="Activity records">
          <TableHeader>
            {instance.getHeaderGroups().map((group) => (
              <TableRow key={group.id}>
                {group.headers.map((header) => {
                  const order = header.column.getIsSorted();
                  const SortIcon = order === 'asc' ? ArrowUp : order === 'desc' ? ArrowDown : ArrowUpDown;
                  return (
                    <TableHead
                       key={header.id}
                       data-column={header.column.id}
                      scope="col"
                      aria-sort={order === 'asc' ? 'ascending' : order === 'desc' ? 'descending' : undefined}
                    >
                      <button
                        type="button"
                        onClick={() => sort(header.column.id)}
                         disabled={busy}
                         aria-label={`Sort by ${String(header.column.columnDef.header)}`}
                         title={header.column.id === 'value' ? 'Sort by unit, then value' : undefined}
                      >
                        {flexRender(header.column.columnDef.header, header.getContext())}
                        <SortIcon size={12} aria-hidden />
                      </button>
                    </TableHead>
                  );
                })}
              </TableRow>
            ))}
          </TableHeader>
          <TableBody>
            {loadingRows ? Array.from({ length: 8 }, (_, index) => (
              <TableRow key={'skeleton-' + index} aria-hidden>
                 {instance.getVisibleLeafColumns().map(({ id }) => (
                   <TableCell key={id}><Skeleton className="h-4 w-full" /></TableCell>
                ))}
              </TableRow>
            )) : instance.getRowModel().rows.map(({ original: row, getVisibleCells }) => {
              const selected = selection?.type === 'activity' && selection.id === row.id;
              const asset = table?.assetNames[row.assetId] ?? row.assetId;
              const region = regionNames?.[row.regionCode] ?? row.regionCode;
              const value = `${valueNumber.format(row.value)} ${row.unit}`.trim();
              const category = labelSlug(row.category);
              const status = labelSlug(row.status);
              const StatusIcon = statusIcons[row.status];
              const content = {
                activityId: (
                    <button
                      className="record-link"
                      type="button"
                      disabled={blocked}
                      title={row.id}
                      aria-current={selected ? 'true' : undefined}
                      aria-label={`Open record ${row.id}`}
                      onClick={(event) => {
                        originButton.current = event.currentTarget;
                        originalRecord.current = row.id;
                        void store.getState().select({ type: 'activity', id: row.id });
                      }}
                    >
                      {row.id}
                    </button>
                ),
                timestamp: <time dateTime={row.timestamp} title={timestamp(row.timestamp)}>{shortTimestamp(row.timestamp)}</time>,
                asset: <span className="truncate-cell" title={asset}>{asset}</span>,
                category: <span className="truncate-cell" title={category}>{category}</span>,
                status: <span className="record-status"><StatusIcon size={13} aria-hidden />{status}</span>,
                region: <span className="truncate-cell" title={region}>{region}</span>,
                value: <span className="truncate-cell ml-auto text-right tabular-nums" title={value}>{value}</span>,
              };
              return (
                <TableRow key={row.id} data-selected={selected || undefined}>
                  {getVisibleCells().map(({ id, column }) => (
                    <TableCell key={id} data-column={column.id}>{sortable(column.id) && content[column.id]}</TableCell>
                  ))}
                </TableRow>
              );
            })}
          </TableBody>
        </Table>
        {tableStatus === 'error' && (
          <div className="grid gap-2 p-3 text-[13px] text-text-secondary" role="alert">
            <span>{tableError}</span>
            <Button size="sm" className="w-fit" onClick={() => { void store.getState().requestTable(options); }}>
              Retry records
            </Button>
          </div>
        )}
        {tableStatus === 'ready' && !table?.items.length && (
          <div className="flex h-full min-h-44 items-center justify-center p-4">
            <Empty className="border-0 p-4 md:p-6">
              <EmptyHeader>
                <EmptyMedia><SearchX size={22} aria-hidden /></EmptyMedia>
                <EmptyTitle className="text-panel font-semibold">
                  {options.search ? 'No records match this search.' : 'No records match this scope.'}
                </EmptyTitle>
                <EmptyDescription>
                  {options.search ? 'Clear the search to see records in the current scope.' : 'Change the filters above to broaden the result set.'}
                </EmptyDescription>
              </EmptyHeader>
            </Empty>
          </div>
        )}
      </div>
      <WidgetFooter className="record-footer flex items-center justify-between gap-2 text-label text-text-secondary tabular-nums">
        <span aria-live="polite">
          {tableStatus === 'loading' ? 'Updating records…' :
            first ? `${formatCount(first)}–${formatCount(last)} of ${formatCount(table?.totalCount ?? 0)}` : '0 records'}
        </span>
        <div className="flex items-center gap-1">
          {table && table.totalCount > 0 && <span className="px-1">Page {Math.min(table.page + 1, pageCount)} of {formatCount(pageCount)}</span>}
          <IconButton
            label="Previous page"
            icon={<ChevronLeft size={16} aria-hidden />}
            disabled={busy || !table?.page}
            onClick={() => { void requestPage((table?.page ?? 0) - 1); }}
          />
          <IconButton
            label="Next page"
            icon={<ChevronRight size={16} aria-hidden />}
            disabled={busy || !table || last >= table.totalCount}
            onClick={() => { void requestPage((table?.page ?? 0) + 1); }}
          />
        </div>
      </WidgetFooter>
      {selection && <RecordInspector store={store} selection={selection} originalRecord={originalRecord.current} />}
    </div>
  );

  return (
    <Widget
      id="records"
      title="Records"
      icon={<Table2 size={16} className="text-icon-primary" aria-hidden />}
      fullscreen={fullscreen}
      onToggleFullscreen={onToggleFullscreen}
      actions={columnAction}
    >
      {content}
    </Widget>
  );
}
