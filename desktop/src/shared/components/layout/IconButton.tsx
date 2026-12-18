import type { ComponentProps, ReactNode } from 'react';
import { Button } from '@/shared/components/ui/button';
import { Tooltip, TooltipContent, TooltipTrigger } from '@/shared/components/ui/tooltip';

type IconButtonProps = Omit<ComponentProps<typeof Button>, 'aria-label' | 'children'> & {
  label: string;
  icon: ReactNode;
  showLabel?: boolean;
  visibleLabel?: string;
};

export function IconButton({
  label, icon, showLabel = false, visibleLabel, variant = 'ghost', size = showLabel ? 'sm' : 'icon-sm', className, ...props
}: IconButtonProps) {
  const button = (
    <Button
      variant={variant}
      size={size}
      aria-label={label}
      title={label}
      className={className}
      {...props}
    >
      {icon}
      {showLabel && <span>{visibleLabel ?? label}</span>}
    </Button>
  );

  return (
    <Tooltip>
      <TooltipTrigger asChild>{button}</TooltipTrigger>
      <TooltipContent sideOffset={6}>{label}</TooltipContent>
    </Tooltip>
  );
}
