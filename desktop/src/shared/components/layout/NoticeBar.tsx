import { AlertCircle, X } from 'lucide-react';
import { IconButton } from './IconButton';

export function NoticeBar({ message, onDismiss }: { message: string; onDismiss: () => void }) {
  return (
    <div
      role="alert"
      className="flex items-center justify-between gap-2 border-l-2 border-border-selected bg-surface-subtle px-3 py-2 text-[13px]"
    >
      <span className="flex min-w-0 items-center gap-2">
        <AlertCircle size={16} className="shrink-0" aria-hidden />
        <span className="break-words">{message}</span>
      </span>
      <IconButton label="Dismiss message" icon={<X size={16} aria-hidden />} onClick={onDismiss} />
    </div>
  );
}
