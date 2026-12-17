import { cva } from 'class-variance-authority';
import { X } from 'lucide-react';
import { useId, useLayoutEffect, useRef, type ComponentProps, type ReactNode, type RefObject } from 'react';

const button = cva('control inline-flex items-center justify-center gap-2', {
  variants: { variant: { primary: 'control-primary', outline: 'control-outline', ghost: 'control-ghost' } },
  defaultVariants: { variant: 'outline' },
});

type ButtonProps = ComponentProps<'button'> & { variant?: 'primary' | 'outline' | 'ghost' };

export function Button({ variant, className, type = 'button', ...props }: ButtonProps) {
  return <button data-slot="button" type={type} className={button({ variant, className })} {...props} />;
}

export function Modal({ title, children, onClose, returnFocus, busy = false, wide = false }: {
  title: string; children: ReactNode; onClose: () => void; returnFocus?: RefObject<HTMLElement | null>; busy?: boolean; wide?: boolean;
}) {
  const id = useId();
  const dialogRef = useRef<HTMLDialogElement>(null);
  const titleRef = useRef<HTMLHeadingElement>(null);
  useLayoutEffect(() => {
    const dialog = dialogRef.current;
    const opener = document.activeElement;
    dialog?.showModal();
    titleRef.current?.focus();
    return () => {
      dialog?.close();
      requestAnimationFrame(() => {
        if (dialog?.open) return;
        const target = returnFocus?.current ?? opener;
        if (target instanceof HTMLElement && target.isConnected && !target.matches(':disabled')) {
          target.focus({ preventScroll: true });
        }
      });
    };
  }, [returnFocus]);
  return (
    <dialog ref={dialogRef} className={wide ? 'modal modal-wide' : 'modal'} aria-labelledby={id} onCancel={(event) => {
      event.preventDefault();
      if (!busy) onClose();
    }}>
      <div className="modal-heading">
        <h2 id={id} ref={titleRef} tabIndex={-1}>{title}</h2>
        <Button variant="ghost" className="icon-control" aria-label={'Close ' + title} onClick={onClose} disabled={busy}>
          <X size={17} aria-hidden />
        </Button>
      </div>
      {children}
    </dialog>
  );
}
