import { X } from 'lucide-react';
import { useId, useRef, type ReactNode, type RefObject } from 'react';
import {
  Dialog, DialogContent, DialogDescription, DialogTitle,
} from '@/shared/components/ui/dialog';
import { IconButton } from './IconButton';

type AppDialogProps = {
  title: string;
  description?: string;
  children: ReactNode;
  onClose: () => void;
  returnFocus?: RefObject<HTMLElement | null> | (() => HTMLElement | null);
  busy?: boolean;
  wide?: boolean;
};

export function AppDialog({ title, description, children, onClose, returnFocus, busy = false, wide = false }: AppDialogProps) {
  const titleId = useId();
  const descriptionId = useId();
  const titleRef = useRef<HTMLHeadingElement>(null);

  const restoreFocus = () => {
    const target = typeof returnFocus === 'function' ? returnFocus() : returnFocus?.current;
    if (target instanceof HTMLElement && target.isConnected && !target.matches(':disabled')) {
      target.focus({ preventScroll: true });
    }
  };

  return (
    <Dialog open onOpenChange={(open) => { if (!open && !busy) onClose(); }}>
      <DialogContent
        className={wide ? 'max-w-[52rem]' : 'max-w-[34rem]'}
        showCloseButton={false}
        aria-labelledby={titleId}
        aria-describedby={description ? descriptionId : undefined}
        onOpenAutoFocus={(event) => { event.preventDefault(); titleRef.current?.focus(); }}
        onCloseAutoFocus={(event) => { event.preventDefault(); restoreFocus(); }}
        onEscapeKeyDown={(event) => { if (busy) event.preventDefault(); }}
      >
        <div className="flex items-center justify-between gap-2 border-b border-divider px-4 py-2.5">
          <div className="min-w-0">
            <DialogTitle id={titleId} ref={titleRef} tabIndex={-1} className="focus:outline-none">{title}</DialogTitle>
            {description && <DialogDescription id={descriptionId} className="mt-0.5">{description}</DialogDescription>}
          </div>
          <IconButton
            label={'Close ' + title}
            icon={<X size={16} aria-hidden />}
            onClick={onClose}
            disabled={busy}
          />
        </div>
        {children}
      </DialogContent>
    </Dialog>
  );
}
