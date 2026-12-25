interface CapacityBarProps {
  percentage: number
  showLabel?: boolean
  size?: 'sm' | 'md'
}

export function CapacityBar({ percentage, showLabel = true, size = 'sm' }: CapacityBarProps) {
  const clamped = Math.max(0, Math.min(100, percentage))
  const height = size === 'sm' ? 'h-1.5' : 'h-2'

  let barColor = 'bg-accent'
  if (percentage > 100) {
    barColor = 'bg-state-conflict-dot'
  } else if (percentage >= 100) {
    barColor = 'bg-brand'
  }

  return (
    <div className="flex items-center gap-2.5">
      <div className={`flex-1 min-w-[56px] ${height} bg-surface-track rounded-full overflow-hidden`}>
        <div
          className={`${height} ${barColor} rounded-full transition-all duration-300`}
          style={{ width: `${clamped}%` }}
        />
      </div>
      {showLabel && (
        <span className="text-[12px] font-medium text-ink tabular-nums w-9 text-right shrink-0">
          {percentage}%
        </span>
      )}
    </div>
  )
}
