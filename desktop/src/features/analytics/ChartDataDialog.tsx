import type { RefObject } from 'react';
import type { Workspace } from '@/entities/contracts';
import { formatCount, fullDay, labelSlug } from '@/shared/lib/format';
import { AppDialog } from '@/shared/components/layout/AppDialog';
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from '@/shared/components/ui/table';

export function ChartDataDialog({ snapshot, close, returnFocus }: {
  snapshot: Workspace;
  close: () => void;
  returnFocus?: RefObject<HTMLButtonElement | null>;
}) {
  return (
    <AppDialog title="Chart data" onClose={close} returnFocus={returnFocus} wide>
      <div className="grid max-h-[min(70vh,40rem)] grid-cols-1 gap-4 overflow-auto p-4 sm:grid-cols-2">
        <Table className="h-fit border-collapse text-[13px]">
          <caption className="mb-2 text-left text-xs font-semibold text-text-primary">Activity trend</caption>
          <TableHeader>
            <TableRow className="border-b border-divider text-xs text-text-secondary">
              <TableHead scope="col" className="px-2 py-1.5 font-semibold">Date (WIB)</TableHead>
              <TableHead scope="col" className="px-2 py-1.5 text-right font-semibold">Activities</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {snapshot.trend.map(({ date, count }) => (
              <TableRow key={date} className="border-b border-surface-disabled">
                <TableCell className="px-2 py-1.5">{fullDay(date)}</TableCell>
                <TableCell className="px-2 py-1.5 text-right tabular-nums">{formatCount(count)}</TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
        <Table className="h-fit border-collapse text-[13px]">
          <caption className="mb-2 text-left text-xs font-semibold text-text-primary">Activity by category</caption>
          <TableHeader>
            <TableRow className="border-b border-divider text-xs text-text-secondary">
              <TableHead scope="col" className="px-2 py-1.5 font-semibold">Category</TableHead>
              <TableHead scope="col" className="px-2 py-1.5 text-right font-semibold">Activities</TableHead>
            </TableRow>
          </TableHeader>
          <TableBody>
            {snapshot.categories.map(({ key, count }) => (
              <TableRow key={key} className="border-b border-surface-disabled">
                <TableCell className="px-2 py-1.5">{labelSlug(key)}</TableCell>
                <TableCell className="px-2 py-1.5 text-right tabular-nums">{formatCount(count)}</TableCell>
              </TableRow>
            ))}
          </TableBody>
        </Table>
      </div>
    </AppDialog>
  );
}
