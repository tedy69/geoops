import { Toaster as Sonner, type ToasterProps } from "sonner"

function Toaster({ ...props }: ToasterProps) {
  return (
    <Sonner
      theme="light"
      className="toaster group"
      style={
        {
          "--normal-bg": "var(--surface-panel)",
          "--normal-text": "var(--text-primary)",
          "--normal-border": "var(--border-control)",
          "--border-radius": "var(--radius-4)",
        } as React.CSSProperties
      }
      toastOptions={{
        classNames: {
          toast: "!rounded-[4px] !border !border-border-control !bg-surface-panel !text-text-primary !shadow-none",
          description: "!text-text-secondary",
          actionButton: "!bg-action-primary !text-action-on-primary",
          cancelButton: "!bg-surface-subtle !text-text-primary",
        },
      }}
      {...props}
    />
  )
}

export { Toaster }
