export function Skeleton({ className = '' }: { className?: string }) {
  return (
    <div
      className={`animate-pulse bg-[#EEF1F4] rounded-[6px] ${className}`}
      aria-hidden="true"
    />
  )
}
