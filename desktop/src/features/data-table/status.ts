import { Check, CircleAlert, Clock3 } from 'lucide-react';
import type { Activity } from '@/entities/contracts';

export const statusIcons: Record<Activity['status'], typeof Check> = {
  completed: Check,
  scheduled: Clock3,
  'needs-review': CircleAlert,
};
