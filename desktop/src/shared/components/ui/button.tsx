import * as React from "react"
import { cva, type VariantProps } from "class-variance-authority"
import { cn } from "cn"
import { Slot } from "radix-ui"

const buttonVariants = cva(
  "inline-flex shrink-0 cursor-pointer items-center justify-center gap-1.5 rounded-sm border border-transparent text-[13px] leading-none font-semibold whitespace-nowrap transition-colors duration-150 disabled:pointer-events-none disabled:cursor-not-allowed disabled:border-divider disabled:bg-surface-disabled disabled:text-text-disabled [&_svg]:pointer-events-none [&_svg]:shrink-0 [&_svg:not([class*='size-'])]:size-4",
  {
    variants: {
      variant: {
        default:
          "border-action-primary bg-action-primary text-action-on-primary hover:border-action-primary-hover hover:bg-action-primary-hover hover:text-action-on-primary-hover active:border-action-primary-hover active:bg-action-primary-hover",
        outline:
          "border-border-control bg-surface-panel text-text-primary hover:bg-surface-hover active:bg-surface-selected",
        ghost:
          "bg-transparent text-text-primary hover:bg-surface-hover active:bg-surface-selected disabled:border-transparent disabled:bg-transparent",
        secondary:
          "bg-surface-subtle text-text-primary hover:bg-surface-hover active:bg-surface-selected",
        link: "text-text-primary underline underline-offset-2 hover:no-underline",
        destructive:
          "border-action-primary bg-action-primary text-action-on-primary hover:bg-action-primary-hover",
      },
      size: {
        default: "h-8 px-3 py-1",
        xs: "h-7 gap-1 px-2 text-xs",
        sm: "h-7 gap-1 px-2.5 text-xs",
        lg: "h-9 px-4",
        icon: "size-8 p-0",
        "icon-xs": "size-7 p-0",
        "icon-sm": "size-8 p-0",
        "icon-lg": "size-9 p-0",
      },
    },
    defaultVariants: {
      variant: "default",
      size: "default",
    },
  }
)

function Button({
  className,
  variant,
  size,
  asChild = false,
  type = "button",
  ...props
}: React.ComponentProps<"button"> &
  VariantProps<typeof buttonVariants> & {
    asChild?: boolean
  }) {
  const Comp = asChild ? Slot.Root : "button"

  return (
    <Comp
      data-slot="button"
      data-variant={variant ?? "default"}
      data-size={size ?? "default"}
      type={Comp === "button" ? type : undefined}
      className={cn(buttonVariants({ variant, size, className }))}
      {...props}
    />
  )
}

export { Button, buttonVariants }
