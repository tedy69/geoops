import * as React from "react"
import { cn } from "cn"

function Input({ className, type, ...props }: React.ComponentProps<"input">) {
  return (
    <input
      type={type}
      data-slot="input"
      className={cn(
        "flex h-8 w-full min-w-0 rounded-sm border border-border-control bg-surface-panel px-2.5 py-1 text-[13px] text-text-primary transition-colors duration-150 placeholder:text-text-placeholder hover:bg-surface-hover focus-visible:border-border-selected disabled:cursor-not-allowed disabled:border-divider disabled:bg-surface-disabled disabled:text-text-disabled disabled:placeholder:text-text-disabled",
        className
      )}
      {...props}
    />
  )
}

export { Input }
