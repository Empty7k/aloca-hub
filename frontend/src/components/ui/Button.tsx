import { forwardRef, type ButtonHTMLAttributes } from 'react'

type ButtonVariant = 'primary' | 'secondary' | 'ghost' | 'danger'
type ButtonSize = 'sm' | 'md'

interface ButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: ButtonVariant
  size?: ButtonSize
}

const variantClasses: Record<ButtonVariant, string> = {
  primary:
    'bg-[#344B67] text-white border border-[#344B67] hover:bg-[#2A3D54] hover:border-[#2A3D54] focus-visible:ring-[#344B67]/25',
  secondary:
    'bg-white text-[#17202D] border border-[#E8EBEF] hover:bg-[#F7F8FA] hover:border-[#D5DBE2] focus-visible:ring-[#344B67]/20',
  ghost:
    'bg-transparent text-[#4A5565] border border-transparent hover:bg-[#EEF2F6] hover:text-[#17202D] focus-visible:ring-[#344B67]/20',
  danger:
    'bg-[#B42318] text-white border border-[#B42318] hover:bg-[#991B1B] focus-visible:ring-[#B42318]/25',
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
