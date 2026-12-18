import { Check } from 'lucide-react';
import { useEffect, useRef } from 'react';
import { toast } from 'sonner';
import type { Notice } from '@/stores/workbench';

export function useNoticeToaster(notice: Notice | null) {
  const shown = useRef<Notice | null>(null);
  useEffect(() => {
    if (!notice || notice.kind !== 'info' || shown.current === notice) return;
    shown.current = notice;
    toast(notice.message, { icon: <Check size={16} aria-hidden /> });
  }, [notice]);
}
