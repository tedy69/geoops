import { Search, X } from 'lucide-react';
import { useRef, useState } from 'react';
import type { GraphNode } from '@/entities/contracts';
import { IconButton } from '@/shared/components/layout/IconButton';
import {
  Combobox, ComboboxContent, ComboboxEmpty, ComboboxInput, ComboboxItem, ComboboxList,
} from '@/shared/components/ui/combobox';
import { formatCount, labelSlug } from '@/shared/lib/format';
import { matchNodes } from './graphModel';

const resultLimit = 40;

export function NodeSearch({ nodes, selected, disabled, updating, onSelect, onClear }: {
  nodes: GraphNode[];
  selected: GraphNode | null;
  disabled: boolean;
  updating: boolean;
  onSelect: (node: GraphNode) => void;
  onClear: () => void;
}) {
  const [query, setQuery] = useState('');
  const [open, setOpen] = useState(false);
  const input = useRef<HTMLInputElement>(null);
  const matches = matchNodes(nodes, query);
  const clear = () => {
    setQuery('');
    setOpen(false);
    onClear();
  };

  return (
    <div className="graph-search">
      <Combobox<GraphNode>
        items={matches.slice(0, resultLimit)}
        filter={null}
        value={selected}
        inputValue={query}
        open={open && !!query.trim() && !disabled}
        openOnInputClick
        autoHighlight
        disabled={disabled}
        itemToStringLabel={(node) => node.label}
        itemToStringValue={(node) => node.id}
        isItemEqualToValue={(node, value) => node.id === value.id}
        onOpenChange={setOpen}
        onInputValueChange={(text, event) => {
          if (event.reason !== 'input-change') return;
          if (!text.trim()) clear();
          else {
            setQuery(text);
            setOpen(true);
          }
        }}
        onValueChange={(node, event) => {
          if (!node || updating || event.reason !== 'item-press') return;
          onSelect(node);
          setQuery(node.label);
          setOpen(false);
        }}
      >
        <ComboboxInput
          ref={input}
          aria-label="Find node"
          placeholder="Find node"
          showTrigger={false}
          disabled={disabled}
          className="h-8 rounded-sm border-border-control bg-surface-panel shadow-none hover:bg-surface-hover"
          onKeyDown={(event) => {
            if (event.key === 'Escape' && open && query.trim()) event.stopPropagation();
          }}
        >
          <Search size={16} aria-hidden className="pointer-events-none absolute left-2 text-text-secondary" />
          {query && (
            <IconButton
              label="Clear node search"
              icon={<X size={16} aria-hidden />}
              size="icon-xs"
              className="mr-1"
              onClick={() => {
                clear();
                input.current?.focus({ preventScroll: true });
              }}
            />
          )}
        </ComboboxInput>
        <ComboboxContent sideOffset={4} className="min-w-0 w-60 rounded-sm border border-border-control bg-surface-panel p-0 shadow-md ring-0">
          <ComboboxEmpty className="text-label text-text-secondary">No nodes match this search.</ComboboxEmpty>
          {updating && <p role="status" className="px-2 py-1 text-label text-text-secondary">Updating nodes…</p>}
          <ComboboxList aria-label="Node search results" className="max-h-[min(15rem,calc(var(--available-height)-24px))]">
            {(node: GraphNode) => (
              <ComboboxItem key={node.id} value={node} disabled={updating}
                className="min-h-10 cursor-pointer items-start py-1 text-[13px] data-highlighted:bg-surface-selected">
                <span className="grid min-w-0 gap-1">
                  <span className="break-words font-medium">{node.label}</span>
                  <span className="text-label text-text-secondary">{labelSlug(node.entity.type)} {node.entity.id}</span>
                </span>
              </ComboboxItem>
            )}
          </ComboboxList>
          {matches.length > resultLimit && (
            <p className="border-t border-divider px-2 py-1 text-label text-text-secondary">
              Showing {resultLimit} of {formatCount(matches.length)} matches
            </p>
          )}
        </ComboboxContent>
      </Combobox>
    </div>
  );
}
