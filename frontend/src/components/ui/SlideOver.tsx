import { useEffect, type ReactNode } from 'react'
import { X } from 'lucide-react'

interface SlideOverProps {
  open: boolean
  title: string
  subtitle?: string
  onClose: () => void
  children: ReactNode
  widthClassName?: string
}

export function SlideOver({
  open,
  title,
  subtitle,
  onClose,
  children,
  widthClassName = 'max-w-[520px]',
}: SlideOverProps) {
  useEffect(() => {
    if (!open) return
    function onKeyDown(event: KeyboardEvent) {
      if (event.key === 'Escape') {
        onClose()
      }
    }
    window.addEventListener('keydown', onKeyDown)
    return () => window.removeEventListener('keydown', onKeyDown)
  }, [open, onClose])

  if (!open) return null

  return (
    <div
      className="fixed inset-0 z-50 bg-backdrop flex justify-end"
      role="dialog"
      aria-modal="true"
      aria-label={title}
      onClick={onClose}
    >
      <div
        style={{ boxShadow: 'var(--shadow-dialog)' }}
        className={`w-full ${widthClassName} h-full bg-surface border-l border-border-subtle flex flex-col`}
        onClick={(e) => e.stopPropagation()}
      >
        <div className="flex items-start justify-between gap-4 px-5 py-4 border-b border-border-subtle shrink-0">
          <div className="min-w-0">
            <h2 className="text-[15px] font-semibold text-ink tracking-[-0.015em] truncate">
              {title}
            </h2>
            {subtitle && <p className="text-[12px] text-ink-muted mt-0.5 truncate">{subtitle}</p>}
          </div>
          <button
            type="button"
            onClick={onClose}
            className="inline-flex items-center justify-center w-7 h-7 rounded-[6px] text-ink-muted hover:bg-surface-subtle hover:text-ink transition-colors shrink-0"
            aria-label="Fechar painel"
          >
            <X className="w-4 h-4" strokeWidth={1.75} />
          </button>
        </div>
        <div className="flex-1 overflow-y-auto p-5">{children}</div>
      </div>
    </div>
  )
}
