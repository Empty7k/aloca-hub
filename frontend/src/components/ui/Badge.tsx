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
    wrapper: 'bg-[#F2F4F7] text-[#4A5565] border-[#E8EBEF]',
    dot: 'bg-[#778190]',
  },
  available: {
    wrapper: 'bg-[#ECF4F1] text-[#2F6F5E] border-[#C9DFD7]',
    dot: 'bg-[#2F6F5E]',
  },
  partial: {
    wrapper: 'bg-[#FEF6E6] text-[#9A6700] border-[#F2DCAA]',
    dot: 'bg-[#C48200]',
  },
  conflict: {
    wrapper: 'bg-[#FEF2F2] text-[#B42318] border-[#F5CACA]',
    dot: 'bg-[#B42318]',
  },
  active: {
    wrapper: 'bg-[#EEF4FA] text-[#2B547E] border-[#C9D9EA]',
    dot: 'bg-[#2B547E]',
  },
  accent: {
    wrapper: 'bg-[#EFF5F3] text-[#3F6159] border-[#CFE0DB]',
    dot: 'bg-[#547B72]',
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
