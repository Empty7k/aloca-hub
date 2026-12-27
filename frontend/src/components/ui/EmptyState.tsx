import type { ReactNode } from 'react'
import type { LucideIcon } from 'lucide-react'

interface EmptyStateProps {
  icon: LucideIcon
  title: string
  description: string
  action?: ReactNode
}

export function EmptyState({ icon: Icon, title, description, action }: EmptyStateProps) {
  return (
    <div className="flex flex-col items-center justify-center text-center py-10 px-6">
      <div className="w-10 h-10 rounded-[8px] bg-surface-subtle border border-border-subtle flex items-center justify-center text-ink-muted mb-3">
        <Icon className="w-5 h-5" strokeWidth={1.75} />
      </div>
      <p className="text-[14px] font-medium text-ink">{title}</p>
      <p className="text-[13px] text-ink-muted mt-1 max-w-sm">{description}</p>
      {action && <div className="mt-4">{action}</div>}
    </div>
  )
}
