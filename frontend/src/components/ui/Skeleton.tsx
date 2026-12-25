export function Skeleton({ className = '' }: { className?: string }) {
  return (
    <div
      className={`animate-pulse bg-surface-skeleton rounded-[6px] ${className}`}
      aria-hidden="true"
    />
  )
}
