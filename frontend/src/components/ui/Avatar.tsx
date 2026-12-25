import type { CSSProperties } from 'react'

const AVATAR_STYLES: CSSProperties[] = [
  {
    backgroundColor: 'var(--avatar-0-bg)',
    color: 'var(--avatar-0-ink)',
    borderColor: 'var(--avatar-0-border)',
  },
  {
    backgroundColor: 'var(--avatar-1-bg)',
    color: 'var(--avatar-1-ink)',
    borderColor: 'var(--avatar-1-border)',
  },
  {
    backgroundColor: 'var(--avatar-2-bg)',
    color: 'var(--avatar-2-ink)',
    borderColor: 'var(--avatar-2-border)',
  },
  {
    backgroundColor: 'var(--avatar-3-bg)',
    color: 'var(--avatar-3-ink)',
    borderColor: 'var(--avatar-3-border)',
  },
]

function getInitials(name: string): string {
  const parts = name.trim().split(/\s+/).filter(Boolean)
  if (parts.length === 0) return '—'
  if (parts.length === 1) return parts[0].slice(0, 2).toUpperCase()
  return (parts[0][0] + parts[parts.length - 1][0]).toUpperCase()
}

function getPaletteIndex(name: string): number {
  let hash = 0
  for (let i = 0; i < name.length; i++) {
    hash = (hash * 31 + name.charCodeAt(i)) | 0
  }
  return Math.abs(hash) % AVATAR_STYLES.length
}

interface AvatarProps {
  name: string
  size?: 'sm' | 'md'
}

export function Avatar({ name, size = 'sm' }: AvatarProps) {
  const paletteStyle = AVATAR_STYLES[getPaletteIndex(name)]
  const sizeClass = size === 'sm' ? 'w-7 h-7 text-[11px]' : 'w-8 h-8 text-[12px]'
  return (
    <span
      style={paletteStyle}
      className={`inline-flex items-center justify-center rounded-[6px] border font-semibold shrink-0 select-none ${sizeClass}`}
      aria-hidden="true"
    >
      {getInitials(name)}
    </span>
  )
}
