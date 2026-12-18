import { Minus, Plus, Scan } from 'lucide-react';
import { IconButton } from './IconButton';

export function ViewportControls({
  label, zoomInLabel = 'Zoom in', zoomOutLabel = 'Zoom out', fitLabel,
  disabled, onZoom, onFit,
}: {
  label: string;
  zoomInLabel?: string;
  zoomOutLabel?: string;
  fitLabel: string;
  disabled: boolean;
  onZoom: (direction: 'in' | 'out') => void;
  onFit: () => void;
}) {
  return (
    <div className="viewport-controls" role="group" aria-label={label}>
      <IconButton label={zoomInLabel} icon={<Plus size={16} aria-hidden />} variant="outline" disabled={disabled} onClick={() => onZoom('in')} />
      <IconButton label={zoomOutLabel} icon={<Minus size={16} aria-hidden />} variant="outline" disabled={disabled} onClick={() => onZoom('out')} />
      <IconButton label={fitLabel} icon={<Scan size={16} aria-hidden />} variant="outline" disabled={disabled} onClick={onFit} />
    </div>
  );
}
