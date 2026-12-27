import type { ReactNode } from 'react'

export type BadgeTone = 'neutral' | 'available' | 'partial' | 'conflict' | 'active' | 'accent'

interface BadgeProps {
  tone?: BadgeTone
  dot?: boolean
  children: ReactNode
  className?: string
}

const toneStyles: Record<BadgeTone, { wrapper: string; dot: string }> = {
  neutral: {
    wrapper: 'bg-surface-subtle text-ink-secondary border-border-subtle',
    dot: 'bg-ink-muted',
  },
  available: {
    wrapper: 'bg-state-available-bg text-state-available border-state-available-border',
    dot: 'bg-state-available-dot',
  },
  partial: {
    wrapper: 'bg-state-partial-bg text-state-partial border-state-partial-border',
    dot: 'bg-state-partial-dot',
  },
  conflict: {
    wrapper: 'bg-state-conflict-bg text-state-conflict border-state-conflict-border',
    dot: 'bg-state-conflict-dot',
  },
  active: {
    wrapper: 'bg-state-active-bg text-state-active border-state-active-border',
    dot: 'bg-state-active-dot',
  },
  accent: {
    wrapper: 'bg-accent-soft text-accent-ink border-accent-border',
    dot: 'bg-accent',
  },
}

export function Badge({ tone = 'neutral', dot = false, children, className = '' }: BadgeProps) {
  const style = toneStyles[tone]
  return (
    <span
      className={`inline-flex items-center gap-1.5 px-2 py-0.5 text-[12px] font-medium leading-4 rounded-[6px] border whitespace-nowrap ${style.wrapper} ${className}`}
    >
      {dot && <span className={`w-1.5 h-1.5 rounded-full shrink-0 ${style.dot}`} aria-hidden="true" />}
      {children}
    </span>
  )
}
