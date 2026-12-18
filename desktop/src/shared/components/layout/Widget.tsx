import { Maximize2, Minimize2 } from 'lucide-react';
import type { ReactNode } from 'react';
import { cn } from 'cn';
import { IconButton } from './IconButton';

export type WidgetId = 'map' | 'network' | 'trend' | 'categories' | 'records';

export type WidgetProps = {
  id: WidgetId;
  title: string;
  icon?: ReactNode;
  meta?: ReactNode;
  actions?: ReactNode;
  fullscreen: boolean;
  onToggleFullscreen: () => void;
  children: ReactNode;
};

export function Widget({ id, title, icon, meta, actions, fullscreen, onToggleFullscreen, children }: WidgetProps) {
  const label = (fullscreen ? 'Restore ' : 'Maximize ') + title;
  return (
    <section
      id={id + '-widget'}
      data-widget={id}
      data-fullscreen={fullscreen || undefined}
      className="widget"
      aria-labelledby={id + '-title'}
    >
      <header className="widget-header">
        <div className="flex min-w-0 flex-1 items-center gap-2 [&>svg]:shrink-0">
          {icon}
          <h2 id={id + '-title'} className="shrink-0 text-panel font-semibold tracking-[-0.01em]">{title}</h2>
          {meta && <span className="truncate text-label text-text-secondary">{meta}</span>}
        </div>
        <div role="group" aria-label={`${title} actions`} className="flex shrink-0 items-center gap-1">
          {actions}
          <IconButton
            label={label}
            icon={fullscreen ? <Minimize2 size={16} aria-hidden /> : <Maximize2 size={16} aria-hidden />}
            showLabel={fullscreen}
            visibleLabel="Restore"
            className={fullscreen ? 'h-8' : undefined}
            data-fullscreen-toggle=""
            aria-pressed={fullscreen}
            onClick={onToggleFullscreen}
          />
        </div>
      </header>
      <div className="widget-body">{children}</div>
    </section>
  );
}

export function WidgetFooter({ className, children }: { className?: string; children: ReactNode }) {
  return <footer className={cn('widget-footer', className)}>{children}</footer>;
}
