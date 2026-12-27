import { forwardRef, type ButtonHTMLAttributes } from 'react'

type ButtonVariant = 'primary' | 'secondary' | 'ghost' | 'danger'
type ButtonSize = 'sm' | 'md'

interface ButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: ButtonVariant
  size?: ButtonSize
}

const variantClasses: Record<ButtonVariant, string> = {
  primary:
    'bg-brand text-white border border-brand hover:bg-brand-hover hover:border-brand-hover focus-visible:ring-brand/30',
  secondary:
    'bg-surface text-ink border border-border-subtle hover:bg-canvas hover:border-border-strong focus-visible:ring-brand/20',
  ghost:
    'bg-transparent text-ink-secondary border border-transparent hover:bg-brand-soft hover:text-ink focus-visible:ring-brand/20',
  danger:
    'bg-[#B42318] text-white border border-[#B42318] hover:bg-[#991B1B] focus-visible:ring-[#B42318]/30',
}

const sizeClasses: Record<ButtonSize, string> = {
  sm: 'h-8 px-3 text-[13px] gap-1.5 rounded-[6px]',
  md: 'h-9 px-3.5 text-[13px] gap-2 rounded-[6px]',
}

export const Button = forwardRef<HTMLButtonElement, ButtonProps>(
  ({ variant = 'secondary', size = 'md', className = '', type = 'button', ...props }, ref) => (
    <button
      ref={ref}
      type={type}
      className={`inline-flex items-center justify-center font-medium transition-colors duration-150 focus-visible:outline-none focus-visible:ring-2 disabled:opacity-50 disabled:cursor-not-allowed whitespace-nowrap ${variantClasses[variant]} ${sizeClasses[size]} ${className}`}
      {...props}
    />
  ),
)

Button.displayName = 'Button'
