import { WorkspacePage } from '@/pages/workspace/WorkspacePage';
import { Toaster } from '@/shared/components/ui/sonner';
import { TooltipProvider } from '@/shared/components/ui/tooltip';

export function App() {
  return (
    <TooltipProvider>
      <WorkspacePage />
      <Toaster position="bottom-right" />
    </TooltipProvider>
  );
}
