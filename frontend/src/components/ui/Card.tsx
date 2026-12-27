import type { ReactNode } from 'react'

interface CardProps {
  children: ReactNode
  className?: string
}

export function Card({ children, className = '' }: CardProps) {
  return (
    <div className={`bg-surface border border-border-subtle rounded-[8px] ${className}`}>
      {children}
    </div>
  )
}

interface CardHeaderProps {
  title: string
  description?: string
  action?: ReactNode
  className?: string
}

export function CardHeader({ title, description, action, className = '' }: CardHeaderProps) {
  return (
    <div className={`flex items-start justify-between gap-4 px-5 py-4 border-b border-border-subtle ${className}`}>
      <div className="min-w-0">
        <h2 className="text-[14px] font-semibold text-ink tracking-[-0.01em]">{title}</h2>
        {description && (
          <p className="text-[12px] text-ink-muted mt-0.5">{description}</p>
        )}
      </div>
      {action && <div className="shrink-0">{action}</div>}
    </div>
  )
}
